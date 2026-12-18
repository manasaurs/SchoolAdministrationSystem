package com.school.service;

import com.school.dao.TransportDAO;
import com.school.model.StudentTransport;
import com.school.model.TransportRoute;
import com.school.model.TransportStop;
import com.school.model.Vehicle;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;

public class TransportService {

    private final TransportDAO transportDAO = new TransportDAO();
    private final AuditService auditService = new AuditService();

    public List<Vehicle> getVehicles() {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return transportDAO.findAllVehicles();
    }

    public int addVehicle(Vehicle v) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(v.getRegistrationNumber(), "Vehicle Registration Number");
        ValidationUtil.requireNonBlank(v.getDriverName(), "Driver Name");
        ValidationUtil.requireValidPhone(v.getDriverPhone(), "Driver Phone", true);
        if (v.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be positive.");
        }
        v.setRegistrationNumber(v.getRegistrationNumber().trim().toUpperCase());
        v.setDriverName(v.getDriverName().trim());
        int id = transportDAO.createVehicle(v);
        auditService.log("ADD_VEHICLE", "VEHICLE", String.valueOf(id),
                "Added vehicle " + v.getRegistrationNumber());
        return id;
    }

    public void deleteVehicle(int vehicleId) {
        SessionManager.requireRole("ADMIN");
        transportDAO.deleteVehicle(vehicleId);
        auditService.log("DELETE_VEHICLE", "VEHICLE", String.valueOf(vehicleId), "Deleted vehicle.");
    }

    public List<TransportRoute> getRoutes() {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return transportDAO.findAllRoutes();
    }

    public int addRoute(TransportRoute r) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(r.getRouteName(), "Route Name");
        ValidationUtil.requireNonBlank(r.getStartPoint(), "Start Point");
        ValidationUtil.requireNonBlank(r.getEndPoint(), "End Point");
        ValidationUtil.requireNonNegative(r.getBaseMonthlyFee(), "Base Monthly Fee");
        r.setRouteName(r.getRouteName().trim());
        int id = transportDAO.createRoute(r);
        auditService.log("ADD_ROUTE", "TRANSPORT_ROUTE", String.valueOf(id), "Added route " + r.getRouteName());
        return id;
    }

    public void deleteRoute(int routeId) {
        SessionManager.requireRole("ADMIN");
        transportDAO.deleteRoute(routeId);
        auditService.log("DELETE_ROUTE", "TRANSPORT_ROUTE", String.valueOf(routeId), "Deleted route.");
    }

    public List<TransportStop> getStops(Integer routeId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return transportDAO.findStopsByRoute(routeId);
    }

    public int addStop(TransportStop stop) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(stop.getStopName(), "Stop Name");
        if (stop.getStopOrder() <= 0) {
            throw new IllegalArgumentException("Stop order must be positive.");
        }
        ValidationUtil.requireNonNegative(stop.getStopFee(), "Stop Fee");
        stop.setStopName(stop.getStopName().trim());
        int id = transportDAO.createStop(stop);
        auditService.log("ADD_STOP", "TRANSPORT_STOP", String.valueOf(id), "Added stop " + stop.getStopName());
        return id;
    }

    public void deleteStop(int stopId) {
        SessionManager.requireRole("ADMIN");
        transportDAO.deleteStop(stopId);
        auditService.log("DELETE_STOP", "TRANSPORT_STOP", String.valueOf(stopId), "Deleted stop.");
    }

    public List<StudentTransport> getStudentAssignments(Integer routeId) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        return transportDAO.findStudentAssignments(routeId);
    }

    public void assignStudentToRoute(StudentTransport st) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        ValidationUtil.requireNonNegative(st.getMonthlyFee(), "Monthly Fee");
        if (st.getAssignedDate() == null) {
            st.setAssignedDate(LocalDate.now());
        }
        if (st.getStatus() == null || st.getStatus().isBlank()) {
            st.setStatus("Active");
        }
        transportDAO.upsertStudentTransport(st);
        auditService.log("ASSIGN_STUDENT_TRANSPORT", "STUDENT_TRANSPORT",
                st.getStudentId() + "-" + st.getRouteId(),
                "Assigned studentId=" + st.getStudentId() + " to routeId=" + st.getRouteId());
    }

    public void removeStudentAssignment(int id) {
        SessionManager.requireRole("ADMIN", "ACCOUNTANT");
        transportDAO.deleteStudentTransport(id);
        auditService.log("REMOVE_STUDENT_TRANSPORT", "STUDENT_TRANSPORT", String.valueOf(id),
                "Removed student transport assignment.");
    }
}
