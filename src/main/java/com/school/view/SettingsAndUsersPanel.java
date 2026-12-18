package com.school.view;

import com.school.model.AuditLog;
import com.school.model.Role;
import com.school.model.SchoolEvent;
import com.school.model.User;
import com.school.service.AuditService;
import com.school.service.DashboardService;
import com.school.service.SystemSettingService;
import com.school.service.UserService;
import com.school.view.components.DatePickerUtil;
import com.school.view.theme.UITheme;
import com.toedter.calendar.JDateChooser;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Administrator-only Console: User Accounts & Roles, System Settings,
 * School Events Calendar, and Security Audit Logs.
 */
public class SettingsAndUsersPanel extends JPanel implements RefreshablePanel {

    private final UserService userService = new UserService();
    private final SystemSettingService settingService = new SystemSettingService();
    private final DashboardService dashboardService = new DashboardService();
    private final AuditService auditService = new AuditService();

    // Users Tab
    private final JTextField userSearchField = new JTextField(14);
    private final DefaultTableModel userModel = new DefaultTableModel(
            new String[]{"ID", "Username", "Full Name", "Role", "Email", "Phone", "Active", "Last Login"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable userTable = new JTable(userModel);
    private Integer selectedUserId = null;
    private final JTextField usernameField = new JTextField(14);
    private final JPasswordField passwordField = new JPasswordField(14);
    private final JTextField fullNameField = new JTextField(14);
    private final JTextField emailField = new JTextField(14);
    private final JTextField phoneField = new JTextField(14);
    private final JComboBox<Role> roleCombo = new JComboBox<>();
    private final JCheckBox activeCheck = new JCheckBox("Account Active", true);

    // System Settings Tab
    private final JTextField schoolNameField = new JTextField(28);
    private final JTextField schoolAddressField = new JTextField(28);
    private final JTextField schoolPhoneField = new JTextField(18);
    private final JTextField schoolEmailField = new JTextField(22);
    private final JTextField finePerDayField = new JTextField(10);
    private final JTextField maxIssueDaysField = new JTextField(10);

    // Events Tab
    private final JTextField eventTitleField = new JTextField(16);
    private final JComboBox<String> eventTypeCombo = new JComboBox<>(
            new String[]{"Academic", "Holiday", "Sports", "Cultural", "Examination", "Meeting"});
    private final JDateChooser eventDateChooser = DatePickerUtil.createDateChooser(LocalDate.now().plusDays(5));
    private final JTextArea eventDescArea = new JTextArea(2, 20);
    private final DefaultTableModel eventModel = new DefaultTableModel(
            new String[]{"ID", "Title", "Type", "Date", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable eventTable = new JTable(eventModel);

    // Audit Logs Tab
    private final DefaultTableModel auditModel = new DefaultTableModel(
            new String[]{"Log ID", "Timestamp", "Username", "Action", "Entity", "Entity ID", "Details"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public SettingsAndUsersPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("User Accounts, System Settings & Audit Logs"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("User Accounts", buildUsersTab());
        tabs.addTab("System Settings", buildSettingsTab());
        tabs.addTab("School Events", buildEventsTab());
        tabs.addTab("Audit Logs", buildAuditTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildUsersTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel left = UITheme.createCardPanel();
        left.setLayout(new BorderLayout(0, 8));
        JPanel sBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        sBar.setOpaque(false);
        UITheme.setEmptyPlaceholder(userSearchField, "Search username, name, role...");
        JButton sBtn = UITheme.primaryButton("Search");
        JButton resetPwBtn = UITheme.accentButton("Reset Password");
        JButton delBtn = UITheme.dangerButton("Delete User");
        sBar.add(userSearchField);
        sBar.add(sBtn);
        sBar.add(resetPwBtn);
        sBar.add(delBtn);

        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userTable.getColumnModel().getColumn(0).setMaxWidth(45);
        left.add(sBar, BorderLayout.NORTH);
        left.add(UITheme.wrapTable(userTable), BorderLayout.CENTER);

        JPanel right = UITheme.createCardPanel();
        right.setLayout(new BorderLayout(0, 8));
        JLabel fTitle = new JLabel("User Account Details");
        fTitle.setFont(UITheme.FONT_SUBTITLE);
        fTitle.setForeground(UITheme.NAVY_PRIMARY);
        right.add(fTitle, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(grid, gbc, r++, "Username *:", usernameField);
        addRow(grid, gbc, r++, "Password (new):", passwordField);
        addRow(grid, gbc, r++, "Full Name *:", fullNameField);
        addRow(grid, gbc, r++, "Email:", emailField);
        addRow(grid, gbc, r++, "Phone:", phoneField);
        addRow(grid, gbc, r++, "Role *:", roleCombo);
        gbc.gridx = 1;
        gbc.gridy = r;
        grid.add(activeCheck, gbc);

        JButton clearBtn = UITheme.secondaryButton("New / Clear");
        JButton saveBtn = UITheme.primaryButton("Save User");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(clearBtn);
        btns.add(saveBtn);
        right.add(grid, BorderLayout.CENTER);
        right.add(btns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.62);
        split.setDividerSize(8);
        split.setBorder(null);
        p.add(split, BorderLayout.CENTER);

        sBtn.addActionListener(e -> loadUsers());
        clearBtn.addActionListener(e -> clearUserForm());
        saveBtn.addActionListener(e -> saveUser());
        resetPwBtn.addActionListener(e -> resetPassword());
        delBtn.addActionListener(e -> deleteUser());
        userTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedUser();
        });
        return p;
    }

    private JPanel buildSettingsTab() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 10, 6, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        addRow(card, gbc, r++, "School Name:", schoolNameField);
        addRow(card, gbc, r++, "School Address:", schoolAddressField);
        addRow(card, gbc, r++, "School Phone:", schoolPhoneField);
        addRow(card, gbc, r++, "School Email:", schoolEmailField);
        addRow(card, gbc, r++, "Library Fine / Day:", finePerDayField);
        addRow(card, gbc, r++, "Max Book Issue Days:", maxIssueDaysField);

        JButton saveBtn = UITheme.primaryButton("Save System Settings");
        gbc.gridx = 1;
        gbc.gridy = r;
        card.add(saveBtn, gbc);

        outer.add(card, BorderLayout.NORTH);
        saveBtn.addActionListener(e -> saveSettings());
        return outer;
    }

    private JPanel buildEventsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton addBtn = UITheme.primaryButton("Add Event");
        JButton delBtn = UITheme.dangerButton("Delete Selected");
        bar.add(new JLabel("Title:"));
        bar.add(eventTitleField);
        bar.add(new JLabel("Type:"));
        bar.add(eventTypeCombo);
        bar.add(new JLabel("Date:"));
        bar.add(eventDateChooser);
        bar.add(new JLabel("Details:"));
        bar.add(new JScrollPane(eventDescArea));
        bar.add(addBtn);
        bar.add(delBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        eventTable.getColumnModel().getColumn(0).setMaxWidth(45);
        card.add(UITheme.wrapTable(eventTable), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        addBtn.addActionListener(e -> {
            try {
                SchoolEvent ev = new SchoolEvent();
                ev.setTitle(eventTitleField.getText());
                ev.setEventType((String) eventTypeCombo.getSelectedItem());
                ev.setEventDate(DatePickerUtil.getLocalDate(eventDateChooser));
                ev.setDescription(eventDescArea.getText().trim());
                dashboardService.createEvent(ev);
                eventTitleField.setText("");
                eventDescArea.setText("");
                loadEvents();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        });

        delBtn.addActionListener(e -> {
            int row = eventTable.getSelectedRow();
            if (row < 0) return;
            int id = (int) eventModel.getValueAt(row, 0);
            if (UITheme.confirmDelete(this, "event '" + eventModel.getValueAt(row, 1) + "'")) {
                dashboardService.deleteEvent(id);
                loadEvents();
            }
        });
        return p;
    }

    private JPanel buildAuditTab() {
        JPanel p = UITheme.createCardPanel();
        p.setLayout(new BorderLayout(0, 8));
        JButton refreshBtn = UITheme.secondaryButton("Refresh Audit Logs");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.setOpaque(false);
        top.add(refreshBtn);
        p.add(top, BorderLayout.NORTH);
        p.add(UITheme.wrapTable(new JTable(auditModel)), BorderLayout.CENTER);
        refreshBtn.addActionListener(e -> loadAuditLogs());
        return p;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        panel.add(UITheme.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    @Override
    public void refreshData() {
        roleCombo.removeAllItems();
        for (Role r : userService.getAllRoles()) {
            roleCombo.addItem(r);
        }
        loadUsers();
        loadSettings();
        loadEvents();
        loadAuditLogs();
    }

    private void loadUsers() {
        userModel.setRowCount(0);
        for (User u : userService.getAllUsers(userSearchField.getText())) {
            userModel.addRow(new Object[]{
                    u.getUserId(), u.getUsername(), u.getFullName(), u.getRoleName(),
                    u.getEmail() != null ? u.getEmail() : "-",
                    u.getPhone() != null ? u.getPhone() : "-",
                    u.isActive() ? "Yes" : "No",
                    u.getLastLogin() != null ? u.getLastLogin().toString() : "Never"
            });
        }
    }

    private void loadSelectedUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) return;
        selectedUserId = (int) userModel.getValueAt(row, 0);
        usernameField.setText(String.valueOf(userModel.getValueAt(row, 1)));
        usernameField.setEditable(false);
        passwordField.setText("");
        fullNameField.setText(String.valueOf(userModel.getValueAt(row, 2)));
        String roleName = String.valueOf(userModel.getValueAt(row, 3));
        for (int i = 0; i < roleCombo.getItemCount(); i++) {
            if (roleCombo.getItemAt(i).getRoleName().equalsIgnoreCase(roleName)) {
                roleCombo.setSelectedIndex(i);
                break;
            }
        }
        String em = String.valueOf(userModel.getValueAt(row, 4));
        emailField.setText("-".equals(em) ? "" : em);
        String ph = String.valueOf(userModel.getValueAt(row, 5));
        phoneField.setText("-".equals(ph) ? "" : ph);
        activeCheck.setSelected("Yes".equals(userModel.getValueAt(row, 6)));
    }

    private void clearUserForm() {
        selectedUserId = null;
        userTable.clearSelection();
        usernameField.setEditable(true);
        usernameField.setText("");
        passwordField.setText("");
        fullNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        activeCheck.setSelected(true);
    }

    private void saveUser() {
        try {
            Role role = (Role) roleCombo.getSelectedItem();
            if (role == null) return;
            User u = new User();
            if (selectedUserId != null) u.setUserId(selectedUserId);
            u.setUsername(usernameField.getText());
            u.setFullName(fullNameField.getText());
            u.setEmail(emailField.getText());
            u.setPhone(phoneField.getText());
            u.setRoleId(role.getRoleId());
            u.setActive(activeCheck.isSelected());

            if (selectedUserId == null) {
                userService.createUser(u, new String(passwordField.getPassword()));
                UITheme.showSuccess(this, "User account created.");
            } else {
                userService.updateUser(u);
                UITheme.showSuccess(this, "User account updated.");
            }
            clearUserForm();
            loadUsers();
            loadAuditLogs();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void resetPassword() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            UITheme.showWarning(this, "Select a user first.");
            return;
        }
        int id = (int) userModel.getValueAt(row, 0);
        String newPw = JOptionPane.showInputDialog(this, "Enter new password (min 6 characters):");
        if (newPw == null) return;
        try {
            userService.resetPassword(id, newPw);
            UITheme.showSuccess(this, "Password reset successfully.");
            loadAuditLogs();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) userModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "user '" + userModel.getValueAt(row, 1) + "'")) {
            try {
                userService.deleteUser(id);
                clearUserForm();
                loadUsers();
                loadAuditLogs();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void loadSettings() {
        Map<String, String> map = settingService.getAllSettings();
        schoolNameField.setText(map.getOrDefault("school.name", "Greenwood International Academy"));
        schoolAddressField.setText(map.getOrDefault("school.address", ""));
        schoolPhoneField.setText(map.getOrDefault("school.phone", ""));
        schoolEmailField.setText(map.getOrDefault("school.email", ""));
        finePerDayField.setText(map.getOrDefault("library.fine_per_day", "5.00"));
        maxIssueDaysField.setText(map.getOrDefault("library.max_issue_days", "14"));
    }

    private void saveSettings() {
        try {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("school.name", schoolNameField.getText());
            map.put("school.address", schoolAddressField.getText());
            map.put("school.phone", schoolPhoneField.getText());
            map.put("school.email", schoolEmailField.getText());
            map.put("library.fine_per_day", finePerDayField.getText());
            map.put("library.max_issue_days", maxIssueDaysField.getText());
            settingService.saveSettings(map);
            UITheme.showSuccess(this, "System settings saved to MySQL.");
            loadAuditLogs();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void loadEvents() {
        eventModel.setRowCount(0);
        for (SchoolEvent ev : dashboardService.getAllEvents()) {
            eventModel.addRow(new Object[]{
                    ev.getEventId(), ev.getTitle(), ev.getEventType(), ev.getEventDate(), ev.getDescription()
            });
        }
    }

    private void loadAuditLogs() {
        auditModel.setRowCount(0);
        for (AuditLog log : auditService.getRecentLogs(100)) {
            auditModel.addRow(new Object[]{
                    log.getLogId(), log.getCreatedAt(), log.getUsername(),
                    log.getAction(), log.getEntityType(), log.getEntityId(), log.getDetails()
            });
        }
    }
}
