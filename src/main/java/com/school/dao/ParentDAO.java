package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Parent;
import com.school.model.StudentParentLink;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ParentDAO extends BaseDAO {

    public List<Parent> search(String query) {
        String sql = "SELECT p.parent_id, p.full_name, p.phone, p.alternate_phone, p.email, p.occupation, p.address, " +
                     "(SELECT COUNT(*) FROM student_parents sp WHERE sp.parent_id = p.parent_id) AS child_count " +
                     "FROM parents p " +
                     "WHERE (? IS NULL OR ? = '' OR p.full_name LIKE ? OR p.phone LIKE ? OR p.email LIKE ?) " +
                     "ORDER BY p.parent_id DESC";
        List<Parent> list = new ArrayList<>();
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
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Parent p = new Parent();
                        p.setParentId(rs.getInt("parent_id"));
                        p.setFullName(rs.getString("full_name"));
                        p.setPhone(rs.getString("phone"));
                        p.setAlternatePhone(rs.getString("alternate_phone"));
                        p.setEmail(rs.getString("email"));
                        p.setOccupation(rs.getString("occupation"));
                        p.setAddress(rs.getString("address"));
                        p.setLinkedStudentsCount(rs.getInt("child_count"));
                        list.add(p);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error searching parents: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(Parent p) {
        String sql = "INSERT INTO parents (full_name, phone, alternate_phone, email, occupation, address) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, p.getFullName());
                ps.setString(2, p.getPhone());
                ps.setString(3, p.getAlternatePhone());
                ps.setString(4, p.getEmail());
                ps.setString(5, p.getOccupation());
                ps.setString(6, p.getAddress());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                p.setParentId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating parent: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(Parent p) {
        String sql = "UPDATE parents SET full_name = ?, phone = ?, alternate_phone = ?, email = ?, " +
                     "occupation = ?, address = ? WHERE parent_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, p.getFullName());
                ps.setString(2, p.getPhone());
                ps.setString(3, p.getAlternatePhone());
                ps.setString(4, p.getEmail());
                ps.setString(5, p.getOccupation());
                ps.setString(6, p.getAddress());
                ps.setInt(7, p.getParentId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating parent: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int parentId) {
        String sql = "DELETE FROM parents WHERE parent_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, parentId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting parent: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void linkStudent(int studentId, int parentId, String relationship, boolean primaryContact) {
        String sql = "INSERT INTO student_parents (student_id, parent_id, relationship, is_primary_contact) " +
                     "VALUES (?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE relationship = VALUES(relationship), is_primary_contact = VALUES(is_primary_contact)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                ps.setInt(2, parentId);
                ps.setString(3, relationship);
                ps.setBoolean(4, primaryContact);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error linking student to parent: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void unlinkStudent(int linkId) {
        String sql = "DELETE FROM student_parents WHERE id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, linkId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error unlinking student from parent: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<StudentParentLink> findLinkedChildren(int parentId) {
        String sql = "SELECT sp.id, sp.student_id, s.admission_number, " +
                     "CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, sp.parent_id, p.full_name AS parent_name, " +
                     "sp.relationship, sp.is_primary_contact " +
                     "FROM student_parents sp " +
                     "JOIN students s ON sp.student_id = s.student_id " +
                     "JOIN parents p ON sp.parent_id = p.parent_id " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "LEFT JOIN sections sec ON s.current_section_id = sec.section_id " +
                     "WHERE sp.parent_id = ? ORDER BY s.first_name, s.last_name";
        List<StudentParentLink> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, parentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        StudentParentLink link = new StudentParentLink();
                        link.setId(rs.getInt("id"));
                        link.setStudentId(rs.getInt("student_id"));
                        link.setAdmissionNumber(rs.getString("admission_number"));
                        link.setStudentName(rs.getString("student_name"));
                        link.setClassName(rs.getString("class_name"));
                        link.setSectionName(rs.getString("section_name"));
                        link.setParentId(rs.getInt("parent_id"));
                        link.setParentName(rs.getString("parent_name"));
                        link.setRelationship(rs.getString("relationship"));
                        link.setPrimaryContact(rs.getBoolean("is_primary_contact"));
                        list.add(link);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading linked children: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
