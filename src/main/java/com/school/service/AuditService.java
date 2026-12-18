package com.school.service;

import com.school.dao.AuditLogDAO;
import com.school.model.AuditLog;
import com.school.util.SessionManager;

import java.util.List;

/**
 * Records security and administrative actions into audit_logs.
 */
public class AuditService {

    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public void log(String action, String entityType, String entityId, String details) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(SessionManager.getCurrentUserId());
            log.setUsername(SessionManager.getCurrentUsername());
            log.setAction(action);
            log.setEntityType(entityType);
            log.setEntityId(entityId);
            log.setDetails(details);
            auditLogDAO.insert(log);
        } catch (Exception e) {
            // Do not fail primary business action if audit logging encounters a secondary issue
            System.err.println("Audit logging warning: " + e.getMessage());
        }
    }

    public List<AuditLog> getRecentLogs(int limit) {
        SessionManager.requireRole("ADMIN");
        return auditLogDAO.findRecent(limit);
    }
}
