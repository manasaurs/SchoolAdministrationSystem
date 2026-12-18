package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.SchoolClass;
import com.school.model.Section;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ClassSectionDAO extends BaseDAO {

    public List<SchoolClass> findAllClasses() {
        String sql = "SELECT c.class_id, c.class_name, c.display_order, c.description, " +
                     "(SELECT COUNT(*) FROM students s WHERE s.current_class_id = c.class_id AND s.status = 'Active') AS strength " +
                     "FROM classes c ORDER BY c.display_order, c.class_name";
        List<SchoolClass> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SchoolClass sc = new SchoolClass();
                    sc.setClassId(rs.getInt("class_id"));
                    sc.setClassName(rs.getString("class_name"));
                    sc.setDisplayOrder(rs.getInt("display_order"));
                    sc.setDescription(rs.getString("description"));
                    sc.setStudentStrength(rs.getInt("strength"));
                    list.add(sc);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading classes: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createClass(SchoolClass sc) {
        String sql = "INSERT INTO classes (class_name, display_order, description) VALUES (?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, sc.getClassName());
                ps.setInt(2, sc.getDisplayOrder());
                ps.setString(3, sc.getDescription());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                sc.setClassId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating class: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void updateClass(SchoolClass sc) {
        String sql = "UPDATE classes SET class_name = ?, display_order = ?, description = ? WHERE class_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, sc.getClassName());
                ps.setInt(2, sc.getDisplayOrder());
                ps.setString(3, sc.getDescription());
                ps.setInt(4, sc.getClassId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating class: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteClass(int classId) {
        String sql = "DELETE FROM classes WHERE class_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, classId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete class in use: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<Section> findSectionsByClass(Integer classId) {
        String sql = "SELECT sec.section_id, sec.class_id, c.class_name, sec.section_name, " +
                     "sec.class_teacher_id, t.full_name AS class_teacher_name, sec.room_number, sec.capacity, " +
                     "(SELECT COUNT(*) FROM students s WHERE s.current_section_id = sec.section_id AND s.status = 'Active') AS strength " +
                     "FROM sections sec " +
                     "JOIN classes c ON sec.class_id = c.class_id " +
                     "LEFT JOIN teachers t ON sec.class_teacher_id = t.teacher_id " +
                     "WHERE (? IS NULL OR sec.class_id = ?) " +
                     "ORDER BY c.display_order, sec.section_name";
        List<Section> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, classId);
                setNullableInt(ps, 2, classId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Section s = new Section();
                        s.setSectionId(rs.getInt("section_id"));
                        s.setClassId(rs.getInt("class_id"));
                        s.setClassName(rs.getString("class_name"));
                        s.setSectionName(rs.getString("section_name"));
                        s.setClassTeacherId(getNullableInt(rs, "class_teacher_id"));
                        s.setClassTeacherName(rs.getString("class_teacher_name"));
                        s.setRoomNumber(rs.getString("room_number"));
                        s.setCapacity(rs.getInt("capacity"));
                        s.setStudentStrength(rs.getInt("strength"));
                        list.add(s);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading sections: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createSection(Section section) {
        String sql = "INSERT INTO sections (class_id, section_name, class_teacher_id, room_number, capacity) " +
                     "VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setInt(1, section.getClassId());
                ps.setString(2, section.getSectionName());
                setNullableInt(ps, 3, section.getClassTeacherId());
                ps.setString(4, section.getRoomNumber());
                ps.setInt(5, section.getCapacity());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                section.setSectionId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating section: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void updateSection(Section section) {
        String sql = "UPDATE sections SET class_id = ?, section_name = ?, class_teacher_id = ?, " +
                     "room_number = ?, capacity = ? WHERE section_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, section.getClassId());
                ps.setString(2, section.getSectionName());
                setNullableInt(ps, 3, section.getClassTeacherId());
                ps.setString(4, section.getRoomNumber());
                ps.setInt(5, section.getCapacity());
                ps.setInt(6, section.getSectionId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating section: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteSection(int sectionId) {
        String sql = "DELETE FROM sections WHERE section_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, sectionId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete section in use: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertStudentEnrollment(int studentId, int classId, int sectionId, int academicYearId, LocalDate date, String status) {
        String sql = "INSERT INTO student_enrollments (student_id, class_id, section_id, academic_year_id, enrollment_date, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE class_id = VALUES(class_id), section_id = VALUES(section_id), status = VALUES(status)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                ps.setInt(2, classId);
                ps.setInt(3, sectionId);
                ps.setInt(4, academicYearId);
                ps.setDate(5, Date.valueOf(date));
                ps.setString(6, status);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving student enrollment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int promoteClassStudents(int fromClassId, int fromSectionId, int fromYearId,
                                    int toClassId, int toSectionId, int toYearId) {
        String markOld = "UPDATE student_enrollments SET status = 'Promoted' " +
                         "WHERE class_id = ? AND section_id = ? AND academic_year_id = ? AND status = 'Active'";
        String updateStudents = "UPDATE students SET current_class_id = ?, current_section_id = ?, " +
                                "current_academic_year_id = ? " +
                                "WHERE current_class_id = ? AND current_section_id = ? AND status = 'Active'";
        String insertEnrollments = "INSERT INTO student_enrollments (student_id, class_id, section_id, academic_year_id, enrollment_date, status) " +
                                   "SELECT student_id, ?, ?, ?, CURRENT_DATE, 'Active' FROM students " +
                                   "WHERE current_class_id = ? AND current_section_id = ? AND current_academic_year_id = ? AND status = 'Active' " +
                                   "ON DUPLICATE KEY UPDATE class_id = VALUES(class_id), section_id = VALUES(section_id), status = 'Active'";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps1 = conn.prepareStatement(markOld)) {
                ps1.setInt(1, fromClassId);
                ps1.setInt(2, fromSectionId);
                ps1.setInt(3, fromYearId);
                ps1.executeUpdate();
            }
            int moved;
            try (PreparedStatement ps2 = conn.prepareStatement(updateStudents)) {
                ps2.setInt(1, toClassId);
                ps2.setInt(2, toSectionId);
                ps2.setInt(3, toYearId);
                ps2.setInt(4, fromClassId);
                ps2.setInt(5, fromSectionId);
                moved = ps2.executeUpdate();
            }
            try (PreparedStatement ps3 = conn.prepareStatement(insertEnrollments)) {
                ps3.setInt(1, toClassId);
                ps3.setInt(2, toSectionId);
                ps3.setInt(3, toYearId);
                ps3.setInt(4, toClassId);
                ps3.setInt(5, toSectionId);
                ps3.setInt(6, toYearId);
                ps3.executeUpdate();
            }
            return moved;
        } catch (SQLException e) {
            throw new DataAccessException("Error promoting students: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
