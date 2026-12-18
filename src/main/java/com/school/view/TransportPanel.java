package com.school.view;

import com.school.model.AcademicYear;
import com.school.model.Student;
import com.school.model.StudentTransport;
import com.school.model.TransportRoute;
import com.school.model.TransportStop;
import com.school.model.Vehicle;
import com.school.service.AcademicService;
import com.school.service.StudentService;
import com.school.service.TransportService;
import com.school.util.SessionManager;
import com.school.view.theme.UITheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Transport Management Module: Vehicles & Drivers, Routes & Stops,
 * and Student Route/Fee Assignments.
 */
public class TransportPanel extends JPanel implements RefreshablePanel {

    private final TransportService transportService = new TransportService();
    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();

    // Vehicles
    private final JTextField regField = new JTextField(10);
    private final JTextField vTypeField = new JTextField("School Bus", 10);
    private final JTextField capField = new JTextField("40", 4);
    private final JTextField driverNameField = new JTextField(12);
    private final JTextField driverPhoneField = new JTextField(10);
    private final JTextField licenseField = new JTextField(10);
    private final DefaultTableModel vehicleModel = new DefaultTableModel(
            new String[]{"ID", "Reg. No", "Type", "Capacity", "Driver", "Phone", "License", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable vehicleTable = new JTable(vehicleModel);

    // Routes & Stops
    private final JTextField routeNameField = new JTextField(12);
    private final JComboBox<Object> routeVehicleCombo = new JComboBox<>();
    private final JTextField startPtField = new JTextField(10);
    private final JTextField endPtField = new JTextField(10);
    private final JTextField baseFeeField = new JTextField("1500.00", 7);
    private final DefaultTableModel routeModel = new DefaultTableModel(
            new String[]{"ID", "Route Name", "Vehicle", "Driver", "Start", "End", "Base Fee", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable routeTable = new JTable(routeModel);

    private final JComboBox<TransportRoute> stopRouteCombo = new JComboBox<>();
    private final JTextField stopNameField = new JTextField(12);
    private final JTextField stopOrderField = new JTextField("1", 4);
    private final JTextField pickupField = new JTextField("07:30", 6);
    private final JTextField dropField = new JTextField("15:45", 6);
    private final JTextField stopFeeField = new JTextField("1500.00", 7);
    private final DefaultTableModel stopModel = new DefaultTableModel(
            new String[]{"ID", "Route", "Order", "Stop Name", "Pickup", "Drop", "Stop Fee"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable stopTable = new JTable(stopModel);

    // Student Assignments
    private final JComboBox<Student> assignStudentCombo = new JComboBox<>();
    private final JComboBox<TransportRoute> assignRouteCombo = new JComboBox<>();
    private final JComboBox<TransportStop> assignStopCombo = new JComboBox<>();
    private final JComboBox<AcademicYear> assignYearCombo = new JComboBox<>();
    private final JTextField assignFeeField = new JTextField("1500.00", 8);
    private final DefaultTableModel assignModel = new DefaultTableModel(
            new String[]{"ID", "Adm. No", "Student Name", "Class", "Route", "Stop", "Year", "Monthly Fee", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable assignTable = new JTable(assignModel);

    public TransportPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        add(UITheme.sectionHeader("School Transport Management"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Student Route Assignments", buildAssignTab());
        tabs.addTab("Routes & Stops", buildRoutesTab());
        tabs.addTab("Vehicles & Drivers", buildVehiclesTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildVehiclesTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        boolean admin = SessionManager.isAdmin();
        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton addBtn = UITheme.primaryButton("Add Vehicle");
        JButton delBtn = UITheme.dangerButton("Delete Selected");
        addBtn.setEnabled(admin);
        delBtn.setEnabled(admin);

        bar.add(new JLabel("Reg #:"));
        bar.add(regField);
        bar.add(new JLabel("Type:"));
        bar.add(vTypeField);
        bar.add(new JLabel("Cap:"));
        bar.add(capField);
        bar.add(new JLabel("Driver:"));
        bar.add(driverNameField);
        bar.add(new JLabel("Phone:"));
        bar.add(driverPhoneField);
        bar.add(new JLabel("License:"));
        bar.add(licenseField);
        bar.add(addBtn);
        bar.add(delBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        vehicleTable.getColumnModel().getColumn(0).setMaxWidth(45);
        card.add(UITheme.wrapTable(vehicleTable), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        addBtn.addActionListener(e -> addVehicle());
        delBtn.addActionListener(e -> deleteVehicle());
        return p;
    }

    private JPanel buildRoutesTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);
        boolean admin = SessionManager.isAdmin();

        JPanel topCard = UITheme.createCardPanel();
        topCard.setLayout(new BorderLayout(0, 8));
        JPanel rBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        rBar.setOpaque(false);
        JButton addRouteBtn = UITheme.primaryButton("Add Route");
        JButton delRouteBtn = UITheme.dangerButton("Delete Route");
        addRouteBtn.setEnabled(admin);
        delRouteBtn.setEnabled(admin);
        rBar.add(new JLabel("Route Name:"));
        rBar.add(routeNameField);
        rBar.add(new JLabel("Vehicle:"));
        rBar.add(routeVehicleCombo);
        rBar.add(new JLabel("Start:"));
        rBar.add(startPtField);
        rBar.add(new JLabel("End:"));
        rBar.add(endPtField);
        rBar.add(new JLabel("Base Fee:"));
        rBar.add(baseFeeField);
        rBar.add(addRouteBtn);
        rBar.add(delRouteBtn);
        routeTable.getColumnModel().getColumn(0).setMaxWidth(45);
        topCard.add(rBar, BorderLayout.NORTH);
        topCard.add(UITheme.wrapTable(routeTable), BorderLayout.CENTER);

        JPanel botCard = UITheme.createCardPanel();
        botCard.setLayout(new BorderLayout(0, 8));
        JPanel sBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        sBar.setOpaque(false);
        JButton addStopBtn = UITheme.primaryButton("Add Stop");
        JButton delStopBtn = UITheme.dangerButton("Delete Stop");
        addStopBtn.setEnabled(admin);
        delStopBtn.setEnabled(admin);
        sBar.add(new JLabel("Route:"));
        sBar.add(stopRouteCombo);
        sBar.add(new JLabel("Stop:"));
        sBar.add(stopNameField);
        sBar.add(new JLabel("Order:"));
        sBar.add(stopOrderField);
        sBar.add(new JLabel("Pickup:"));
        sBar.add(pickupField);
        sBar.add(new JLabel("Drop:"));
        sBar.add(dropField);
        sBar.add(new JLabel("Fee:"));
        sBar.add(stopFeeField);
        sBar.add(addStopBtn);
        sBar.add(delStopBtn);
        stopTable.getColumnModel().getColumn(0).setMaxWidth(45);
        botCard.add(sBar, BorderLayout.NORTH);
        botCard.add(UITheme.wrapTable(stopTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, botCard);
        split.setResizeWeight(0.48);
        split.setDividerSize(8);
        split.setBorder(null);
        p.add(split, BorderLayout.CENTER);

        addRouteBtn.addActionListener(e -> addRoute());
        delRouteBtn.addActionListener(e -> deleteRoute());
        addStopBtn.addActionListener(e -> addStop());
        delStopBtn.addActionListener(e -> deleteStop());
        return p;
    }

    private JPanel buildAssignTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(UITheme.BG_LIGHT_GREY);

        JPanel bar = UITheme.createCardPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton assignBtn = UITheme.successButton("Assign Student");
        JButton removeBtn = UITheme.dangerButton("Remove Selected");
        bar.add(new JLabel("Student:"));
        bar.add(assignStudentCombo);
        bar.add(new JLabel("Route:"));
        bar.add(assignRouteCombo);
        bar.add(new JLabel("Stop:"));
        bar.add(assignStopCombo);
        bar.add(new JLabel("Year:"));
        bar.add(assignYearCombo);
        bar.add(new JLabel("Monthly Fee:"));
        bar.add(assignFeeField);
        bar.add(assignBtn);
        bar.add(removeBtn);

        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout());
        assignTable.getColumnModel().getColumn(0).setMaxWidth(45);
        card.add(UITheme.wrapTable(assignTable), BorderLayout.CENTER);

        p.add(bar, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);

        assignRouteCombo.addActionListener(e -> loadAssignStops());
        assignStopCombo.addActionListener(e -> {
            if (assignStopCombo.getSelectedItem() instanceof TransportStop stop) {
                assignFeeField.setText(stop.getStopFee().toPlainString());
            }
        });
        assignBtn.addActionListener(e -> assignStudent());
        removeBtn.addActionListener(e -> removeAssignment());
        return p;
    }

    @Override
    public void refreshData() {
        loadVehicles();
        loadRoutesAndStops();
        loadAssignments();
        assignStudentCombo.removeAllItems();
        for (Student s : studentService.searchStudents(null, null, null, "Active")) {
            assignStudentCombo.addItem(s);
        }
        assignYearCombo.removeAllItems();
        for (AcademicYear y : academicService.getAllAcademicYears()) {
            assignYearCombo.addItem(y);
            if (y.isCurrent()) assignYearCombo.setSelectedItem(y);
        }
    }

    private void loadVehicles() {
        vehicleModel.setRowCount(0);
        routeVehicleCombo.removeAllItems();
        routeVehicleCombo.addItem("Unassigned");
        for (Vehicle v : transportService.getVehicles()) {
            vehicleModel.addRow(new Object[]{
                    v.getVehicleId(), v.getRegistrationNumber(), v.getVehicleType(),
                    v.getCapacity(), v.getDriverName(), v.getDriverPhone(),
                    v.getDriverLicense(), v.getStatus()
            });
            routeVehicleCombo.addItem(v);
        }
    }

    private void loadRoutesAndStops() {
        routeModel.setRowCount(0);
        stopRouteCombo.removeAllItems();
        assignRouteCombo.removeAllItems();
        for (TransportRoute r : transportService.getRoutes()) {
            routeModel.addRow(new Object[]{
                    r.getRouteId(), r.getRouteName(),
                    r.getVehicleRegNumber() != null ? r.getVehicleRegNumber() : "-",
                    r.getDriverName() != null ? r.getDriverName() : "-",
                    r.getStartPoint(), r.getEndPoint(), r.getBaseMonthlyFee(), r.getStatus()
            });
            stopRouteCombo.addItem(r);
            assignRouteCombo.addItem(r);
        }

        stopModel.setRowCount(0);
        for (TransportStop s : transportService.getStops(null)) {
            stopModel.addRow(new Object[]{
                    s.getStopId(), s.getRouteName(), s.getStopOrder(), s.getStopName(),
                    s.getPickupTime(), s.getDropTime(), s.getStopFee()
            });
        }
        loadAssignStops();
    }

    private void loadAssignStops() {
        assignStopCombo.removeAllItems();
        if (assignRouteCombo.getSelectedItem() instanceof TransportRoute r) {
            for (TransportStop s : transportService.getStops(r.getRouteId())) {
                assignStopCombo.addItem(s);
            }
        }
    }

    private void loadAssignments() {
        assignModel.setRowCount(0);
        for (StudentTransport st : transportService.getStudentAssignments(null)) {
            assignModel.addRow(new Object[]{
                    st.getId(), st.getAdmissionNumber(), st.getStudentName(), st.getClassName(),
                    st.getRouteName(), st.getStopName(), st.getAcademicYearName(),
                    st.getMonthlyFee(), st.getStatus()
            });
        }
    }

    private void addVehicle() {
        try {
            Vehicle v = new Vehicle();
            v.setRegistrationNumber(regField.getText());
            v.setVehicleType(vTypeField.getText());
            v.setCapacity(Integer.parseInt(capField.getText().trim()));
            v.setDriverName(driverNameField.getText());
            v.setDriverPhone(driverPhoneField.getText());
            v.setDriverLicense(licenseField.getText());
            v.setStatus("Active");
            transportService.addVehicle(v);
            UITheme.showSuccess(this, "Vehicle added.");
            regField.setText("");
            driverNameField.setText("");
            driverPhoneField.setText("");
            refreshData();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteVehicle() {
        int row = vehicleTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) vehicleModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "vehicle '" + vehicleModel.getValueAt(row, 1) + "'")) {
            transportService.deleteVehicle(id);
            refreshData();
        }
    }

    private void addRoute() {
        try {
            TransportRoute r = new TransportRoute();
            r.setRouteName(routeNameField.getText());
            if (routeVehicleCombo.getSelectedItem() instanceof Vehicle v) {
                r.setVehicleId(v.getVehicleId());
            }
            r.setStartPoint(startPtField.getText());
            r.setEndPoint(endPtField.getText());
            r.setBaseMonthlyFee(new BigDecimal(baseFeeField.getText().trim()));
            r.setStatus("Active");
            transportService.addRoute(r);
            UITheme.showSuccess(this, "Route added.");
            routeNameField.setText("");
            refreshData();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteRoute() {
        int row = routeTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) routeModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "route '" + routeModel.getValueAt(row, 1) + "'")) {
            try {
                transportService.deleteRoute(id);
                refreshData();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void addStop() {
        try {
            TransportRoute r = (TransportRoute) stopRouteCombo.getSelectedItem();
            if (r == null) return;
            TransportStop s = new TransportStop();
            s.setRouteId(r.getRouteId());
            s.setStopName(stopNameField.getText());
            s.setStopOrder(Integer.parseInt(stopOrderField.getText().trim()));
            s.setPickupTime(LocalTime.parse(pickupField.getText().trim()));
            s.setDropTime(LocalTime.parse(dropField.getText().trim()));
            s.setStopFee(new BigDecimal(stopFeeField.getText().trim()));
            transportService.addStop(s);
            UITheme.showSuccess(this, "Stop added.");
            stopNameField.setText("");
            loadRoutesAndStops();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void deleteStop() {
        int row = stopTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) stopModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "stop '" + stopModel.getValueAt(row, 3) + "'")) {
            try {
                transportService.deleteStop(id);
                loadRoutesAndStops();
            } catch (Exception ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }

    private void assignStudent() {
        try {
            Student st = (Student) assignStudentCombo.getSelectedItem();
            TransportRoute r = (TransportRoute) assignRouteCombo.getSelectedItem();
            TransportStop stop = (TransportStop) assignStopCombo.getSelectedItem();
            AcademicYear ay = (AcademicYear) assignYearCombo.getSelectedItem();
            if (st == null || r == null || stop == null || ay == null) {
                UITheme.showWarning(this, "Select Student, Route, Stop, and Academic Year.");
                return;
            }
            StudentTransport item = new StudentTransport();
            item.setStudentId(st.getStudentId());
            item.setRouteId(r.getRouteId());
            item.setStopId(stop.getStopId());
            item.setAcademicYearId(ay.getAcademicYearId());
            item.setMonthlyFee(new BigDecimal(assignFeeField.getText().trim()));
            item.setAssignedDate(LocalDate.now());
            item.setStatus("Active");
            transportService.assignStudentToRoute(item);
            UITheme.showSuccess(this, "Student assigned to transport route.");
            loadAssignments();
        } catch (Exception ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void removeAssignment() {
        int row = assignTable.getSelectedRow();
        if (row < 0) return;
        int id = (int) assignModel.getValueAt(row, 0);
        if (UITheme.confirmDelete(this, "this student transport assignment")) {
            transportService.removeStudentAssignment(id);
            loadAssignments();
        }
    }
}
