package com.school.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.school.config.AppConfig;
import com.school.model.ExamResult;
import com.school.model.FeePayment;
import com.school.model.Student;
import com.school.util.SessionManager;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates PDF and Excel (.xlsx) reports, official Fee Receipts, Student Profiles, and Mark Sheets.
 */
public class ReportService {

    private static final Color PDF_NAVY = new Color(27, 54, 93);
    private static final Color PDF_HEADER_BG = new Color(224, 242, 254);

    public void exportTableToPdf(File outputFile, String reportTitle, List<String> headers, List<List<String>> rows) {
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            Document doc = new Document(headers.size() > 6 ? PageSize.A4.rotate() : PageSize.A4, 28, 28, 32, 28);
            PdfWriter.getInstance(doc, fos);
            doc.open();

            addSchoolHeader(doc, reportTitle);

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setSpacingBefore(12f);

            Font thFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, thFont));
                cell.setBackgroundColor(PDF_NAVY);
                cell.setPadding(6f);
                cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                table.addCell(cell);
            }

            Font tdFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.DARK_GRAY);
            int rowIdx = 0;
            for (List<String> r : rows) {
                Color bg = (rowIdx % 2 == 0) ? Color.WHITE : new Color(248, 250, 252);
                for (int c = 0; c < headers.size(); c++) {
                    String val = c < r.size() && r.get(c) != null ? r.get(c) : "";
                    PdfPCell cell = new PdfPCell(new Phrase(val, tdFont));
                    cell.setBackgroundColor(bg);
                    cell.setPadding(5f);
                    table.addCell(cell);
                }
                rowIdx++;
            }

            if (rows.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No records found for this report.", tdFont));
                empty.setColspan(headers.size());
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                empty.setPadding(12f);
                table.addCell(empty);
            }

            doc.add(table);
            addFooter(doc);
            doc.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to export PDF: " + e.getMessage(), e);
        }
    }

    public void exportTableToExcel(File outputFile, String sheetName, List<String> headers, List<List<String>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); FileOutputStream fos = new FileOutputStream(outputFile)) {
            Sheet sheet = workbook.createSheet(sanitizeSheetName(sheetName));

            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }

            for (int rIdx = 0; rIdx < rows.size(); rIdx++) {
                Row row = sheet.createRow(rIdx + 1);
                List<String> data = rows.get(rIdx);
                for (int cIdx = 0; cIdx < headers.size(); cIdx++) {
                    String val = cIdx < data.size() && data.get(cIdx) != null ? data.get(cIdx) : "";
                    row.createCell(cIdx).setCellValue(val);
                }
            }

            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(fos);
        } catch (Exception e) {
            throw new RuntimeException("Failed to export Excel: " + e.getMessage(), e);
        }
    }

    public void generateFeeReceiptPdf(File outputFile, FeePayment payment,
                                        BigDecimal totalFee, BigDecimal totalPaid, BigDecimal remainingBalance) {
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, fos);
            doc.open();

            addSchoolHeader(doc, "OFFICIAL FEE PAYMENT RECEIPT");

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(12f);
            addMetaCell(meta, "Receipt Number:", payment.getReceiptNumber());
            addMetaCell(meta, "Payment Date:", String.valueOf(payment.getPaymentDate()));
            addMetaCell(meta, "Admission Number:", payment.getAdmissionNumber());
            addMetaCell(meta, "Student Name:", payment.getStudentName());
            addMetaCell(meta, "Class / Year:", (payment.getClassName() != null ? payment.getClassName() : "-")
                    + " / " + (payment.getAcademicYearName() != null ? payment.getAcademicYearName() : "-"));
            addMetaCell(meta, "Payment Method:", payment.getPaymentMethod());
            addMetaCell(meta, "Category:", payment.getCategoryName() != null ? payment.getCategoryName() : "General Fee");
            addMetaCell(meta, "Reference:", payment.getTransactionReference() != null ? payment.getTransactionReference() : "-");
            doc.add(meta);

            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(100);
            summary.setSpacingBefore(14f);
            addMetaCell(summary, "Amount Paid Now:", String.format("%.2f", payment.getAmountPaid()));
            addMetaCell(summary, "Adjustment Applied:", String.format("%.2f",
                    payment.getAdjustmentAmount() != null ? payment.getAdjustmentAmount() : BigDecimal.ZERO));
            addMetaCell(summary, "Total Applicable Fee:", String.format("%.2f", totalFee));
            addMetaCell(summary, "Total Settled To Date:", String.format("%.2f", totalPaid));
            addMetaCell(summary, "Remaining Balance:", String.format("%.2f", remainingBalance));
            addMetaCell(summary, "Collected By:", payment.getCollectedByName() != null ? payment.getCollectedByName() : "-");
            doc.add(summary);

            if (payment.getRemarks() != null && !payment.getRemarks().isBlank()) {
                Paragraph rem = new Paragraph("\nRemarks: " + payment.getRemarks(),
                        FontFactory.getFont(FontFactory.HELVETICA, 10));
                doc.add(rem);
            }

            addFooter(doc);
            doc.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate receipt PDF: " + e.getMessage(), e);
        }
    }

    public void generateStudentProfilePdf(File outputFile, Student s) {
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, fos);
            doc.open();

            addSchoolHeader(doc, "STUDENT PROFILE RECORD");

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setSpacingBefore(12f);
            addMetaCell(table, "Admission Number:", s.getAdmissionNumber());
            addMetaCell(table, "Full Name:", s.getFullName());
            addMetaCell(table, "Class & Section:", (s.getClassName() != null ? s.getClassName() : "-")
                    + " - " + (s.getSectionName() != null ? s.getSectionName() : "-"));
            addMetaCell(table, "Academic Year:", s.getAcademicYearName() != null ? s.getAcademicYearName() : "-");
            addMetaCell(table, "Gender:", s.getGender());
            addMetaCell(table, "Date of Birth:", String.valueOf(s.getDateOfBirth()));
            addMetaCell(table, "Blood Group:", s.getBloodGroup() != null ? s.getBloodGroup() : "-");
            addMetaCell(table, "Admission Date:", String.valueOf(s.getAdmissionDate()));
            addMetaCell(table, "Guardian Name:", s.getGuardianName());
            addMetaCell(table, "Guardian Phone:", s.getGuardianPhone());
            addMetaCell(table, "Email:", s.getEmail() != null ? s.getEmail() : "-");
            addMetaCell(table, "Previous School:", s.getPreviousSchool() != null ? s.getPreviousSchool() : "-");
            addMetaCell(table, "Address:", s.getAddress());
            addMetaCell(table, "Status:", s.getStatus());
            doc.add(table);

            addFooter(doc);
            doc.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to export student profile PDF: " + e.getMessage(), e);
        }
    }

    public void generateMarkSheetPdf(File outputFile, Student student, String examName, List<ExamResult> results) {
        List<String> headers = List.of("Subject", "Max Marks", "Pass Marks", "Marks Obtained", "Percentage", "Grade", "Result");
        List<List<String>> rows = results.stream().map(r -> List.of(
                r.getSubjectName(),
                String.valueOf(r.getMaxMarks()),
                String.valueOf(r.getPassMarks()),
                String.valueOf(r.getMarksObtained()),
                r.getPercentage() != null ? r.getPercentage() + "%" : "-",
                r.getGrade(),
                r.isPass() ? "PASS" : "FAIL"
        )).toList();
        exportTableToPdf(outputFile,
                "MARK SHEET - " + examName + " | " + student.getFullName() + " (" + student.getAdmissionNumber() + ")",
                headers, rows);
    }

    private void addSchoolHeader(Document doc, String subtitle) throws Exception {
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, PDF_NAVY);
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
        Font infoFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

        Paragraph school = new Paragraph(AppConfig.getSchoolName(), titleFont);
        school.setAlignment(Element.ALIGN_CENTER);
        doc.add(school);

        Paragraph addr = new Paragraph(AppConfig.getSchoolAddress() + " | " + AppConfig.getSchoolPhone(), infoFont);
        addr.setAlignment(Element.ALIGN_CENTER);
        doc.add(addr);

        Paragraph sub = new Paragraph("\n" + subtitle, subFont);
        sub.setAlignment(Element.ALIGN_CENTER);
        doc.add(sub);
    }

    private void addFooter(Document doc) throws Exception {
        Font footerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY);
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        Paragraph p = new Paragraph("\nGenerated by " + SessionManager.getCurrentUsername() + " on " + ts, footerFont);
        p.setAlignment(Element.ALIGN_RIGHT);
        doc.add(p);
    }

    private void addMetaCell(PdfPTable table, String label, String value) {
        Font lblFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, PDF_NAVY);
        Font valFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.BLACK);

        PdfPCell c1 = new PdfPCell(new Phrase(label, lblFont));
        c1.setBackgroundColor(PDF_HEADER_BG);
        c1.setPadding(6f);

        PdfPCell c2 = new PdfPCell(new Phrase(value != null ? value : "-", valFont));
        c2.setPadding(6f);

        table.addCell(c1);
        table.addCell(c2);
    }

    private String sanitizeSheetName(String name) {
        String clean = name == null ? "Report" : name.replaceAll("[\\\\/?*\\[\\]:]", "_");
        return clean.length() > 30 ? clean.substring(0, 30) : clean;
    }
}
