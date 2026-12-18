package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.SystemSettingDAO;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.Map;

public class SystemSettingService {

    private final SystemSettingDAO settingDAO = new SystemSettingDAO();
    private final AuditService auditService = new AuditService();

    public Map<String, String> getAllSettings() {
        return settingDAO.findAll();
    }

    public String getSetting(String key, String defaultValue) {
        return settingDAO.getValue(key, defaultValue);
    }

    public void saveSettings(Map<String, String> settings) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonNull(settings, "Settings");
        DBConnection.executeInTransaction(() -> {
            for (Map.Entry<String, String> entry : settings.entrySet()) {
                ValidationUtil.requireNonBlank(entry.getKey(), "Setting key");
                settingDAO.upsert(entry.getKey().trim(),
                        entry.getValue() == null ? "" : entry.getValue().trim(),
                        null);
            }
            auditService.log("UPDATE_SETTINGS", "SYSTEM_SETTINGS", "GLOBAL",
                    "Updated " + settings.size() + " system settings.");
            return null;
        });
    }
}
