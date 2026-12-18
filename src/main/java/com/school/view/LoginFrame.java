package com.school.view;

import com.school.config.AppConfig;
import com.school.controller.LoginController;
import com.school.model.User;
import com.school.util.SampleDataSeeder;
import com.school.view.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Role-based Login screen with live MySQL status indicator, interactive DB setup, and BCrypt authentication.
 */
public class LoginFrame extends JFrame {

    private final LoginController loginController = new LoginController();
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = UITheme.primaryButton("Sign In");
    private final JButton checkDbButton = UITheme.secondaryButton("Test DB");
    private final JButton configDbButton = UITheme.accentButton("Configure DB");
    private final JLabel dbStatusLabel = new JLabel("Checking database connection...");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame() {
        setTitle("SAMS - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 540);
        setMinimumSize(new Dimension(780, 500));
        setLocationRelativeTo(null);
        initUI();
        checkDatabaseConnectionAsync();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_LIGHT_GREY);

        // Left Branding Panel (Navy Blue)
        JPanel leftPanel = new JPanel();
        leftPanel.setBackground(UITheme.NAVY_PRIMARY);
        leftPanel.setPreferredSize(new Dimension(340, 0));
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(48, 32, 36, 32));

        JLabel badge = new JLabel("SAMS");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 34));
        badge.setForeground(UITheme.SKY_ACCENT);

        JLabel appTitle = new JLabel("<html>" + AppConfig.getSchoolName() + "</html>");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        appTitle.setForeground(UITheme.WHITE);

        JLabel tagline = new JLabel("<html><p style='margin-top:8px;'>Centralized School Administration Management System for Students, Academics, Attendance, Finance, Examinations, Library & Transport.</p></html>");
        tagline.setFont(UITheme.FONT_BODY);
        tagline.setForeground(new Color(203, 213, 225));

        JLabel rolesInfo = new JLabel("<html><br><b>Supported Roles:</b><br>• Administrator (Full Access)<br>• Teacher (Academics & Attendance)<br>• Accountant (Fees & Finance)</html>");
        rolesInfo.setFont(UITheme.FONT_SMALL);
        rolesInfo.setForeground(new Color(148, 163, 184));

        leftPanel.add(badge);
        leftPanel.add(Box.createVerticalStrut(10));
        leftPanel.add(appTitle);
        leftPanel.add(Box.createVerticalStrut(12));
        leftPanel.add(tagline);
        leftPanel.add(Box.createVerticalGlue());
        leftPanel.add(rolesInfo);

        // Right Login Form Panel
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new GridBagLayout());
        card.setPreferredSize(new Dimension(440, 410));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel heading = new JLabel("Welcome Back");
        heading.setFont(UITheme.FONT_TITLE);
        heading.setForeground(UITheme.NAVY_PRIMARY);

        JLabel sub = new JLabel("Sign in with your school credentials");
        sub.setFont(UITheme.FONT_SMALL);
        sub.setForeground(UITheme.TEXT_SECONDARY);

        UITheme.setEmptyPlaceholder(usernameField, "Enter username (e.g., admin)");
        UITheme.setEmptyPlaceholder(passwordField, "Enter password");
        usernameField.setPreferredSize(new Dimension(280, 36));
        passwordField.setPreferredSize(new Dimension(280, 36));

        errorLabel.setForeground(UITheme.DANGER);
        errorLabel.setFont(UITheme.FONT_SMALL);

        loginButton.setPreferredSize(new Dimension(280, 38));
        getRootPane().setDefaultButton(loginButton);

        JPanel statusRow = new JPanel(new BorderLayout(8, 0));
        statusRow.setOpaque(false);
        dbStatusLabel.setFont(UITheme.FONT_SMALL);
        dbStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        checkDbButton.setFont(UITheme.FONT_SMALL);
        configDbButton.setFont(UITheme.FONT_SMALL);

        JPanel dbBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        dbBtns.setOpaque(false);
        dbBtns.add(checkDbButton);
        dbBtns.add(configDbButton);

        statusRow.add(dbStatusLabel, BorderLayout.CENTER);
        statusRow.add(dbBtns, BorderLayout.EAST);

        gbc.gridy = 0;
        card.add(heading, gbc);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 6, 14, 6);
        card.add(sub, gbc);

        gbc.insets = new Insets(4, 6, 2, 6);
        gbc.gridy = 2;
        card.add(UITheme.fieldLabel("Username"), gbc);
        gbc.gridy = 3;
        card.add(usernameField, gbc);

        gbc.gridy = 4;
        card.add(UITheme.fieldLabel("Password"), gbc);
        gbc.gridy = 5;
        card.add(passwordField, gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(6, 6, 4, 6);
        card.add(errorLabel, gbc);

        gbc.gridy = 7;
        gbc.insets = new Insets(6, 6, 10, 6);
        card.add(loginButton, gbc);

        gbc.gridy = 8;
        gbc.insets = new Insets(8, 6, 2, 6);
        card.add(statusRow, gbc);

        rightWrapper.add(card);

        root.add(leftPanel, BorderLayout.WEST);
        root.add(rightWrapper, BorderLayout.CENTER);
        setContentPane(root);

        loginButton.addActionListener(e -> performLogin());
        checkDbButton.addActionListener(e -> checkDatabaseConnectionAsync());
        configDbButton.addActionListener(e -> openDatabaseConfigDialog());
    }

    private void openDatabaseConfigDialog() {
        JDialog dialog = new JDialog(this, "MySQL Database Setup", true);
        dialog.setSize(520, 310);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.WHITE);
        UITheme.setPadding(panel, 16, 18, 16, 18);

        JTextField urlField = new JTextField(AppConfig.getDbUrl(), 28);
        JTextField userField = new JTextField(AppConfig.getDbUsername(), 20);
        JPasswordField pwField = new JPasswordField(AppConfig.getDbPassword(), 20);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.28;
        panel.add(UITheme.fieldLabel("JDBC URL:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.72;
        panel.add(urlField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.28;
        panel.add(UITheme.fieldLabel("MySQL User:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.72;
        panel.add(userField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.28;
        panel.add(UITheme.fieldLabel("MySQL Password:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.72;
        panel.add(pwField, gbc);

        JButton saveOnlyBtn = UITheme.secondaryButton("Save & Test");
        JButton initAndSeedBtn = UITheme.successButton("Initialize Schema & Sample Data");
        JButton cancelBtn = UITheme.secondaryButton("Close");

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(saveOnlyBtn);
        btnRow.add(initAndSeedBtn);
        btnRow.add(cancelBtn);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 6, 4, 6);
        panel.add(btnRow, gbc);

        saveOnlyBtn.addActionListener(e -> {
            try {
                AppConfig.saveExternalConfig(urlField.getText(), userField.getText(), new String(pwField.getPassword()));
                SampleDataSeeder.seedDefaultUsersIfEmpty();
                checkDatabaseConnectionAsync();
                String status = loginController.checkDatabaseStatus();
                if (loginController.isDatabaseConnected()) {
                    UITheme.showSuccess(dialog, "Saved to config/application.properties.\n" + status);
                    dialog.dispose();
                } else {
                    UITheme.showWarning(dialog, "Config saved, but connection failed:\n" + status);
                }
            } catch (Exception ex) {
                UITheme.showError(dialog, "Error saving config: " + ex.getMessage());
            }
        });

        initAndSeedBtn.addActionListener(e -> {
            initAndSeedBtn.setEnabled(false);
            initAndSeedBtn.setText("Initializing...");
            new SwingWorker<Void, Void>() {
                private Exception err;

                @Override
                protected Void doInBackground() {
                    try {
                        SampleDataSeeder.initializeDatabaseAndSeed(
                                urlField.getText().trim(),
                                userField.getText().trim(),
                                new String(pwField.getPassword())
                        );
                    } catch (Exception ex) {
                        err = ex;
                    }
                    return null;
                }

                @Override
                protected void done() {
                    initAndSeedBtn.setEnabled(true);
                    initAndSeedBtn.setText("Initialize Schema & Sample Data");
                    if (err != null) {
                        UITheme.showError(dialog, "Database initialization failed:\n" + err.getMessage());
                    } else {
                        checkDatabaseConnectionAsync();
                        UITheme.showSuccess(dialog,
                                "Schema created and sample records seeded!\n" +
                                "Login with admin / Admin@123 (or teacher1 / Teacher@123).");
                        dialog.dispose();
                    }
                }
            }.execute();
        });

        cancelBtn.addActionListener(e -> dialog.dispose());
        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private void checkDatabaseConnectionAsync() {
        dbStatusLabel.setText("Checking MySQL...");
        dbStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        checkDbButton.setEnabled(false);

        new SwingWorker<Boolean, Void>() {
            private String details;

            @Override
            protected Boolean doInBackground() {
                details = loginController.checkDatabaseStatus();
                return loginController.isDatabaseConnected();
            }

            @Override
            protected void done() {
                checkDbButton.setEnabled(true);
                try {
                    boolean ok = get();
                    if (ok) {
                        dbStatusLabel.setText("DB Online");
                        dbStatusLabel.setForeground(UITheme.SUCCESS);
                        dbStatusLabel.setToolTipText(details);
                    } else {
                        dbStatusLabel.setText("DB Offline");
                        dbStatusLabel.setForeground(UITheme.DANGER);
                        dbStatusLabel.setToolTipText(details);
                    }
                } catch (Exception ex) {
                    dbStatusLabel.setText("DB Check Failed");
                    dbStatusLabel.setForeground(UITheme.DANGER);
                }
            }
        }.execute();
    }

    private void performLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        errorLabel.setText(" ");
        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");

        new SwingWorker<User, Void>() {
            private Exception error;

            @Override
            protected User doInBackground() {
                try {
                    return loginController.authenticate(username, password);
                } catch (Exception ex) {
                    error = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Sign In");
                if (error != null) {
                    errorLabel.setText(error.getMessage());
                    passwordField.setText("");
                    passwordField.requestFocusInWindow();
                    return;
                }
                try {
                    User user = get();
                    if (user != null) {
                        dispose();
                        SwingUtilities.invokeLater(() -> new MainDashboardFrame(user).setVisible(true));
                    }
                } catch (Exception ex) {
                    errorLabel.setText("Login failed: " + ex.getMessage());
                }
            }
        }.execute();
    }
}
