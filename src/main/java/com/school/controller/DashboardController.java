package com.school.controller;

import com.school.model.DashboardStats;
import com.school.service.DashboardService;

/**
 * MVC Controller coordinating dashboard statistics and navigation refresh.
 */
public class DashboardController {

    private final DashboardService dashboardService = new DashboardService();

    public DashboardStats loadDashboardData() {
        return dashboardService.getDashboardStats();
    }
}
