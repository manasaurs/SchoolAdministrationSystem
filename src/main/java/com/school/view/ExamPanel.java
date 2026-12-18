package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.ExamResult;
import com.school.model.ExamSubject;
import com.school.model.Examination;
import com.school.model.GradeScale;
import com.school.model.SchoolClass;
import com.school.model.Student;
import com.school.model.Subject;
import com.school.service.AcademicService;
import com.school.service.ExamService;
import com.school.service.ReportService;
import com.school.service.StudentService;
import com.school.util.SessionManager;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Examination and Results Module: Exam Setup, Subject Assignment, Marks Entry,
 * Auto Grade/Pass-Fail Calculation, Mark Sheet PDF, Class Results, and Configurable Grade Scales.
 */
public class ExamPanel extends JPanel implements RefreshablePanel {

    private final ExamService examService = new ExamService();
    private final AcademicService academicService = new AcademicService();
    private final StudentService studentService = new StudentService();
    private final ReportService reportService = new ReportService();

    // Tab 1: Exams & Subjects
    private final JTextField examNameField = new JTextField(14);
    private final JComboBox<String> examTypeCombo = new JComboBox<>(
            new String[]{"Unit Test", "Mid-Term", "Final", "Other"});
    private final JComboBox<SchoolClass> examClassCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> examYearCombo = new JComboBox<>();
    private final JDateChooser examStartChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JDateChooser examEndChooser = DatePickerUtil.createDateChooser(LocalDate.now().plusDays(7));
    private final DefaultTableModel examModel = new DefaultTableModel(
            new String[]{"ID", "Exam Name", "Type", "Class", "Academic Year", "Start", "End"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable examTable = new JTable(examModel);

    private final JComboBox<Subject> assignSubjectCombo = new JComboBox<>();
    private final JTextField maxMarksField = new JTextField("100", 6);
    private final JTextField passMarksField = new JTextField("35", 6);
    private final JDateChooser subjectDateChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final DefaultTableModel examSubjectModel = new DefaultTableModel(
            new String[]{"ID", "Code", "Subject", "Exam Date", "Max Marks", "Pass Marks"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    // Tab 2: Marks Entry & Mark Sheets
    private final JComboBox<Examination> marksExamCombo = new JComboBox<>();
    private final JComboBox<ExamSubject> marksSubjectCombo = new JComboBox<>();
    private final DefaultTableModel marksModel = new DefaultTableModel(
            new String[]{"Student ID", "Adm. No", "Student Name", "Max", "Pass", "Marks Obtained", "Percentage", "Grade", "Status", "Remarks"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return c == 5 || c == 9;
        }
    };
    private final JTable marksTable = new JTable(marksModel);
    private List<ExamResult> currentMarksRows = List.of();

    // Tab 3: Class Results & Mark Sheet Export
    private final JComboBox<Examination> resultExamCombo = new JComboBox<>();
    private final DefaultTableModel classResultModel = new DefaultTableModel(
            new String[]{"Student ID", "Adm. No", "Student Name", "Subjects", "Total Obtained", "Total Max", "Percentage", "Grade", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable classResultTable = new JTable(classResultModel);

    // Tab 4: Grade Scales
    private final JTextField gradeLabelField = new JTextField(5);
    private final JTextField gradeMinField = new JTextField(6);
    private final JTextField gradeMaxField = new JTextField(6);
    private final JTextField gradePointField = new JTextField(5);
    private final JTextField gradeRemarksField = new JTextField(12);
    private final DefaultTableModel gradeModel = new DefaultTableModel(
            new String[]{"Grade", "Min %", "Max %", "Grade Point", "Remarks"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public ExamPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Examinations, Marks & Results"), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Manage Examinations", buildExamsTab());
        tabs.addTab("Marks Entry", buildMarksTab());
        tabs.addTab("Class Results & Mark Sheets", buildClassResultsTab());
        if (SessionManager.isAdmin()) {
            tabs.addTab("Grade Configuration", buildGradeScaleTab());
        }
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildExamsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        boolean admin = SessionManager.isAdmin();

        JPanel topCard = UITheme.createCardPanel();
        topCard.setLayout(new BorderLayout(0, 8));
        JPanel examForm = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        examForm.setOpaque(false);
        JButton createExamBtn = UITheme.primaryButton("Create Exam");
        JButton delExamBtn = UITheme.dangerButton("Delete Exam");
        createExamBtn.setEnabled(admin);
        delExamBtn.setEnabled(admin);

        examForm.add(new JLabel("Exam Name:"));
        examForm.add(examNameField);
        examForm.add(new JLabel("Type:"));
        examForm.add(examTypeCombo);
        examForm.add(new JLabel("Class:"));
        examForm.add(examClassCombo);
        examForm.add(new JLabel("Year:"));
        examForm.add(examYearCombo);
        examForm.add(new JLabel("Start:"));
        examForm.add(examStartChooser);
        examForm.add(new JLabel("End:"));
        examForm.add(examEndChooser);
        examForm.add(createExamBtn);
        examForm.add(delExamBtn);

        examTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        examTable.getColumnModel().getColumn(0).setMaxWidth(45);
        topCard.add(examForm, BorderLayout.NORTH);
        topCard.add(UITheme.wrapTable(examTable), BorderLayout.CENTER);

        JPanel bottomCard = UITheme.createCardPanel();
        bottomCard.setLayout(new BorderLayout(0, 8));
        JPanel subBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        subBar.setOpaque(false);
        JButton assignSubBtn = UITheme.primaryButton("Assign Subject to Selected Exam");
        assignSubBtn.setEnabled(admin);
        subBar.add(new JLabel("Subject:"));
        subBar.add(assignSubjectCombo);
        subBar.add(new JLabel("Exam Date:"));
        subBar.add(subjectDateChooser);
        subBar.add(new JLabel("Max:"));
        subBar.add(maxMarksField);
        subBar.add(new JLabel("Pass:"));
        subBar.add(passMarksField);
        subBar.add(assignSubBtn);

        bottomCard.add(subBar, BorderLayout.NORTH);
        bottomCard.add(UITheme.wrapTable(new JTable(examSubjectModel)), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, bottomCard);
        split.setResizeWeight(0.52);
        split.setDividerSize(8);
        split.setBorder(null);
        panel.add(split, BorderLayout.CENTER);

        createExamBtn.addActionListener(e -> createExam());
        delExamBtn.addActionListener(e -> deleteSelectedExam());
        assignSubBtn.addActionListener(e -> assignSubjectToExam());
        examTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedExamSubjects();
        });
        return panel;
    }

    private JPanel buildMarksTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton loadBtn = UITheme.primaryButton("Load Students");
        JButton saveBtn = UITheme.successButton("Save All Marks");
        bar.add(new JLabel("Examination:"));
        bar.add(marksExamCombo);
        bar.add(new JLabel("Subject:"));
        bar.add(marksSubjectCombo);
        bar.add(loadBtn);
        bar.add(saveBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        marksTable.getColumnModel().getColumn(0).setMaxWidth(65);
        card.add(UITheme.wrapTable(marksTable), BorderLayout.CENTER);

        panel.add(bar, BorderLayout.NORTH);
        panel.add(card, BorderLayout.CENTER);

        marksExamCombo.addActionListener(e -> loadMarksSubjects());
        loadBtn.addActionListener(e -> loadMarksSheet());
        saveBtn.addActionListener(e -> saveMarks());
        return panel;
    }

    private JPanel buildClassResultsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton loadBtn = UITheme.primaryButton("Load Class Results");
        JButton markSheetBtn = UITheme.accentButton("Export Student Mark Sheet PDF");
        bar.add(new JLabel("Examination:"));
        bar.add(resultExamCombo);
        bar.add(loadBtn);
        bar.add(markSheetBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        classResultTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        classResultTable.getColumnModel().getColumn(0).setMaxWidth(65);
        card.add(UITheme.wrapTable(classResultTable), BorderLayout.CENTER);

        panel.add(bar, BorderLayout.NORTH);
        panel.add(card, BorderLayout.CENTER);

        loadBtn.addActionListener(e -> loadClassResults());
        markSheetBtn.addActionListener(e -> exportStudentMarkSheet());
        return panel;
    }

    private JPanel buildGradeScaleTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveBtn = UITheme.primaryButton("Save Grade Rule");
        bar.add(new JLabel("Grade:"));
        bar.add(gradeLabelField);
        bar.add(new JLabel("Min %:"));
        bar.add(gradeMinField);
        bar.add(new JLabel("Max %:"));
        bar.add(gradeMaxField);
        bar.add(new JLabel("Point:"));
        bar.add(gradePointField);
        bar.add(new JLabel("Remarks:"));
        bar.add(gradeRemarksField);
        bar.add(saveBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        card.add(UITheme.wrapTable(new JTable(gradeModel)), BorderLayout.CENTER);

        panel.add(bar, BorderLayout.NORTH);
        panel.add(card, BorderLayout.CENTER);

        saveBtn.addActionListener(e -> {
            try {
                GradeScale gs = new GradeScale();
                gs.setGradeLabel(gradeLabelField.getText().trim().toUpperCase());
                gs.setMinPercentage(new BigDecimal(gradeMinField.getText().trim()));
                gs.setMaxPercentage(new BigDecimal(gradeMaxField.getText().trim()));
                gs.setGradePoint(new BigDecimal(gradePointField.getText().trim()));
                gs.setRemarks(gradeRemarksField.getText().trim());
                examService.saveGradeScale(gs);
                UITheme.showSuccess(this, "Grade scale saved.");
                loadGradeScales();
            } catch (NumberFormatException nfe) {
                UITheme.showError(this, "Min %, Max %, and Grade Point must be numbers.");
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });
        return panel;
    }

    @Override
    public void refreshData() {
        examClassCombo.removeAllItems();
        for (SchoolClass c : academicService.getAllClasses()) {
            examClassCombo.addItem(c);
        }
        examYearCombo.removeAllItems();
        for (AcademicYear y : academicService.getAllAcademicYears()) {
            examYearCombo.addItem(y);
            if (y.isCurrent()) examYearCombo.setSelectedItem(y);
        }
        assignSubjectCombo.removeAllItems();
        for (Subject s : academicService.getSubjects(null)) {
            assignSubjectCombo.addItem(s);
        }
        loadExams();
        loadGradeScales();
    }

    private void loadExams() {
        List<Examination> exams = examService.getExaminations(null, null);
        examModel.setRowCount(0);
        marksExamCombo.removeAllItems();
        resultExamCombo.removeAllItems();
        for (Examination ex : exams) {
            examModel.addRow(new Object[]{
                    ex.getExamId(), ex.getExamName(), ex.getExamType(), ex.getClassName(),
                    ex.getAcademicYearName(), ex.getStartDate(), ex.getEndDate()
            });
            marksExamCombo.addItem(ex);
            resultExamCombo.addItem(ex);
        }
        loadMarksSubjects();
    }

    private void createExam() {
        try {
            SchoolClass sc = (SchoolClass) examClassCombo.getSelectedItem();
            AcademicYear ay = (AcademicYear) examYearCombo.getSelectedItem();
            if (sc == null || ay == null) return;
            Examination ex = new Examination();
            ex.setExamName(examNameField.getText());
            ex.setExamType((String) examTypeCombo.getSelectedItem());
            ex.setClassId(sc.getClassId());
            ex.setAcademicYearId(ay.getAcademicYearId());
            ex.setStartDate(DatePickerUtil.getLocalDate(examStartChooser));
            ex.setEndDate(DatePickerUtil.getLocalDate(examEndChooser));
            examService.createExamination(ex);
            UITheme.showSuccess(this, "Examination created.");
            examNameField.setText("");
            loadExams();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedExam() {
        int row = examTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) examModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "examination '" + examModel.getValueAt(row, 1) + "'")) {
            examService.deleteExamination(id);
            loadExams();
        }
    }

    private void loadSelectedExamSubjects() {
        int row = examTable.getSelectedRow();
        examSubjectModel.setRowCount(0);
        if (row < 0) return;
        int examId = (int) examModel.getValueAt(row, 0);
        for (ExamSubject es : examService.getExamSubjects(examId)) {
            examSubjectModel.addRow(new Object[]{
                    es.getExamSubjectId(), es.getSubjectCode(), es.getSubjectName(),
                    es.getExamDate(), es.getMaxMarks(), es.getPassMarks()
            });
        }
    }

    private void assignSubjectToExam() {
        int row = examTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select an examination from the table first.");
            return;
        }
        Subject sub = (Subject) assignSubjectCombo.getSelectedItem();
        if (sub == null) return;
        try {
            ExamSubject es = new ExamSubject();
            es.setExamId((int) examModel.getValueAt(row, 0));
            es.setSubjectId(sub.getSubjectId());
            es.setExamDate(DatePickerUtil.getLocalDate(subjectDateChooser));
            es.setMaxMarks(new BigDecimal(maxMarksField.getText().trim()));
            es.setPassMarks(new BigDecimal(passMarksField.getText().trim()));
            examService.assignExamSubject(es);
            UITheme.showSuccess(this, "Subject assigned to examination.");
            loadSelectedExamSubjects();
            loadMarksSubjects();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Max Marks and Pass Marks must be valid numbers.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void loadMarksSubjects() {
        marksSubjectCombo.removeAllItems();
        Examination ex = (Examination) marksExamCombo.getSelectedItem();
        if (ex == null) return;
        for (ExamSubject es : examService.getExamSubjects(ex.getExamId())) {
            marksSubjectCombo.addItem(es);
        }
    }

    private void loadMarksSheet() {
        Examination ex = (Examination) marksExamCombo.getSelectedItem();
        ExamSubject es = (ExamSubject) marksSubjectCombo.getSelectedItem();
        if (ex == null || es == null) {
            UITheme.showWarning(this, "Select an Examination and Subject.");
            return;
        }
        currentMarksRows = examService.getMarksEntrySheet(ex.getExamId(), es.getExamSubjectId());
        marksModel.setRowCount(0);
        for (ExamResult r : currentMarksRows) {
            marksModel.addRow(new Object[]{
                    r.getStudentId(), r.getAdmissionNumber(), r.getStudentName(),
                    r.getMaxMarks(), r.getPassMarks(),
                    r.getMarksObtained() != null ? r.getMarksObtained().toPlainString() : "",
                    r.getPercentage() != null ? r.getPercentage() + "%" : "-",
                    r.getGrade() != null ? r.getGrade() : "-",
                    r.getMarksObtained() != null ? (r.isPass() ? "PASS" : "FAIL") : "Pending",
                    r.getRemarks() != null ? r.getRemarks() : ""
            });
        }
    }

    private void saveMarks() {
        ExamSubject es = (ExamSubject) marksSubjectCombo.getSelectedItem();
        if (es == null || currentMarksRows.isEmpty()) return;
        if (marksTable.isEditing()) {
            marksTable.getCellEditor().stopCellEditing();
        }
        try {
            for (int i = 0; i < currentMarksRows.size(); i++) {
                ExamResult er = currentMarksRows.get(i);
                Object val = marksModel.getValueAt(i, 5);
                String str = val == null ? "" : val.toString().trim();
                er.setMarksObtained(str.isEmpty() ? null : new BigDecimal(str));
                Object rem = marksModel.getValueAt(i, 9);
                er.setRemarks(rem != null ? rem.toString().trim() : null);
            }
            examService.saveMarksBatch(es.getExamSubjectId(), currentMarksRows);
            UITheme.showSuccess(this, "Marks saved and grades calculated successfully!");
            loadMarksSheet();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Marks obtained must be numeric.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void loadClassResults() {
        Examination ex = (Examination) resultExamCombo.getSelectedItem();
        if (ex == null) return;
        classResultModel.setRowCount(0);
        for (ExamService.StudentExamSummary s : examService.getClassResultSummaries(ex.getExamId())) {
            classResultModel.addRow(new Object[]{
                    s.studentId, s.admissionNumber, s.studentName, s.subjectsCount,
                    s.totalObtained, s.totalMax, s.percentage + "%", s.overallGrade,
                    s.allPassed ? "PASS" : "FAIL"
            });
        }
    }

    private void exportStudentMarkSheet() {
        Examination ex = (Examination) resultExamCombo.getSelectedItem();
        int row = classResultTable.getSelectedRow();
        if (ex == null || row < 0) {
            UITheme.showWarning(this, "Load class results and select a student row first.");
            return;
        }
        int studentId = (int) classResultModel.getValueAt(row, 0);
        Student student = studentService.getStudentById(studentId).orElse(null);
        if (student == null) return;
        List<ExamResult> results = examService.getStudentResults(studentId, ex.getExamId());

        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(student.getAdmissionNumber() + "_MarkSheet.pdf"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                reportService.generateMarkSheetPdf(fc.getSelectedFile(), student, ex.getExamName(), results);
                UITheme.showSuccess(this, "Mark Sheet PDF saved.");
            } catch (Exception e) {
                UITheme.showError(this, e.getMessage());
            }
        }
    }

    private void loadGradeScales() {
        gradeModel.setRowCount(0);
        for (GradeScale gs : examService.getGradeScales()) {
            gradeModel.addRow(new Object[]{
                    gs.getGradeLabel(), gs.getMinPercentage(), gs.getMaxPercentage(),
                    gs.getGradePoint(), gs.getRemarks()
            });
        }
    }
}
