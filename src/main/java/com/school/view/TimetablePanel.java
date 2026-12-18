package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.model.Subject;
import com.school.model.Teacher;
import com.school.model.TimetableEntry;
import com.school.service.AcademicService;
import com.school.service.TeacherService;
import com.school.service.TimetableService;
import com.school.util.SessionManager;
import com.school.view.theme.UITheme;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalTime;
import java.util.List;

/**
 * Timetable Management Module: Weekly & Daily Views, Break Slots,
 * and Teacher / Classroom Conflict Prevention.
 */
public class TimetablePanel extends JPanel implements RefreshablePanel {

    private final TimetableService timetableService = new TimetableService();
    private final AcademicService academicService = new AcademicService();
    private final TeacherService teacherService = new TeacherService();

    private final JComboBox<AcademicYear> yearCombo = new JComboBox<>();
    private final JComboBox<SchoolClass> classCombo = new JComboBox<>();
    private final JComboBox<Section> sectionCombo = new JComboBox<>();
    private final JComboBox<String> dayFilterCombo = new JComboBox<>(
            new String[]{"All Week", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"});

    private final DefaultTableModel ttModel = new DefaultTableModel(
            new String[]{"ID", "Day", "Slot #", "Start", "End", "Type", "Subject / Break", "Teacher", "Room"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable ttTable = new JTable(ttModel);

    private final JComboBox<String> slotDayCombo = new JComboBox<>(
            new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"});
    private final JTextField slotNumField = new JTextField("1", 4);
    private final JTextField startTimeField = new JTextField("09:00", 6);
    private final JTextField endTimeField = new JTextField("09:45", 6);
    private final JCheckBox isBreakCheck = new JCheckBox("Break Slot");
    private final JTextField breakLabelField = new JTextField("Short Break", 10);
    private final JComboBox<Subject> subjectCombo = new JComboBox<>();
    private final JComboBox<Teacher> teacherCombo = new JComboBox<>();
    private final JTextField roomField = new JTextField("101", 6);

    public TimetablePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Timetable Management (Conflict-Checked)"), BorderLayout.NORTH);

        JPanel filterBar = UITheme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton loadBtn = UITheme.primaryButton("Load Timetable");
        filterBar.add(new JLabel("Year:"));
        filterBar.add(yearCombo);
        filterBar.add(new JLabel("Class:"));
        filterBar.add(classCombo);
        filterBar.add(new JLabel("Section:"));
        filterBar.add(sectionCombo);
        filterBar.add(new JLabel("View:"));
        filterBar.add(dayFilterCombo);
        filterBar.add(loadBtn);

        JPanel editorBar = UITheme.createCardPanel();
        editorBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveBtn = UITheme.successButton("Save Slot");
        JButton delBtn = UITheme.dangerButton("Delete Slot");
        boolean admin = SessionManager.isAdmin();
        saveBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        editorBar.add(new JLabel("Day:"));
        editorBar.add(slotDayCombo);
        editorBar.add(new JLabel("Slot:"));
        editorBar.add(slotNumField);
        editorBar.add(new JLabel("Start (HH:mm):"));
        editorBar.add(startTimeField);
        editorBar.add(new JLabel("End (HH:mm):"));
        editorBar.add(endTimeField);
        editorBar.add(isBreakCheck);
        editorBar.add(new JLabel("Break:"));
        editorBar.add(breakLabelField);
        editorBar.add(new JLabel("Subject:"));
        editorBar.add(subjectCombo);
        editorBar.add(new JLabel("Teacher:"));
        editorBar.add(teacherCombo);
        editorBar.add(new JLabel("Room:"));
        editorBar.add(roomField);
        editorBar.add(saveBtn);
        editorBar.add(delBtn);

        JPanel topStack = new JPanel(new BorderLayout(0, 8));
        topStack.setOpaque(false);
        topStack.add(filterBar, BorderLayout.NORTH);
        if (admin) {
            topStack.add(editorBar, BorderLayout.CENTER);
        }

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());
        ttTable.getColumnModel().getColumn(0).setMaxWidth(45);
        tableCard.add(UITheme.wrapTable(ttTable), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(topStack, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        classCombo.addActionListener(e -> loadSections());
        loadBtn.addActionListener(e -> loadTimetable());
        dayFilterCombo.addActionListener(e -> loadTimetable());
        isBreakCheck.addActionListener(e -> toggleBreakFields());
        saveBtn.addActionListener(e -> saveSlot());
        delBtn.addActionListener(e -> deleteSelectedSlot());
        toggleBreakFields();
    }

    private void toggleBreakFields() {
        boolean brk = isBreakCheck.isSelected();
        breakLabelField.setEnabled(brk);
        subjectCombo.setEnabled(!brk);
        teacherCombo.setEnabled(!brk);
        roomField.setEnabled(!brk);
    }

    @Override
    public void refreshData() {
        yearCombo.removeAllItems();
        for (AcademicYear y : academicService.getAllAcademicYears()) {
            yearCombo.addItem(y);
            if (y.isCurrent()) yearCombo.setSelectedItem(y);
        }
        classCombo.removeAllItems();
        for (SchoolClass c : academicService.getAllClasses()) {
            classCombo.addItem(c);
        }
        subjectCombo.removeAllItems();
        for (Subject s : academicService.getSubjects(null)) {
            subjectCombo.addItem(s);
        }
        teacherCombo.removeAllItems();
        for (Teacher t : teacherService.searchTeachers(null, "Active")) {
            teacherCombo.addItem(t);
        }
        loadSections();
        loadTimetable();
    }

    private void loadSections() {
        sectionCombo.removeAllItems();
        if (classCombo.getSelectedItem() instanceof SchoolClass sc) {
            for (Section s : academicService.getSections(sc.getClassId())) {
                sectionCombo.addItem(s);
            }
        }
    }

    private void loadTimetable() {
        AcademicYear ay = (AcademicYear) yearCombo.getSelectedItem();
        SchoolClass sc = (SchoolClass) classCombo.getSelectedItem();
        Section sec = (Section) sectionCombo.getSelectedItem();
        ttModel.setRowCount(0);
        if (ay == null || sc == null || sec == null) return;

        String dayView = (String) dayFilterCombo.getSelectedItem();
        List<TimetableEntry> entries = "All Week".equals(dayView)
                ? timetableService.getWeeklyTimetable(ay.getAcademicYearId(), sc.getClassId(), sec.getSectionId())
                : timetableService.getDailyTimetable(ay.getAcademicYearId(), sc.getClassId(), sec.getSectionId(), dayView);

        for (TimetableEntry tt : entries) {
            ttModel.addRow(new Object[]{
                    tt.getTimetableId(), tt.getDayOfWeek(), tt.getSlotNumber(),
                    tt.getStartTime(), tt.getEndTime(),
                    tt.isBreak() ? "Break" : "Class",
                    tt.isBreak() ? tt.getBreakLabel() : tt.getSubjectName(),
                    tt.isBreak() ? "-" : tt.getTeacherName(),
                    tt.isBreak() ? "-" : (tt.getRoomNumber() != null ? tt.getRoomNumber() : "-")
            });
        }
    }

    private void saveSlot() {
        try {
            AcademicYear ay = (AcademicYear) yearCombo.getSelectedItem();
            SchoolClass sc = (SchoolClass) classCombo.getSelectedItem();
            Section sec = (Section) sectionCombo.getSelectedItem();
            if (ay == null || sc == null || sec == null) {
                UITheme.showWarning(this, "Select Academic Year, Class, and Section.");
                return;
            }
            TimetableEntry entry = new TimetableEntry();
            entry.setAcademicYearId(ay.getAcademicYearId());
            entry.setClassId(sc.getClassId());
            entry.setSectionId(sec.getSectionId());
            entry.setDayOfWeek((String) slotDayCombo.getSelectedItem());
            entry.setSlotNumber(Integer.parseInt(slotNumField.getText().trim()));
            entry.setStartTime(LocalTime.parse(startTimeField.getText().trim()));
            entry.setEndTime(LocalTime.parse(endTimeField.getText().trim()));
            entry.setBreak(isBreakCheck.isSelected());
            entry.setBreakLabel(breakLabelField.getText().trim());
            if (!entry.isBreak()) {
                Subject sub = (Subject) subjectCombo.getSelectedItem();
                Teacher tch = (Teacher) teacherCombo.getSelectedItem();
                entry.setSubjectId(sub != null ? sub.getSubjectId() : null);
                entry.setTeacherId(tch != null ? tch.getTeacherId() : null);
                entry.setRoomNumber(roomField.getText().trim());
            }
            timetableService.saveSlot(entry);
            UITheme.showSuccess(this, "Timetable slot saved.");
            loadTimetable();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedSlot() {
        int row = ttTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) ttModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "this timetable slot")) {
            timetableService.deleteSlot(id);
            loadTimetable();
        }
    }
}
