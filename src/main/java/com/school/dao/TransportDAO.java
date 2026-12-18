package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.StudentTransport;
import com.school.model.TransportRoute;
import com.school.model.TransportStop;
import com.school.model.Vehicle;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TransportDAO extends BaseDAO {

    public List<Vehicle> findAllVehicles() {
        String sql = "SELECT * FROM vehicles ORDER BY registration_number";
        List<Vehicle> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Vehicle v = new Vehicle();
                    v.setVehicleId(rs.getInt("vehicle_id"));
                    v.setRegistrationNumber(rs.getString("registration_number"));
                    v.setVehicleType(rs.getString("vehicle_type"));
                    v.setCapacity(rs.getInt("capacity"));
                    v.setDriverName(rs.getString("driver_name"));
                    v.setDriverPhone(rs.getString("driver_phone"));
                    v.setDriverLicense(rs.getString("driver_license"));
                    v.setStatus(rs.getString("status"));
                    list.add(v);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading vehicles: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createVehicle(Vehicle v) {
        String sql = "INSERT INTO vehicles (registration_number, vehicle_type, capacity, driver_name, driver_phone, driver_license, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, v.getRegistrationNumber());
                ps.setString(2, v.getVehicleType());
                ps.setInt(3, v.getCapacity());
                ps.setString(4, v.getDriverName());
                ps.setString(5, v.getDriverPhone());
                ps.setString(6, v.getDriverLicense());
                ps.setString(7, v.getStatus());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                v.setVehicleId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating vehicle: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteVehicle(int vehicleId) {
        String sql = "DELETE FROM vehicles WHERE vehicle_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, vehicleId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting vehicle: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<TransportRoute> findAllRoutes() {
        String sql = "SELECT r.*, v.registration_number, v.driver_name " +
                     "FROM transport_routes r " +
                     "LEFT JOIN vehicles v ON r.vehicle_id = v.vehicle_id " +
                     "ORDER BY r.route_name";
        List<TransportRoute> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TransportRoute r = new TransportRoute();
                    r.setRouteId(rs.getInt("route_id"));
                    r.setRouteName(rs.getString("route_name"));
                    r.setVehicleId(getNullableInt(rs, "vehicle_id"));
                    r.setVehicleRegNumber(rs.getString("registration_number"));
                    r.setDriverName(rs.getString("driver_name"));
                    r.setStartPoint(rs.getString("start_point"));
                    r.setEndPoint(rs.getString("end_point"));
                    r.setBaseMonthlyFee(rs.getBigDecimal("base_monthly_fee"));
                    r.setStatus(rs.getString("status"));
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading transport routes: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createRoute(TransportRoute r) {
        String sql = "INSERT INTO transport_routes (route_name, vehicle_id, start_point, end_point, base_monthly_fee, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, r.getRouteName());
                setNullableInt(ps, 2, r.getVehicleId());
                ps.setString(3, r.getStartPoint());
                ps.setString(4, r.getEndPoint());
                ps.setBigDecimal(5, r.getBaseMonthlyFee());
                ps.setString(6, r.getStatus());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                r.setRouteId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating route: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteRoute(int routeId) {
        String sql = "DELETE FROM transport_routes WHERE route_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, routeId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete route assigned to students: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<TransportStop> findStopsByRoute(Integer routeId) {
        String sql = "SELECT ts.*, r.route_name FROM transport_stops ts " +
                     "JOIN transport_routes r ON ts.route_id = r.route_id " +
                     "WHERE (? IS NULL OR ts.route_id = ?) ORDER BY r.route_name, ts.stop_order";
        List<TransportStop> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, routeId);
                setNullableInt(ps, 2, routeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        TransportStop stop = new TransportStop();
                        stop.setStopId(rs.getInt("stop_id"));
                        stop.setRouteId(rs.getInt("route_id"));
                        stop.setRouteName(rs.getString("route_name"));
                        stop.setStopName(rs.getString("stop_name"));
                        stop.setStopOrder(rs.getInt("stop_order"));
                        stop.setPickupTime(getLocalTime(rs, "pickup_time"));
                        stop.setDropTime(getLocalTime(rs, "drop_time"));
                        stop.setStopFee(rs.getBigDecimal("stop_fee"));
                        list.add(stop);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading transport stops: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int createStop(TransportStop stop) {
        String sql = "INSERT INTO transport_stops (route_id, stop_name, stop_order, pickup_time, drop_time, stop_fee) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setInt(1, stop.getRouteId());
                ps.setString(2, stop.getStopName());
                ps.setInt(3, stop.getStopOrder());
                setNullableTime(ps, 4, stop.getPickupTime());
                setNullableTime(ps, 5, stop.getDropTime());
                ps.setBigDecimal(6, stop.getStopFee());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                stop.setStopId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating stop: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteStop(int stopId) {
        String sql = "DELETE FROM transport_stops WHERE stop_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, stopId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete stop assigned to students: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<StudentTransport> findStudentAssignments(Integer routeId) {
        String sql = "SELECT st.*, s.admission_number, CONCAT(s.first_name, ' ', s.last_name) AS student_name, " +
                     "c.class_name, r.route_name, ts.stop_name, ay.year_name " +
                     "FROM student_transport st " +
                     "JOIN students s ON st.student_id = s.student_id " +
                     "LEFT JOIN classes c ON s.current_class_id = c.class_id " +
                     "JOIN transport_routes r ON st.route_id = r.route_id " +
                     "JOIN transport_stops ts ON st.stop_id = ts.stop_id " +
                     "JOIN academic_years ay ON st.academic_year_id = ay.academic_year_id " +
                     "WHERE (? IS NULL OR st.route_id = ?) ORDER BY r.route_name, s.first_name";
        List<StudentTransport> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, routeId);
                setNullableInt(ps, 2, routeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        StudentTransport st = new StudentTransport();
                        st.setId(rs.getInt("id"));
                        st.setStudentId(rs.getInt("student_id"));
                        st.setAdmissionNumber(rs.getString("admission_number"));
                        st.setStudentName(rs.getString("student_name"));
                        st.setClassName(rs.getString("class_name"));
                        st.setRouteId(rs.getInt("route_id"));
                        st.setRouteName(rs.getString("route_name"));
                        st.setStopId(rs.getInt("stop_id"));
                        st.setStopName(rs.getString("stop_name"));
                        st.setAcademicYearId(rs.getInt("academic_year_id"));
                        st.setAcademicYearName(rs.getString("year_name"));
                        st.setMonthlyFee(rs.getBigDecimal("monthly_fee"));
                        st.setAssignedDate(getLocalDate(rs, "assigned_date"));
                        st.setStatus(rs.getString("status"));
                        list.add(st);
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading student transport assignments: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsertStudentTransport(StudentTransport st) {
        String sql = "INSERT INTO student_transport (student_id, route_id, stop_id, academic_year_id, monthly_fee, assigned_date, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE route_id = VALUES(route_id), stop_id = VALUES(stop_id), " +
                     "monthly_fee = VALUES(monthly_fee), status = VALUES(status)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, st.getStudentId());
                ps.setInt(2, st.getRouteId());
                ps.setInt(3, st.getStopId());
                ps.setInt(4, st.getAcademicYearId());
                ps.setBigDecimal(5, st.getMonthlyFee());
                ps.setDate(6, Date.valueOf(st.getAssignedDate()));
                ps.setString(7, st.getStatus());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error assigning student transport: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void deleteStudentTransport(int id) {
        String sql = "DELETE FROM student_transport WHERE id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error removing student transport assignment: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
