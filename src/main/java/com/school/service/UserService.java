package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.RoleDAO;
import com.school.dao.UserDAO;
import com.school.model.Role;
import com.school.model.User;
import com.school.util.PasswordUtil;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;

/**
 * Administrative service for managing user accounts and roles.
 */
public class UserService {

    private final UserDAO userDAO = new UserDAO();
    private final RoleDAO roleDAO = new RoleDAO();
    private final AuditService auditService = new AuditService();

    public List<User> getAllUsers(String search) {
        SessionManager.requireRole("ADMIN");
        return userDAO.findAll(search);
    }

    public List<Role> getAllRoles() {
        SessionManager.requireRole("ADMIN");
        return roleDAO.findAll();
    }

    public int createUser(User user, String plainPassword) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(user.getUsername(), "Username");
        ValidationUtil.requireNonBlank(plainPassword, "Password");
        if (plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        ValidationUtil.requireNonBlank(user.getFullName(), "Full Name");
        ValidationUtil.requireValidEmail(user.getEmail(), false);
        ValidationUtil.requireValidPhone(user.getPhone(), "Phone", false);

        if (userDAO.findByUsername(user.getUsername().trim()).isPresent()) {
            throw new IllegalArgumentException("Username '" + user.getUsername().trim() + "' already exists.");
        }

        user.setUsername(user.getUsername().trim());
        user.setFullName(user.getFullName().trim());
        user.setEmail(ValidationUtil.safeTrim(user.getEmail()));
        user.setPhone(ValidationUtil.safeTrim(user.getPhone()));
        user.setPasswordHash(PasswordUtil.hashPassword(plainPassword));

        return DBConnection.executeInTransaction(() -> {
            int id = userDAO.create(user);
            auditService.log("CREATE_USER", "USER", String.valueOf(id),
                    "Created user " + user.getUsername() + " (roleId=" + user.getRoleId() + ")");
            return id;
        });
    }

    public void updateUser(User user) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(user.getFullName(), "Full Name");
        ValidationUtil.requireValidEmail(user.getEmail(), false);
        ValidationUtil.requireValidPhone(user.getPhone(), "Phone", false);

        if (SessionManager.getCurrentUserId() != null
                && SessionManager.getCurrentUserId() == user.getUserId()
                && !user.isActive()) {
            throw new IllegalArgumentException("You cannot deactivate your own active admin account.");
        }

        user.setFullName(user.getFullName().trim());
        user.setEmail(ValidationUtil.safeTrim(user.getEmail()));
        user.setPhone(ValidationUtil.safeTrim(user.getPhone()));

        DBConnection.executeInTransaction(() -> {
            userDAO.update(user);
            auditService.log("UPDATE_USER", "USER", String.valueOf(user.getUserId()),
                    "Updated user " + user.getUsername() + ", active=" + user.isActive());
            return null;
        });
    }

    public void resetPassword(int userId, String newPlainPassword) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(newPlainPassword, "New Password");
        if (newPlainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        String hash = PasswordUtil.hashPassword(newPlainPassword);
        DBConnection.executeInTransaction(() -> {
            userDAO.updatePassword(userId, hash);
            auditService.log("RESET_PASSWORD", "USER", String.valueOf(userId), "Administrator reset password.");
            return null;
        });
    }

    public void deleteUser(int userId) {
        SessionManager.requireRole("ADMIN");
        if (SessionManager.getCurrentUserId() != null && SessionManager.getCurrentUserId() == userId) {
            throw new IllegalArgumentException("You cannot delete your own active account.");
        }
        DBConnection.executeInTransaction(() -> {
            userDAO.delete(userId);
            auditService.log("DELETE_USER", "USER", String.valueOf(userId), "Deleted user account.");
            return null;
        });
    }
}
