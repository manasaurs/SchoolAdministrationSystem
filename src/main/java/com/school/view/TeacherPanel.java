package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.model.Subject;
import com.school.model.Teacher;
import com.school.model.TeacherAssignment;
import com.school.service.AcademicService;
import com.school.service.TeacherService;
import com.school.util.SessionManager;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Teacher Management Module: CRUD, Search, Profile, Optional Login Creation,
 * and Class/Subject Teaching Assignments.
 */
public class TeacherPanel extends JPanel implements RefreshablePanel {

    private final TeacherService teacherService = new TeacherService();
    private final AcademicService academicService = new AcademicService();

    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilterCombo = new JComboBox<>(
            new String[]{"All", "Active", "On Leave", "Resigned", "Terminated"});

    private final DefaultTableModel teacherModel = new DefaultTableModel(
            new String[]{"ID", "Code", "Full Name", "Phone", "Email", "Qualification", "Specialization", "Salary", "Status", "Assigned"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable teacherTable = new JTable(teacherModel);

    // Teacher Form
    private Integer selectedTeacherId = null;
    private Integer linkedUserId = null;
    private final JTextField empCodeField = new JTextField(15);
    private final JTextField fullNameField = new JTextField(15);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final JDateChooser dobChooser = DatePickerUtil.createDateChooser(LocalDate.of(1990, 1, 15));
    private final JTextField phoneField = new JTextField(15);
    private final JTextField emailField = new JTextField(15);
    private final JTextArea addressArea = new JTextArea(2, 15);
    private final JTextField qualificationField = new JTextField(15);
    private final JTextField specializationField = new JTextField(15);
    private final JDateChooser joiningChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JTextField salaryField = new JTextField("45000.00", 15);
    private final JComboBox<String> empStatusCombo = new JComboBox<>(
            new String[]{"Active", "On Leave", "Resigned", "Terminated"});
    private final JTextField loginUsernameField = new JTextField(15);
    private final JPasswordField loginPasswordField = new JPasswordField(15);

    // Assignments Tab
    private final DefaultTableModel assignModel = new DefaultTableModel(
            new String[]{"Assign ID", "Teacher", "Class", "Section", "Subject", "Academic Year"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable assignTable = new JTable(assignModel);
    private final JComboBox<Teacher> assignTeacherCombo = new JComboBox<>();
    private final JComboBox<SchoolClass> assignClassCombo = new JComboBox<>();
    private final JComboBox<Object> assignSectionCombo = new JComboBox<>();
    private final JComboBox<Subject> assignSubjectCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> assignYearCombo = new JComboBox<>();

    public TeacherPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Teacher Management & Subject Assignments"), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Teachers Directory", buildDirectoryTab());
        tabs.addTab("Assign Classes & Subjects", buildAssignmentsTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildDirectoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel filterBar = UITheme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        UITheme.setEmptyPlaceholder(searchField, "Search name, code, specialization...");
        JButton searchBtn = UITheme.primaryButton("Search");
        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(statusFilterCombo);
        filterBar.add(searchBtn);

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        teacherTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        teacherTable.getColumnModel().getColumn(0).setMaxWidth(45);
        JButton deleteBtn = UITheme.dangerButton("Delete Selected");
        deleteBtn.setEnabled(SessionManager.isAdmin());
        JPanel tFoot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        tFoot.setOpaque(false);
        tFoot.add(deleteBtn);
        tableCard.add(UITheme.wrapTable(teacherTable), BorderLayout.CENTER);
        tableCard.add(tFoot, BorderLayout.SOUTH);

        JPanel formCard = UITheme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 8));
        JLabel fTitle = new JLabel("Teacher Profile");
        fTitle.setFont(UITheme.FONT_SUBTITLE);
        fTitle.setForeground(UITheme.NAVY_PRIMARY);
        formCard.add(fTitle, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        empCodeField.setEditable(false);
        empCodeField.setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setEmptyPlaceholder(loginUsernameField, "Optional login username");
        UITheme.setEmptyPlaceholder(loginPasswordField, "Min 6 chars (new account)");

        int r = 0;
        addRow(formGrid, gbc, r++, "Employee Code:", empCodeField);
        addRow(formGrid, gbc, r++, "Full Name *:", fullNameField);
        addRow(formGrid, gbc, r++, "Gender *:", genderCombo);
        addRow(formGrid, gbc, r++, "Date of Birth *:", dobChooser);
        addRow(formGrid, gbc, r++, "Phone *:", phoneField);
        addRow(formGrid, gbc, r++, "Email *:", emailField);
        addRow(formGrid, gbc, r++, "Address:", new JScrollPane(addressArea));
        addRow(formGrid, gbc, r++, "Qualification *:", qualificationField);
        addRow(formGrid, gbc, r++, "Specialization:", specializationField);
        addRow(formGrid, gbc, r++, "Joining Date *:", joiningChooser);
        addRow(formGrid, gbc, r++, "Salary *:", salaryField);
        addRow(formGrid, gbc, r++, "Status:", empStatusCombo);
        addRow(formGrid, gbc, r++, "Login Username:", loginUsernameField);
        addRow(formGrid, gbc, r++, "Login Password:", loginPasswordField);

        JScrollPane fScroll = new JScrollPane(formGrid);
        fScroll.setBorder(null);
        formCard.add(fScroll, BorderLayout.CENTER);

        JButton newBtn = UITheme.secondaryButton("New / Clear");
        JButton saveBtn = UITheme.primaryButton("Save Teacher");
        saveBtn.setEnabled(SessionManager.isAdmin());
        newBtn.setEnabled(SessionManager.isAdmin());
        JPanel fBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        fBtns.setOpaque(false);
        fBtns.add(newBtn);
        fBtns.add(saveBtn);
        formCard.add(fBtns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableCard, formCard);
        split.setResizeWeight(0.62);
        split.setDividerSize(8);
        split.setBorder(null);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);

        searchBtn.addActionListener(e -> loadTeachers());
        searchField.addActionListener(e -> loadTeachers());
        newBtn.addActionListener(e -> clearForm());
        saveBtn.addActionListener(e -> saveTeacher());
        deleteBtn.addActionListener(e -> deleteSelectedTeacher());
        teacherTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedTeacher();
        });
        return panel;
    }

    private JPanel buildAssignmentsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel formBar = UITheme.createCardPanel();
        formBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton assignBtn = UITheme.primaryButton("Assign Teacher");
        JButton removeBtn = UITheme.dangerButton("Remove Assignment");
        assignBtn.setEnabled(SessionManager.isAdmin());
        removeBtn.setEnabled(SessionManager.isAdmin());

        formBar.add(new JLabel("Teacher:"));
        formBar.add(assignTeacherCombo);
        formBar.add(new JLabel("Class:"));
        formBar.add(assignClassCombo);
        formBar.add(new JLabel("Section:"));
        formBar.add(assignSectionCombo);
        formBar.add(new JLabel("Subject:"));
        formBar.add(assignSubjectCombo);
        formBar.add(new JLabel("Year:"));
        formBar.add(assignYearCombo);
        formBar.add(assignBtn);
        formBar.add(removeBtn);

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());
        assignTable.getColumnModel().getColumn(0).setMaxWidth(70);
        tableCard.add(UITheme.wrapTable(assignTable), BorderLayout.CENTER);

        panel.add(formBar, BorderLayout.NORTH);
        panel.add(tableCard, BorderLayout.CENTER);

        assignClassCombo.addActionListener(e -> loadAssignSections());
        assignBtn.addActionListener(e -> createAssignment());
        removeBtn.addActionListener(e -> deleteSelectedAssignment());

        return panel;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        panel.add(UITheme.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        loadTeachers();
        loadAssignmentDropdowns();
        loadAssignments();
        if (selectedTeacherId == null) {
            try {
                empCodeField.setText(teacherService.previewNextEmployeeCode());
            } catch (Exception ignored) {
            }
        }
    }

    private void loadTeachers() {
        String status = (String) statusFilterCombo.getSelectedItem();
        if ("All".equals(status)) status = null;
        List<Teacher> list = teacherService.searchTeachers(searchField.getText(), status);
        teacherModel.setRowCount(0);
        for (Teacher t : list) {
            teacherModel.addRow(new Object[]{
                    t.getTeacherId(),
                    t.getEmployeeCode(),
                    t.getFullName(),
                    t.getPhone(),
                    t.getEmail(),
                    t.getQualification(),
                    t.getSpecialization() != null ? t.getSpecialization() : "-",
                    t.getSalary(),
                    t.getEmploymentStatus(),
                    t.getAssignedSummary() != null ? t.getAssignedSummary() : "-"
            });
        }
    }

    private void loadAssignmentDropdowns() {
        assignTeacherCombo.removeAllItems();
        for (Teacher t : teacherService.searchTeachers(null, "Active")) {
            assignTeacherCombo.addItem(t);
        }
        assignClassCombo.removeAllItems();
        for (SchoolClass c : academicService.getAllClasses()) {
            assignClassCombo.addItem(c);
        }
        assignSubjectCombo.removeAllItems();
        for (Subject s : academicService.getSubjects(null)) {
            assignSubjectCombo.addItem(s);
        }
        assignYearCombo.removeAllItems();
        for (AcademicYear y : academicService.getAllAcademicYears()) {
            assignYearCombo.addItem(y);
            if (y.isCurrent()) assignYearCombo.setSelectedItem(y);
        }
        loadAssignSections();
    }

    private void loadAssignSections() {
        assignSectionCombo.removeAllItems();
        assignSectionCombo.addItem("All Sections");
        if (assignClassCombo.getSelectedItem() instanceof SchoolClass sc) {
            for (Section s : academicService.getSections(sc.getClassId())) {
                assignSectionCombo.addItem(s);
            }
        }
    }

    private void loadAssignments() {
        assignModel.setRowCount(0);
        for (TeacherAssignment ta : academicService.getTeacherAssignments(null, null, null)) {
            assignModel.addRow(new Object[]{
                    ta.getAssignmentId(),
                    ta.getTeacherName(),
                    ta.getClassName(),
                    ta.getSectionName() != null ? ta.getSectionName() : "All",
                    ta.getSubjectCode() + " - " + ta.getSubjectName(),
                    ta.getAcademicYearName()
            });
        }
    }

    private void loadSelectedTeacher() {
        int row = teacherTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) teacherModel.getValueAt(row, 0);
        teacherService.getTeacherById(id).ifPresent(t -> {
            selectedTeacherId = t.getTeacherId();
            linkedUserId = t.getUserId();
            empCodeField.setText(t.getEmployeeCode());
            fullNameField.setText(t.getFullName());
            genderCombo.setSelectedItem(t.getGender());
            DatePickerUtil.setLocalDate(dobChooser, t.getDateOfBirth());
            phoneField.setText(t.getPhone());
            emailField.setText(t.getEmail());
            addressArea.setText(t.getAddress() != null ? t.getAddress() : "");
            qualificationField.setText(t.getQualification());
            specializationField.setText(t.getSpecialization() != null ? t.getSpecialization() : "");
            DatePickerUtil.setLocalDate(joiningChooser, t.getJoiningDate());
            salaryField.setText(t.getSalary() != null ? t.getSalary().toPlainString() : "0.00");
            empStatusCombo.setSelectedItem(t.getEmploymentStatus());
            loginUsernameField.setText("");
            loginPasswordField.setText("");
        });
    }

    private void clearForm() {
        selectedTeacherId = null;
        linkedUserId = null;
        teacherTable.clearSelection();
        try {
            empCodeField.setText(teacherService.previewNextEmployeeCode());
        } catch (Exception ignored) {
        }
        fullNameField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
        qualificationField.setText("");
        specializationField.setText("");
        salaryField.setText("45000.00");
        empStatusCombo.setSelectedItem("Active");
        loginUsernameField.setText("");
        loginPasswordField.setText("");
    }

    private void saveTeacher() {
        try {
            Teacher t = new Teacher();
            if (selectedTeacherId != null) {
                t.setTeacherId(selectedTeacherId);
                t.setUserId(linkedUserId);
            }
            t.setEmployeeCode(empCodeField.getText());
            t.setFullName(fullNameField.getText());
            t.setGender((String) genderCombo.getSelectedItem());
            t.setDateOfBirth(DatePickerUtil.getLocalDate(dobChooser));
            t.setPhone(phoneField.getText());
            t.setEmail(emailField.getText());
            t.setAddress(addressArea.getText());
            t.setQualification(qualificationField.getText());
            t.setSpecialization(specializationField.getText());
            t.setJoiningDate(DatePickerUtil.getLocalDate(joiningChooser));
            t.setSalary(new BigDecimal(salaryField.getText().trim()));
            t.setEmploymentStatus((String) empStatusCombo.getSelectedItem());

            if (selectedTeacherId == null) {
                teacherService.createTeacher(t, loginUsernameField.getText(), new String(loginPasswordField.getPassword()));
                UITheme.showSuccess(this, "Teacher registered successfully! Code: " + t.getEmployeeCode());
            } else {
                teacherService.updateTeacher(t);
                UITheme.showSuccess(this, "Teacher updated successfully.");
            }
            clearForm();
            refreshData();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Salary must be a valid decimal number.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedTeacher() {
        int row = teacherTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a teacher first.");
            return;
        }
        int id = (int) teacherModel.getValueAt(row, 0);
        String name = String.valueOf(teacherModel.getValueAt(row, 2));
        if (UITheme.confirmDelete(this, "teacher '" + name + "'")) {
            try {
                teacherService.deleteTeacher(id);
                UITheme.showSuccess(this, "Teacher deleted.");
                clearForm();
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void createAssignment() {
        try {
            Teacher t = (Teacher) assignTeacherCombo.getSelectedItem();
            SchoolClass sc = (SchoolClass) assignClassCombo.getSelectedItem();
            Subject sub = (Subject) assignSubjectCombo.getSelectedItem();
            AcademicYear ay = (AcademicYear) assignYearCombo.getSelectedItem();
            if (t == null || sc == null || sub == null || ay == null) {
                UITheme.showWarning(this, "Select Teacher, Class, Subject, and Academic Year.");
                return;
            }
            TeacherAssignment ta = new TeacherAssignment();
            ta.setTeacherId(t.getTeacherId());
            ta.setClassId(sc.getClassId());
            if (assignSectionCombo.getSelectedItem() instanceof Section sec) {
                ta.setSectionId(sec.getSectionId());
            }
            ta.setSubjectId(sub.getSubjectId());
            ta.setAcademicYearId(ay.getAcademicYearId());

            academicService.assignTeacherSubject(ta);
            UITheme.showSuccess(this, "Teacher assigned to class and subject.");
            loadAssignments();
            loadTeachers();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedAssignment() {
        int row = assignTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select an assignment row to remove.");
            return;
        }
        int id = (int) assignModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "this teacher subject assignment")) {
            try {
                academicService.removeTeacherAssignment(id);
                loadAssignments();
                loadTeachers();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
