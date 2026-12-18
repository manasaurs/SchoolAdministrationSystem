package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.FeeCategory;
import com.school.model.FeePayment;
import com.school.model.FeeStructure;
import com.school.model.SchoolClass;
import com.school.model.Student;
import com.school.service.AcademicService;
import com.school.service.FeeService;
import com.school.service.ReportService;
import com.school.service.StudentService;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.JButton;
import javax.swing.JCheckBox;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Fee Management Module: Fee Categories, Class Fee Structures, Fee Collection,
 * Partial Payments, Over-Balance Guard, Authorized Adjustments, Pending Fees, and PDF Receipts.
 */
public class FeePanel extends JPanel implements RefreshablePanel {

    private final FeeService feeService = new FeeService();
    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();
    private final ReportService reportService = new ReportService();

    // Collect Payment Tab
    private final JComboBox<Student> payStudentCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> payYearCombo = new JComboBox<>();
    private final JComboBox<Object> payCategoryCombo = new JComboBox<>();
    private final JLabel totalFeeLbl = new JLabel("0.00");
    private final JLabel paidFeeLbl = new JLabel("0.00");
    private final JLabel balanceLbl = new JLabel("0.00");
    private final JTextField amountField = new JTextField(12);
    private final JTextField adjustmentField = new JTextField("0.00", 12);
    private final JCheckBox authorizedAdjCheck = new JCheckBox("Authorized Adjustment (allows override)");
    private final JComboBox<String> methodCombo = new JComboBox<>(
            new String[]{"Cash", "UPI", "Bank Transfer", "Card"});
    private final JDateChooser payDateChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JTextField refField = new JTextField(14);
    private final JTextField remarksField = new JTextField(14);

    private final JTextField txSearchField = new JTextField(16);
    private final JComboBox<String> txMethodFilter = new JComboBox<>(
            new String[]{"All", "Cash", "UPI", "Bank Transfer", "Card"});
    private final DefaultTableModel txModel = new DefaultTableModel(
            new String[]{"ID", "Receipt #", "Student", "Class", "Category", "Paid", "Adj.", "Method", "Date", "Reference"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable txTable = new JTable(txModel);

    // Pending Fees Tab
    private final JComboBox<AcademicYear> pendingYearCombo = new JComboBox<>();
    private final JComboBox<Object> pendingClassCombo = new JComboBox<>();
    private final DefaultTableModel pendingModel = new DefaultTableModel(
            new String[]{"Adm. No", "Student Name", "Class", "Section", "Guardian Phone", "Total Fee", "Paid", "Balance"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    // Structures & Categories Tab
    private final JTextField newCatNameField = new JTextField(14);
    private final JTextField newCatDescField = new JTextField(18);
    private final DefaultTableModel catModel = new DefaultTableModel(
            new String[]{"ID", "Category Name", "Description", "Active"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JComboBox<SchoolClass> structClassCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> structYearCombo = new JComboBox<>();
    private final JComboBox<FeeCategory> structCatCombo = new JComboBox<>();
    private final JTextField structAmountField = new JTextField("10000.00", 10);
    private final JComboBox<String> structFreqCombo = new JComboBox<>(
            new String[]{"Annual", "Term", "Monthly", "One-Time"});
    private final DefaultTableModel structModel = new DefaultTableModel(
            new String[]{"ID", "Class", "Academic Year", "Category", "Amount", "Frequency"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable structTable = new JTable(structModel);

    public FeePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Fee Management & Financial Operations"), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Collect Fees & Receipts", buildCollectionTab());
        tabs.addTab("Pending Fees", buildPendingTab());
        tabs.addTab("Fee Structures & Categories", buildStructuresTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildCollectionTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UITheme.BG_LIGHT_GREY);

        // Left: Payment Form
        JPanel formCard = UITheme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 8));
        JLabel fTitle = new JLabel("Record Fee Payment");
        fTitle.setFont(UITheme.FONT_SUBTITLE);
        fTitle.setForeground(UITheme.NAVY_PRIMARY);
        formCard.add(fTitle, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        totalFeeLbl.setFont(UITheme.FONT_BODY_BOLD);
        paidFeeLbl.setFont(UITheme.FONT_BODY_BOLD);
        paidFeeLbl.setForeground(UITheme.SUCCESS);
        balanceLbl.setFont(UITheme.FONT_SUBTITLE);
        balanceLbl.setForeground(UITheme.DANGER);

        int r = 0;
        addRow(grid, gbc, r++, "Student *:", payStudentCombo);
        addRow(grid, gbc, r++, "Academic Year *:", payYearCombo);
        addRow(grid, gbc, r++, "Total Applicable Fee:", totalFeeLbl);
        addRow(grid, gbc, r++, "Total Settled:", paidFeeLbl);
        addRow(grid, gbc, r++, "Remaining Balance:", balanceLbl);
        addRow(grid, gbc, r++, "Fee Category:", payCategoryCombo);
        addRow(grid, gbc, r++, "Amount Paid *:", amountField);
        addRow(grid, gbc, r++, "Adjustment:", adjustmentField);
        gbc.gridx = 0;
        gbc.gridy = r++;
        gbc.gridwidth = 2;
        grid.add(authorizedAdjCheck, gbc);
        gbc.gridwidth = 1;
        addRow(grid, gbc, r++, "Payment Method *:", methodCombo);
        addRow(grid, gbc, r++, "Payment Date *:", payDateChooser);
        addRow(grid, gbc, r++, "Transaction Ref:", refField);
        addRow(grid, gbc, r++, "Remarks:", remarksField);

        JButton recordBtn = UITheme.successButton("Record Payment & Generate Receipt");
        formCard.add(grid, BorderLayout.CENTER);
        formCard.add(recordBtn, BorderLayout.SOUTH);

        // Right: Transactions Table + Search + Receipt PDF
        JPanel txCard = UITheme.createCardPanel();
        txCard.setLayout(new BorderLayout(0, 8));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        UITheme.setEmptyPlaceholder(txSearchField, "Receipt #, student, ref...");
        JButton searchBtn = UITheme.primaryButton("Search");
        JButton receiptBtn = UITheme.accentButton("Export Receipt PDF");
        searchBar.add(txSearchField);
        searchBar.add(txMethodFilter);
        searchBar.add(searchBtn);
        searchBar.add(receiptBtn);

        txTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        txTable.getColumnModel().getColumn(0).setMaxWidth(45);
        txCard.add(searchBar, BorderLayout.NORTH);
        txCard.add(UITheme.wrapTable(txTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formCard, txCard);
        split.setResizeWeight(0.38);
        split.setDividerSize(8);
        split.setBorder(null);
        panel.add(split, BorderLayout.CENTER);

        payStudentCombo.addActionListener(e -> updateBalanceDisplay());
        payYearCombo.addActionListener(e -> updateBalanceDisplay());
        recordBtn.addActionListener(e -> recordPayment());
        searchBtn.addActionListener(e -> loadTransactions());
        txSearchField.addActionListener(e -> loadTransactions());
        receiptBtn.addActionListener(e -> exportSelectedReceipt());
        return panel;
    }

    private JPanel buildPendingTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton loadBtn = UITheme.primaryButton("Calculate Pending Fees");
        bar.add(new JLabel("Academic Year:"));
        bar.add(pendingYearCombo);
        bar.add(new JLabel("Class:"));
        bar.add(pendingClassCombo);
        bar.add(loadBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        card.add(UITheme.wrapTable(new JTable(pendingModel)), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);
        loadBtn.addActionListener(e -> loadPendingFees());
        return p;
    }

    private JPanel buildStructuresTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        // Top: Categories
        JPanel catCard = UITheme.createCardPanel();
        catCard.setLayout(new BorderLayout(0, 8));
        JPanel catBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        catBar.setOpaque(false);
        JButton addCatBtn = UITheme.primaryButton("Add Category");
        catBar.add(new JLabel("Category Name:"));
        catBar.add(newCatNameField);
        catBar.add(new JLabel("Description:"));
        catBar.add(newCatDescField);
        catBar.add(addCatBtn);
        catCard.add(catBar, BorderLayout.NORTH);
        catCard.add(UITheme.wrapTable(new JTable(catModel)), BorderLayout.CENTER);

        // Bottom: Structures
        JPanel structCard = UITheme.createCardPanel();
        structCard.setLayout(new BorderLayout(0, 8));
        JPanel structBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        structBar.setOpaque(false);
        JButton saveStructBtn = UITheme.primaryButton("Save Fee Structure");
        JButton delStructBtn = UITheme.dangerButton("Delete Selected");
        structBar.add(new JLabel("Class:"));
        structBar.add(structClassCombo);
        structBar.add(new JLabel("Year:"));
        structBar.add(structYearCombo);
        structBar.add(new JLabel("Category:"));
        structBar.add(structCatCombo);
        structBar.add(new JLabel("Amount:"));
        structBar.add(structAmountField);
        structBar.add(new JLabel("Frequency:"));
        structBar.add(structFreqCombo);
        structBar.add(saveStructBtn);
        structBar.add(delStructBtn);
        structTable.getColumnModel().getColumn(0).setMaxWidth(50);
        structCard.add(structBar, BorderLayout.NORTH);
        structCard.add(UITheme.wrapTable(structTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, catCard, structCard);
        split.setResizeWeight(0.36);
        split.setDividerSize(8);
        split.setBorder(null);
        p.add(split, BorderLayout.CENTER);

        addCatBtn.addActionListener(e -> {
            try {
                FeeCategory fc = new FeeCategory();
                fc.setCategoryName(newCatNameField.getText());
                fc.setDescription(newCatDescField.getText());
                fc.setActive(true);
                feeService.createCategory(fc);
                newCatNameField.setText("");
                newCatDescField.setText("");
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        saveStructBtn.addActionListener(e -> {
            try {
                SchoolClass sc = (SchoolClass) structClassCombo.getSelectedItem();
                AcademicYear ay = (AcademicYear) structYearCombo.getSelectedItem();
                FeeCategory fc = (FeeCategory) structCatCombo.getSelectedItem();
                if (sc == null || ay == null || fc == null) return;
                FeeStructure fs = new FeeStructure();
                fs.setClassId(sc.getClassId());
                fs.setAcademicYearId(ay.getAcademicYearId());
                fs.setCategoryId(fc.getCategoryId());
                fs.setAmount(new BigDecimal(structAmountField.getText().trim()));
                fs.setFrequency((String) structFreqCombo.getSelectedItem());
                feeService.saveFeeStructure(fs);
                UITheme.showSuccess(this, "Fee structure saved.");
                loadStructures();
                updateBalanceDisplay();
            } catch (NumberFormatException nfe) {
                UITheme.showError(this, "Enter a valid numeric fee amount.");
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        delStructBtn.addActionListener(e -> {
            int row = structTable.getSelectedRow();
            if (row < 0) return;
            int id = (int) structModel.getValueAt(row, 0);
            if (UITheme.confirmDelete(this, "this fee structure entry")) {
                feeService.deleteFeeStructure(id);
                loadStructures();
                updateBalanceDisplay();
            }
        });

        return p;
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
        payStudentCombo.removeAllItems();
        for (Student s : studentService.searchStudents(null, null, null, "Active")) {
            payStudentCombo.addItem(s);
        }

        List<AcademicYear> years = academicService.getAllAcademicYears();
        payYearCombo.removeAllItems();
        pendingYearCombo.removeAllItems();
        structYearCombo.removeAllItems();
        for (AcademicYear y : years) {
            payYearCombo.addItem(y);
            pendingYearCombo.addItem(y);
            structYearCombo.addItem(y);
            if (y.isCurrent()) {
                payYearCombo.setSelectedItem(y);
                pendingYearCombo.setSelectedItem(y);
                structYearCombo.setSelectedItem(y);
            }
        }

        List<SchoolClass> classes = academicService.getAllClasses();
        pendingClassCombo.removeAllItems();
        pendingClassCombo.addItem("All Classes");
        structClassCombo.removeAllItems();
        for (SchoolClass c : classes) {
            pendingClassCombo.addItem(c);
            structClassCombo.addItem(c);
        }

        List<FeeCategory> categories = feeService.getCategories();
        payCategoryCombo.removeAllItems();
        payCategoryCombo.addItem("General / Combined Fee");
        structCatCombo.removeAllItems();
        catModel.setRowCount(0);
        for (FeeCategory fc : categories) {
            payCategoryCombo.addItem(fc);
            structCatCombo.addItem(fc);
            catModel.addRow(new Object[]{fc.getCategoryId(), fc.getCategoryName(), fc.getDescription(), fc.isActive() ? "Yes" : "No"});
        }

        updateBalanceDisplay();
        loadTransactions();
        loadStructures();
        loadPendingFees();
    }

    private void updateBalanceDisplay() {
        Student st = (Student) payStudentCombo.getSelectedItem();
        AcademicYear ay = (AcademicYear) payYearCombo.getSelectedItem();
        if (st == null || ay == null) {
            totalFeeLbl.setText("0.00");
            paidFeeLbl.setText("0.00");
            balanceLbl.setText("0.00");
            return;
        }
        FeeService.FeeBalance bal = feeService.getStudentBalance(st.getStudentId(), ay.getAcademicYearId());
        totalFeeLbl.setText(String.format("%.2f", bal.totalFee()));
        paidFeeLbl.setText(String.format("%.2f", bal.amountPaid()));
        balanceLbl.setText(String.format("%.2f", bal.remainingBalance()));
    }

    private void recordPayment() {
        try {
            Student st = (Student) payStudentCombo.getSelectedItem();
            AcademicYear ay = (AcademicYear) payYearCombo.getSelectedItem();
            if (st == null || ay == null) {
                UITheme.showWarning(this, "Select a student and academic year.");
                return;
            }
            FeePayment fp = new FeePayment();
            fp.setStudentId(st.getStudentId());
            fp.setAcademicYearId(ay.getAcademicYearId());
            if (payCategoryCombo.getSelectedItem() instanceof FeeCategory fc) {
                fp.setCategoryId(fc.getCategoryId());
            }
            String amtText = amountField.getText().trim();
            fp.setAmountPaid(amtText.isEmpty() ? BigDecimal.ZERO : new BigDecimal(amtText));
            String adjText = adjustmentField.getText().trim();
            fp.setAdjustmentAmount(adjText.isEmpty() ? BigDecimal.ZERO : new BigDecimal(adjText));
            fp.setAuthorizedAdjustment(authorizedAdjCheck.isSelected());
            fp.setPaymentMethod((String) methodCombo.getSelectedItem());
            fp.setPaymentDate(DatePickerUtil.getLocalDate(payDateChooser));
            fp.setTransactionReference(refField.getText());
            fp.setRemarks(remarksField.getText());

            FeePayment saved = feeService.recordPayment(fp);
            UITheme.showSuccess(this, "Payment recorded! Receipt #: " + saved.getReceiptNumber());
            amountField.setText("");
            adjustmentField.setText("0.00");
            authorizedAdjCheck.setSelected(false);
            refField.setText("");
            remarksField.setText("");
            updateBalanceDisplay();
            loadTransactions();
            loadPendingFees();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Amount and Adjustment must be valid decimal numbers.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void loadTransactions() {
        String method = (String) txMethodFilter.getSelectedItem();
        if ("All".equals(method)) method = null;
        txModel.setRowCount(0);
        for (FeePayment fp : feeService.searchPayments(txSearchField.getText(), method, null)) {
            txModel.addRow(new Object[]{
                    fp.getPaymentId(), fp.getReceiptNumber(), fp.getStudentName(),
                    fp.getClassName() != null ? fp.getClassName() : "-",
                    fp.getCategoryName() != null ? fp.getCategoryName() : "General",
                    fp.getAmountPaid(), fp.getAdjustmentAmount(), fp.getPaymentMethod(),
                    fp.getPaymentDate(), fp.getTransactionReference()
            });
        }
    }

    private void exportSelectedReceipt() {
        int row = txTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a transaction row to generate a receipt PDF.");
            return;
        }
        int paymentId = (int) txModel.getValueAt(row, 0);
        FeePayment fp = feeService.getPaymentById(paymentId).orElse(null);
        if (fp == null) return;

        FeeService.FeeBalance bal = feeService.getStudentBalance(fp.getStudentId(), fp.getAcademicYearId());
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(fp.getReceiptNumber() + ".pdf"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                reportService.generateFeeReceiptPdf(
                        fc.getSelectedFile(), fp, bal.totalFee(), bal.amountPaid(), bal.remainingBalance());
                UITheme.showSuccess(this, "Receipt PDF exported to " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void loadPendingFees() {
        AcademicYear ay = (AcademicYear) pendingYearCombo.getSelectedItem();
        if (ay == null) return;
        Integer classId = pendingClassCombo.getSelectedItem() instanceof SchoolClass sc ? sc.getClassId() : null;
        pendingModel.setRowCount(0);
        for (Map<String, Object> row : feeService.getPendingFeesSummary(ay.getAcademicYearId(), classId)) {
            pendingModel.addRow(new Object[]{
                    row.get("admissionNumber"), row.get("studentName"),
                    row.get("className"), row.get("sectionName"), row.get("guardianPhone"),
                    row.get("totalFee"), row.get("totalPaid"), row.get("balance")
            });
        }
    }

    private void loadStructures() {
        structModel.setRowCount(0);
        for (FeeStructure fs : feeService.getFeeStructures(null, null)) {
            structModel.addRow(new Object[]{
                    fs.getStructureId(), fs.getClassName(), fs.getAcademicYearName(),
                    fs.getCategoryName(), fs.getAmount(), fs.getFrequency()
            });
        }
    }
}
