package com.school.view;

import com.school.config.AppConfig;
import com.school.controller.LoginController;
import com.school.model.User;
import com.school.service.AuthService;
import com.school.util.SessionManager;
import com.school.view.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main Application Shell with Navy Sidebar Navigation, Top Bar,
 * Role-Based Module Access Control, and Dynamic CardLayout Views.
 */
public class MainDashboardFrame extends JFrame {

    private final User currentUser;
    private final LoginController loginController = new LoginController();
    private final AuthService authService = new AuthService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, RefreshablePanel> panels = new LinkedHashMap<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel activePageLabel = new JLabel("Dashboard");

    public MainDashboardFrame(User user) {
        this.currentUser = user;
        setTitle("SAMS - " + AppConfig.getSchoolName() + " [" + user.getRoleName() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 840);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        initUI();
        navigateTo("DASHBOARD");
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_LIGHT_GREY);

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY_PRIMARY);
        sidebar.setPreferredSize(new Dimension(235, 0));

        JPanel brandBox = new JPanel();
        brandBox.setBackground(UITheme.NAVY_DARK);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createEmptyBorder(18, 16, 18, 16));
        JLabel appLogo = new JLabel("SAMS");
        appLogo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        appLogo.setForeground(UITheme.SKY_ACCENT);
        JLabel schoolLbl = new JLabel("<html>" + AppConfig.getSchoolName() + "</html>");
        schoolLbl.setFont(UITheme.FONT_SMALL);
        schoolLbl.setForeground(new Color(203, 213, 225));
        brandBox.add(appLogo);
        brandBox.add(Box.createVerticalStrut(4));
        brandBox.add(schoolLbl);

        JPanel navList = new JPanel();
        navList.setBackground(UITheme.NAVY_PRIMARY);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));

        registerRoleModules(navList);

        JPanel sideFooter = new JPanel(new BorderLayout());
        sideFooter.setBackground(UITheme.NAVY_DARK);
        sideFooter.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));
        JLabel sessionLbl = new JLabel("<html>Signed in as:<br><b>" + currentUser.getFullName()
                + "</b><br><span style='color:#38BDF8'>" + currentUser.getRoleName() + "</span></html>");
        sessionLbl.setFont(UITheme.FONT_SMALL);
        sessionLbl.setForeground(UITheme.WHITE);
        sideFooter.add(sessionLbl, BorderLayout.CENTER);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(sideFooter, BorderLayout.SOUTH);

        // Top Navigation Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UITheme.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_GREY),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));

        activePageLabel.setFont(UITheme.FONT_SUBTITLE);
        activePageLabel.setForeground(UITheme.NAVY_PRIMARY);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);
        JLabel rolePill = new JLabel(" " + currentUser.getRoleName() + " ");
        rolePill.setOpaque(true);
        rolePill.setBackground(UITheme.SKY_LIGHT);
        rolePill.setForeground(UITheme.NAVY_PRIMARY);
        rolePill.setFont(UITheme.FONT_BODY_BOLD);
        rolePill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JButton changePwBtn = UITheme.secondaryButton("Change Password");
        JButton logoutBtn = UITheme.dangerButton("Logout");

        rightControls.add(rolePill);
        rightControls.add(changePwBtn);
        rightControls.add(logoutBtn);

        topBar.add(activePageLabel, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(UITheme.BG_LIGHT_GREY);
        mainArea.add(topBar, BorderLayout.NORTH);
        mainArea.add(contentArea, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);

        changePwBtn.addActionListener(e -> openChangePasswordDialog());
        logoutBtn.addActionListener(e -> performLogout());
    }

    private void registerRoleModules(JPanel navList) {
        addModule(navList, "DASHBOARD", "Dashboard", new DashboardHomePanel());

        if (SessionManager.isAdmin()) {
            addModule(navList, "STUDENTS", "Students", new StudentPanel());
            addModule(navList, "TEACHERS", "Teachers", new TeacherPanel());
            addModule(navList, "PARENTS", "Parents", new ParentPanel());
            addModule(navList, "CLASSES", "Classes & Subjects", new ClassSubjectPanel());
            addModule(navList, "ATTENDANCE", "Attendance", new AttendancePanel());
            addModule(navList, "FEES", "Fees & Finance", new FeePanel());
            addModule(navList, "EXAMS", "Examinations", new ExamPanel());
            addModule(navList, "TIMETABLE", "Timetable", new TimetablePanel());
            addModule(navList, "LIBRARY", "Library", new LibraryPanel());
            addModule(navList, "TRANSPORT", "Transport", new TransportPanel());
            addModule(navList, "REPORTS", "Reports & Exports", new ReportsPanel());
            addModule(navList, "SETTINGS", "Users & Settings", new SettingsAndUsersPanel());
        } else if (SessionManager.isTeacher()) {
            addModule(navList, "STUDENTS", "Students", new StudentPanel());
            addModule(navList, "TEACHERS", "Faculty & Subjects", new TeacherPanel());
            addModule(navList, "CLASSES", "Classes & Subjects", new ClassSubjectPanel());
            addModule(navList, "ATTENDANCE", "Attendance", new AttendancePanel());
            addModule(navList, "EXAMS", "Examinations", new ExamPanel());
            addModule(navList, "TIMETABLE", "Timetable", new TimetablePanel());
            addModule(navList, "LIBRARY", "Library", new LibraryPanel());
            addModule(navList, "REPORTS", "Reports & Exports", new ReportsPanel());
        } else if (SessionManager.isAccountant()) {
            addModule(navList, "FEES", "Fees & Finance", new FeePanel());
            addModule(navList, "TRANSPORT", "Transport Fees", new TransportPanel());
            addModule(navList, "REPORTS", "Reports & Exports", new ReportsPanel());
        }
    }

    private void addModule(JPanel navList, String key, String label, RefreshablePanel panel) {
        panels.put(key, panel);
        contentArea.add((Component) panel, key);

        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(UITheme.FONT_BODY_BOLD);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(UITheme.NAVY_PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(215, 40));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
    }

    private void navigateTo(String key) {
        RefreshablePanel panel = panels.get(key);
        if (panel == null) return;

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            JButton b = entry.getValue();
            b.setBackground(active ? UITheme.SKY_ACCENT : UITheme.NAVY_PRIMARY);
            b.setForeground(UITheme.WHITE);
            if (active) {
                activePageLabel.setText(b.getText());
            }
        }
        cardLayout.show(contentArea, key);
        panel.refreshData();
    }

    private void openChangePasswordDialog() {
        JPanel p = new JPanel(new GridLayout(2, 2, 8, 8));
        JPasswordField curPw = new JPasswordField(14);
        JPasswordField newPw = new JPasswordField(14);
        p.add(new JLabel("Current Password:"));
        p.add(curPw);
        p.add(new JLabel("New Password:"));
        p.add(newPw);

        int res = JOptionPane.showConfirmDialog(this, p, "Change Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                authService.changeOwnPassword(new String(curPw.getPassword()), new String(newPw.getPassword()));
                UITheme.showSuccess(this, "Password changed successfully.");
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void performLogout() {
        int res = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            loginController.logout();
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }
}
