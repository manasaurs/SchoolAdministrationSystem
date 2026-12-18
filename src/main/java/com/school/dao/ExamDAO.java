package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.ExamResult;
import com.school.model.ExamSubject;
import com.school.model.Examination;
import com.school.model.GradeScale;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExamDAO extends BaseDAO {

    public List<Examination> findAllExams(Integer classId, Integer academicYearId) {
        String sql = "SELECT e.*, c.class_name, ay.year_name " +
                     "FROM examinations e " +
                     "JOIN classes c ON e.class_id = c.class_id " +
                     "JOIN academic_years ay ON e.academic_year_id = ay.academic_year_id " +
                     "WHERE (? IS NULL OR e.class_id = ?) AND (? IS NULL OR e.academic_year_id = ?) " +
                     "ORDER BY e.start_date DESC, e.exam_id DESC";
        List<Examination> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, classId);
                setNullableInt(ps, 2, classId);
                setNullableInt(ps, 3, academicYearId);
                setNullableInt(ps, 4, academicYearId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Examination ex = new Examination();
                        ex.setExamId(rs.getInt("exam_id"));
                        ex.setExamName(rs.getString("exam_name"));
                        ex.setExamType(rs.getString("exam_type"));
                        ex.setAcademicYearId(rs.getInt("academic_year_id"));
                        ex.setAcademicYearName(rs.getString("year_name"));
                        ex.setClassId(rs.getInt("class_id"));
                        ex.setClassName(rs.getString("class_name"));
                        ex.setStartDate(getLocalDate(rs, "start_date"));
                        ex.setEndDate(getLocalDate(rs, "end_date"));
                        ex.setDescription(rs.getString("description"));
                        list.add(ex);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading examinations: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createExam(Examination ex) {
        String sql = "INSERT INTO examinations (exam_name, exam_type, academic_year_id, class_id, start_date, end_date, description) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, ex.getExamName());
                ps.setString(2, ex.getExamType());
                ps.setInt(3, ex.getAcademicYearId());
                ps.setInt(4, ex.getClassId());
                ps.setDate(5, Date.valueOf(ex.getStartDate()));
                ps.setDate(6, Date.valueOf(ex.getEndDate()));
                ps.setString(7, ex.getDescription());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                ex.setExamId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating examination: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteExam(int examId) {
        String sql = "DELETE FROM examinations WHERE exam_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, examId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting examination: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<ExamSubject> findExamSubjects(int examId) {
        String sql = "SELECT es.exam_subject_id, es.exam_id, e.exam_name, es.subject_id, sub.subject_code, " +
                     "sub.subject_name, es.exam_date, es.max_marks, es.pass_marks " +
                     "FROM exam_subjects es " +
                     "JOIN examinations e ON es.exam_id = e.exam_id " +
                     "JOIN subjects sub ON es.subject_id = sub.subject_id " +
                     "WHERE es.exam_id = ? ORDER BY es.exam_date, sub.subject_name";
        List<ExamSubject> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ExamSubject es = new ExamSubject();
                        es.setExamSubjectId(rs.getInt("exam_subject_id"));
                        es.setExamId(rs.getInt("exam_id"));
                        es.setExamName(rs.getString("exam_name"));
                        es.setSubjectId(rs.getInt("subject_id"));
                        es.setSubjectCode(rs.getString("subject_code"));
                        es.setSubjectName(rs.getString("subject_name"));
                        es.setExamDate(getLocalDate(rs, "exam_date"));
                        es.setMaxMarks(rs.getBigDecimal("max_marks"));
                        es.setPassMarks(rs.getBigDecimal("pass_marks"));
                        list.add(es);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading exam subjects: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<ExamSubject> findExamSubjectById(int examSubjectId) {
        String sql = "SELECT es.exam_subject_id, es.exam_id, e.exam_name, es.subject_id, sub.subject_code, " +
                     "sub.subject_name, es.exam_date, es.max_marks, es.pass_marks " +
                     "FROM exam_subjects es " +
                     "JOIN examinations e ON es.exam_id = e.exam_id " +
                     "JOIN subjects sub ON es.subject_id = sub.subject_id " +
                     "WHERE es.exam_subject_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, examSubjectId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ExamSubject es = new ExamSubject();
                        es.setExamSubjectId(rs.getInt("exam_subject_id"));
                        es.setExamId(rs.getInt("exam_id"));
                        es.setExamName(rs.getString("exam_name"));
                        es.setSubjectId(rs.getInt("subject_id"));
                        es.setSubjectCode(rs.getString("subject_code"));
                        es.setSubjectName(rs.getString("subject_name"));
                        es.setExamDate(getLocalDate(rs, "exam_date"));
                        es.setMaxMarks(rs.getBigDecimal("max_marks"));
                        es.setPassMarks(rs.getBigDecimal("pass_marks"));
                        return Optional.of(es);
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding exam subject: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertExamSubject(ExamSubject es) {
        String sql = "INSERT INTO exam_subjects (exam_id, subject_id, exam_date, max_marks, pass_marks) " +
                     "VALUES (?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE exam_date = VALUES(exam_date), max_marks = VALUES(max_marks), pass_marks = VALUES(pass_marks)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, es.getExamId());
                ps.setInt(2, es.getSubjectId());
                setNullableDate(ps, 3, es.getExamDate());
                ps.setBigDecimal(4, es.getMaxMarks());
                ps.setBigDecimal(5, es.getPassMarks());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving exam subject: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertResult(ExamResult er) {
        String sql = "INSERT INTO exam_results (exam_subject_id, student_id, marks_obtained, grade, is_pass, remarks, entered_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE marks_obtained = VALUES(marks_obtained), grade = VALUES(grade), " +
                     "is_pass = VALUES(is_pass), remarks = VALUES(remarks), entered_by = VALUES(entered_by)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, er.getExamSubjectId());
                ps.setInt(2, er.getStudentId());
                ps.setBigDecimal(3, er.getMarksObtained());
                ps.setString(4, er.getGrade());
                ps.setBoolean(5, er.isPass());
                ps.setString(6, er.getRemarks());
                setNullableInt(ps, 7, er.getEnteredBy());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving exam result: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<ExamResult> findResultsForExamSubject(int examId, int examSubjectId) {
        String sql = "SELECT COALESCE(er.result_id, 0) AS result_id, es.exam_subject_id, e.exam_id, e.exam_name, " +
                     "sub.subject_name, s.student_id, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "es.max_marks, es.pass_marks, er.marks_obtained, er.grade, er.is_pass, er.remarks " +
                     "FROM examinations e " +
                     "JOIN exam_subjects es ON es.exam_id = e.exam_id AND es.exam_subject_id = ? " +
                     "JOIN subjects sub ON es.subject_id = sub.subject_id " +
                     "JOIN students s ON s.current_class_id = e.class_id AND s.status = 'Active' " +
                     "LEFT JOIN exam_results er ON er.exam_subject_id = es.exam_subject_id AND er.student_id = s.student_id " +
                     "WHERE e.exam_id = ? " +
                     "ORDER BY s.first_name, s.last_name";
        List<ExamResult> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, examSubjectId);
                ps.setInt(2, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapResultRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading marks sheet: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<ExamResult> findResultsByStudent(int studentId, Integer examId) {
        String sql = "SELECT er.result_id, es.exam_subject_id, e.exam_id, e.exam_name, sub.subject_name, " +
                     "s.student_id, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "es.max_marks, es.pass_marks, er.marks_obtained, er.grade, er.is_pass, er.remarks " +
                     "FROM exam_results er " +
                     "JOIN exam_subjects es ON er.exam_subject_id = es.exam_subject_id " +
                     "JOIN examinations e ON es.exam_id = e.exam_id " +
                     "JOIN subjects sub ON es.subject_id = sub.subject_id " +
                     "JOIN students s ON er.student_id = s.student_id " +
                     "WHERE er.student_id = ? AND (? IS NULL OR e.exam_id = ?) " +
                     "ORDER BY e.start_date DESC, sub.subject_name";
        List<ExamResult> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                setNullableInt(ps, 2, examId);
                setNullableInt(ps, 3, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapResultRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading student exam results: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<ExamResult> findClassResults(int examId) {
        String sql = "SELECT er.result_id, es.exam_subject_id, e.exam_id, e.exam_name, sub.subject_name, " +
                     "s.student_id, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "es.max_marks, es.pass_marks, er.marks_obtained, er.grade, er.is_pass, er.remarks " +
                     "FROM exam_results er " +
                     "JOIN exam_subjects es ON er.exam_subject_id = es.exam_subject_id " +
                     "JOIN examinations e ON es.exam_id = e.exam_id " +
                     "JOIN subjects sub ON es.subject_id = sub.subject_id " +
                     "JOIN students s ON er.student_id = s.student_id " +
                     "WHERE e.exam_id = ? " +
                     "ORDER BY s.first_name, s.last_name, sub.subject_name";
        List<ExamResult> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapResultRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading class results: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<GradeScale> findAllGradeScales() {
        String sql = "SELECT grade_id, grade_label, min_percentage, max_percentage, grade_point, remarks " +
                     "FROM grade_scales ORDER BY min_percentage DESC";
        List<GradeScale> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GradeScale gs = new GradeScale();
                    gs.setGradeId(rs.getInt("grade_id"));
                    gs.setGradeLabel(rs.getString("grade_label"));
                    gs.setMinPercentage(rs.getBigDecimal("min_percentage"));
                    gs.setMaxPercentage(rs.getBigDecimal("max_percentage"));
                    gs.setGradePoint(rs.getBigDecimal("grade_point"));
                    gs.setRemarks(rs.getString("remarks"));
                    list.add(gs);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading grade scales: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertGradeScale(GradeScale gs) {
        String sql = "INSERT INTO grade_scales (grade_label, min_percentage, max_percentage, grade_point, remarks) " +
                     "VALUES (?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE min_percentage = VALUES(min_percentage), " +
                     "max_percentage = VALUES(max_percentage), grade_point = VALUES(grade_point), remarks = VALUES(remarks)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, gs.getGradeLabel());
                ps.setBigDecimal(2, gs.getMinPercentage());
                ps.setBigDecimal(3, gs.getMaxPercentage());
                ps.setBigDecimal(4, gs.getGradePoint());
                ps.setString(5, gs.getRemarks());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving grade scale: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private ExamResult mapResultRow(ResultSet rs) throws SQLException {
        ExamResult r = new ExamResult();
        r.setResultId(rs.getInt("result_id"));
        r.setExamSubjectId(rs.getInt("exam_subject_id"));
        r.setExamId(rs.getInt("exam_id"));
        r.setExamName(rs.getString("exam_name"));
        r.setSubjectName(rs.getString("subject_name"));
        r.setStudentId(rs.getInt("student_id"));
        r.setAdmissionNumber(rs.getString("admission_number"));
        r.setStudentName(rs.getString("student_name"));
        BigDecimal maxMarks = rs.getBigDecimal("max_marks");
        r.setMaxMarks(maxMarks);
        r.setPassMarks(rs.getBigDecimal("pass_marks"));
        BigDecimal obtained = rs.getBigDecimal("marks_obtained");
        r.setMarksObtained(obtained);
        if (obtained != null && maxMarks != null && maxMarks.compareTo(BigDecimal.ZERO) > 0) {
            r.setPercentage(obtained.multiply(BigDecimal.valueOf(100)).divide(maxMarks, 2, RoundingMode.HALF_UP));
        }
        r.setGrade(rs.getString("grade"));
        r.setPass(rs.getBoolean("is_pass"));
        r.setRemarks(rs.getString("remarks"));
        return r;
    }
}
