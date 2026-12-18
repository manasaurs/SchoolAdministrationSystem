package com.school.view;

import com.school.model.Attendance;
import com.school.model.ExamResult;
import com.school.model.FeePayment;
import com.school.model.Parent;
import com.school.model.Student;
import com.school.model.StudentParentLink;
import com.school.service.AttendanceService;
import com.school.service.ExamService;
import com.school.service.FeeService;
import com.school.service.ParentService;
import com.school.service.StudentService;
import com.school.util.SessionManager;
import com.school.view.theme.UITheme;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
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
import java.util.List;
import java.util.Map;

/**
 * Parent Management Module: Registration, Student Linking, and Child Academic,
 * Attendance, Examination, and Fee Payment History Views.
 */
public class ParentPanel extends JPanel implements RefreshablePanel {

    private final ParentService parentService = new ParentService();
    private final StudentService studentService = new StudentService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final ExamService examService = new ExamService();
    private final FeeService feeService = new FeeService();

    private final JTextField searchField = new JTextField(18);
    private final DefaultTableModel parentModel = new DefaultTableModel(
            new String[]{"ID", "Parent Name", "Phone", "Alt. Phone", "Email", "Occupation", "Children"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable parentTable = new JTable(parentModel);

    private Integer selectedParentId = null;
    private final JTextField nameField = new JTextField(16);
    private final JTextField phoneField = new JTextField(16);
    private final JTextField altPhoneField = new JTextField(16);
    private final JTextField emailField = new JTextField(16);
    private final JTextField occupationField = new JTextField(16);
    private final JTextArea addressArea = new JTextArea(2, 16);

    // Linked Children + Details
    private final DefaultTableModel childrenModel = new DefaultTableModel(
            new String[]{"Link ID", "Student ID", "Adm. No", "Student Name", "Class", "Section", "Relationship", "Primary"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable childrenTable = new JTable(childrenModel);
    private final JComboBox<Student> studentLinkCombo = new JComboBox<>();
    private final JComboBox<String> relationshipCombo = new JComboBox<>(new String[]{"Father", "Mother", "Guardian", "Other"});
    private final JCheckBox primaryCheck = new JCheckBox("Primary Contact", true);

    private final JLabel childSummaryLabel = new JLabel("Select a linked child above to view Attendance, Results, and Fee History.");
    private final DefaultTableModel childAttendanceModel = new DefaultTableModel(
            new String[]{"Date", "Status", "Remarks"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel childExamModel = new DefaultTableModel(
            new String[]{"Exam", "Subject", "Marks", "Max", "Percentage", "Grade", "Result"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel childFeeModel = new DefaultTableModel(
            new String[]{"Receipt #", "Year", "Category", "Paid", "Method", "Date"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public ParentPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Parent Management & Student Portal"), BorderLayout.NORTH);

        // Top Half: Parents list + Parent registration form
        JPanel topLeft = UITheme.createCardPanel();
        topLeft.setLayout(new BorderLayout(0, 8));
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        UITheme.setEmptyPlaceholder(searchField, "Search parent name, phone, email...");
        JButton searchBtn = UITheme.primaryButton("Search");
        JButton deleteBtn = UITheme.dangerButton("Delete");
        deleteBtn.setEnabled(SessionManager.isAdmin());
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(deleteBtn);

        parentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        parentTable.getColumnModel().getColumn(0).setMaxWidth(45);
        topLeft.add(searchBar, BorderLayout.NORTH);
        topLeft.add(UITheme.wrapTable(parentTable), BorderLayout.CENTER);

        JPanel topRight = UITheme.createCardPanel();
        topRight.setLayout(new BorderLayout(0, 8));
        JLabel fTitle = new JLabel("Parent / Guardian Details");
        fTitle.setFont(UITheme.FONT_SUBTITLE);
        fTitle.setForeground(UITheme.NAVY_PRIMARY);
        topRight.add(fTitle, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(formGrid, gbc, r++, "Full Name *:", nameField);
        addRow(formGrid, gbc, r++, "Phone *:", phoneField);
        addRow(formGrid, gbc, r++, "Alt. Phone:", altPhoneField);
        addRow(formGrid, gbc, r++, "Email:", emailField);
        addRow(formGrid, gbc, r++, "Occupation:", occupationField);
        addRow(formGrid, gbc, r++, "Address:", new JScrollPane(addressArea));

        JButton newBtn = UITheme.secondaryButton("New / Clear");
        JButton saveBtn = UITheme.primaryButton("Save Parent");
        saveBtn.setEnabled(SessionManager.isAdmin());
        newBtn.setEnabled(SessionManager.isAdmin());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(newBtn);
        btns.add(saveBtn);

        topRight.add(new JScrollPane(formGrid), BorderLayout.CENTER);
        topRight.add(btns, BorderLayout.SOUTH);

        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, topLeft, topRight);
        topSplit.setResizeWeight(0.62);
        topSplit.setDividerSize(8);
        topSplit.setBorder(null);

        // Bottom Half: Link children + View Child Details
        JPanel bottomCard = UITheme.createCardPanel();
        bottomCard.setLayout(new BorderLayout(0, 8));

        JPanel linkBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        linkBar.setOpaque(false);
        JButton linkBtn = UITheme.primaryButton("Link Student");
        JButton unlinkBtn = UITheme.dangerButton("Unlink");
        linkBtn.setEnabled(SessionManager.isAdmin());
        unlinkBtn.setEnabled(SessionManager.isAdmin());
        linkBar.add(new JLabel("Student:"));
        linkBar.add(studentLinkCombo);
        linkBar.add(new JLabel("Relation:"));
        linkBar.add(relationshipCombo);
        linkBar.add(primaryCheck);
        linkBar.add(linkBtn);
        linkBar.add(unlinkBtn);

        childrenTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        childrenTable.getColumnModel().getColumn(0).setMaxWidth(60);
        childrenTable.getColumnModel().getColumn(1).setMaxWidth(70);

        JTabbedPane childDetailTabs = new JTabbedPane();
        childDetailTabs.addTab("Attendance", UITheme.wrapTable(new JTable(childAttendanceModel)));
        childDetailTabs.addTab("Exam Results", UITheme.wrapTable(new JTable(childExamModel)));
        childDetailTabs.addTab("Fee Payment History", UITheme.wrapTable(new JTable(childFeeModel)));

        JPanel childInspectWrap = new JPanel(new BorderLayout(0, 6));
        childInspectWrap.setOpaque(false);
        childSummaryLabel.setFont(UITheme.FONT_BODY_BOLD);
        childSummaryLabel.setForeground(UITheme.NAVY_PRIMARY);
        childInspectWrap.add(childSummaryLabel, BorderLayout.NORTH);
        childInspectWrap.add(childDetailTabs, BorderLayout.CENTER);

        JSplitPane bottomSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                UITheme.wrapTable(childrenTable), childInspectWrap);
        bottomSplit.setResizeWeight(0.48);
        bottomSplit.setDividerSize(8);
        bottomSplit.setBorder(null);

        bottomCard.add(linkBar, BorderLayout.NORTH);
        bottomCard.add(bottomSplit, BorderLayout.CENTER);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topSplit, bottomCard);
        mainSplit.setResizeWeight(0.48);
        mainSplit.setDividerSize(8);
        mainSplit.setBorder(null);
        add(mainSplit, BorderLayout.CENTER);

        // Listeners
        searchBtn.addActionListener(e -> loadParents());
        searchField.addActionListener(e -> loadParents());
        newBtn.addActionListener(e -> clearForm());
        saveBtn.addActionListener(e -> saveParent());
        deleteBtn.addActionListener(e -> deleteParent());
        linkBtn.addActionListener(e -> linkStudent());
        unlinkBtn.addActionListener(e -> unlinkStudent());

        parentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onParentSelected();
        });
        childrenTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onChildSelected();
        });
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.32;
        panel.add(UITheme.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.68;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        loadParents();
        studentLinkCombo.removeAllItems();
        for (Student s : studentService.searchStudents(null, null, null, "Active")) {
            studentLinkCombo.addItem(s);
        }
    }

    private void loadParents() {
        List<Parent> list = parentService.searchParents(searchField.getText());
        parentModel.setRowCount(0);
        for (Parent p : list) {
            parentModel.addRow(new Object[]{
                    p.getParentId(), p.getFullName(), p.getPhone(),
                    p.getAlternatePhone() != null ? p.getAlternatePhone() : "-",
                    p.getEmail() != null ? p.getEmail() : "-",
                    p.getOccupation() != null ? p.getOccupation() : "-",
                    p.getLinkedStudentsCount()
            });
        }
    }

    private void onParentSelected() {
        int row = parentTable.getSelectedRow();
        if (row < 0) return;
        selectedParentId = (int) parentModel.getValueAt(row, 0);
        nameField.setText(String.valueOf(parentModel.getValueAt(row, 1)));
        phoneField.setText(String.valueOf(parentModel.getValueAt(row, 2)));
        String alt = String.valueOf(parentModel.getValueAt(row, 3));
        altPhoneField.setText("-".equals(alt) ? "" : alt);
        String em = String.valueOf(parentModel.getValueAt(row, 4));
        emailField.setText("-".equals(em) ? "" : em);
        String occ = String.valueOf(parentModel.getValueAt(row, 5));
        occupationField.setText("-".equals(occ) ? "" : occ);
        parentService.searchParents(phoneField.getText()).stream()
                .filter(p -> p.getParentId() == selectedParentId)
                .findFirst()
                .ifPresent(p -> addressArea.setText(p.getAddress() != null ? p.getAddress() : ""));

        loadLinkedChildren();
    }

    private void loadLinkedChildren() {
        childrenModel.setRowCount(0);
        childAttendanceModel.setRowCount(0);
        childExamModel.setRowCount(0);
        childFeeModel.setRowCount(0);
        childSummaryLabel.setText("Select a linked child to inspect academic records.");
        if (selectedParentId == null) return;

        for (StudentParentLink link : parentService.getLinkedChildren(selectedParentId)) {
            childrenModel.addRow(new Object[]{
                    link.getId(), link.getStudentId(), link.getAdmissionNumber(), link.getStudentName(),
                    link.getClassName() != null ? link.getClassName() : "-",
                    link.getSectionName() != null ? link.getSectionName() : "-",
                    link.getRelationship(), link.isPrimaryContact() ? "Yes" : "No"
            });
        }
    }

    private void onChildSelected() {
        int row = childrenTable.getSelectedRow();
        if (row < 0) return;
        int studentId = (int) childrenModel.getValueAt(row, 1);
        String studentName = String.valueOf(childrenModel.getValueAt(row, 3));
        String cls = String.valueOf(childrenModel.getValueAt(row, 4)) + " - " + childrenModel.getValueAt(row, 5);

        Map<String, Object> attSummary = attendanceService.getStudentSummary(studentId, null, null);
        childSummaryLabel.setText(studentName + " (" + cls + ") | Attendance: "
                + attSummary.getOrDefault("percentage", 0.0) + "% ("
                + attSummary.getOrDefault("present", 0) + "/" + attSummary.getOrDefault("total", 0) + " days)");

        childAttendanceModel.setRowCount(0);
        for (Attendance a : attendanceService.getStudentAttendanceHistory(studentId)) {
            childAttendanceModel.addRow(new Object[]{a.getAttendanceDate(), a.getStatus(), a.getRemarks()});
        }

        childExamModel.setRowCount(0);
        for (ExamResult er : examService.getStudentResults(studentId, null)) {
            childExamModel.addRow(new Object[]{
                    er.getExamName(), er.getSubjectName(), er.getMarksObtained(),
                    er.getMaxMarks(), er.getPercentage() + "%", er.getGrade(),
                    er.isPass() ? "PASS" : "FAIL"
            });
        }

        childFeeModel.setRowCount(0);
        for (FeePayment fp : feeService.searchPayments(null, null, studentId)) {
            childFeeModel.addRow(new Object[]{
                    fp.getReceiptNumber(), fp.getAcademicYearName(),
                    fp.getCategoryName() != null ? fp.getCategoryName() : "General",
                    fp.getAmountPaid(), fp.getPaymentMethod(), fp.getPaymentDate()
            });
        }
    }

    private void clearForm() {
        selectedParentId = null;
        parentTable.clearSelection();
        nameField.setText("");
        phoneField.setText("");
        altPhoneField.setText("");
        emailField.setText("");
        occupationField.setText("");
        addressArea.setText("");
        childrenModel.setRowCount(0);
    }

    private void saveParent() {
        try {
            Parent p = new Parent();
            if (selectedParentId != null) p.setParentId(selectedParentId);
            p.setFullName(nameField.getText());
            p.setPhone(phoneField.getText());
            p.setAlternatePhone(altPhoneField.getText());
            p.setEmail(emailField.getText());
            p.setOccupation(occupationField.getText());
            p.setAddress(addressArea.getText());

            if (selectedParentId == null) {
                parentService.createParent(p);
                UITheme.showSuccess(this, "Parent registered successfully.");
            } else {
                parentService.updateParent(p);
                UITheme.showSuccess(this, "Parent details updated.");
            }
            clearForm();
            loadParents();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteParent() {
        int row = parentTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a parent first.");
            return;
        }
        int id = (int) parentModel.getValueAt(row, 0);
        String name = String.valueOf(parentModel.getValueAt(row, 1));
        if (UITheme.confirmDelete(this, "parent '" + name + "'")) {
            try {
                parentService.deleteParent(id);
                clearForm();
                loadParents();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void linkStudent() {
        if (selectedParentId == null) {
            UITheme.showWarning(this, "Select a parent first before linking a student.");
            return;
        }
        Student st = (Student) studentLinkCombo.getSelectedItem();
        if (st == null) {
            UITheme.showWarning(this, "No active student selected.");
            return;
        }
        try {
            parentService.linkStudentToParent(
                    st.getStudentId(),
                    selectedParentId,
                    (String) relationshipCombo.getSelectedItem(),
                    primaryCheck.isSelected()
            );
            UITheme.showSuccess(this, "Linked " + st.getFullName() + " to parent.");
            loadParents();
            loadLinkedChildren();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void unlinkStudent() {
        int row = childrenTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a linked child row to unlink.");
            return;
        }
        int linkId = (int) childrenModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "this parent-student link")) {
            try {
                parentService.unlinkStudentFromParent(linkId);
                loadParents();
                loadLinkedChildren();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
