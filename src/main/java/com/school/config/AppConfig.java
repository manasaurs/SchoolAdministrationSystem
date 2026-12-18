package com.school.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads application and database settings from external configuration files
 * and environment variables without hardcoding credentials in source code.
 */
public final class AppConfig {

    private static final Properties PROPERTIES = new Properties();
    private static volatile boolean loaded = false;

    private AppConfig() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        PROPERTIES.clear();

        // 1. Load classpath defaults if present
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                PROPERTIES.load(in);
            }
        } catch (IOException e) {
            System.err.println("Warning: Failed to load classpath application.properties: " + e.getMessage());
        }

        // 2. Override from external config file if present
        String customPath = System.getenv("SAMS_CONFIG_PATH");
        String[] candidatePaths = customPath != null && !customPath.isBlank()
                ? new String[]{customPath, "config/application.properties", "application.properties"}
                : new String[]{"config/application.properties", "application.properties"};

        for (String path : candidatePaths) {
            File file = new File(path);
            if (file.isFile() && file.canRead()) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    PROPERTIES.load(fis);
                    break;
                } catch (IOException e) {
                    System.err.println("Warning: Failed to read external config " + path + ": " + e.getMessage());
                }
            }
        }

        // 3. Override with environment variables for secure credential injection
        overrideFromEnv("SAMS_DB_URL", "db.url");
        overrideFromEnv("SAMS_DB_USER", "db.username");
        overrideFromEnv("SAMS_DB_PASSWORD", "db.password");

        loaded = true;
    }

    public static synchronized void reload() {
        loaded = false;
        load();
    }

    public static synchronized void saveExternalConfig(String dbUrl, String username, String password) throws IOException {
        if (!loaded) {
            load();
        }
        PROPERTIES.setProperty("db.url", dbUrl.trim());
        PROPERTIES.setProperty("db.username", username.trim());
        PROPERTIES.setProperty("db.password", password != null ? password : "");

        File configDir = new File("config");
        if (!configDir.exists() && !configDir.mkdirs()) {
            throw new IOException("Unable to create config directory.");
        }
        File outFile = new File(configDir, "application.properties");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            PROPERTIES.store(fos, "SAMS External Database Configuration");
        }
        loaded = true;
    }

    private static void overrideFromEnv(String envKey, String propKey) {
        String val = System.getenv(envKey);
        if (val != null) {
            PROPERTIES.setProperty(propKey, val);
        }
    }

    public static String get(String key, String defaultValue) {
        if (!loaded) {
            load();
        }
        return PROPERTIES.getProperty(key, defaultValue);
    }

    public static String getDbUrl() {
        return get("db.url", "jdbc:mysql://localhost:3306/school_management_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    }

    public static String getDbUsername() {
        return get("db.username", "");
    }

    public static String getDbPassword() {
        return get("db.password", "");
    }

    public static int getConnectionTimeoutSeconds() {
        try {
            return Integer.parseInt(get("db.connection.timeoutSeconds", "10"));
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    public static String getSchoolName() {
        return get("app.schoolName", "School Administration Management System");
    }

    public static String getSchoolAddress() {
        return get("app.schoolAddress", "");
    }

    public static String getSchoolPhone() {
        return get("app.schoolPhone", "");
    }

    public static double getLibraryFinePerDay() {
        try {
            return Double.parseDouble(get("app.libraryFinePerDay", "5.00"));
        } catch (NumberFormatException e) {
            return 5.00;
        }
    }
}
