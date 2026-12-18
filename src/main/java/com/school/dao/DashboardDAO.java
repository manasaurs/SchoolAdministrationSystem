package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.DashboardStats;
import com.school.model.Examination;
import com.school.model.SchoolEvent;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardDAO extends BaseDAO {

    private final StudentDAO studentDAO = new StudentDAO();
    private final FeeDAO feeDAO = new FeeDAO();

    public DashboardStats loadStats() {
        DashboardStats stats = new DashboardStats();
        Connection conn = null;
        try {
            conn = getConnection();

            stats.setTotalStudents(queryInt(conn, "SELECT COUNT(*) FROM students WHERE status = 'Active'"));
            stats.setTotalTeachers(queryInt(conn, "SELECT COUNT(*) FROM teachers WHERE employment_status = 'Active'"));
            stats.setTotalClasses(queryInt(conn, "SELECT COUNT(*) FROM classes"));
            stats.setTotalSubjects(queryInt(conn, "SELECT COUNT(*) FROM subjects"));
            stats.setUpcomingExaminationsCount(queryInt(conn, "SELECT COUNT(*) FROM examinations WHERE end_date >= CURRENT_DATE"));

            // Today's attendance
            String attSql = "SELECT COUNT(*) AS marked, " +
                            "SUM(CASE WHEN status IN ('Present', 'Late') THEN 1 ELSE 0 END) AS present_cnt " +
                            "FROM attendance WHERE attendance_date = CURRENT_DATE";
            try (PreparedStatement ps = conn.prepareStatement(attSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int marked = rs.getInt("marked");
                    int present = rs.getInt("present_cnt");
                    stats.setTodayMarkedCount(marked);
                    stats.setTodayPresentCount(present);
                    stats.setTodayAttendancePercentage(marked > 0 ? Math.round((present * 1000.0 / marked)) / 10.0 : 0.0);
                }
            }

            // Total Fee Collection
            String feeColSql = "SELECT COALESCE(SUM(amount_paid), 0) FROM fee_payments";
            try (PreparedStatement ps = conn.prepareStatement(feeColSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal(1) != null) {
                    stats.setTotalFeeCollection(rs.getBigDecimal(1));
                }
            }

            // Pending Fees across current academic year (fallback all active students)
            String pendingSql = "SELECT COALESCE(SUM(GREATEST(0, expected - paid)), 0) AS total_pending " +
                    "FROM (" +
                    "  SELECT s.student_id, " +
                    "  COALESCE((SELECT SUM(fs.amount) FROM fee_structures fs " +
                    "            WHERE fs.class_id = s.current_class_id " +
                    "              AND fs.academic_year_id = COALESCE(s.current_academic_year_id, (SELECT academic_year_id FROM academic_years WHERE is_current = TRUE LIMIT 1))), 0) AS expected, " +
                    "  COALESCE((SELECT SUM(fp.amount_paid + fp.adjustment_amount) FROM fee_payments fp " +
                    "            WHERE fp.student_id = s.student_id " +
                    "              AND fp.academic_year_id = COALESCE(s.current_academic_year_id, (SELECT academic_year_id FROM academic_years WHERE is_current = TRUE LIMIT 1))), 0) AS paid " +
                    "  FROM students s WHERE s.status = 'Active'" +
                    ") t";
            try (PreparedStatement ps = conn.prepareStatement(pendingSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal(1) != null) {
                    stats.setPendingFees(rs.getBigDecimal(1));
                } else {
                    stats.setPendingFees(BigDecimal.ZERO);
                }
            }

            // Chart 1: Student enrollment by class
            Map<String, Double> enrollment = new LinkedHashMap<>();
            String enrollSql = "SELECT c.class_name, COUNT(s.student_id) AS cnt " +
                               "FROM classes c LEFT JOIN students s ON s.current_class_id = c.class_id AND s.status = 'Active' " +
                               "GROUP BY c.class_id, c.class_name, c.display_order " +
                               "ORDER BY c.display_order";
            try (PreparedStatement ps = conn.prepareStatement(enrollSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double cnt = rs.getDouble("cnt");
                    if (cnt > 0 || enrollment.size() < 8) {
                        enrollment.put(rs.getString("class_name"), cnt);
                    }
                }
            }
            stats.setEnrollmentByClass(enrollment);

            // Chart 2: Monthly fee collection (last 6 months with data)
            Map<String, Double> monthlyFees = new LinkedHashMap<>();
            String monthlySql = "SELECT DATE_FORMAT(payment_date, '%b %y') AS m_label, " +
                                "DATE_FORMAT(payment_date, '%Y-%m') AS ym, SUM(amount_paid) AS total " +
                                "FROM fee_payments " +
                                "GROUP BY ym, m_label ORDER BY ym DESC LIMIT 6";
            List<Map.Entry<String, Double>> reversed = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(monthlySql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reversed.add(Map.entry(rs.getString("m_label"), rs.getDouble("total")));
                }
            }
            for (int i = reversed.size() - 1; i >= 0; i--) {
                monthlyFees.put(reversed.get(i).getKey(), reversed.get(i).getValue());
            }
            stats.setMonthlyFeeCollection(monthlyFees);

            // Chart 3: Attendance percentage over recent dates
            Map<String, Double> attTrend = new LinkedHashMap<>();
            String attTrendSql = "SELECT DATE_FORMAT(attendance_date, '%d %b') AS d_label, attendance_date, " +
                                 "ROUND(SUM(CASE WHEN status IN ('Present','Late') THEN 1 WHEN status='Half-Day' THEN 0.5 ELSE 0 END) * 100.0 / COUNT(*), 1) AS pct " +
                                 "FROM attendance GROUP BY attendance_date, d_label ORDER BY attendance_date DESC LIMIT 7";
            List<Map.Entry<String, Double>> revAtt = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(attTrendSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    revAtt.add(Map.entry(rs.getString("d_label"), rs.getDouble("pct")));
                }
            }
            for (int i = revAtt.size() - 1; i >= 0; i--) {
                attTrend.put(revAtt.get(i).getKey(), revAtt.get(i).getValue());
            }
            stats.setAttendanceTrend(attTrend);

            // Recent students & payments
            stats.setRecentStudents(studentDAO.findRecent(6));
            List<com.school.model.FeePayment> payments = feeDAO.searchPayments(null, null, null);
            stats.setRecentPayments(payments.size() > 6 ? payments.subList(0, 6) : payments);

            // Upcoming events
            List<SchoolEvent> events = new ArrayList<>();
            String evSql = "SELECT * FROM school_events WHERE COALESCE(end_date, event_date) >= CURRENT_DATE " +
                           "ORDER BY event_date ASC LIMIT 6";
            try (PreparedStatement ps = conn.prepareStatement(evSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SchoolEvent ev = new SchoolEvent();
                    ev.setEventId(rs.getInt("event_id"));
                    ev.setTitle(rs.getString("title"));
                    ev.setEventType(rs.getString("event_type"));
                    ev.setEventDate(getLocalDate(rs, "event_date"));
                    ev.setEndDate(getLocalDate(rs, "end_date"));
                    ev.setDescription(rs.getString("description"));
                    events.add(ev);
                }
            }
            stats.setUpcomingEvents(events);

            // Upcoming exams
            List<Examination> exams = new ArrayList<>();
            String exSql = "SELECT e.*, c.class_name, ay.year_name FROM examinations e " +
                           "JOIN classes c ON e.class_id = c.class_id " +
                           "JOIN academic_years ay ON e.academic_year_id = ay.academic_year_id " +
                           "WHERE e.end_date >= CURRENT_DATE ORDER BY e.start_date ASC LIMIT 6";
            try (PreparedStatement ps = conn.prepareStatement(exSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Examination ex = new Examination();
                    ex.setExamId(rs.getInt("exam_id"));
                    ex.setExamName(rs.getString("exam_name"));
                    ex.setExamType(rs.getString("exam_type"));
                    ex.setClassName(rs.getString("class_name"));
                    ex.setAcademicYearName(rs.getString("year_name"));
                    ex.setStartDate(getLocalDate(rs, "start_date"));
                    ex.setEndDate(getLocalDate(rs, "end_date"));
                    exams.add(ex);
                }
            }
            stats.setUpcomingExams(exams);

            return stats;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading dashboard statistics: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<SchoolEvent> findAllEvents() {
        String sql = "SELECT * FROM school_events ORDER BY event_date DESC";
        List<SchoolEvent> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SchoolEvent ev = new SchoolEvent();
                    ev.setEventId(rs.getInt("event_id"));
                    ev.setTitle(rs.getString("title"));
                    ev.setEventType(rs.getString("event_type"));
                    ev.setEventDate(getLocalDate(rs, "event_date"));
                    ev.setEndDate(getLocalDate(rs, "end_date"));
                    ev.setDescription(rs.getString("description"));
                    list.add(ev);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading school events: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createEvent(SchoolEvent ev) {
        String sql = "INSERT INTO school_events (title, event_type, event_date, end_date, description, created_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, ev.getTitle());
                ps.setString(2, ev.getEventType());
                setNullableDate(ps, 3, ev.getEventDate());
                setNullableDate(ps, 4, ev.getEndDate());
                ps.setString(5, ev.getDescription());
                setNullableInt(ps, 6, ev.getCreatedBy());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                ev.setEventId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating school event: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteEvent(int eventId) {
        String sql = "DELETE FROM school_events WHERE event_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, eventId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting event: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private int queryInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
