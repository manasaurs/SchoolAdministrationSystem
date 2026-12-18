package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.FeeDAO;
import com.school.model.FeeCategory;
import com.school.model.FeePayment;
import com.school.model.FeeStructure;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FeeService {

    private final FeeDAO feeDAO = new FeeDAO();
    private final AuditService auditService = new AuditService();

    public List<FeeCategory> getCategories() {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return feeDAO.findAllCategories();
    }

    public int createCategory(FeeCategory fc) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        ValidationUtil.requireNonBlank(fc.getCategoryName(), "Fee Category Name");
        fc.setCategoryName(fc.getCategoryName().trim());
        fc.setDescription(ValidationUtil.safeTrim(fc.getDescription()));
        int id = feeDAO.createCategory(fc);
        auditService.log("CREATE_FEE_CATEGORY", "FEE_CATEGORY", String.valueOf(id),
                "Created fee category " + fc.getCategoryName());
        return id;
    }

    public List<FeeStructure> getFeeStructures(Integer classId, Integer academicYearId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return feeDAO.findFeeStructures(classId, academicYearId);
    }

    public void saveFeeStructure(FeeStructure fs) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        ValidationUtil.requireNonNegative(fs.getAmount(), "Fee Amount");
        ValidationUtil.requireNonBlank(fs.getFrequency(), "Frequency");
        feeDAO.upsertFeeStructure(fs);
        auditService.log("SAVE_FEE_STRUCTURE", "FEE_STRUCTURE",
                fs.getClassId() + "-" + fs.getCategoryId(),
                "Saved fee structure amount=" + fs.getAmount());
    }

    public void deleteFeeStructure(int structureId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        feeDAO.deleteFeeStructure(structureId);
        auditService.log("DELETE_FEE_STRUCTURE", "FEE_STRUCTURE", String.valueOf(structureId),
                "Deleted fee structure.");
    }

    public FeeBalance getStudentBalance(int studentId, int academicYearId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT", "TEACHER");
        BigDecimal total = feeDAO.getTotalApplicableFeeForStudent(studentId, academicYearId);
        BigDecimal paid = feeDAO.getTotalPaidForStudent(studentId, academicYearId);
        BigDecimal remaining = total.subtract(paid);
        return new FeeBalance(total, paid, remaining);
    }

    public FeePayment recordPayment(FeePayment payment) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        ValidationUtil.requireNonNull(payment.getPaymentDate(), "Payment Date");
        ValidationUtil.requireNonBlank(payment.getPaymentMethod(), "Payment Method");
        BigDecimal amountPaid = payment.getAmountPaid() != null ? payment.getAmountPaid() : BigDecimal.ZERO;
        BigDecimal adjustment = payment.getAdjustmentAmount() != null ? payment.getAdjustmentAmount() : BigDecimal.ZERO;
        ValidationUtil.requireNonNegative(amountPaid, "Amount Paid");
        ValidationUtil.requireNonNegative(adjustment, "Adjustment Amount");

        if (amountPaid.add(adjustment).compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount or adjustment must be greater than zero.");
        }

        return DBConnection.executeInTransaction(() -> {
            FeeBalance balance = getStudentBalance(payment.getStudentId(), payment.getAcademicYearId());
            BigDecimal incomingSettlement = amountPaid.add(adjustment);

            if (incomingSettlement.compareTo(balance.remainingBalance()) > 0 && !payment.isAuthorizedAdjustment()) {
                throw new IllegalArgumentException(String.format(
                        "Payment + adjustment (%.2f) exceeds outstanding balance (%.2f). " +
                        "Check 'Authorized Adjustment' with remarks if an override is approved.",
                        incomingSettlement, balance.remainingBalance()));
            }

            if (payment.isAuthorizedAdjustment()) {
                ValidationUtil.requireNonBlank(payment.getRemarks(), "Remarks (required for authorized adjustment)");
            }

            payment.setReceiptNumber(feeDAO.generateNextReceiptNumber());
            payment.setCollectedBy(SessionManager.getCurrentUserId());
            if (payment.getPaymentDate() == null) {
                payment.setPaymentDate(LocalDate.now());
            }

            int paymentId = feeDAO.recordPayment(payment);
            auditService.log("RECORD_FEE_PAYMENT", "FEE_PAYMENT", String.valueOf(paymentId),
                    "Receipt " + payment.getReceiptNumber() + " for studentId=" + payment.getStudentId()
                            + ", paid=" + amountPaid + ", adj=" + adjustment);
            return feeDAO.findPaymentById(paymentId).orElse(payment);
        });
    }

    public List<FeePayment> searchPayments(String query, String method, Integer studentId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT", "TEACHER");
        return feeDAO.searchPayments(query, method, studentId);
    }

    public Optional<FeePayment> getPaymentById(int paymentId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return feeDAO.findPaymentById(paymentId);
    }

    public List<Map<String, Object>> getPendingFeesSummary(int academicYearId, Integer classId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return feeDAO.getPendingFeesSummary(academicYearId, classId);
    }

    public record FeeBalance(BigDecimal totalFee, BigDecimal amountPaid, BigDecimal remainingBalance) {
    }
}
