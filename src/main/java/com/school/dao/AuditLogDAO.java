package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDAO extends BaseDAO {

    public void insert(AuditLog log) {
        String sql = "INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, details) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableInt(ps, 1, log.getUserId());
                ps.setString(2, log.getUsername());
                ps.setString(3, log.getAction());
                ps.setString(4, log.getEntityType());
                ps.setString(5, log.getEntityId());
                ps.setString(6, log.getDetails());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error writing audit log: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<AuditLog> findRecent(int limit) {
        String sql = "SELECT log_id, user_id, username, action, entity_type, entity_id, details, created_at " +
                     "FROM audit_logs ORDER BY created_at DESC LIMIT ?";
        List<AuditLog> logs = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Math.max(1, limit));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        AuditLog log = new AuditLog();
                        log.setLogId(rs.getLong("log_id"));
                        log.setUserId(getNullableInt(rs, "user_id"));
                        log.setUsername(rs.getString("username"));
                        log.setAction(rs.getString("action"));
                        log.setEntityType(rs.getString("entity_type"));
                        log.setEntityId(rs.getString("entity_id"));
                        log.setDetails(rs.getString("details"));
                        log.setCreatedAt(getLocalDateTime(rs, "created_at"));
                        logs.add(log);
                    }
                }
            }
            return logs;
        } catch (SQLException e) {
            throw new DataAccessException("Error reading audit logs: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
