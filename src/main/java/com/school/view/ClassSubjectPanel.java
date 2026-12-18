package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.model.Subject;
import com.school.model.Teacher;
import com.school.service.AcademicService;
import com.school.service.TeacherService;
import com.school.util.SessionManager;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;

/**
 * Class, Section, Academic Year, Subject Management, and Student Promotion Module.
 */
public class ClassSubjectPanel extends JPanel implements RefreshablePanel {

    private final AcademicService academicService = new AcademicService();
    private final TeacherService teacherService = new TeacherService();

    // Classes
    private final DefaultTableModel classModel = new DefaultTableModel(
            new String[]{"ID", "Class Name", "Order", "Description", "Active Strength"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable classTable = new JTable(classModel);
    private Integer selectedClassId = null;
    private final JTextField classNameField = new JTextField(12);
    private final JTextField classOrderField = new JTextField("1", 5);
    private final JTextField classDescField = new JTextField(18);

    // Sections
    private final DefaultTableModel sectionModel = new DefaultTableModel(
            new String[]{"ID", "Class", "Section", "Class Teacher", "Room", "Capacity", "Strength"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable sectionTable = new JTable(sectionModel);
    private Integer selectedSectionId = null;
    private final JComboBox<SchoolClass> secClassCombo = new JComboBox<>();
    private final JTextField secNameField = new JTextField(6);
    private final JComboBox<Object> secTeacherCombo = new JComboBox<>();
    private final JTextField secRoomField = new JTextField(8);
    private final JTextField secCapField = new JTextField("40", 5);

    // Academic Years
    private final DefaultTableModel yearModel = new DefaultTableModel(
            new String[]{"ID", "Academic Year", "Start Date", "End Date", "Current"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable yearTable = new JTable(yearModel);
    private final JTextField yearNameField = new JTextField(12);
    private final JDateChooser yearStartChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JDateChooser yearEndChooser = DatePickerUtil.createDateChooser(LocalDate.now().plusYears(1));
    private final JCheckBox yearCurrentCheck = new JCheckBox("Set as Current");

    // Subjects
    private final DefaultTableModel subjectModel = new DefaultTableModel(
            new String[]{"ID", "Code", "Subject Name", "Type", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable subjectTable = new JTable(subjectModel);
    private Integer selectedSubjectId = null;
    private final JTextField subSearchField = new JTextField(14);
    private final JTextField subCodeField = new JTextField(8);
    private final JTextField subNameField = new JTextField(14);
    private final JComboBox<String> subTypeCombo = new JComboBox<>(
            new String[]{"Core", "Elective", "Lab", "Co-Curricular"});
    private final JTextField subDescField = new JTextField(18);

    // Promotion
    private final JComboBox<SchoolClass> fromClassCombo = new JComboBox<>();
    private final JComboBox<Section> fromSectionCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> fromYearCombo = new JComboBox<>();
    private final JComboBox<SchoolClass> toClassCombo = new JComboBox<>();
    private final JComboBox<Section> toSectionCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> toYearCombo = new JComboBox<>();

    public ClassSubjectPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Classes, Sections, Subjects & Promotions"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Classes", buildClassesTab());
        tabs.addTab("Sections & Class Teachers", buildSectionsTab());
        tabs.addTab("Subjects", buildSubjectsTab());
        tabs.addTab("Academic Years", buildYearsTab());
        if (SessionManager.isAdmin()) {
            tabs.addTab("Promote Students", buildPromotionTab());
        }
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildClassesTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveBtn = UITheme.primaryButton("Save Class");
        JButton clearBtn = UITheme.secondaryButton("Clear");
        JButton delBtn = UITheme.dangerButton("Delete");
        boolean admin = SessionManager.isAdmin();
        saveBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        form.add(new JLabel("Class Name:"));
        form.add(classNameField);
        form.add(new JLabel("Order:"));
        form.add(classOrderField);
        form.add(new JLabel("Description:"));
        form.add(classDescField);
        form.add(saveBtn);
        form.add(clearBtn);
        form.add(delBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        classTable.getColumnModel().getColumn(0).setMaxWidth(50);
        card.add(UITheme.wrapTable(classTable), BorderLayout.CENTER);

        p.add(form, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        classTable.getSelectionModel().addListSelectionListener(e -> {
            int row = classTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                selectedClassId = (int) classModel.getValueAt(row, 0);
                classNameField.setText(String.valueOf(classModel.getValueAt(row, 1)));
                classOrderField.setText(String.valueOf(classModel.getValueAt(row, 2)));
                Object desc = classModel.getValueAt(row, 3);
                classDescField.setText(desc != null ? desc.toString() : "");
            }
        });

        clearBtn.addActionListener(e -> {
            selectedClassId = null;
            classTable.clearSelection();
            classNameField.setText("");
            classOrderField.setText("1");
            classDescField.setText("");
        });
        saveBtn.addActionListener(e -> saveClass());
        delBtn.addActionListener(e -> deleteClass());
        return p;
    }

    private JPanel buildSectionsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveBtn = UITheme.primaryButton("Save Section");
        JButton clearBtn = UITheme.secondaryButton("Clear");
        JButton delBtn = UITheme.dangerButton("Delete");
        boolean admin = SessionManager.isAdmin();
        saveBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        form.add(new JLabel("Class:"));
        form.add(secClassCombo);
        form.add(new JLabel("Section:"));
        form.add(secNameField);
        form.add(new JLabel("Class Teacher:"));
        form.add(secTeacherCombo);
        form.add(new JLabel("Room:"));
        form.add(secRoomField);
        form.add(new JLabel("Cap:"));
        form.add(secCapField);
        form.add(saveBtn);
        form.add(clearBtn);
        form.add(delBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        sectionTable.getColumnModel().getColumn(0).setMaxWidth(50);
        card.add(UITheme.wrapTable(sectionTable), BorderLayout.CENTER);

        p.add(form, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        sectionTable.getSelectionModel().addListSelectionListener(e -> {
            int row = sectionTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                selectedSectionId = (int) sectionModel.getValueAt(row, 0);
                secNameField.setText(String.valueOf(sectionModel.getValueAt(row, 2)));
                Object room = sectionModel.getValueAt(row, 4);
                secRoomField.setText(room != null && !"-".equals(room.toString()) ? room.toString() : "");
                secCapField.setText(String.valueOf(sectionModel.getValueAt(row, 5)));
            }
        });

        clearBtn.addActionListener(e -> {
            selectedSectionId = null;
            sectionTable.clearSelection();
            secNameField.setText("");
            secRoomField.setText("");
            secCapField.setText("40");
        });
        saveBtn.addActionListener(e -> saveSection());
        delBtn.addActionListener(e -> deleteSection());
        return p;
    }

    private JPanel buildSubjectsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveBtn = UITheme.primaryButton("Save Subject");
        JButton clearBtn = UITheme.secondaryButton("Clear");
        JButton delBtn = UITheme.dangerButton("Delete");
        JButton searchBtn = UITheme.secondaryButton("Search");
        boolean admin = SessionManager.isAdmin();
        saveBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        UITheme.setEmptyPlaceholder(subSearchField, "Filter subjects...");
        form.add(new JLabel("Code:"));
        form.add(subCodeField);
        form.add(new JLabel("Name:"));
        form.add(subNameField);
        form.add(new JLabel("Type:"));
        form.add(subTypeCombo);
        form.add(new JLabel("Desc:"));
        form.add(subDescField);
        form.add(saveBtn);
        form.add(clearBtn);
        form.add(delBtn);
        form.add(subSearchField);
        form.add(searchBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        subjectTable.getColumnModel().getColumn(0).setMaxWidth(50);
        card.add(UITheme.wrapTable(subjectTable), BorderLayout.CENTER);

        p.add(form, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        subjectTable.getSelectionModel().addListSelectionListener(e -> {
            int row = subjectTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                selectedSubjectId = (int) subjectModel.getValueAt(row, 0);
                subCodeField.setText(String.valueOf(subjectModel.getValueAt(row, 1)));
                subNameField.setText(String.valueOf(subjectModel.getValueAt(row, 2)));
                subTypeCombo.setSelectedItem(subjectModel.getValueAt(row, 3));
                Object d = subjectModel.getValueAt(row, 4);
                subDescField.setText(d != null ? d.toString() : "");
            }
        });

        clearBtn.addActionListener(e -> {
            selectedSubjectId = null;
            subjectTable.clearSelection();
            subCodeField.setText("");
            subNameField.setText("");
            subDescField.setText("");
        });
        searchBtn.addActionListener(e -> loadSubjects());
        saveBtn.addActionListener(e -> saveSubject());
        delBtn.addActionListener(e -> deleteSubject());
        return p;
    }

    private JPanel buildYearsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        UITheme.setEmptyPlaceholder(yearNameField, "e.g. 2027-2028");
        JButton addBtn = UITheme.primaryButton("Add Year");
        JButton setCurBtn = UITheme.accentButton("Mark Selected Current");
        JButton delBtn = UITheme.dangerButton("Delete");
        boolean admin = SessionManager.isAdmin();
        addBtn.setEnabled(admin);
        setCurBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        form.add(new JLabel("Year Name:"));
        form.add(yearNameField);
        form.add(new JLabel("Start:"));
        form.add(yearStartChooser);
        form.add(new JLabel("End:"));
        form.add(yearEndChooser);
        form.add(yearCurrentCheck);
        form.add(addBtn);
        form.add(setCurBtn);
        form.add(delBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        yearTable.getColumnModel().getColumn(0).setMaxWidth(50);
        card.add(UITheme.wrapTable(yearTable), BorderLayout.CENTER);

        p.add(form, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        addBtn.addActionListener(e -> {
            try {
                AcademicYear y = new AcademicYear();
                y.setYearName(yearNameField.getText());
                y.setStartDate(DatePickerUtil.getLocalDate(yearStartChooser));
                y.setEndDate(DatePickerUtil.getLocalDate(yearEndChooser));
                y.setCurrent(yearCurrentCheck.isSelected());
                academicService.createAcademicYear(y);
                UITheme.showSuccess(this, "Academic year added.");
                yearNameField.setText("");
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        setCurBtn.addActionListener(e -> {
            int row = yearTable.getSelectedRow();
            if (row < 0) {
                UITheme.showWarning(this, "Select an academic year first.");
                return;
            }
            int id = (int) yearModel.getValueAt(row, 0);
            try {
                academicService.setCurrentAcademicYear(id);
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        delBtn.addActionListener(e -> {
            int row = yearTable.getSelectedRow();
            if (row < 0) return;
            int id = (int) yearModel.getValueAt(row, 0);
            if (UITheme.confirmDelete(this, "academic year '" + yearModel.getValueAt(row, 1) + "'")) {
                try {
                    academicService.deleteAcademicYear(id);
                    refreshData();
                } catch (Exception ex) {
                    UITheme.showError(this, ex.getMessage());
                }
            }
        });
        return p;
    }

    private JPanel buildPromotionTab() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        JLabel title = new JLabel("Promote Active Students to Next Class / Academic Year");
        title.setFont(UITheme.FONT_SUBTITLE);
        title.setForeground(UITheme.NAVY_PRIMARY);
        card.add(title, gbc);

        gbc.gridwidth = 1;
        addPromoRow(card, gbc, 1, "From Academic Year:", fromYearCombo);
        addPromoRow(card, gbc, 2, "From Class:", fromClassCombo);
        addPromoRow(card, gbc, 3, "From Section:", fromSectionCombo);
        addPromoRow(card, gbc, 4, "To Academic Year:", toYearCombo);
        addPromoRow(card, gbc, 5, "To Class:", toClassCombo);
        addPromoRow(card, gbc, 6, "To Section:", toSectionCombo);

        JButton promoteBtn = UITheme.primaryButton("Promote All Active Students");
        gbc.gridx = 1;
        gbc.gridy = 7;
        card.add(promoteBtn, gbc);

        fromClassCombo.addActionListener(e -> loadPromoSections(fromClassCombo, fromSectionCombo));
        toClassCombo.addActionListener(e -> loadPromoSections(toClassCombo, toSectionCombo));
        promoteBtn.addActionListener(e -> {
            try {
                AcademicYear fy = (AcademicYear) fromYearCombo.getSelectedItem();
                SchoolClass fc = (SchoolClass) fromClassCombo.getSelectedItem();
                Section fs = (Section) fromSectionCombo.getSelectedItem();
                AcademicYear ty = (AcademicYear) toYearCombo.getSelectedItem();
                SchoolClass tc = (SchoolClass) toClassCombo.getSelectedItem();
                Section ts = (Section) toSectionCombo.getSelectedItem();
                if (fy == null || fc == null || fs == null || ty == null || tc == null || ts == null) {
                    UITheme.showWarning(this, "Select all source and target options.");
                    return;
                }
                int moved = academicService.promoteStudents(
                        fc.getClassId(), fs.getSectionId(), fy.getAcademicYearId(),
                        tc.getClassId(), ts.getSectionId(), ty.getAcademicYearId());
                UITheme.showSuccess(this, "Promoted " + moved + " students to " + tc.getClassName() + " - " + ts.getSectionName());
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        outer.add(card, BorderLayout.NORTH);
        return outer;
    }

    private void addPromoRow(JPanel card, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        card.add(UITheme.fieldLabel(label), gbc);
        gbc.gridx = 1;
        card.add(comp, gbc);
    }

    private void loadPromoSections(JComboBox<SchoolClass> clsCombo, JComboBox<Section> secCombo) {
        secCombo.removeAllItems();
        if (clsCombo.getSelectedItem() instanceof SchoolClass sc) {
            for (Section s : academicService.getSections(sc.getClassId())) {
                secCombo.addItem(s);
            }
        }
    }

    @Override
    public void refreshData() {
        List<SchoolClass> classes = academicService.getAllClasses();
        classModel.setRowCount(0);
        secClassCombo.removeAllItems();
        fromClassCombo.removeAllItems();
        toClassCombo.removeAllItems();
        for (SchoolClass c : classes) {
            classModel.addRow(new Object[]{c.getClassId(), c.getClassName(), c.getDisplayOrder(), c.getDescription(), c.getStudentStrength()});
            secClassCombo.addItem(c);
            fromClassCombo.addItem(c);
            toClassCombo.addItem(c);
        }

        secTeacherCombo.removeAllItems();
        secTeacherCombo.addItem("None");
        for (Teacher t : teacherService.searchTeachers(null, "Active")) {
            secTeacherCombo.addItem(t);
        }

        sectionModel.setRowCount(0);
        for (Section s : academicService.getSections(null)) {
            sectionModel.addRow(new Object[]{
                    s.getSectionId(), s.getClassName(), s.getSectionName(),
                    s.getClassTeacherName() != null ? s.getClassTeacherName() : "-",
                    s.getRoomNumber() != null ? s.getRoomNumber() : "-",
                    s.getCapacity(), s.getStudentStrength()
            });
        }

        yearModel.setRowCount(0);
        fromYearCombo.removeAllItems();
        toYearCombo.removeAllItems();
        for (AcademicYear y : academicService.getAllAcademicYears()) {
            yearModel.addRow(new Object[]{y.getAcademicYearId(), y.getYearName(), y.getStartDate(), y.getEndDate(), y.isCurrent() ? "Yes" : "No"});
            fromYearCombo.addItem(y);
            toYearCombo.addItem(y);
        }

        loadSubjects();
        loadPromoSections(fromClassCombo, fromSectionCombo);
        loadPromoSections(toClassCombo, toSectionCombo);
    }

    private void loadSubjects() {
        subjectModel.setRowCount(0);
        for (Subject s : academicService.getSubjects(subSearchField.getText())) {
            subjectModel.addRow(new Object[]{s.getSubjectId(), s.getSubjectCode(), s.getSubjectName(), s.getSubjectType(), s.getDescription()});
        }
    }

    private void saveClass() {
        try {
            SchoolClass sc = new SchoolClass();
            if (selectedClassId != null) sc.setClassId(selectedClassId);
            sc.setClassName(classNameField.getText());
            sc.setDisplayOrder(Integer.parseInt(classOrderField.getText().trim()));
            sc.setDescription(classDescField.getText());
            if (selectedClassId == null) {
                academicService.createClass(sc);
                UITheme.showSuccess(this, "Class created.");
            } else {
                academicService.updateClass(sc);
                UITheme.showSuccess(this, "Class updated.");
            }
            selectedClassId = null;
            classNameField.setText("");
            classDescField.setText("");
            refreshData();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Display order must be an integer.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteClass() {
        int row = classTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) classModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "class '" + classModel.getValueAt(row, 1) + "'")) {
            try {
                academicService.deleteClass(id);
                selectedClassId = null;
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void saveSection() {
        try {
            SchoolClass sc = (SchoolClass) secClassCombo.getSelectedItem();
            if (sc == null) return;
            Section s = new Section();
            if (selectedSectionId != null) s.setSectionId(selectedSectionId);
            s.setClassId(sc.getClassId());
            s.setSectionName(secNameField.getText());
            if (secTeacherCombo.getSelectedItem() instanceof Teacher t) {
                s.setClassTeacherId(t.getTeacherId());
            }
            s.setRoomNumber(secRoomField.getText());
            s.setCapacity(Integer.parseInt(secCapField.getText().trim()));

            if (selectedSectionId == null) {
                academicService.createSection(s);
                UITheme.showSuccess(this, "Section created.");
            } else {
                academicService.updateSection(s);
                UITheme.showSuccess(this, "Section updated.");
            }
            selectedSectionId = null;
            secNameField.setText("");
            secRoomField.setText("");
            refreshData();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Capacity must be a positive integer.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSection() {
        int row = sectionTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) sectionModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "section '" + sectionModel.getValueAt(row, 2) + "'")) {
            try {
                academicService.deleteSection(id);
                selectedSectionId = null;
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void saveSubject() {
        try {
            Subject s = new Subject();
            if (selectedSubjectId != null) s.setSubjectId(selectedSubjectId);
            s.setSubjectCode(subCodeField.getText());
            s.setSubjectName(subNameField.getText());
            s.setSubjectType((String) subTypeCombo.getSelectedItem());
            s.setDescription(subDescField.getText());
            if (selectedSubjectId == null) {
                academicService.createSubject(s);
                UITheme.showSuccess(this, "Subject created.");
            } else {
                academicService.updateSubject(s);
                UITheme.showSuccess(this, "Subject updated.");
            }
            selectedSubjectId = null;
            subCodeField.setText("");
            subNameField.setText("");
            subDescField.setText("");
            loadSubjects();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSubject() {
        int row = subjectTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) subjectModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "subject '" + subjectModel.getValueAt(row, 2) + "'")) {
            try {
                academicService.deleteSubject(id);
                selectedSubjectId = null;
                loadSubjects();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
