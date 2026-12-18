package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Subject;
import com.school.model.TeacherAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SubjectDAO extends BaseDAO {

    public List<Subject> findAll(String search) {
        String sql = "SELECT subject_id, subject_code, subject_name, subject_type, description " +
                     "FROM subjects " +
                     "WHERE (? IS NULL OR ? = '' OR subject_code LIKE ? OR subject_name LIKE ? OR subject_type LIKE ?) " +
                     "ORDER BY subject_name";
        List<Subject> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String pattern = search == null ? "" : "%" + search.trim() + "%";
                ps.setString(1, search);
                ps.setString(2, search == null ? "" : search.trim());
                ps.setString(3, pattern);
                ps.setString(4, pattern);
                ps.setString(5, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Subject s = new Subject();
                        s.setSubjectId(rs.getInt("subject_id"));
                        s.setSubjectCode(rs.getString("subject_code"));
                        s.setSubjectName(rs.getString("subject_name"));
                        s.setSubjectType(rs.getString("subject_type"));
                        s.setDescription(rs.getString("description"));
                        list.add(s);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading subjects: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(Subject subject) {
        String sql = "INSERT INTO subjects (subject_code, subject_name, subject_type, description) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, subject.getSubjectCode());
                ps.setString(2, subject.getSubjectName());
                ps.setString(3, subject.getSubjectType());
                ps.setString(4, subject.getDescription());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                subject.setSubjectId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating subject: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(Subject subject) {
        String sql = "UPDATE subjects SET subject_code = ?, subject_name = ?, subject_type = ?, description = ? WHERE subject_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, subject.getSubjectCode());
                ps.setString(2, subject.getSubjectName());
                ps.setString(3, subject.getSubjectType());
                ps.setString(4, subject.getDescription());
                ps.setInt(5, subject.getSubjectId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating subject: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int subjectId) {
        String sql = "DELETE FROM subjects WHERE subject_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, subjectId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete subject in use: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<TeacherAssignment> findAssignments(Integer teacherId, Integer classId, Integer academicYearId) {
        String sql = "SELECT ta.assignment_id, ta.teacher_id, t.full_name AS teacher_name, " +
                     "ta.class_id, c.class_name, ta.section_id, sec.section_name, " +
                     "ta.subject_id, sub.subject_code, sub.subject_name, " +
                     "ta.academic_year_id, ay.year_name " +
                     "FROM teacher_assignments ta " +
                     "JOIN teachers t ON ta.teacher_id = t.teacher_id " +
                     "JOIN classes c ON ta.class_id = c.class_id " +
                     "LEFT JOIN sections sec ON ta.section_id = sec.section_id " +
                     "JOIN subjects sub ON ta.subject_id = sub.subject_id " +
                     "JOIN academic_years ay ON ta.academic_year_id = ay.academic_year_id " +
                     "WHERE (? IS NULL OR ta.teacher_id = ?) " +
                     "AND (? IS NULL OR ta.class_id = ?) " +
                     "AND (? IS NULL OR ta.academic_year_id = ?) " +
                     "ORDER BY c.display_order, sec.section_name, sub.subject_name";
        List<TeacherAssignment> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, teacherId);
                setNullableInt(ps, 2, teacherId);
                setNullableInt(ps, 3, classId);
                setNullableInt(ps, 4, classId);
                setNullableInt(ps, 5, academicYearId);
                setNullableInt(ps, 6, academicYearId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        TeacherAssignment ta = new TeacherAssignment();
                        ta.setAssignmentId(rs.getInt("assignment_id"));
                        ta.setTeacherId(rs.getInt("teacher_id"));
                        ta.setTeacherName(rs.getString("teacher_name"));
                        ta.setClassId(rs.getInt("class_id"));
                        ta.setClassName(rs.getString("class_name"));
                        ta.setSectionId(getNullableInt(rs, "section_id"));
                        ta.setSectionName(rs.getString("section_name"));
                        ta.setSubjectId(rs.getInt("subject_id"));
                        ta.setSubjectCode(rs.getString("subject_code"));
                        ta.setSubjectName(rs.getString("subject_name"));
                        ta.setAcademicYearId(rs.getInt("academic_year_id"));
                        ta.setAcademicYearName(rs.getString("year_name"));
                        list.add(ta);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading subject/teacher assignments: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createAssignment(TeacherAssignment ta) {
        String sql = "INSERT INTO teacher_assignments (teacher_id, class_id, section_id, subject_id, academic_year_id) " +
                     "VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setInt(1, ta.getTeacherId());
                ps.setInt(2, ta.getClassId());
                setNullableInt(ps, 3, ta.getSectionId());
                ps.setInt(4, ta.getSubjectId());
                ps.setInt(5, ta.getAcademicYearId());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                ta.setAssignmentId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating teacher/subject assignment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteAssignment(int assignmentId) {
        String sql = "DELETE FROM teacher_assignments WHERE assignment_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, assignmentId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting assignment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
