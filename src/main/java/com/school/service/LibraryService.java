package com.school.service;

import com.school.config.AppConfig;
import com.school.config.DBConnection;
import com.school.dao.LibraryDAO;
import com.school.dao.SystemSettingDAO;
import com.school.model.Book;
import com.school.model.BookIssue;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class LibraryService {

    private final LibraryDAO libraryDAO = new LibraryDAO();
    private final SystemSettingDAO settingDAO = new SystemSettingDAO();
    private final AuditService auditService = new AuditService();

    public List<Book> searchBooks(String query, String category) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return libraryDAO.searchBooks(query, category);
    }

    public int addBook(Book book) {
        SessionManager.requireRole("ADMIN");
        validateBook(book);
        book.setAvailableCopies(book.getTotalCopies());
        int id = libraryDAO.createBook(book);
        auditService.log("ADD_BOOK", "BOOK", String.valueOf(id), "Added book: " + book.getTitle());
        return id;
    }

    public void updateBook(Book book) {
        SessionManager.requireRole("ADMIN");
        validateBook(book);
        if (book.getAvailableCopies() < 0 || book.getAvailableCopies() > book.getTotalCopies()) {
            throw new IllegalArgumentException("Available copies must be between 0 and total copies.");
        }
        libraryDAO.updateBook(book);
        auditService.log("UPDATE_BOOK", "BOOK", String.valueOf(book.getBookId()), "Updated book: " + book.getTitle());
    }

    public void deleteBook(int bookId) {
        SessionManager.requireRole("ADMIN");
        libraryDAO.deleteBook(bookId);
        auditService.log("DELETE_BOOK", "BOOK", String.valueOf(bookId), "Deleted book.");
    }

    public int issueBook(int bookId, Integer studentId, Integer teacherId, LocalDate issueDate, LocalDate dueDate) {
        SessionManager.requireRole("ADMIN");
        if (studentId == null && teacherId == null) {
            throw new IllegalArgumentException("Select either a Student or a Teacher borrower.");
        }
        if (studentId != null && teacherId != null) {
            throw new IllegalArgumentException("A book issue cannot belong to both a student and a teacher.");
        }
        ValidationUtil.requireNonNull(issueDate, "Issue Date");
        ValidationUtil.requireNonNull(dueDate, "Due Date");
        if (dueDate.isBefore(issueDate)) {
            throw new IllegalArgumentException("Due date cannot be before issue date.");
        }

        return DBConnection.executeInTransaction(() -> {
            boolean decremented = libraryDAO.decrementAvailableCopies(bookId);
            if (!decremented) {
                throw new IllegalStateException("No available copies remaining for this book.");
            }
            BookIssue issue = new BookIssue();
            issue.setBookId(bookId);
            issue.setStudentId(studentId);
            issue.setTeacherId(teacherId);
            issue.setIssueDate(issueDate);
            issue.setDueDate(dueDate);
            issue.setFineAmount(BigDecimal.ZERO);
            issue.setIssuedBy(SessionManager.getCurrentUserId());
            int issueId = libraryDAO.createIssue(issue);
            auditService.log("ISSUE_BOOK", "BOOK_ISSUE", String.valueOf(issueId),
                    "Issued bookId=" + bookId + " to " + (studentId != null ? "studentId=" + studentId : "teacherId=" + teacherId));
            return issueId;
        });
    }

    public BigDecimal calculateOverdueFine(LocalDate dueDate, LocalDate returnDate) {
        if (dueDate == null || returnDate == null || !returnDate.isAfter(dueDate)) {
            return BigDecimal.ZERO;
        }
        long overdueDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        double rate = AppConfig.getLibraryFinePerDay();
        try {
            String dbRate = settingDAO.getValue("library.fine_per_day", String.valueOf(rate));
            rate = Double.parseDouble(dbRate);
        } catch (Exception ignored) {
        }
        return BigDecimal.valueOf(overdueDays * rate).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal returnBook(int issueId, LocalDate returnDate) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonNull(returnDate, "Return Date");

        return DBConnection.executeInTransaction(() -> {
            BookIssue issue = libraryDAO.findIssueById(issueId)
                    .orElseThrow(() -> new IllegalArgumentException("Book issue record not found."));
            if ("Returned".equalsIgnoreCase(issue.getStatus())) {
                throw new IllegalStateException("This book has already been returned.");
            }
            BigDecimal fine = calculateOverdueFine(issue.getDueDate(), returnDate);
            libraryDAO.markReturned(issueId, returnDate, fine);
            libraryDAO.incrementAvailableCopies(issue.getBookId());
            auditService.log("RETURN_BOOK", "BOOK_ISSUE", String.valueOf(issueId),
                    "Returned bookId=" + issue.getBookId() + ", fine=" + fine);
            return fine;
        });
    }

    public List<BookIssue> getBookIssues(String statusFilter, String search) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return libraryDAO.findIssues(statusFilter, search);
    }

    private void validateBook(Book b) {
        ValidationUtil.requireNonBlank(b.getTitle(), "Book Title");
        ValidationUtil.requireNonBlank(b.getAuthor(), "Author");
        ValidationUtil.requireNonBlank(b.getCategory(), "Category");
        if (b.getTotalCopies() <= 0) {
            throw new IllegalArgumentException("Total copies must be at least 1.");
        }
        b.setIsbn(ValidationUtil.safeTrim(b.getIsbn()));
        b.setTitle(b.getTitle().trim());
        b.setAuthor(b.getAuthor().trim());
        b.setPublisher(ValidationUtil.safeTrim(b.getPublisher()));
        b.setCategory(b.getCategory().trim());
        b.setShelfLocation(ValidationUtil.safeTrim(b.getShelfLocation()));
    }
}
