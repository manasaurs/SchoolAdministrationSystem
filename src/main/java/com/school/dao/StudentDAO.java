package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Student;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentDAO extends BaseDAO {

    private static final String BASE_SELECT =
            "SELECT s.student_id, s.admission_number, s.first_name, s.last_name, s.gender, " +
            "s.date_of_birth, s.blood_group, s.guardian_name, s.guardian_phone, s.email, " +
            "s.address, s.admission_date, s.current_class_id, c.class_name, " +
            "s.current_section_id, sec.section_name, s.current_academic_year_id, ay.year_name, " +
            "s.previous_school, s.photo_path, s.status " +
            "FROM students s " +
            "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
            "LEFT JOIN sections sec ON s.current_section_id = sec.section_id " +
            "LEFT JOIN academic_years ay ON s.current_academic_year_id = ay.academic_year_id ";

    public String generateNextAdmissionNumber() {
        String prefix = "ADM-" + Year.now().getValue() + "-";
        String sql = "SELECT MAX(CAST(SUBSTRING_INDEX(admission_number, '-', -1) AS UNSIGNED)) AS max_seq " +
                     "FROM students WHERE admission_number LIKE ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, prefix + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    int next = 1;
                    if (rs.next()) {
                        next = rs.getInt("max_seq") + 1;
                    }
                    return String.format("%s%04d", prefix, next);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error generating admission number: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Student> search(String query, Integer classId, Integer sectionId, String status) {
        String sql = BASE_SELECT +
                "WHERE (? IS NULL OR ? = '' OR s.admission_number LIKE ? OR s.first_name LIKE ? OR s.last_name LIKE ? " +
                "OR CONCAT(s.first_name, ' ', s.last_name) LIKE ? OR s.guardian_name LIKE ? OR s.guardian_phone LIKE ?) " +
                "AND (? IS NULL OR s.current_class_id = ?) " +
                "AND (? IS NULL OR s.current_section_id = ?) " +
                "AND (? IS NULL OR ? = '' OR s.status = ?) " +
                "ORDER BY s.student_id DESC";
        List<Student> list = new ArrayList<>();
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
                ps.setString(8, pattern);
                setNullableInt(ps, 9, classId);
                setNullableInt(ps, 10, classId);
                setNullableInt(ps, 11, sectionId);
                setNullableInt(ps, 12, sectionId);
                ps.setString(13, status);
                ps.setString(14, status == null ? "" : status.trim());
                ps.setString(15, status == null ? "" : status.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error searching students: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<Student> findById(int studentId) {
        String sql = BASE_SELECT + "WHERE s.student_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding student: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Student> findRecent(int limit) {
        String sql = BASE_SELECT + "ORDER BY s.created_at DESC, s.student_id DESC LIMIT ?";
        List<Student> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Math.max(1, limit));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading recent students: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(Student s) {
        String sql = "INSERT INTO students (admission_number, first_name, last_name, gender, date_of_birth, " +
                     "blood_group, guardian_name, guardian_phone, email, address, admission_date, " +
                     "current_class_id, current_section_id, current_academic_year_id, previous_school, photo_path, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, s.getAdmissionNumber());
                ps.setString(2, s.getFirstName());
                ps.setString(3, s.getLastName());
                ps.setString(4, s.getGender());
                ps.setDate(5, Date.valueOf(s.getDateOfBirth()));
                ps.setString(6, s.getBloodGroup());
                ps.setString(7, s.getGuardianName());
                ps.setString(8, s.getGuardianPhone());
                ps.setString(9, s.getEmail());
                ps.setString(10, s.getAddress());
                ps.setDate(11, Date.valueOf(s.getAdmissionDate()));
                setNullableInt(ps, 12, s.getCurrentClassId());
                setNullableInt(ps, 13, s.getCurrentSectionId());
                setNullableInt(ps, 14, s.getCurrentAcademicYearId());
                ps.setString(15, s.getPreviousSchool());
                ps.setString(16, s.getPhotoPath());
                ps.setString(17, s.getStatus() != null ? s.getStatus() : "Active");
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                s.setStudentId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating student: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(Student s) {
        String sql = "UPDATE students SET first_name = ?, last_name = ?, gender = ?, date_of_birth = ?, " +
                     "blood_group = ?, guardian_name = ?, guardian_phone = ?, email = ?, address = ?, " +
                     "admission_date = ?, current_class_id = ?, current_section_id = ?, " +
                     "current_academic_year_id = ?, previous_school = ?, photo_path = ?, status = ? " +
                     "WHERE student_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, s.getFirstName());
                ps.setString(2, s.getLastName());
                ps.setString(3, s.getGender());
                ps.setDate(4, Date.valueOf(s.getDateOfBirth()));
                ps.setString(5, s.getBloodGroup());
                ps.setString(6, s.getGuardianName());
                ps.setString(7, s.getGuardianPhone());
                ps.setString(8, s.getEmail());
                ps.setString(9, s.getAddress());
                ps.setDate(10, Date.valueOf(s.getAdmissionDate()));
                setNullableInt(ps, 11, s.getCurrentClassId());
                setNullableInt(ps, 12, s.getCurrentSectionId());
                setNullableInt(ps, 13, s.getCurrentAcademicYearId());
                ps.setString(14, s.getPreviousSchool());
                ps.setString(15, s.getPhotoPath());
                ps.setString(16, s.getStatus() != null ? s.getStatus() : "Active");
                ps.setInt(17, s.getStudentId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating student: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int studentId) {
        String sql = "DELETE FROM students WHERE student_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting student: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setStudentId(rs.getInt("student_id"));
        s.setAdmissionNumber(rs.getString("admission_number"));
        s.setFirstName(rs.getString("first_name"));
        s.setLastName(rs.getString("last_name"));
        s.setGender(rs.getString("gender"));
        s.setDateOfBirth(getLocalDate(rs, "date_of_birth"));
        s.setBloodGroup(rs.getString("blood_group"));
        s.setGuardianName(rs.getString("guardian_name"));
        s.setGuardianPhone(rs.getString("guardian_phone"));
        s.setEmail(rs.getString("email"));
        s.setAddress(rs.getString("address"));
        s.setAdmissionDate(getLocalDate(rs, "admission_date"));
        s.setCurrentClassId(getNullableInt(rs, "current_class_id"));
        s.setClassName(rs.getString("class_name"));
        s.setCurrentSectionId(getNullableInt(rs, "current_section_id"));
        s.setSectionName(rs.getString("section_name"));
        s.setCurrentAcademicYearId(getNullableInt(rs, "current_academic_year_id"));
        s.setAcademicYearName(rs.getString("year_name"));
        s.setPreviousSchool(rs.getString("previous_school"));
        s.setPhotoPath(rs.getString("photo_path"));
        s.setStatus(rs.getString("status"));
        return s;
    }
}
