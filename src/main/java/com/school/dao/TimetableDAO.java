package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.TimetableEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class TimetableDAO extends BaseDAO {

    public List<TimetableEntry> findWeeklyTimetable(int academicYearId, int classId, int sectionId) {
        String sql = "SELECT tt.*, c.class_name, sec.section_name, sub.subject_name, t.full_name AS teacher_name " +
                     "FROM timetable tt " +
                     "JOIN classes c ON tt.class_id = c.class_id " +
                     "JOIN sections sec ON tt.section_id = sec.section_id " +
                     "LEFT JOIN subjects sub ON tt.subject_id = sub.subject_id " +
                     "LEFT JOIN teachers t ON tt.teacher_id = t.teacher_id " +
                     "WHERE tt.academic_year_id = ? AND tt.class_id = ? AND tt.section_id = ? " +
                     "ORDER BY FIELD(tt.day_of_week, 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'), tt.slot_number";
        List<TimetableEntry> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setInt(2, classId);
                ps.setInt(3, sectionId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading timetable: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<TimetableEntry> findDailyTimetable(int academicYearId, int classId, int sectionId, String dayOfWeek) {
        String sql = "SELECT tt.*, c.class_name, sec.section_name, sub.subject_name, t.full_name AS teacher_name " +
                     "FROM timetable tt " +
                     "JOIN classes c ON tt.class_id = c.class_id " +
                     "JOIN sections sec ON tt.section_id = sec.section_id " +
                     "LEFT JOIN subjects sub ON tt.subject_id = sub.subject_id " +
                     "LEFT JOIN teachers t ON tt.teacher_id = t.teacher_id " +
                     "WHERE tt.academic_year_id = ? AND tt.class_id = ? AND tt.section_id = ? AND tt.day_of_week = ? " +
                     "ORDER BY tt.slot_number";
        List<TimetableEntry> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setInt(2, classId);
                ps.setInt(3, sectionId);
                ps.setString(4, dayOfWeek);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading daily timetable: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public boolean hasTeacherConflict(int academicYearId, String dayOfWeek, LocalTime startTime, LocalTime endTime,
                                      int teacherId, Integer excludeTimetableId) {
        String sql = "SELECT COUNT(*) FROM timetable " +
                     "WHERE academic_year_id = ? AND day_of_week = ? AND teacher_id = ? AND is_break = FALSE " +
                     "AND start_time < ? AND end_time > ? " +
                     "AND (? IS NULL OR timetable_id <> ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setString(2, dayOfWeek);
                ps.setInt(3, teacherId);
                ps.setTime(4, Time.valueOf(endTime));
                ps.setTime(5, Time.valueOf(startTime));
                setNullableInt(ps, 6, excludeTimetableId);
                setNullableInt(ps, 7, excludeTimetableId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error checking teacher conflict: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public boolean hasRoomConflict(int academicYearId, String dayOfWeek, LocalTime startTime, LocalTime endTime,
                                   String roomNumber, Integer excludeTimetableId) {
        if (roomNumber == null || roomNumber.isBlank()) {
            return false;
        }
        String sql = "SELECT COUNT(*) FROM timetable " +
                     "WHERE academic_year_id = ? AND day_of_week = ? AND UPPER(room_number) = UPPER(?) AND is_break = FALSE " +
                     "AND start_time < ? AND end_time > ? " +
                     "AND (? IS NULL OR timetable_id <> ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.setString(2, dayOfWeek);
                ps.setString(3, roomNumber.trim());
                ps.setTime(4, Time.valueOf(endTime));
                ps.setTime(5, Time.valueOf(startTime));
                setNullableInt(ps, 6, excludeTimetableId);
                setNullableInt(ps, 7, excludeTimetableId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error checking room conflict: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertSlot(TimetableEntry entry) {
        String sql = "INSERT INTO timetable (academic_year_id, class_id, section_id, day_of_week, slot_number, " +
                     "start_time, end_time, is_break, break_label, subject_id, teacher_id, room_number) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE start_time = VALUES(start_time), end_time = VALUES(end_time), " +
                     "is_break = VALUES(is_break), break_label = VALUES(break_label), subject_id = VALUES(subject_id), " +
                     "teacher_id = VALUES(teacher_id), room_number = VALUES(room_number)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, entry.getAcademicYearId());
                ps.setInt(2, entry.getClassId());
                ps.setInt(3, entry.getSectionId());
                ps.setString(4, entry.getDayOfWeek());
                ps.setInt(5, entry.getSlotNumber());
                ps.setTime(6, Time.valueOf(entry.getStartTime()));
                ps.setTime(7, Time.valueOf(entry.getEndTime()));
                ps.setBoolean(8, entry.isBreak());
                ps.setString(9, entry.getBreakLabel());
                setNullableInt(ps, 10, entry.isBreak() ? null : entry.getSubjectId());
                setNullableInt(ps, 11, entry.isBreak() ? null : entry.getTeacherId());
                ps.setString(12, entry.isBreak() ? null : entry.getRoomNumber());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving timetable slot: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteSlot(int timetableId) {
        String sql = "DELETE FROM timetable WHERE timetable_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, timetableId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting timetable slot: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private TimetableEntry mapRow(ResultSet rs) throws SQLException {
        TimetableEntry tt = new TimetableEntry();
        tt.setTimetableId(rs.getInt("timetable_id"));
        tt.setAcademicYearId(rs.getInt("academic_year_id"));
        tt.setClassId(rs.getInt("class_id"));
        tt.setClassName(rs.getString("class_name"));
        tt.setSectionId(rs.getInt("section_id"));
        tt.setSectionName(rs.getString("section_name"));
        tt.setDayOfWeek(rs.getString("day_of_week"));
        tt.setSlotNumber(rs.getInt("slot_number"));
        tt.setStartTime(getLocalTime(rs, "start_time"));
        tt.setEndTime(getLocalTime(rs, "end_time"));
        tt.setBreak(rs.getBoolean("is_break"));
        tt.setBreakLabel(rs.getString("break_label"));
        tt.setSubjectId(getNullableInt(rs, "subject_id"));
        tt.setSubjectName(rs.getString("subject_name"));
        tt.setTeacherId(getNullableInt(rs, "teacher_id"));
        tt.setTeacherName(rs.getString("teacher_name"));
        tt.setRoomNumber(rs.getString("room_number"));
        return tt;
    }
}
