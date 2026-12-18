package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.FeeCategory;
import com.school.model.FeePayment;
import com.school.model.FeeStructure;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FeeDAO extends BaseDAO {

    public List<FeeCategory> findAllCategories() {
        String sql = "SELECT category_id, category_name, description, is_active FROM fee_categories ORDER BY category_id";
        List<FeeCategory> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FeeCategory fc = new FeeCategory();
                    fc.setCategoryId(rs.getInt("category_id"));
                    fc.setCategoryName(rs.getString("category_name"));
                    fc.setDescription(rs.getString("description"));
                    fc.setActive(rs.getBoolean("is_active"));
                    list.add(fc);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading fee categories: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createCategory(FeeCategory fc) {
        String sql = "INSERT INTO fee_categories (category_name, description, is_active) VALUES (?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, fc.getCategoryName());
                ps.setString(2, fc.getDescription());
                ps.setBoolean(3, fc.isActive());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                fc.setCategoryId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating fee category: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<FeeStructure> findFeeStructures(Integer classId, Integer academicYearId) {
        String sql = "SELECT fs.structure_id, fs.class_id, c.class_name, fs.academic_year_id, ay.year_name, " +
                     "fs.category_id, fc.category_name, fs.amount, fs.due_date, fs.frequency " +
                     "FROM fee_structures fs " +
                     "JOIN classes c ON fs.class_id = c.class_id " +
                     "JOIN academic_years ay ON fs.academic_year_id = ay.academic_year_id " +
                     "JOIN fee_categories fc ON fs.category_id = fc.category_id " +
                     "WHERE (? IS NULL OR fs.class_id = ?) AND (? IS NULL OR fs.academic_year_id = ?) " +
                     "ORDER BY c.display_order, fc.category_name";
        List<FeeStructure> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, classId);
                setNullableInt(ps, 2, classId);
                setNullableInt(ps, 3, academicYearId);
                setNullableInt(ps, 4, academicYearId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        FeeStructure fs = new FeeStructure();
                        fs.setStructureId(rs.getInt("structure_id"));
                        fs.setClassId(rs.getInt("class_id"));
                        fs.setClassName(rs.getString("class_name"));
                        fs.setAcademicYearId(rs.getInt("academic_year_id"));
                        fs.setAcademicYearName(rs.getString("year_name"));
                        fs.setCategoryId(rs.getInt("category_id"));
                        fs.setCategoryName(rs.getString("category_name"));
                        fs.setAmount(rs.getBigDecimal("amount"));
                        fs.setDueDate(getLocalDate(rs, "due_date"));
                        fs.setFrequency(rs.getString("frequency"));
                        list.add(fs);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading fee structures: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertFeeStructure(FeeStructure fs) {
        String sql = "INSERT INTO fee_structures (class_id, academic_year_id, category_id, amount, due_date, frequency) " +
                     "VALUES (?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE amount = VALUES(amount), due_date = VALUES(due_date), frequency = VALUES(frequency)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, fs.getClassId());
                ps.setInt(2, fs.getAcademicYearId());
                ps.setInt(3, fs.getCategoryId());
                ps.setBigDecimal(4, fs.getAmount());
                setNullableDate(ps, 5, fs.getDueDate());
                ps.setString(6, fs.getFrequency());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving fee structure: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteFeeStructure(int structureId) {
        String sql = "DELETE FROM fee_structures WHERE structure_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, structureId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting fee structure: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public String generateNextReceiptNumber() {
        String prefix = "RCP-" + Year.now().getValue() + "-";
        String sql = "SELECT MAX(CAST(SUBSTRING_INDEX(receipt_number, '-', -1) AS UNSIGNED)) AS max_seq " +
                     "FROM fee_payments WHERE receipt_number LIKE ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, prefix + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    int next = 1;
                    if (rs.next()) {
                        next = rs.getInt("max_seq") + 1;
                    }
                    return String.format("%s%05d", prefix, next);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error generating receipt number: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public BigDecimal getTotalApplicableFeeForStudent(int studentId, int academicYearId) {
        String sql = "SELECT COALESCE(SUM(fs.amount), 0) AS struct_total " +
                     "FROM students s " +
                     "JOIN fee_structures fs ON fs.class_id = s.current_class_id AND fs.academic_year_id = ? " +
                     "WHERE s.student_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setInt(2, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        BigDecimal val = rs.getBigDecimal("struct_total");
                        return val != null ? val : BigDecimal.ZERO;
                    }
                }
            }
            return BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new DataAccessException("Error calculating applicable student fee: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public BigDecimal getTotalPaidForStudent(int studentId, int academicYearId) {
        String sql = "SELECT COALESCE(SUM(amount_paid + adjustment_amount), 0) AS paid_total " +
                     "FROM fee_payments WHERE student_id = ? AND academic_year_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                ps.setInt(2, academicYearId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        BigDecimal val = rs.getBigDecimal("paid_total");
                        return val != null ? val : BigDecimal.ZERO;
                    }
                }
            }
            return BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new DataAccessException("Error calculating paid fee total: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int recordPayment(FeePayment p) {
        String sql = "INSERT INTO fee_payments (receipt_number, student_id, academic_year_id, category_id, " +
                     "amount_paid, adjustment_amount, is_authorized_adjustment, payment_date, payment_method, " +
                     "transaction_reference, remarks, collected_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, p.getReceiptNumber());
                ps.setInt(2, p.getStudentId());
                ps.setInt(3, p.getAcademicYearId());
                setNullableInt(ps, 4, p.getCategoryId());
                ps.setBigDecimal(5, p.getAmountPaid());
                ps.setBigDecimal(6, p.getAdjustmentAmount() != null ? p.getAdjustmentAmount() : BigDecimal.ZERO);
                ps.setBoolean(7, p.isAuthorizedAdjustment());
                ps.setDate(8, Date.valueOf(p.getPaymentDate()));
                ps.setString(9, p.getPaymentMethod());
                ps.setString(10, p.getTransactionReference());
                ps.setString(11, p.getRemarks());
                setNullableInt(ps, 12, p.getCollectedBy());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                p.setPaymentId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error recording fee payment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<FeePayment> searchPayments(String query, String method, Integer studentId) {
        String sql = "SELECT fp.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, ay.year_name, fc.category_name, u.full_name AS collected_by_name " +
                     "FROM fee_payments fp " +
                     "JOIN students s ON fp.student_id = s.student_id " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "JOIN academic_years ay ON fp.academic_year_id = ay.academic_year_id " +
                     "LEFT JOIN fee_categories fc ON fp.category_id = fc.category_id " +
                     "LEFT JOIN users u ON fp.collected_by = u.user_id " +
                     "WHERE (? IS NULL OR ? = '' OR fp.receipt_number LIKE ? OR s.admission_number LIKE ? " +
                     "OR CONCAT(s.first_name, ' ', s.last_name) LIKE ? OR fp.transaction_reference LIKE ?) " +
                     "AND (? IS NULL OR ? = '' OR fp.payment_method = ?) " +
                     "AND (? IS NULL OR fp.student_id = ?) " +
                     "ORDER BY fp.payment_date DESC, fp.payment_id DESC";
        List<FeePayment> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String trimmed = query == null ? "" : query.trim();
                String pattern = "%" + trimmed + "%";
                ps.setString(1, query);
                ps.setString(2, trimmed);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
                ps.setString(5, pattern);
                ps.setString(6, pattern);
                ps.setString(7, method);
                ps.setString(8, method == null ? "" : method.trim());
                ps.setString(9, method == null ? "" : method.trim());
                setNullableInt(ps, 10, studentId);
                setNullableInt(ps, 11, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapPaymentRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error searching fee payments: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<FeePayment> findPaymentById(int paymentId) {
        String sql = "SELECT fp.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, ay.year_name, fc.category_name, u.full_name AS collected_by_name " +
                     "FROM fee_payments fp " +
                     "JOIN students s ON fp.student_id = s.student_id " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "JOIN academic_years ay ON fp.academic_year_id = ay.academic_year_id " +
                     "LEFT JOIN fee_categories fc ON fp.category_id = fc.category_id " +
                     "LEFT JOIN users u ON fp.collected_by = u.user_id " +
                     "WHERE fp.payment_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, paymentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapPaymentRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error loading fee payment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Map<String, Object>> getPendingFeesSummary(int academicYearId, Integer classId) {
        String sql = "SELECT s.student_id, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, s.guardian_phone, " +
                     "COALESCE((SELECT SUM(fs.amount) FROM fee_structures fs WHERE fs.class_id = s.current_class_id AND fs.academic_year_id = ?), 0) AS total_fee, " +
                     "COALESCE((SELECT SUM(fp.amount_paid + fp.adjustment_amount) FROM fee_payments fp WHERE fp.student_id = s.student_id AND fp.academic_year_id = ?), 0) AS total_paid " +
                     "FROM students s " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "LEFT JOIN sections sec ON s.current_section_id = sec.section_id " +
                     "WHERE s.status = 'Active' AND (? IS NULL OR s.current_class_id = ?) " +
                     "HAVING (total_fee - total_paid) > 0 " +
                     "ORDER BY (total_fee - total_paid) DESC, c.display_order";
        List<Map<String, Object>> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setInt(2, academicYearId);
                setNullableInt(ps, 3, classId);
                setNullableInt(ps, 4, classId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal total = rs.getBigDecimal("total_fee");
                        BigDecimal paid = rs.getBigDecimal("total_paid");
                        BigDecimal balance = total.subtract(paid);
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("studentId", rs.getInt("student_id"));
                        row.put("admissionNumber", rs.getString("admission_number"));
                        row.put("studentName", rs.getString("student_name"));
                        row.put("className", rs.getString("class_name"));
                        row.put("sectionName", rs.getString("section_name"));
                        row.put("guardianPhone", rs.getString("guardian_phone"));
                        row.put("totalFee", total);
                        row.put("totalPaid", paid);
                        row.put("balance", balance);
                        list.add(row);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error calculating pending fees: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private FeePayment mapPaymentRow(ResultSet rs) throws SQLException {
        FeePayment fp = new FeePayment();
        fp.setPaymentId(rs.getInt("payment_id"));
        fp.setReceiptNumber(rs.getString("receipt_number"));
        fp.setStudentId(rs.getInt("student_id"));
        fp.setAdmissionNumber(rs.getString("admission_number"));
        fp.setStudentName(rs.getString("student_name"));
        fp.setClassName(rs.getString("class_name"));
        fp.setAcademicYearId(rs.getInt("academic_year_id"));
        fp.setAcademicYearName(rs.getString("year_name"));
        fp.setCategoryId(getNullableInt(rs, "category_id"));
        fp.setCategoryName(rs.getString("category_name"));
        fp.setAmountPaid(rs.getBigDecimal("amount_paid"));
        fp.setAdjustmentAmount(rs.getBigDecimal("adjustment_amount"));
        fp.setAuthorizedAdjustment(rs.getBoolean("is_authorized_adjustment"));
        fp.setPaymentDate(getLocalDate(rs, "payment_date"));
        fp.setPaymentMethod(rs.getString("payment_method"));
        fp.setTransactionReference(rs.getString("transaction_reference"));
        fp.setRemarks(rs.getString("remarks"));
        fp.setCollectedBy(getNullableInt(rs, "collected_by"));
        fp.setCollectedByName(rs.getString("collected_by_name"));
        return fp;
    }
}
