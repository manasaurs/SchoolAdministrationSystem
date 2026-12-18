package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.UserDAO;
import com.school.model.User;
import com.school.util.PasswordUtil;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.Optional;

/**
 * Handles secure authentication, password verification, login auditing, and logout.
 */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();
    private final AuditService auditService = new AuditService();

    public User login(String username, String plainPassword) {
        ValidationUtil.requireNonBlank(username, "Username");
        ValidationUtil.requireNonBlank(plainPassword, "Password");

        Optional<User> userOpt = userDAO.findByUsername(username.trim());
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        User user = userOpt.get();
        if (!user.isActive()) {
            throw new IllegalStateException("This user account is deactivated. Contact the Administrator.");
        }

        if (!PasswordUtil.verifyPassword(plainPassword, user.getPasswordHash())) {
            auditService.log("LOGIN_FAILED", "USER", String.valueOf(user.getUserId()),
                    "Failed login attempt for username: " + username.trim());
            throw new IllegalArgumentException("Invalid username or password.");
        }

        DBConnection.executeInTransaction(() -> {
            userDAO.updateLastLogin(user.getUserId());
            return null;
        });

        SessionManager.startSession(user);
        auditService.log("LOGIN_SUCCESS", "USER", String.valueOf(user.getUserId()),
                "User logged in with role " + user.getRoleName());
        return user;
    }

    public void changeOwnPassword(String currentPassword, String newPassword) {
        if (!SessionManager.isAuthenticated()) {
            throw new SecurityException("Not logged in.");
        }
        ValidationUtil.requireNonBlank(currentPassword, "Current Password");
        ValidationUtil.requireNonBlank(newPassword, "New Password");
        if (newPassword.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters long.");
        }

        User current = userDAO.findById(SessionManager.getCurrentUserId())
                .orElseThrow(() -> new IllegalStateException("User record not found."));

        if (!PasswordUtil.verifyPassword(currentPassword, current.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }

        String hashed = PasswordUtil.hashPassword(newPassword);
        userDAO.updatePassword(current.getUserId(), hashed);
        auditService.log("PASSWORD_CHANGED", "USER", String.valueOf(current.getUserId()),
                "User updated own password.");
    }

    public void logout() {
        if (SessionManager.isAuthenticated()) {
            User u = SessionManager.getCurrentUser();
            auditService.log("LOGOUT", "USER", String.valueOf(u.getUserId()),
                    "User logged out: " + u.getUsername());
            SessionManager.endSession();
        }
    }
}
