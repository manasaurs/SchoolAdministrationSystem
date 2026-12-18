package com.school.dao;

import com.school.config.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SystemSettingDAO extends BaseDAO {

    public Map<String, String> findAll() {
        String sql = "SELECT setting_key, setting_value FROM system_settings ORDER BY setting_key";
        Map<String, String> map = new LinkedHashMap<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("setting_key"), rs.getString("setting_value"));
                }
            }
            return map;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading system settings: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public String getValue(String key, String defaultValue) {
        String sql = "SELECT setting_value FROM system_settings WHERE setting_key = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getString("setting_value");
                    }
                }
            }
            return defaultValue;
        } catch (SQLException e) {
            throw new DataAccessException("Error reading setting " + key + ": " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void upsert(String key, String value, String description) {
        String sql = "INSERT INTO system_settings (setting_key, setting_value, description) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value), " +
                     "description = COALESCE(VALUES(description), description)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                ps.setString(2, value);
                ps.setString(3, description);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving setting " + key + ": " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }
}
