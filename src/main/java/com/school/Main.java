package com.school;

import com.school.config.AppConfig;
import com.school.util.SampleDataSeeder;
import com.school.view.LoginFrame;
import com.school.view.theme.UITheme;

import javax.swing.SwingUtilities;

/**
 * Application entry point for School Administration Management System (SAMS).
 */
public class Main {

    public static void main(String[] args) {
        AppConfig.load();
        SampleDataSeeder.seedDefaultUsersIfEmpty();
        UITheme.setupLookAndFeel();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
