package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Teacher;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TeacherDAO extends BaseDAO {

    private static final String BASE_SELECT =
            "SELECT t.teacher_id, t.employee_code, t.user_id, t.full_name, t.gender, " +
            "t.date_of_birth, t.phone, t.email, t.address, t.qualification, t.specialization, " +
            "t.joining_date, t.salary, t.employment_status, " +
            "(SELECT GROUP_CONCAT(DISTINCT CONCAT(c.class_name, ':', sub.subject_name) SEPARATOR ', ') " +
            " FROM teacher_assignments ta " +
            " JOIN classes c ON ta.class_id = c.class_id " +
            " JOIN subjects sub ON ta.subject_id = sub.subject_id " +
            " WHERE ta.teacher_id = t.teacher_id) AS assigned_summary " +
            "FROM teachers t ";

    public String generateNextEmployeeCode() {
        String sql = "SELECT MAX(CAST(SUBSTRING_INDEX(employee_code, '-', -1) AS UNSIGNED)) AS max_seq " +
                     "FROM teachers WHERE employee_code LIKE 'TCH-%'";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                int next = 1;
                if (rs.next()) {
                    next = rs.getInt("max_seq") + 1;
                }
                return String.format("TCH-%04d", next);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error generating teacher employee code: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Teacher> search(String query, String status) {
        String sql = BASE_SELECT +
                "WHERE (? IS NULL OR ? = '' OR t.employee_code LIKE ? OR t.full_name LIKE ? " +
                "OR t.phone LIKE ? OR t.email LIKE ? OR t.specialization LIKE ?) " +
                "AND (? IS NULL OR ? = '' OR t.employment_status = ?) " +
                "ORDER BY t.teacher_id DESC";
        List<Teacher> list = new ArrayList<>();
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
                ps.setString(7, pattern);
                ps.setString(8, status);
                ps.setString(9, status == null ? "" : status.trim());
                ps.setString(10, status == null ? "" : status.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error searching teachers: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<Teacher> findById(int teacherId) {
        String sql = BASE_SELECT + "WHERE t.teacher_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, teacherId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding teacher: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<Teacher> findByUserId(int userId) {
        String sql = BASE_SELECT + "WHERE t.user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding teacher by user ID: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(Teacher t) {
        String sql = "INSERT INTO teachers (employee_code, user_id, full_name, gender, date_of_birth, " +
                     "phone, email, address, qualification, specialization, joining_date, salary, employment_status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, t.getEmployeeCode());
                setNullableInt(ps, 2, t.getUserId());
                ps.setString(3, t.getFullName());
                ps.setString(4, t.getGender());
                ps.setDate(5, Date.valueOf(t.getDateOfBirth()));
                ps.setString(6, t.getPhone());
                ps.setString(7, t.getEmail());
                ps.setString(8, t.getAddress());
                ps.setString(9, t.getQualification());
                ps.setString(10, t.getSpecialization());
                ps.setDate(11, Date.valueOf(t.getJoiningDate()));
                ps.setBigDecimal(12, t.getSalary());
                ps.setString(13, t.getEmploymentStatus() != null ? t.getEmploymentStatus() : "Active");
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                t.setTeacherId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating teacher: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(Teacher t) {
        String sql = "UPDATE teachers SET user_id = ?, full_name = ?, gender = ?, date_of_birth = ?, " +
                     "phone = ?, email = ?, address = ?, qualification = ?, specialization = ?, " +
                     "joining_date = ?, salary = ?, employment_status = ? WHERE teacher_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, t.getUserId());
                ps.setString(2, t.getFullName());
                ps.setString(3, t.getGender());
                ps.setDate(4, Date.valueOf(t.getDateOfBirth()));
                ps.setString(5, t.getPhone());
                ps.setString(6, t.getEmail());
                ps.setString(7, t.getAddress());
                ps.setString(8, t.getQualification());
                ps.setString(9, t.getSpecialization());
                ps.setDate(10, Date.valueOf(t.getJoiningDate()));
                ps.setBigDecimal(11, t.getSalary());
                ps.setString(12, t.getEmploymentStatus());
                ps.setInt(13, t.getTeacherId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating teacher: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int teacherId) {
        String sql = "DELETE FROM teachers WHERE teacher_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, teacherId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting teacher: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private Teacher mapRow(ResultSet rs) throws SQLException {
        Teacher t = new Teacher();
        t.setTeacherId(rs.getInt("teacher_id"));
        t.setEmployeeCode(rs.getString("employee_code"));
        t.setUserId(getNullableInt(rs, "user_id"));
        t.setFullName(rs.getString("full_name"));
        t.setGender(rs.getString("gender"));
        t.setDateOfBirth(getLocalDate(rs, "date_of_birth"));
        t.setPhone(rs.getString("phone"));
        t.setEmail(rs.getString("email"));
        t.setAddress(rs.getString("address"));
        t.setQualification(rs.getString("qualification"));
        t.setSpecialization(rs.getString("specialization"));
        t.setJoiningDate(getLocalDate(rs, "joining_date"));
        t.setSalary(rs.getBigDecimal("salary"));
        t.setEmploymentStatus(rs.getString("employment_status"));
        t.setAssignedSummary(rs.getString("assigned_summary"));
        return t;
    }
}
