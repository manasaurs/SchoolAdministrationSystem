package com.school.controller;

import com.school.config.DBConnection;
import com.school.model.User;
import com.school.service.AuthService;

/**
 * MVC Controller mediating login/logout and DB connectivity checks between LoginFrame and AuthService.
 */
public class LoginController {

    private final AuthService authService = new AuthService();

    public User authenticate(String username, String password) {
        return authService.login(username, password);
    }

    public void logout() {
        authService.logout();
    }

    public String checkDatabaseStatus() {
        return DBConnection.testConnectionWithDetails();
    }

    public boolean isDatabaseConnected() {
        return DBConnection.testConnection();
    }
}
