package com.school.util;

import com.school.model.User;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * Holds the authenticated user session and enforces role-based access control.
 */
public final class SessionManager {

    private static volatile User currentUser;
    private static volatile LocalDateTime loginTime;

    private SessionManager() {
    }

    public static void startSession(User user) {
        if (user == null) {
            throw new IllegalArgumentException("Cannot start session for null user.");
        }
        currentUser = user;
        loginTime = LocalDateTime.now();
    }

    public static void endSession() {
        currentUser = null;
        loginTime = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static LocalDateTime getLoginTime() {
        return loginTime;
    }

    public static boolean isAuthenticated() {
        return currentUser != null;
    }

    public static Integer getCurrentUserId() {
        return currentUser != null ? currentUser.getUserId() : null;
    }

    public static String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : "SYSTEM";
    }

    public static String getCurrentRole() {
        return currentUser != null && currentUser.getRoleName() != null
                ? currentUser.getRoleName().toUpperCase()
                : "";
    }

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isTeacher() {
        return "TEACHER".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isAccountant() {
        return "ACCOUNTANT".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean hasRole(String... allowedRoles) {
        if (!isAuthenticated()) {
            return false;
        }
        String role = getCurrentRole();
        return Arrays.stream(allowedRoles).anyMatch(r -> r != null && r.equalsIgnoreCase(role));
    }

    public static void requireRole(String... allowedRoles) {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required. Please log in.");
        }
        if (!hasRole(allowedRoles)) {
            throw new SecurityException("Access denied. Required role: " + String.join(" or ", allowedRoles));
        }
    }
}
