package com.school.view;

import com.school.model.Book;
import com.school.model.BookIssue;
import com.school.model.Student;
import com.school.model.Teacher;
import com.school.service.LibraryService;
import com.school.service.StudentService;
import com.school.service.TeacherService;
import com.school.util.SessionManager;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.JButton;
import javax.swing.JComboBox;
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
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Library Management Module: Book Catalog CRUD, Search, Issue Books,
 * Return Books, and Automatic Overdue Fine Calculation.
 */
public class LibraryPanel extends JPanel implements RefreshablePanel {

    private final LibraryService libraryService = new LibraryService();
    private final StudentService studentService = new StudentService();
    private final TeacherService teacherService = new TeacherService();

    // Books Catalog
    private final JTextField bookSearchField = new JTextField(16);
    private final DefaultTableModel bookModel = new DefaultTableModel(
            new String[]{"ID", "ISBN", "Title", "Author", "Publisher", "Category", "Total", "Available", "Shelf"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable bookTable = new JTable(bookModel);

    private Integer selectedBookId = null;
    private final JTextField isbnField = new JTextField(14);
    private final JTextField titleField = new JTextField(14);
    private final JTextField authorField = new JTextField(14);
    private final JTextField publisherField = new JTextField(14);
    private final JTextField categoryField = new JTextField("Textbook", 14);
    private final JTextField totalCopiesField = new JTextField("5", 6);
    private final JTextField availCopiesField = new JTextField("5", 6);
    private final JTextField shelfField = new JTextField("A1", 8);

    // Issue / Return Tab
    private final JComboBox<Book> issueBookCombo = new JComboBox<>();
    private final JComboBox<String> borrowerTypeCombo = new JComboBox<>(new String[]{"Student", "Teacher"});
    private final JComboBox<Object> borrowerCombo = new JComboBox<>();
    private final JDateChooser issueDateChooser = DatePickerUtil.createDateChooser(LocalDate.now());
    private final JDateChooser dueDateChooser = DatePickerUtil.createDateChooser(LocalDate.now().plusDays(14));

    private final JComboBox<String> issueStatusFilter = new JComboBox<>(new String[]{"All", "Issued", "Returned", "Overdue"});
    private final JTextField issueSearchField = new JTextField(14);
    private final DefaultTableModel issueModel = new DefaultTableModel(
            new String[]{"Issue ID", "Book Title", "ISBN", "Borrower", "Type", "Issue Date", "Due Date", "Return Date", "Fine", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable issueTable = new JTable(issueModel);

    public LibraryPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("Library Management"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Books Catalog", buildBooksTab());
        tabs.addTab("Issue & Return Books", buildIssuesTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildBooksTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        boolean admin = SessionManager.isAdmin();

        JPanel left = UITheme.createCardPanel();
        left.setLayout(new BorderLayout(0, 8));
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        searchBar.setOpaque(false);
        UITheme.setEmptyPlaceholder(bookSearchField, "Search title, author, ISBN...");
        JButton searchBtn = UITheme.primaryButton("Search");
        JButton delBtn = UITheme.dangerButton("Delete Book");
        delBtn.setEnabled(admin);
        searchBar.add(bookSearchField);
        searchBar.add(searchBtn);
        searchBar.add(delBtn);

        bookTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookTable.getColumnModel().getColumn(0).setMaxWidth(45);
        left.add(searchBar, BorderLayout.NORTH);
        left.add(UITheme.wrapTable(bookTable), BorderLayout.CENTER);

        JPanel right = UITheme.createCardPanel();
        right.setLayout(new BorderLayout(0, 8));
        JLabel fTitle = new JLabel("Book Details");
        fTitle.setFont(UITheme.FONT_SUBTITLE);
        fTitle.setForeground(UITheme.NAVY_PRIMARY);
        right.add(fTitle, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(grid, gbc, r++, "ISBN:", isbnField);
        addRow(grid, gbc, r++, "Book Title *:", titleField);
        addRow(grid, gbc, r++, "Author *:", authorField);
        addRow(grid, gbc, r++, "Publisher:", publisherField);
        addRow(grid, gbc, r++, "Category *:", categoryField);
        addRow(grid, gbc, r++, "Total Copies *:", totalCopiesField);
        addRow(grid, gbc, r++, "Available Copies:", availCopiesField);
        addRow(grid, gbc, r++, "Shelf Location:", shelfField);

        JButton clearBtn = UITheme.secondaryButton("New / Clear");
        JButton saveBtn = UITheme.primaryButton("Save Book");
        clearBtn.setEnabled(admin);
        saveBtn.setEnabled(admin);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(clearBtn);
        btns.add(saveBtn);
        right.add(grid, BorderLayout.CENTER);
        right.add(btns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.64);
        split.setDividerSize(8);
        split.setBorder(null);
        p.add(split, BorderLayout.CENTER);

        searchBtn.addActionListener(e -> loadBooks());
        bookSearchField.addActionListener(e -> loadBooks());
        clearBtn.addActionListener(e -> clearBookForm());
        saveBtn.addActionListener(e -> saveBook());
        delBtn.addActionListener(e -> deleteSelectedBook());
        bookTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedBook();
        });
        return p;
    }

    private JPanel buildIssuesTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        boolean admin = SessionManager.isAdmin();

        JPanel issueBar = UITheme.createCardPanel();
        issueBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton issueBtn = UITheme.primaryButton("Issue Book");
        issueBtn.setEnabled(admin);
        issueBar.add(new JLabel("Book:"));
        issueBar.add(issueBookCombo);
        issueBar.add(new JLabel("Borrower Type:"));
        issueBar.add(borrowerTypeCombo);
        issueBar.add(new JLabel("Borrower:"));
        issueBar.add(borrowerCombo);
        issueBar.add(new JLabel("Issue Date:"));
        issueBar.add(issueDateChooser);
        issueBar.add(new JLabel("Due Date:"));
        issueBar.add(dueDateChooser);
        issueBar.add(issueBtn);

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterBar.setOpaque(false);
        UITheme.setEmptyPlaceholder(issueSearchField, "Search book or borrower...");
        JButton searchBtn = UITheme.secondaryButton("Filter");
        JButton returnBtn = UITheme.successButton("Return Selected Book");
        returnBtn.setEnabled(admin);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(issueStatusFilter);
        filterBar.add(issueSearchField);
        filterBar.add(searchBtn);
        filterBar.add(returnBtn);

        issueTable.getColumnModel().getColumn(0).setMaxWidth(65);
        tableCard.add(filterBar, BorderLayout.NORTH);
        tableCard.add(UITheme.wrapTable(issueTable), BorderLayout.CENTER);

        p.add(issueBar, BorderLayout.NORTH);
        p.add(tableCard, BorderLayout.CENTER);

        borrowerTypeCombo.addActionListener(e -> loadBorrowers());
        issueBtn.addActionListener(e -> issueSelectedBook());
        searchBtn.addActionListener(e -> loadIssues());
        returnBtn.addActionListener(e -> returnSelectedBook());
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
        loadBooks();
        loadBorrowers();
        loadIssues();
    }

    private void loadBooks() {
        bookModel.setRowCount(0);
        issueBookCombo.removeAllItems();
        for (Book b : libraryService.searchBooks(bookSearchField.getText(), null)) {
            bookModel.addRow(new Object[]{
                    b.getBookId(), b.getIsbn(), b.getTitle(), b.getAuthor(),
                    b.getPublisher(), b.getCategory(), b.getTotalCopies(),
                    b.getAvailableCopies(), b.getShelfLocation()
            });
            if (b.getAvailableCopies() > 0) {
                issueBookCombo.addItem(b);
            }
        }
    }

    private void loadBorrowers() {
        borrowerCombo.removeAllItems();
        if ("Student".equals(borrowerTypeCombo.getSelectedItem())) {
            for (Student s : studentService.searchStudents(null, null, null, "Active")) {
                borrowerCombo.addItem(s);
            }
        } else {
            for (Teacher t : teacherService.searchTeachers(null, "Active")) {
                borrowerCombo.addItem(t);
            }
        }
    }

    private void loadIssues() {
        String st = (String) issueStatusFilter.getSelectedItem();
        if ("All".equals(st)) st = null;
        issueModel.setRowCount(0);
        for (BookIssue bi : libraryService.getBookIssues(st, issueSearchField.getText())) {
            BigDecimal displayFine = bi.getFineAmount();
            if ("Issued".equalsIgnoreCase(bi.getStatus()) && bi.getDueDate().isBefore(LocalDate.now())) {
                displayFine = libraryService.calculateOverdueFine(bi.getDueDate(), LocalDate.now());
            }
            issueModel.addRow(new Object[]{
                    bi.getIssueId(), bi.getBookTitle(), bi.getIsbn(), bi.getBorrowerName(),
                    bi.getBorrowerType(), bi.getIssueDate(), bi.getDueDate(),
                    bi.getReturnDate() != null ? bi.getReturnDate() : "-",
                    displayFine, bi.getStatus()
            });
        }
    }

    private void loadSelectedBook() {
        int row = bookTable.getSelectedRow();
        if (row < 0) return;
        selectedBookId = (int) bookModel.getValueAt(row, 0);
        isbnField.setText(str(bookModel.getValueAt(row, 1)));
        titleField.setText(str(bookModel.getValueAt(row, 2)));
        authorField.setText(str(bookModel.getValueAt(row, 3)));
        publisherField.setText(str(bookModel.getValueAt(row, 4)));
        categoryField.setText(str(bookModel.getValueAt(row, 5)));
        totalCopiesField.setText(str(bookModel.getValueAt(row, 6)));
        availCopiesField.setText(str(bookModel.getValueAt(row, 7)));
        shelfField.setText(str(bookModel.getValueAt(row, 8)));
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private void clearBookForm() {
        selectedBookId = null;
        bookTable.clearSelection();
        isbnField.setText("");
        titleField.setText("");
        authorField.setText("");
        publisherField.setText("");
        categoryField.setText("Textbook");
        totalCopiesField.setText("5");
        availCopiesField.setText("5");
        shelfField.setText("A1");
    }

    private void saveBook() {
        try {
            Book b = new Book();
            if (selectedBookId != null) b.setBookId(selectedBookId);
            b.setIsbn(isbnField.getText());
            b.setTitle(titleField.getText());
            b.setAuthor(authorField.getText());
            b.setPublisher(publisherField.getText());
            b.setCategory(categoryField.getText());
            b.setTotalCopies(Integer.parseInt(totalCopiesField.getText().trim()));
            b.setAvailableCopies(Integer.parseInt(availCopiesField.getText().trim()));
            b.setShelfLocation(shelfField.getText());
            if (selectedBookId == null) {
                libraryService.addBook(b);
                UITheme.showSuccess(this, "Book added to catalog.");
            } else {
                libraryService.updateBook(b);
                UITheme.showSuccess(this, "Book updated.");
            }
            clearBookForm();
            loadBooks();
        } catch (NumberFormatException nfe) {
            UITheme.showError(this, "Copies must be valid integers.");
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedBook() {
        int row = bookTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) bookModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "book '" + bookModel.getValueAt(row, 2) + "'")) {
            try {
                libraryService.deleteBook(id);
                clearBookForm();
                loadBooks();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void issueSelectedBook() {
        try {
            Book b = (Book) issueBookCombo.getSelectedItem();
            Object borrower = borrowerCombo.getSelectedItem();
            if (b == null || borrower == null) {
                UITheme.showWarning(this, "Select an available book and borrower.");
                return;
            }
            Integer studentId = borrower instanceof Student s ? s.getStudentId() : null;
            Integer teacherId = borrower instanceof Teacher t ? t.getTeacherId() : null;
            libraryService.issueBook(
                    b.getBookId(), studentId, teacherId,
                    DatePickerUtil.getLocalDate(issueDateChooser),
                    DatePickerUtil.getLocalDate(dueDateChooser));
            UITheme.showSuccess(this, "Book issued successfully.");
            loadBooks();
            loadIssues();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void returnSelectedBook() {
        int row = issueTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select an issued book record to return.");
            return;
        }
        int issueId = (int) issueModel.getValueAt(row, 0);
        try {
            BigDecimal fine = libraryService.returnBook(issueId, LocalDate.now());
            UITheme.showSuccess(this, "Book returned. Overdue fine: " + String.format("%.2f", fine));
            loadBooks();
            loadIssues();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }
}
