package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Attendance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AttendanceDAO extends BaseDAO {

    public Optional<Attendance> findByStudentAndDate(int studentId, LocalDate date) {
        String sql = "SELECT a.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, u.full_name AS marked_by_name " +
                     "FROM attendance a " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "JOIN classes c ON a.class_id = c.class_id " +
                     "JOIN sections sec ON a.section_id = sec.section_id " +
                     "LEFT JOIN users u ON a.marked_by = u.user_id " +
                     "WHERE a.student_id = ? AND a.attendance_date = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                ps.setDate(2, Date.valueOf(date));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding attendance record: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Attendance> findClassRegister(int classId, int sectionId, LocalDate date) {
        String sql = "SELECT a.attendance_id, s.student_id, s.admission_number, " +
                     "CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "s.current_class_id AS class_id, c.class_name, " +
                     "s.current_section_id AS section_id, sec.section_name, " +
                     "COALESCE(a.academic_year_id, s.current_academic_year_id) AS academic_year_id, " +
                     "? AS attendance_date, COALESCE(a.status, 'Present') AS status, " +
                     "a.remarks, a.marked_by, u.full_name AS marked_by_name, a.updated_by " +
                     "FROM students s " +
                     "JOIN classes c ON s.current_class_id = c.class_id " +
                     "JOIN sections sec ON s.current_section_id = sec.section_id " +
                     "LEFT JOIN attendance a ON a.student_id = s.student_id AND a.attendance_date = ? " +
                     "LEFT JOIN users u ON a.marked_by = u.user_id " +
                     "WHERE s.current_class_id = ? AND s.current_section_id = ? AND s.status = 'Active' " +
                     "ORDER BY s.first_name, s.last_name";
        List<Attendance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                Date sqlDate = Date.valueOf(date);
                ps.setDate(1, sqlDate);
                ps.setDate(2, sqlDate);
                ps.setInt(3, classId);
                ps.setInt(4, sectionId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Attendance a = new Attendance();
                        a.setAttendanceId(rs.getInt("attendance_id"));
                        a.setStudentId(rs.getInt("student_id"));
                        a.setAdmissionNumber(rs.getString("admission_number"));
                        a.setStudentName(rs.getString("student_name"));
                        a.setClassId(rs.getInt("class_id"));
                        a.setClassName(rs.getString("class_name"));
                        a.setSectionId(rs.getInt("section_id"));
                        a.setSectionName(rs.getString("section_name"));
                        a.setAcademicYearId(rs.getInt("academic_year_id"));
                        a.setAttendanceDate(date);
                        a.setStatus(rs.getString("status"));
                        a.setRemarks(rs.getString("remarks"));
                        a.setMarkedBy(getNullableInt(rs, "marked_by"));
                        a.setMarkedByName(rs.getString("marked_by_name"));
                        a.setUpdatedBy(getNullableInt(rs, "updated_by"));
                        list.add(a);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading class attendance register: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int insert(Attendance a) {
        String sql = "INSERT INTO attendance (student_id, class_id, section_id, academic_year_id, " +
                     "attendance_date, status, remarks, marked_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setInt(1, a.getStudentId());
                ps.setInt(2, a.getClassId());
                ps.setInt(3, a.getSectionId());
                ps.setInt(4, a.getAcademicYearId());
                ps.setDate(5, Date.valueOf(a.getAttendanceDate()));
                ps.setString(6, a.getStatus());
                ps.setString(7, a.getRemarks());
                setNullableInt(ps, 8, a.getMarkedBy());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                a.setAttendanceId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting attendance: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(Attendance a) {
        String sql = "UPDATE attendance SET status = ?, remarks = ?, updated_by = ? WHERE attendance_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, a.getStatus());
                ps.setString(2, a.getRemarks());
                setNullableInt(ps, 3, a.getUpdatedBy());
                ps.setInt(4, a.getAttendanceId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating attendance: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Attendance> searchHistory(Integer classId, Integer sectionId, LocalDate fromDate,
                                          LocalDate toDate, String studentSearch) {
        String sql = "SELECT a.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, u.full_name AS marked_by_name " +
                     "FROM attendance a " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "JOIN classes c ON a.class_id = c.class_id " +
                     "JOIN sections sec ON a.section_id = sec.section_id " +
                     "LEFT JOIN users u ON a.marked_by = u.user_id " +
                     "WHERE (? IS NULL OR a.class_id = ?) " +
                     "AND (? IS NULL OR a.section_id = ?) " +
                     "AND (? IS NULL OR a.attendance_date >= ?) " +
                     "AND (? IS NULL OR a.attendance_date <= ?) " +
                     "AND (? IS NULL OR ? = '' OR s.admission_number LIKE ? OR CONCAT(s.first_name, ' ', s.last_name) LIKE ?) " +
                     "ORDER BY a.attendance_date DESC, c.display_order, s.first_name";
        List<Attendance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String trimmed = studentSearch == null ? "" : studentSearch.trim();
                String pattern = "%" + trimmed + "%";
                setNullableInt(ps, 1, classId);
                setNullableInt(ps, 2, classId);
                setNullableInt(ps, 3, sectionId);
                setNullableInt(ps, 4, sectionId);
                setNullableDate(ps, 5, fromDate);
                setNullableDate(ps, 6, fromDate);
                setNullableDate(ps, 7, toDate);
                setNullableDate(ps, 8, toDate);
                ps.setString(9, studentSearch);
                ps.setString(10, trimmed);
                ps.setString(11, pattern);
                ps.setString(12, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading attendance history: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Attendance> findByStudentId(int studentId) {
        String sql = "SELECT a.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, u.full_name AS marked_by_name " +
                     "FROM attendance a " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "JOIN classes c ON a.class_id = c.class_id " +
                     "JOIN sections sec ON a.section_id = sec.section_id " +
                     "LEFT JOIN users u ON a.marked_by = u.user_id " +
                     "WHERE a.student_id = ? ORDER BY a.attendance_date DESC";
        List<Attendance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading student attendance: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Map<String, Object> getStudentSummary(int studentId, LocalDate fromDate, LocalDate toDate) {
        String sql = "SELECT COUNT(*) AS total_days, " +
                     "SUM(CASE WHEN status = 'Present' THEN 1 ELSE 0 END) AS present_days, " +
                     "SUM(CASE WHEN status = 'Absent' THEN 1 ELSE 0 END) AS absent_days, " +
                     "SUM(CASE WHEN status = 'Late' THEN 1 ELSE 0 END) AS late_days, " +
                     "SUM(CASE WHEN status = 'Half-Day' THEN 1 ELSE 0 END) AS half_days " +
                     "FROM attendance WHERE student_id = ? " +
                     "AND (? IS NULL OR attendance_date >= ?) AND (? IS NULL OR attendance_date <= ?)";
        Map<String, Object> summary = new LinkedHashMap<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                setNullableDate(ps, 2, fromDate);
                setNullableDate(ps, 3, fromDate);
                setNullableDate(ps, 4, toDate);
                setNullableDate(ps, 5, toDate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int total = rs.getInt("total_days");
                        int present = rs.getInt("present_days");
                        int absent = rs.getInt("absent_days");
                        int late = rs.getInt("late_days");
                        int half = rs.getInt("half_days");
                        double effective = present + late + (half * 0.5);
                        double pct = total > 0 ? (effective * 100.0 / total) : 0.0;
                        summary.put("total", total);
                        summary.put("present", present);
                        summary.put("absent", absent);
                        summary.put("late", late);
                        summary.put("halfDay", half);
                        summary.put("percentage", Math.round(pct * 100.0) / 100.0);
                    }
                }
            }
            return summary;
        } catch (SQLException e) {
            throw new DataAccessException("Error calculating attendance summary: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Map<String, Object>> getMonthlyAttendanceReport(int year, int month, Integer classId) {
        String sql = "SELECT s.student_id, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, sec.section_name, " +
                     "COUNT(a.attendance_id) AS total_days, " +
                     "SUM(CASE WHEN a.status = 'Present' THEN 1 ELSE 0 END) AS present_days, " +
                     "SUM(CASE WHEN a.status = 'Absent' THEN 1 ELSE 0 END) AS absent_days, " +
                     "SUM(CASE WHEN a.status = 'Late' THEN 1 ELSE 0 END) AS late_days, " +
                     "SUM(CASE WHEN a.status = 'Half-Day' THEN 1 ELSE 0 END) AS half_days " +
                     "FROM students s " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "LEFT JOIN sections sec ON s.current_section_id = sec.section_id " +
                     "LEFT JOIN attendance a ON a.student_id = s.student_id " +
                     "AND YEAR(a.attendance_date) = ? AND MONTH(a.attendance_date) = ? " +
                     "WHERE s.status = 'Active' AND (? IS NULL OR s.current_class_id = ?) " +
                     "GROUP BY s.student_id, s.admission_number, student_name, c.class_name, sec.section_name " +
                     "ORDER BY c.display_order, sec.section_name, s.first_name";
        List<Map<String, Object>> rows = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, year);
                ps.setInt(2, month);
                setNullableInt(ps, 3, classId);
                setNullableInt(ps, 4, classId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int total = rs.getInt("total_days");
                        int present = rs.getInt("present_days");
                        int absent = rs.getInt("absent_days");
                        int late = rs.getInt("late_days");
                        int half = rs.getInt("half_days");
                        double pct = total > 0 ? ((present + late + half * 0.5) * 100.0 / total) : 0.0;
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("admissionNumber", rs.getString("admission_number"));
                        row.put("studentName", rs.getString("student_name"));
                        row.put("className", rs.getString("class_name"));
                        row.put("sectionName", rs.getString("section_name"));
                        row.put("total", total);
                        row.put("present", present);
                        row.put("absent", absent);
                        row.put("late", late);
                        row.put("halfDay", half);
                        row.put("percentage", String.format("%.1f%%", pct));
                        rows.add(row);
                    }
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new DataAccessException("Error generating monthly attendance report: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private Attendance mapRow(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setAttendanceId(rs.getInt("attendance_id"));
        a.setStudentId(rs.getInt("student_id"));
        a.setAdmissionNumber(rs.getString("admission_number"));
        a.setStudentName(rs.getString("student_name"));
        a.setClassId(rs.getInt("class_id"));
        a.setClassName(rs.getString("class_name"));
        a.setSectionId(rs.getInt("section_id"));
        a.setSectionName(rs.getString("section_name"));
        a.setAcademicYearId(rs.getInt("academic_year_id"));
        a.setAttendanceDate(getLocalDate(rs, "attendance_date"));
        a.setStatus(rs.getString("status"));
        a.setRemarks(rs.getString("remarks"));
        a.setMarkedBy(getNullableInt(rs, "marked_by"));
        a.setMarkedByName(rs.getString("marked_by_name"));
        a.setUpdatedBy(getNullableInt(rs, "updated_by"));
        return a;
    }
}
