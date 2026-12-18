package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.Attendance;
import com.school.model.BookIssue;
import com.school.model.ExamResult;
import com.school.model.Examination;
import com.school.model.FeePayment;
import com.school.model.Student;
import com.school.model.StudentTransport;
import com.school.model.Teacher;
import com.school.service.AcademicService;
import com.school.service.AttendanceService;
import com.school.service.ExamService;
import com.school.service.FeeService;
import com.school.service.LibraryService;
import com.school.service.ReportService;
import com.school.service.StudentService;
import com.school.service.TeacherService;
import com.school.service.TransportService;
import com.school.util.SessionManager;
import com.school.view.theme.UITheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Centralized Report Management Module supporting all 9 reports with live preview,
 * PDF export (OpenPDF), and Excel .xlsx export (Apache POI).
 */
public class ReportsPanel extends JPanel implements RefreshablePanel {

    private final StudentService studentService = new StudentService();
    private final TeacherService teacherService = new TeacherService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final FeeService feeService = new FeeService();
    private final ExamService examService = new ExamService();
    private final LibraryService libraryService = new LibraryService();
    private final TransportService transportService = new TransportService();
    private final AcademicService academicService = new AcademicService();
    private final ReportService reportService = new ReportService();

    private final JComboBox<String> reportTypeCombo = new JComboBox<>();
    private final JComboBox<Object> contextCombo = new JComboBox<>();
    private final DefaultTableModel reportModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable reportTable = new JTable(reportModel);

    private List<String> currentHeaders = List.of();
    private List<List<String>> currentRows = List.of();

    public ReportsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Report Management & Exports"), BorderLayout.NORTH);

        populateAllowedReports();

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        JButton generateBtn = UITheme.primaryButton("Generate Report");
        JButton pdfBtn = UITheme.accentButton("Export PDF");
        JButton excelBtn = UITheme.successButton("Export Excel (.xlsx)");

        bar.add(new JLabel("Report Type:"));
        bar.add(reportTypeCombo);
        bar.add(new JLabel("Filter / Context:"));
        bar.add(contextCombo);
        bar.add(generateBtn);
        bar.add(pdfBtn);
        bar.add(excelBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        card.add(UITheme.wrapTable(reportTable), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(bar, BorderLayout.NORTH);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        reportTypeCombo.addActionListener(e -> loadContextOptions());
        generateBtn.addActionListener(e -> generateSelectedReport());
        pdfBtn.addActionListener(e -> exportPdf());
        excelBtn.addActionListener(e -> exportExcel());
    }

    private void populateAllowedReports() {
        reportTypeCombo.removeAllItems();
        if (SessionManager.isAdmin()) {
            reportTypeCombo.addItem("Student List");
            reportTypeCombo.addItem("Teacher List");
            reportTypeCombo.addItem("Attendance Report");
            reportTypeCombo.addItem("Fee Collection Report");
            reportTypeCombo.addItem("Pending Fees Report");
            reportTypeCombo.addItem("Examination Results");
            reportTypeCombo.addItem("Student Performance");
            reportTypeCombo.addItem("Library Report");
            reportTypeCombo.addItem("Transport Report");
        } else if (SessionManager.isTeacher()) {
            reportTypeCombo.addItem("Student List");
            reportTypeCombo.addItem("Attendance Report");
            reportTypeCombo.addItem("Examination Results");
            reportTypeCombo.addItem("Student Performance");
            reportTypeCombo.addItem("Library Report");
        } else if (SessionManager.isAccountant()) {
            reportTypeCombo.addItem("Fee Collection Report");
            reportTypeCombo.addItem("Pending Fees Report");
            reportTypeCombo.addItem("Transport Report");
        }
    }

    @Override
    public void refreshData() {
        loadContextOptions();
        generateSelectedReport();
    }

    private void loadContextOptions() {
        contextCombo.removeAllItems();
        String type = (String) reportTypeCombo.getSelectedItem();
        if (type == null) return;

        switch (type) {
            case "Pending Fees Report" -> {
                for (AcademicYear y : academicService.getAllAcademicYears()) {
                    contextCombo.addItem(y);
                    if (y.isCurrent()) contextCombo.setSelectedItem(y);
                }
            }
            case "Examination Results" -> {
                for (Examination ex : examService.getExaminations(null, null)) {
                    contextCombo.addItem(ex);
                }
            }
            case "Student Performance" -> {
                for (Student s : studentService.searchStudents(null, null, null, "Active")) {
                    contextCombo.addItem(s);
                }
            }
            default -> contextCombo.addItem("All Records");
        }
    }

    private void generateSelectedReport() {
        String type = (String) reportTypeCombo.getSelectedItem();
        if (type == null) return;

        try {
            switch (type) {
                case "Student List" -> buildStudentListReport();
                case "Teacher List" -> buildTeacherListReport();
                case "Attendance Report" -> buildAttendanceReport();
                case "Fee Collection Report" -> buildFeeCollectionReport();
                case "Pending Fees Report" -> buildPendingFeesReport();
                case "Examination Results" -> buildExamResultsReport();
                case "Student Performance" -> buildStudentPerformanceReport();
                case "Library Report" -> buildLibraryReport();
                case "Transport Report" -> buildTransportReport();
            }
            renderTable();
        } catch (Exception ex) {
            UITheme.showError(this, "Error generating report: " + ex.getMessage());
        }
    }

    private void buildStudentListReport() {
        currentHeaders = List.of("Adm. No", "Full Name", "Gender", "DOB", "Class", "Section", "Guardian", "Phone", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (Student s : studentService.searchStudents(null, null, null, null)) {
            rows.add(List.of(s.getAdmissionNumber(), s.getFullName(), s.getGender(),
                    String.valueOf(s.getDateOfBirth()),
                    s.getClassName() != null ? s.getClassName() : "-",
                    s.getSectionName() != null ? s.getSectionName() : "-",
                    s.getGuardianName(), s.getGuardianPhone(), s.getStatus()));
        }
        currentRows = rows;
    }

    private void buildTeacherListReport() {
        currentHeaders = List.of("Emp. Code", "Full Name", "Phone", "Email", "Qualification", "Specialization", "Joining Date", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (Teacher t : teacherService.searchTeachers(null, null)) {
            rows.add(List.of(t.getEmployeeCode(), t.getFullName(), t.getPhone(), t.getEmail(),
                    t.getQualification(), t.getSpecialization() != null ? t.getSpecialization() : "-",
                    String.valueOf(t.getJoiningDate()), t.getEmploymentStatus()));
        }
        currentRows = rows;
    }

    private void buildAttendanceReport() {
        currentHeaders = List.of("Date", "Adm. No", "Student Name", "Class", "Section", "Status", "Remarks");
        List<List<String>> rows = new ArrayList<>();
        for (Attendance a : attendanceService.searchHistory(null, null, null, null, null)) {
            rows.add(List.of(String.valueOf(a.getAttendanceDate()), a.getAdmissionNumber(), a.getStudentName(),
                    a.getClassName(), a.getSectionName(), a.getStatus(),
                    a.getRemarks() != null ? a.getRemarks() : ""));
        }
        currentRows = rows;
    }

    private void buildFeeCollectionReport() {
        currentHeaders = List.of("Receipt #", "Date", "Adm. No", "Student", "Class", "Category", "Amount Paid", "Adjustment", "Method");
        List<List<String>> rows = new ArrayList<>();
        for (FeePayment fp : feeService.searchPayments(null, null, null)) {
            rows.add(List.of(fp.getReceiptNumber(), String.valueOf(fp.getPaymentDate()),
                    fp.getAdmissionNumber(), fp.getStudentName(),
                    fp.getClassName() != null ? fp.getClassName() : "-",
                    fp.getCategoryName() != null ? fp.getCategoryName() : "General",
                    String.valueOf(fp.getAmountPaid()),
                    String.valueOf(fp.getAdjustmentAmount()),
                    fp.getPaymentMethod()));
        }
        currentRows = rows;
    }

    private void buildPendingFeesReport() {
        currentHeaders = List.of("Adm. No", "Student Name", "Class", "Section", "Guardian Phone", "Total Fee", "Total Paid", "Balance");
        List<List<String>> rows = new ArrayList<>();
        if (contextCombo.getSelectedItem() instanceof AcademicYear ay) {
            for (Map<String, Object> r : feeService.getPendingFeesSummary(ay.getAcademicYearId(), null)) {
                rows.add(List.of(
                        String.valueOf(r.get("admissionNumber")),
                        String.valueOf(r.get("studentName")),
                        String.valueOf(r.get("className")),
                        String.valueOf(r.get("sectionName")),
                        String.valueOf(r.get("guardianPhone")),
                        String.valueOf(r.get("totalFee")),
                        String.valueOf(r.get("totalPaid")),
                        String.valueOf(r.get("balance"))
                ));
            }
        }
        currentRows = rows;
    }

    private void buildExamResultsReport() {
        currentHeaders = List.of("Adm. No", "Student Name", "Subjects", "Total Obtained", "Total Max", "Percentage", "Grade", "Status");
        List<List<String>> rows = new ArrayList<>();
        if (contextCombo.getSelectedItem() instanceof Examination ex) {
            for (ExamService.StudentExamSummary s : examService.getClassResultSummaries(ex.getExamId())) {
                rows.add(List.of(s.admissionNumber, s.studentName, String.valueOf(s.subjectsCount),
                        String.valueOf(s.totalObtained), String.valueOf(s.totalMax),
                        s.percentage + "%", s.overallGrade, s.allPassed ? "PASS" : "FAIL"));
            }
        }
        currentRows = rows;
    }

    private void buildStudentPerformanceReport() {
        currentHeaders = List.of("Exam", "Subject", "Marks Obtained", "Max Marks", "Percentage", "Grade", "Status");
        List<List<String>> rows = new ArrayList<>();
        if (contextCombo.getSelectedItem() instanceof Student st) {
            for (ExamResult er : examService.getStudentResults(st.getStudentId(), null)) {
                rows.add(List.of(er.getExamName(), er.getSubjectName(),
                        String.valueOf(er.getMarksObtained()), String.valueOf(er.getMaxMarks()),
                        er.getPercentage() + "%", er.getGrade(), er.isPass() ? "PASS" : "FAIL"));
            }
        }
        currentRows = rows;
    }

    private void buildLibraryReport() {
        currentHeaders = List.of("Issue ID", "Book Title", "ISBN", "Borrower", "Type", "Issue Date", "Due Date", "Return Date", "Fine", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (BookIssue bi : libraryService.getBookIssues(null, null)) {
            rows.add(List.of(String.valueOf(bi.getIssueId()), bi.getBookTitle(),
                    bi.getIsbn() != null ? bi.getIsbn() : "-",
                    bi.getBorrowerName(), bi.getBorrowerType(),
                    String.valueOf(bi.getIssueDate()), String.valueOf(bi.getDueDate()),
                    bi.getReturnDate() != null ? String.valueOf(bi.getReturnDate()) : "-",
                    String.valueOf(bi.getFineAmount()), bi.getStatus()));
        }
        currentRows = rows;
    }

    private void buildTransportReport() {
        currentHeaders = List.of("Adm. No", "Student Name", "Class", "Route", "Stop", "Year", "Monthly Fee", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (StudentTransport st : transportService.getStudentAssignments(null)) {
            rows.add(List.of(st.getAdmissionNumber(), st.getStudentName(),
                    st.getClassName() != null ? st.getClassName() : "-",
                    st.getRouteName(), st.getStopName(), st.getAcademicYearName(),
                    String.valueOf(st.getMonthlyFee()), st.getStatus()));
        }
        currentRows = rows;
    }

    private void renderTable() {
        reportModel.setColumnIdentifiers(currentHeaders.toArray());
        reportModel.setRowCount(0);
        for (List<String> row : currentRows) {
            reportModel.addRow(row.toArray());
        }
    }

    private void exportPdf() {
        if (currentHeaders.isEmpty()) return;
        String title = String.valueOf(reportTypeCombo.getSelectedItem());
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(title.replace(" ", "_") + ".pdf"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                reportService.exportTableToPdf(fc.getSelectedFile(), title, currentHeaders, currentRows);
                UITheme.showSuccess(this, "PDF exported to " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void exportExcel() {
        if (currentHeaders.isEmpty()) return;
        String title = String.valueOf(reportTypeCombo.getSelectedItem());
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(title.replace(" ", "_") + ".xlsx"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                reportService.exportTableToExcel(fc.getSelectedFile(), title, currentHeaders, currentRows);
                UITheme.showSuccess(this, "Excel exported to " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
