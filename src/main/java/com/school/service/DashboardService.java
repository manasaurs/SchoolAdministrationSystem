package com.school.service;

import com.school.dao.DashboardDAO;
import com.school.model.DashboardStats;
import com.school.model.SchoolEvent;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;

public class DashboardService {

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final AuditService auditService = new AuditService();

    public DashboardStats getDashboardStats() {
        SessionManager.requireRole("ADMIN", "TEACHER", "ACCOUNTANT");
        return dashboardDAO.loadStats();
    }

    public List<SchoolEvent> getAllEvents() {
        SessionManager.requireRole("ADMIN", "TEACHER", "ACCOUNTANT");
        return dashboardDAO.findAllEvents();
    }

    public int createEvent(SchoolEvent ev) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(ev.getTitle(), "Event Title");
        ValidationUtil.requireNonNull(ev.getEventDate(), "Event Date");
        if (ev.getEndDate() != null && ev.getEndDate().isBefore(ev.getEventDate())) {
            throw new IllegalArgumentException("Event end date cannot be before start date.");
        }
        ev.setTitle(ev.getTitle().trim());
        ev.setCreatedBy(SessionManager.getCurrentUserId());
        int id = dashboardDAO.createEvent(ev);
        auditService.log("CREATE_EVENT", "SCHOOL_EVENT", String.valueOf(id), "Created event: " + ev.getTitle());
        return id;
    }

    public void deleteEvent(int eventId) {
        SessionManager.requireRole("ADMIN");
        dashboardDAO.deleteEvent(eventId);
        auditService.log("DELETE_EVENT", "SCHOOL_EVENT", String.valueOf(eventId), "Deleted school event.");
    }
}
