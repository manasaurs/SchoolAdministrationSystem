package com.school.view;

import com.school.model.Attendance;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.service.AcademicService;
import com.school.service.AttendanceService;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Attendance Management Module: Daily Register with Duplicate Prevention,
 * Authorized Corrections, Attendance History Search, and Monthly Reports.
 */
public class AttendancePanel extends JPanel implements RefreshablePanel {

    private final AttendanceService attendanceService = new AttendanceService();
    private final AcademicService academicService = new AcademicService();

    // Daily Marking Tab
    private final JComboBox<SchoolClass> regClassCombo = new JComboBox<>();
    private final JComboBox<Section> regSectionCombo = new JComboBox<>();
    private final JDateChooser regDateChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JCheckBox allowCorrectionCheck = new JCheckBox("Allow Authorized Correction");
    private final JLabel registerSummaryLabel = new JLabel("Load a class and date to mark attendance.");

    private final DefaultTableModel regModel = new DefaultTableModel(
            new String[]{"Student ID", "Adm. No", "Student Name", "Status", "Remarks", "Already Recorded"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return c == 3 || c == 4;
        }
    };
    private final JTable regTable = new JTable(regModel);
    private List<Attendance> currentRegister = List.of();

    // History Tab
    private final JComboBox<Object> histClassCombo = new JComboBox<>();
    private final JDateChooser histFromChooser = DatePickerUtil.createDateChooser(LocalDate.now().minusDays(30));
    private final JDateChooser histToChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JTextField histSearchField = new JTextField(14);
    private final DefaultTableModel histModel = new DefaultTableModel(
            new String[]{"Date", "Adm. No", "Student Name", "Class", "Section", "Status", "Remarks", "Marked By"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    // Monthly Report Tab
    private final JComboBox<Integer> monthCombo = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
    private final JComboBox<Integer> yearCombo = new JComboBox<>();
    private final JComboBox<Object> monthlyClassCombo = new JComboBox<>();
    private final DefaultTableModel monthlyModel = new DefaultTableModel(
            new String[]{"Adm. No", "Student Name", "Class", "Section", "Total Days", "Present", "Absent", "Late", "Half-Day", "Attendance %"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public AttendancePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Attendance Management"), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Daily Attendance Register", buildDailyTab());
        tabs.addTab("Attendance History & Search", buildHistoryTab());
        tabs.addTab("Monthly Attendance Report", buildMonthlyTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildDailyTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton loadBtn = UITheme.primaryButton("Load Register");
        JButton markAllPresentBtn = UITheme.secondaryButton("Mark All Present");
        JButton saveBtn = UITheme.successButton("Save Attendance");

        bar.add(new JLabel("Class:"));
        bar.add(regClassCombo);
        bar.add(new JLabel("Section:"));
        bar.add(regSectionCombo);
        bar.add(new JLabel("Date:"));
        bar.add(regDateChooser);
        bar.add(loadBtn);
        bar.add(markAllPresentBtn);
        bar.add(allowCorrectionCheck);
        bar.add(saveBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));
        regTable.getColumnModel().getColumn(0).setMaxWidth(65);
        JComboBox<String> statusEditor = new JComboBox<>(new String[]{"Present", "Absent", "Late", "Half-Day"});
        regTable.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(statusEditor));

        registerSummaryLabel.setFont(UITheme.FONT_BODY_BOLD);
        registerSummaryLabel.setForeground(UITheme.NAVY_PRIMARY);
        card.add(registerSummaryLabel, BorderLayout.NORTH);
        card.add(UITheme.wrapTable(regTable), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        regClassCombo.addActionListener(e -> loadRegisterSections());
        loadBtn.addActionListener(e -> loadRegister());
        markAllPresentBtn.addActionListener(e -> {
            for (int r = 0; r < regModel.getRowCount(); r++) {
                regModel.setValueAt("Present", r, 3);
            }
            updateRegisterSummary();
        });
        saveBtn.addActionListener(e -> saveRegister());
        return p;
    }

    private JPanel buildHistoryTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        UITheme.setEmptyPlaceholder(histSearchField, "Student name or adm #...");
        JButton searchBtn = UITheme.primaryButton("Search History");
        bar.add(new JLabel("Class:"));
        bar.add(histClassCombo);
        bar.add(new JLabel("From:"));
        bar.add(histFromChooser);
        bar.add(new JLabel("To:"));
        bar.add(histToChooser);
        bar.add(new JLabel("Student:"));
        bar.add(histSearchField);
        bar.add(searchBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        card.add(UITheme.wrapTable(new JTable(histModel)), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        searchBtn.addActionListener(e -> loadHistory());
        histSearchField.addActionListener(e -> loadHistory());
        return p;
    }

    private JPanel buildMonthlyTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear - 2; y <= currentYear + 1; y++) {
            yearCombo.addItem(y);
        }
        yearCombo.setSelectedItem(currentYear);
        monthCombo.setSelectedItem(LocalDate.now().getMonthValue());

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton generateBtn = UITheme.primaryButton("Generate Monthly Summary");
        bar.add(new JLabel("Month:"));
        bar.add(monthCombo);
        bar.add(new JLabel("Year:"));
        bar.add(yearCombo);
        bar.add(new JLabel("Class:"));
        bar.add(monthlyClassCombo);
        bar.add(generateBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        card.add(UITheme.wrapTable(new JTable(monthlyModel)), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        generateBtn.addActionListener(e -> loadMonthlyReport());
        return p;
    }

    @Override
    public void refreshData() {
        List<SchoolClass> classes = academicService.getAllClasses();
        regClassCombo.removeAllItems();
        histClassCombo.removeAllItems();
        histClassCombo.addItem("All Classes");
        monthlyClassCombo.removeAllItems();
        monthlyClassCombo.addItem("All Classes");
        for (SchoolClass c : classes) {
            regClassCombo.addItem(c);
            histClassCombo.addItem(c);
            monthlyClassCombo.addItem(c);
        }
        loadRegisterSections();
        loadHistory();
    }

    private void loadRegisterSections() {
        regSectionCombo.removeAllItems();
        if (regClassCombo.getSelectedItem() instanceof SchoolClass sc) {
            for (Section s : academicService.getSections(sc.getClassId())) {
                regSectionCombo.addItem(s);
            }
        }
    }

    private void loadRegister() {
        SchoolClass sc = (SchoolClass) regClassCombo.getSelectedItem();
        Section sec = (Section) regSectionCombo.getSelectedItem();
        LocalDate date = DatePickerUtil.getLocalDate(regDateChooser);
        if (sc == null || sec == null || date == null) {
            UITheme.showWarning(this, "Select Class, Section, and Date.");
            return;
        }
        currentRegister = attendanceService.loadClassRegister(sc.getClassId(), sec.getSectionId(), date);
        regModel.setRowCount(0);
        for (Attendance a : currentRegister) {
            regModel.addRow(new Object[]{
                    a.getStudentId(),
                    a.getAdmissionNumber(),
                    a.getStudentName(),
                    a.getStatus(),
                    a.getRemarks() != null ? a.getRemarks() : "",
                    a.getAttendanceId() > 0 ? "Yes" : "New"
            });
        }
        updateRegisterSummary();
    }

    private void updateRegisterSummary() {
        int total = regModel.getRowCount();
        int present = 0, absent = 0, late = 0, half = 0;
        for (int r = 0; r < total; r++) {
            String s = String.valueOf(regModel.getValueAt(r, 3));
            switch (s) {
                case "Present" -> present++;
                case "Absent" -> absent++;
                case "Late" -> late++;
                case "Half-Day" -> half++;
            }
        }
        registerSummaryLabel.setText(String.format(
                "Total: %d | Present: %d | Absent: %d | Late: %d | Half-Day: %d",
                total, present, absent, late, half));
    }

    private void saveRegister() {
        if (currentRegister.isEmpty()) {
            UITheme.showWarning(this, "Load a class register first.");
            return;
        }
        if (regTable.isEditing()) {
            regTable.getCellEditor().stopCellEditing();
        }
        List<Attendance> toSave = new ArrayList<>();
        for (int r = 0; r < currentRegister.size(); r++) {
            Attendance item = currentRegister.get(r);
            item.setStatus(String.valueOf(regModel.getValueAt(r, 3)));
            Object rem = regModel.getValueAt(r, 4);
            item.setRemarks(rem != null ? rem.toString() : null);
            toSave.add(item);
        }
        try {
            AttendanceService.SaveResult res = attendanceService.saveClassAttendance(
                    toSave, allowCorrectionCheck.isSelected());
            UITheme.showSuccess(this, String.format(
                    "Attendance saved! New: %d, Corrected: %d, Skipped existing (duplicate guard): %d",
                    res.inserted(), res.updated(), res.skippedDuplicates()));
            loadRegister();
            loadHistory();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void loadHistory() {
        Integer classId = histClassCombo.getSelectedItem() instanceof SchoolClass sc ? sc.getClassId() : null;
        List<Attendance> list = attendanceService.searchHistory(
                classId, null,
                DatePickerUtil.getLocalDate(histFromChooser),
                DatePickerUtil.getLocalDate(histToChooser),
                histSearchField.getText());
        histModel.setRowCount(0);
        for (Attendance a : list) {
            histModel.addRow(new Object[]{
                    a.getAttendanceDate(), a.getAdmissionNumber(), a.getStudentName(),
                    a.getClassName(), a.getSectionName(), a.getStatus(),
                    a.getRemarks() != null ? a.getRemarks() : "",
                    a.getMarkedByName() != null ? a.getMarkedByName() : "-"
            });
        }
    }

    private void loadMonthlyReport() {
        Integer month = (Integer) monthCombo.getSelectedItem();
        Integer year = (Integer) yearCombo.getSelectedItem();
        Integer classId = monthlyClassCombo.getSelectedItem() instanceof SchoolClass sc ? sc.getClassId() : null;
        if (month == null || year == null) return;
        monthlyModel.setRowCount(0);
        for (Map<String, Object> row : attendanceService.getMonthlyReport(year, month, classId)) {
            monthlyModel.addRow(new Object[]{
                    row.get("admissionNumber"), row.get("studentName"),
                    row.get("className"), row.get("sectionName"),
                    row.get("total"), row.get("present"), row.get("absent"),
                    row.get("late"), row.get("halfDay"), row.get("percentage")
            });
        }
    }
}
