package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Book;
import com.school.model.BookIssue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LibraryDAO extends BaseDAO {

    public List<Book> searchBooks(String query, String category) {
        String sql = "SELECT book_id, isbn, title, author, publisher, category, total_copies, available_copies, shelf_location " +
                     "FROM books " +
                     "WHERE (? IS NULL OR ? = '' OR title LIKE ? OR author LIKE ? OR isbn LIKE ? OR publisher LIKE ?) " +
                     "AND (? IS NULL OR ? = '' OR category = ?) " +
                     "ORDER BY title";
        List<Book> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String trimmed = query == null ? "" : query.trim();
                String pattern = "%" + trimmed + "%";
                ps.setString(1, query);
                ps.setString(2, trimmed);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
                ps.setString(5, pattern);
                ps.setString(6, pattern);
                ps.setString(7, category);
                ps.setString(8, category == null ? "" : category.trim());
                ps.setString(9, category == null ? "" : category.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapBook(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error searching books: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<Book> findBookById(int bookId) {
        String sql = "SELECT * FROM books WHERE book_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapBook(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding book: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createBook(Book b) {
        String sql = "INSERT INTO books (isbn, title, author, publisher, category, total_copies, available_copies, shelf_location) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, b.getIsbn());
                ps.setString(2, b.getTitle());
                ps.setString(3, b.getAuthor());
                ps.setString(4, b.getPublisher());
                ps.setString(5, b.getCategory());
                ps.setInt(6, b.getTotalCopies());
                ps.setInt(7, b.getAvailableCopies());
                ps.setString(8, b.getShelfLocation());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                b.setBookId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error adding book: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void updateBook(Book b) {
        String sql = "UPDATE books SET isbn = ?, title = ?, author = ?, publisher = ?, category = ?, " +
                     "total_copies = ?, available_copies = ?, shelf_location = ? WHERE book_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, b.getIsbn());
                ps.setString(2, b.getTitle());
                ps.setString(3, b.getAuthor());
                ps.setString(4, b.getPublisher());
                ps.setString(5, b.getCategory());
                ps.setInt(6, b.getTotalCopies());
                ps.setInt(7, b.getAvailableCopies());
                ps.setString(8, b.getShelfLocation());
                ps.setInt(9, b.getBookId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating book: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteBook(int bookId) {
        String sql = "DELETE FROM books WHERE book_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete book with active or historical issues: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public boolean decrementAvailableCopies(int bookId) {
        String sql = "UPDATE books SET available_copies = available_copies - 1 WHERE book_id = ? AND available_copies > 0";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating available copies: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void incrementAvailableCopies(int bookId) {
        String sql = "UPDATE books SET available_copies = LEAST(total_copies, available_copies + 1) WHERE book_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error restoring available copies: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createIssue(BookIssue issue) {
        String sql = "INSERT INTO book_issues (book_id, student_id, teacher_id, issue_date, due_date, fine_amount, status, issued_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setInt(1, issue.getBookId());
                setNullableInt(ps, 2, issue.getStudentId());
                setNullableInt(ps, 3, issue.getTeacherId());
                ps.setDate(4, Date.valueOf(issue.getIssueDate()));
                ps.setDate(5, Date.valueOf(issue.getDueDate()));
                ps.setBigDecimal(6, issue.getFineAmount() != null ? issue.getFineAmount() : BigDecimal.ZERO);
                ps.setString(7, "Issued");
                setNullableInt(ps, 8, issue.getIssuedBy());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                issue.setIssueId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error issuing book: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<BookIssue> findIssueById(int issueId) {
        String sql = "SELECT bi.*, b.title AS book_title, b.isbn, " +
                     "COALESCE(CONCAT(s.first_name, ' ', s.last_name), t.full_name) AS borrower_name, " +
                     "CASE WHEN bi.student_id IS NOT NULL THEN 'Student' ELSE 'Teacher' END AS borrower_type " +
                     "FROM book_issues bi " +
                     "JOIN books b ON bi.book_id = b.book_id " +
                     "LEFT JOIN students s ON bi.student_id = s.student_id " +
                     "LEFT JOIN teachers t ON bi.teacher_id = t.teacher_id " +
                     "WHERE bi.issue_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, issueId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapIssue(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error loading book issue: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void markReturned(int issueId, LocalDate returnDate, BigDecimal fineAmount) {
        String sql = "UPDATE book_issues SET return_date = ?, fine_amount = ?, status = 'Returned' WHERE issue_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(returnDate));
                ps.setBigDecimal(2, fineAmount);
                ps.setInt(3, issueId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error returning book: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<BookIssue> findIssues(String statusFilter, String search) {
        String sql = "SELECT bi.*, b.title AS book_title, b.isbn, " +
                     "COALESCE(CONCAT(s.first_name, ' ', s.last_name), t.full_name) AS borrower_name, " +
                     "CASE WHEN bi.student_id IS NOT NULL THEN 'Student' ELSE 'Teacher' END AS borrower_type " +
                     "FROM book_issues bi " +
                     "JOIN books b ON bi.book_id = b.book_id " +
                     "LEFT JOIN students s ON bi.student_id = s.student_id " +
                     "LEFT JOIN teachers t ON bi.teacher_id = t.teacher_id " +
                     "WHERE (? IS NULL OR ? = '' OR bi.status = ?) " +
                     "AND (? IS NULL OR ? = '' OR b.title LIKE ? OR b.isbn LIKE ? " +
                     "OR CONCAT(s.first_name, ' ', s.last_name) LIKE ? OR t.full_name LIKE ?) " +
                     "ORDER BY bi.issue_date DESC, bi.issue_id DESC";
        List<BookIssue> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String sFilter = statusFilter == null ? "" : statusFilter.trim();
                String trimmed = search == null ? "" : search.trim();
                String pattern = "%" + trimmed + "%";
                ps.setString(1, statusFilter);
                ps.setString(2, sFilter);
                ps.setString(3, sFilter);
                ps.setString(4, search);
                ps.setString(5, trimmed);
                ps.setString(6, pattern);
                ps.setString(7, pattern);
                ps.setString(8, pattern);
                ps.setString(9, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapIssue(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading book issues: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private Book mapBook(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setBookId(rs.getInt("book_id"));
        b.setIsbn(rs.getString("isbn"));
        b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author"));
        b.setPublisher(rs.getString("publisher"));
        b.setCategory(rs.getString("category"));
        b.setTotalCopies(rs.getInt("total_copies"));
        b.setAvailableCopies(rs.getInt("available_copies"));
        b.setShelfLocation(rs.getString("shelf_location"));
        return b;
    }

    private BookIssue mapIssue(ResultSet rs) throws SQLException {
        BookIssue bi = new BookIssue();
        bi.setIssueId(rs.getInt("issue_id"));
        bi.setBookId(rs.getInt("book_id"));
        bi.setBookTitle(rs.getString("book_title"));
        bi.setIsbn(rs.getString("isbn"));
        bi.setStudentId(getNullableInt(rs, "student_id"));
        bi.setTeacherId(getNullableInt(rs, "teacher_id"));
        bi.setBorrowerName(rs.getString("borrower_name"));
        bi.setBorrowerType(rs.getString("borrower_type"));
        bi.setIssueDate(getLocalDate(rs, "issue_date"));
        bi.setDueDate(getLocalDate(rs, "due_date"));
        bi.setReturnDate(getLocalDate(rs, "return_date"));
        bi.setFineAmount(rs.getBigDecimal("fine_amount"));
        bi.setStatus(rs.getString("status"));
        bi.setIssuedBy(getNullableInt(rs, "issued_by"));
        return bi;
    }
}
