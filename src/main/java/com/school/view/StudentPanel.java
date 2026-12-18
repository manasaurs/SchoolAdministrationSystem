package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.model.Student;
import com.school.service.AcademicService;
import com.school.service.ReportService;
import com.school.service.StudentService;
import com.school.util.SessionManager;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.io.File;
import java.time.LocalDate;
import java.util.List;

/**
 * Student Management Module: Complete CRUD, Search, Class/Section Filter,
 * Photo Attachment, Student Profile View, and Printable PDF Export.
 */
public class StudentPanel extends JPanel implements RefreshablePanel {

    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();
    private final ReportService reportService = new ReportService();

    private final JTextField searchField = new JTextField(18);
    private final JComboBox<Object> filterClassCombo = new JComboBox<>();
    private final JComboBox<Object> filterSectionCombo = new JComboBox<>();
    private final JComboBox<String> filterStatusCombo = new JComboBox<>(
            new String[]{"All", "Active", "Graduated", "Transferred", "Inactive"});

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Adm. No", "Full Name", "Gender", "DOB", "Class", "Section", "Guardian", "Phone", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    // Form Fields
    private Integer selectedStudentId = null;
    private final JTextField admNoField = new JTextField(16);
    private final JTextField firstNameField = new JTextField(16);
    private final JTextField lastNameField = new JTextField(16);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final JDateChooser dobChooser = DatePickerUtil.createDateChooser(LocalDate.now().minusYears(10));
    private final JComboBox<String> bloodGroupCombo = new JComboBox<>(
            new String[]{"", "A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"});
    private final JTextField guardianNameField = new JTextField(16);
    private final JTextField guardianPhoneField = new JTextField(16);
    private final JTextField emailField = new JTextField(16);
    private final JTextArea addressArea = new JTextArea(2, 16);
    private final JDateChooser admDateChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JComboBox<SchoolClass> classCombo = new JComboBox<>();
    private final JComboBox<Section> sectionCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> yearCombo = new JComboBox<>();
    private final JTextField prevSchoolField = new JTextField(16);
    private final JTextField photoPathField = new JTextField(14);
    private final JComboBox<String> statusCombo = new JComboBox<>(
            new String[]{"Active", "Graduated", "Transferred", "Inactive"});
    private final JLabel photoPreviewLabel = new JLabel("No Photo", SwingConstants.CENTER);

    private final JButton saveBtn = UITheme.primaryButton("Save Student");
    private final JButton newBtn = UITheme.secondaryButton("New / Clear");
    private final JButton deleteBtn = UITheme.dangerButton("Delete");
    private final JButton profileBtn = UITheme.accentButton("View & Print Profile");

    public StudentPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        // Top Header + Search/Filter Bar
        JPanel headerWrap = new JPanel(new BorderLayout(0, 10));
        headerWrap.setOpaque(false);
        headerWrap.add(UITheme.sectionHeader("Student Management"), BorderLayout.NORTH);

        JPanel filterBar = UITheme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        UITheme.setEmptyPlaceholder(searchField, "Search by name, admission #, phone...");
        JButton searchBtn = UITheme.primaryButton("Search");
        JButton resetFilterBtn = UITheme.secondaryButton("Reset");

        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(new JLabel("Class:"));
        filterBar.add(filterClassCombo);
        filterBar.add(new JLabel("Section:"));
        filterBar.add(filterSectionCombo);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(filterStatusCombo);
        filterBar.add(searchBtn);
        filterBar.add(resetFilterBtn);
        headerWrap.add(filterBar, BorderLayout.CENTER);

        // Left: Table Card
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);

        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tableActions.setOpaque(false);
        tableActions.add(profileBtn);
        tableActions.add(deleteBtn);

        tableCard.add(UITheme.wrapTable(table), BorderLayout.CENTER);
        tableCard.add(tableActions, BorderLayout.SOUTH);

        // Right: Form Card
        JPanel formOuter = UITheme.createCardPanel();
        formOuter.setLayout(new BorderLayout(0, 10));
        JLabel formTitle = new JLabel("Student Registration / Details");
        formTitle.setFont(UITheme.FONT_SUBTITLE);
        formTitle.setForeground(UITheme.NAVY_PRIMARY);
        formOuter.add(formTitle, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        admNoField.setEditable(false);
        admNoField.setBackground(UITheme.BG_LIGHT_GREY);
        photoPreviewLabel.setPreferredSize(new Dimension(96, 96));
        photoPreviewLabel.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_GREY));

        JButton browsePhotoBtn = UITheme.secondaryButton("Browse...");
        JPanel photoRow = new JPanel(new BorderLayout(6, 0));
        photoRow.setOpaque(false);
        photoRow.add(photoPathField, BorderLayout.CENTER);
        photoRow.add(browsePhotoBtn, BorderLayout.EAST);

        int row = 0;
        addFieldRow(formGrid, gbc, row++, "Admission No:", admNoField);
        addFieldRow(formGrid, gbc, row++, "First Name *:", firstNameField);
        addFieldRow(formGrid, gbc, row++, "Last Name *:", lastNameField);
        addFieldRow(formGrid, gbc, row++, "Gender *:", genderCombo);
        addFieldRow(formGrid, gbc, row++, "Date of Birth *:", dobChooser);
        addFieldRow(formGrid, gbc, row++, "Blood Group:", bloodGroupCombo);
        addFieldRow(formGrid, gbc, row++, "Guardian Name *:", guardianNameField);
        addFieldRow(formGrid, gbc, row++, "Guardian Phone *:", guardianPhoneField);
        addFieldRow(formGrid, gbc, row++, "Email:", emailField);
        addFieldRow(formGrid, gbc, row++, "Address *:", new JScrollPane(addressArea));
        addFieldRow(formGrid, gbc, row++, "Admission Date *:", admDateChooser);
        addFieldRow(formGrid, gbc, row++, "Class *:", classCombo);
        addFieldRow(formGrid, gbc, row++, "Section *:", sectionCombo);
        addFieldRow(formGrid, gbc, row++, "Academic Year *:", yearCombo);
        addFieldRow(formGrid, gbc, row++, "Previous School:", prevSchoolField);
        addFieldRow(formGrid, gbc, row++, "Photograph:", photoRow);
        addFieldRow(formGrid, gbc, row++, "Status:", statusCombo);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        formGrid.add(photoPreviewLabel, gbc);

        JScrollPane formScroll = new JScrollPane(formGrid);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(12);
        formOuter.add(formScroll, BorderLayout.CENTER);

        JPanel formButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        formButtons.setOpaque(false);
        formButtons.add(newBtn);
        formButtons.add(saveBtn);
        formOuter.add(formButtons, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableCard, formOuter);
        splitPane.setResizeWeight(0.62);
        splitPane.setDividerSize(8);
        splitPane.setBorder(null);

        add(headerWrap, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        // Role restrictions
        boolean isAdmin = SessionManager.isAdmin();
        saveBtn.setEnabled(isAdmin);
        deleteBtn.setEnabled(isAdmin);
        newBtn.setEnabled(isAdmin);

        // Listeners
        filterClassCombo.addActionListener(e -> loadFilterSections());
        classCombo.addActionListener(e -> loadFormSections(null));
        searchBtn.addActionListener(e -> loadStudents());
        searchField.addActionListener(e -> loadStudents());
        resetFilterBtn.addActionListener(e -> {
            searchField.setText("");
            if (filterClassCombo.getItemCount() > 0) filterClassCombo.setSelectedIndex(0);
            filterStatusCombo.setSelectedIndex(0);
            loadStudents();
        });
        browsePhotoBtn.addActionListener(e -> choosePhoto());
        newBtn.addActionListener(e -> clearForm());
        saveBtn.addActionListener(e -> saveStudent());
        deleteBtn.addActionListener(e -> deleteSelectedStudent());
        profileBtn.addActionListener(e -> openProfileDialog());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedStudentToForm();
            }
        });
    }

    private void addFieldRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(UITheme.fieldLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        loadDropdowns();
        loadStudents();
        if (selectedStudentId == null) {
            try {
                admNoField.setText(studentService.previewNextAdmissionNumber());
            } catch (Exception ignored) {
            }
        }
    }

    private void loadDropdowns() {
        List<SchoolClass> classes = academicService.getAllClasses();
        List<AcademicYear> years = academicService.getAllAcademicYears();

        filterClassCombo.removeAllItems();
        filterClassCombo.addItem("All Classes");
        classCombo.removeAllItems();
        for (SchoolClass c : classes) {
            filterClassCombo.addItem(c);
            classCombo.addItem(c);
        }

        yearCombo.removeAllItems();
        AcademicYear currentYear = null;
        for (AcademicYear y : years) {
            yearCombo.addItem(y);
            if (y.isCurrent()) {
                currentYear = y;
            }
        }
        if (currentYear != null) {
            yearCombo.setSelectedItem(currentYear);
        }

        loadFilterSections();
        loadFormSections(null);
    }

    private void loadFilterSections() {
        filterSectionCombo.removeAllItems();
        filterSectionCombo.addItem("All Sections");
        Object sel = filterClassCombo.getSelectedItem();
        if (sel instanceof SchoolClass sc) {
            for (Section s : academicService.getSections(sc.getClassId())) {
                filterSectionCombo.addItem(s);
            }
        }
    }

    private void loadFormSections(Integer preselectSectionId) {
        sectionCombo.removeAllItems();
        Object sel = classCombo.getSelectedItem();
        if (sel instanceof SchoolClass sc) {
            List<Section> sections = academicService.getSections(sc.getClassId());
            for (Section s : sections) {
                sectionCombo.addItem(s);
                if (preselectSectionId != null && s.getSectionId() == preselectSectionId) {
                    sectionCombo.setSelectedItem(s);
                }
            }
        }
    }

    private void loadStudents() {
        Integer classId = filterClassCombo.getSelectedItem() instanceof SchoolClass sc ? sc.getClassId() : null;
        Integer sectionId = filterSectionCombo.getSelectedItem() instanceof Section s ? s.getSectionId() : null;
        String status = (String) filterStatusCombo.getSelectedItem();
        if ("All".equals(status)) status = null;

        List<Student> list = studentService.searchStudents(searchField.getText(), classId, sectionId, status);
        tableModel.setRowCount(0);
        for (Student st : list) {
            tableModel.addRow(new Object[]{
                    st.getStudentId(),
                    st.getAdmissionNumber(),
                    st.getFullName(),
                    st.getGender(),
                    st.getDateOfBirth(),
                    st.getClassName() != null ? st.getClassName() : "-",
                    st.getSectionName() != null ? st.getSectionName() : "-",
                    st.getGuardianName(),
                    st.getGuardianPhone(),
                    st.getStatus()
            });
        }
    }

    private void loadSelectedStudentToForm() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int id = (int) tableModel.getValueAt(row, 0);
        studentService.getStudentById(id).ifPresent(st -> {
            selectedStudentId = st.getStudentId();
            admNoField.setText(st.getAdmissionNumber());
            firstNameField.setText(st.getFirstName());
            lastNameField.setText(st.getLastName());
            genderCombo.setSelectedItem(st.getGender());
            DatePickerUtil.setLocalDate(dobChooser, st.getDateOfBirth());
            bloodGroupCombo.setSelectedItem(st.getBloodGroup() != null ? st.getBloodGroup() : "");
            guardianNameField.setText(st.getGuardianName());
            guardianPhoneField.setText(st.getGuardianPhone());
            emailField.setText(st.getEmail() != null ? st.getEmail() : "");
            addressArea.setText(st.getAddress());
            DatePickerUtil.setLocalDate(admDateChooser, st.getAdmissionDate());

            if (st.getCurrentClassId() != null) {
                for (int i = 0; i < classCombo.getItemCount(); i++) {
                    if (classCombo.getItemAt(i).getClassId() == st.getCurrentClassId()) {
                        classCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
            loadFormSections(st.getCurrentSectionId());

            if (st.getCurrentAcademicYearId() != null) {
                for (int i = 0; i < yearCombo.getItemCount(); i++) {
                    if (yearCombo.getItemAt(i).getAcademicYearId() == st.getCurrentAcademicYearId()) {
                        yearCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }

            prevSchoolField.setText(st.getPreviousSchool() != null ? st.getPreviousSchool() : "");
            photoPathField.setText(st.getPhotoPath() != null ? st.getPhotoPath() : "");
            updatePhotoPreview(st.getPhotoPath());
            statusCombo.setSelectedItem(st.getStatus());
        });
    }

    private void clearForm() {
        selectedStudentId = null;
        table.clearSelection();
        try {
            admNoField.setText(studentService.previewNextAdmissionNumber());
        } catch (Exception e) {
            admNoField.setText("");
        }
        firstNameField.setText("");
        lastNameField.setText("");
        genderCombo.setSelectedIndex(0);
        DatePickerUtil.setLocalDate(dobChooser, LocalDate.now().minusYears(10));
        bloodGroupCombo.setSelectedIndex(0);
        guardianNameField.setText("");
        guardianPhoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
        DatePickerUtil.setLocalDate(admDateChooser, LocalDate.now());
        prevSchoolField.setText("");
        photoPathField.setText("");
        updatePhotoPreview(null);
        statusCombo.setSelectedItem("Active");
    }

    private void saveStudent() {
        try {
            Student st = new Student();
            if (selectedStudentId != null) {
                st.setStudentId(selectedStudentId);
            }
            st.setAdmissionNumber(admNoField.getText());
            st.setFirstName(firstNameField.getText());
            st.setLastName(lastNameField.getText());
            st.setGender((String) genderCombo.getSelectedItem());
            st.setDateOfBirth(DatePickerUtil.getLocalDate(dobChooser));
            st.setBloodGroup((String) bloodGroupCombo.getSelectedItem());
            st.setGuardianName(guardianNameField.getText());
            st.setGuardianPhone(guardianPhoneField.getText());
            st.setEmail(emailField.getText());
            st.setAddress(addressArea.getText());
            st.setAdmissionDate(DatePickerUtil.getLocalDate(admDateChooser));

            SchoolClass sc = (SchoolClass) classCombo.getSelectedItem();
            Section sec = (Section) sectionCombo.getSelectedItem();
            AcademicYear ay = (AcademicYear) yearCombo.getSelectedItem();
            st.setCurrentClassId(sc != null ? sc.getClassId() : null);
            st.setCurrentSectionId(sec != null ? sec.getSectionId() : null);
            st.setCurrentAcademicYearId(ay != null ? ay.getAcademicYearId() : null);
            st.setPreviousSchool(prevSchoolField.getText());
            st.setPhotoPath(photoPathField.getText());
            st.setStatus((String) statusCombo.getSelectedItem());

            if (selectedStudentId == null) {
                studentService.createStudent(st);
                UITheme.showSuccess(this, "Student admitted successfully! Adm. No: " + st.getAdmissionNumber());
            } else {
                studentService.updateStudent(st);
                UITheme.showSuccess(this, "Student record updated successfully.");
            }
            clearForm();
            loadStudents();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Please select a student from the table to delete.");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        String name = String.valueOf(tableModel.getValueAt(row, 2));
        if (UITheme.confirmDelete(this, "student '" + name + "'")) {
            try {
                studentService.deleteStudent(id);
                UITheme.showSuccess(this, "Student deleted.");
                clearForm();
                loadStudents();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void choosePhoto() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            String path = fc.getSelectedFile().getAbsolutePath();
            photoPathField.setText(path);
            updatePhotoPreview(path);
        }
    }

    private void updatePhotoPreview(String path) {
        if (path == null || path.isBlank() || !new File(path).isFile()) {
            photoPreviewLabel.setIcon(null);
            photoPreviewLabel.setText("No Photo");
            return;
        }
        ImageIcon icon = new ImageIcon(path);
        Image scaled = icon.getImage().getScaledInstance(92, 92, Image.SCALE_SMOOTH);
        photoPreviewLabel.setIcon(new ImageIcon(scaled));
        photoPreviewLabel.setText("");
    }

    private void openProfileDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a student first to view/print their profile.");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        Student st = studentService.getStudentById(id).orElse(null);
        if (st == null) return;

        JDialog dialog = new JDialog((Frame) javax.swing.SwingUtilities.getWindowAncestor(this),
                "Student Profile - " + st.getFullName(), true);
        dialog.setSize(520, 500);
        dialog.setLocationRelativeTo(this);

        JPanel body = new JPanel(new BorderLayout(10, 10));
        UITheme.setPadding(body, 16, 16, 16, 16);
        body.setBackground(UITheme.WHITE);

        JTextArea details = new JTextArea();
        details.setEditable(false);
        details.setFont(UITheme.FONT_BODY);
        details.setText(
                "Admission Number : " + st.getAdmissionNumber() + "\n" +
                "Full Name        : " + st.getFullName() + "\n" +
                "Gender           : " + st.getGender() + "\n" +
                "Date of Birth    : " + st.getDateOfBirth() + "\n" +
                "Blood Group      : " + (st.getBloodGroup() != null ? st.getBloodGroup() : "-") + "\n" +
                "Class / Section  : " + (st.getClassName() != null ? st.getClassName() : "-")
                        + " - " + (st.getSectionName() != null ? st.getSectionName() : "-") + "\n" +
                "Academic Year    : " + (st.getAcademicYearName() != null ? st.getAcademicYearName() : "-") + "\n" +
                "Admission Date   : " + st.getAdmissionDate() + "\n" +
                "Guardian Name    : " + st.getGuardianName() + "\n" +
                "Guardian Phone   : " + st.getGuardianPhone() + "\n" +
                "Email            : " + (st.getEmail() != null ? st.getEmail() : "-") + "\n" +
                "Previous School  : " + (st.getPreviousSchool() != null ? st.getPreviousSchool() : "-") + "\n" +
                "Address          : " + st.getAddress() + "\n" +
                "Status           : " + st.getStatus()
        );

        JButton exportPdfBtn = UITheme.primaryButton("Save / Print Profile PDF");
        exportPdfBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(st.getAdmissionNumber() + "_Profile.pdf"));
            if (fc.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try {
                    reportService.generateStudentProfilePdf(fc.getSelectedFile(), st);
                    UITheme.showSuccess(dialog, "Profile PDF saved to " + fc.getSelectedFile().getAbsolutePath());
                } catch (Exception ex) {
                    UITheme.showError(dialog, ex.getMessage());
                }
            }
        });

        JButton closeBtn = UITheme.secondaryButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnRow.setOpaque(false);
        btnRow.add(exportPdfBtn);
        btnRow.add(closeBtn);

        body.add(new JScrollPane(details), BorderLayout.CENTER);
        body.add(btnRow, BorderLayout.SOUTH);
        dialog.setContentPane(body);
        dialog.setVisible(true);
    }
}
