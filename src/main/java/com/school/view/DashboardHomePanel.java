package com.school.view;

import com.school.controller.DashboardController;
import com.school.model.DashboardStats;
import com.school.model.Examination;
import com.school.model.FeePayment;
import com.school.model.SchoolEvent;
import com.school.model.Student;
import com.school.view.components.SimpleChartPanel;
import com.school.view.components.StatCard;
import com.school.view.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;

/**
 * Dynamic Dashboard panel displaying 8 live KPI cards, 3 charts, recent registrations,
 * recent fee transactions, and upcoming events & examinations.
 */
public class DashboardHomePanel extends JPanel implements RefreshablePanel {

    private final DashboardController controller = new DashboardController();

    private final StatCard studentsCard = new StatCard("Total Students", "0", "Active enrollees", UITheme.NAVY_PRIMARY);
    private final StatCard teachersCard = new StatCard("Total Teachers", "0", "Active faculty", UITheme.SKY_ACCENT);
    private final StatCard classesCard = new StatCard("Total Classes", "0", "Configured grades", new Color(79, 70, 229));
    private final StatCard subjectsCard = new StatCard("Total Subjects", "0", "Curriculum courses", new Color(13, 148, 136));
    private final StatCard attendanceCard = new StatCard("Today's Attendance", "0%", "0 / 0 marked today", UITheme.SUCCESS);
    private final StatCard pendingFeesCard = new StatCard("Pending Fees", "0.00", "Outstanding balance", UITheme.WARNING);
    private final StatCard feeCollectedCard = new StatCard("Total Fee Collection", "0.00", "Cumulative receipts", new Color(2, 132, 199));
    private final StatCard examsCard = new StatCard("Upcoming Exams", "0", "Scheduled ahead", new Color(147, 51, 234));

    private final SimpleChartPanel enrollmentChart = new SimpleChartPanel(
            "Student Enrollment by Class", SimpleChartPanel.ChartType.BAR, UITheme.NAVY_PRIMARY, "", "");
    private final SimpleChartPanel feeChart = new SimpleChartPanel(
            "Monthly Fee Collection", SimpleChartPanel.ChartType.BAR, UITheme.SKY_ACCENT, "", "");
    private final SimpleChartPanel attendanceChart = new SimpleChartPanel(
            "Attendance Percentage Trend", SimpleChartPanel.ChartType.LINE, UITheme.SUCCESS, "", "%");

    private final DefaultTableModel recentStudentsModel = new DefaultTableModel(
            new String[]{"Adm. No", "Student Name", "Class", "Admission Date"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel recentFeesModel = new DefaultTableModel(
            new String[]{"Receipt #", "Student", "Amount", "Method", "Date"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel upcomingEventsModel = new DefaultTableModel(
            new String[]{"Date", "Type", "Title / Examination"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public DashboardHomePanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT_GREY);
        UITheme.setPadding(this, 16, 18, 16, 18);
        initUI();
    }

    private void initUI() {
        // Header row
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel title = UITheme.sectionHeader("Executive Dashboard");
        JButton refreshBtn = UITheme.secondaryButton("Refresh Data");
        refreshBtn.addActionListener(e -> refreshData());
        topBar.add(title, BorderLayout.WEST);
        topBar.add(refreshBtn, BorderLayout.EAST);

        // Main scrollable content
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);

        // 8 KPI cards in 2x4 grid
        JPanel kpiGrid = new JPanel(new GridLayout(2, 4, 12, 12));
        kpiGrid.setOpaque(false);
        kpiGrid.add(studentsCard);
        kpiGrid.add(teachersCard);
        kpiGrid.add(classesCard);
        kpiGrid.add(subjectsCard);
        kpiGrid.add(attendanceCard);
        kpiGrid.add(pendingFeesCard);
        kpiGrid.add(feeCollectedCard);
        kpiGrid.add(examsCard);

        // 3 Charts row
        JPanel chartsRow = new JPanel(new GridLayout(1, 3, 12, 12));
        chartsRow.setOpaque(false);
        chartsRow.add(enrollmentChart);
        chartsRow.add(feeChart);
        chartsRow.add(attendanceChart);

        // 3 Bottom tables row
        JPanel tablesRow = new JPanel(new GridLayout(1, 3, 12, 12));
        tablesRow.setOpaque(false);
        tablesRow.add(wrapTitledTable("Recent Student Registrations", new JTable(recentStudentsModel)));
        tablesRow.add(wrapTitledTable("Recent Fee Transactions", new JTable(recentFeesModel)));
        tablesRow.add(wrapTitledTable("Upcoming Events & Examinations", new JTable(upcomingEventsModel)));

        JPanel centerStack = new JPanel(new BorderLayout(0, 14));
        centerStack.setOpaque(false);
        centerStack.add(chartsRow, BorderLayout.NORTH);
        centerStack.add(tablesRow, BorderLayout.CENTER);

        content.add(kpiGrid, BorderLayout.NORTH);
        content.add(centerStack, BorderLayout.CENTER);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getViewport().setBackground(UITheme.BG_LIGHT_GREY);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);

        add(topBar, BorderLayout.NORTH);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JPanel wrapTitledTable(String title, JTable table) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(UITheme.WHITE);
        card.setBorder(UITheme.cardBorder());
        JLabel lbl = new JLabel(title);
        lbl.setFont(UITheme.FONT_SUBTITLE);
        lbl.setForeground(UITheme.NAVY_PRIMARY);
        card.add(lbl, BorderLayout.NORTH);
        card.add(UITheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData() {
        new SwingWorker<DashboardStats, Void>() {
            private Exception error;

            @Override
            protected DashboardStats doInBackground() {
                try {
                    return controller.loadDashboardData();
                } catch (Exception ex) {
                    error = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                if (error != null) {
                    UITheme.showError(DashboardHomePanel.this, "Failed to load dashboard: " + error.getMessage());
                    return;
                }
                try {
                    DashboardStats stats = get();
                    if (stats != null) {
                        applyStats(stats);
                    }
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void applyStats(DashboardStats stats) {
        studentsCard.setValue(String.valueOf(stats.getTotalStudents()));
        teachersCard.setValue(String.valueOf(stats.getTotalTeachers()));
        classesCard.setValue(String.valueOf(stats.getTotalClasses()));
        subjectsCard.setValue(String.valueOf(stats.getTotalSubjects()));
        attendanceCard.setValue(String.format("%.1f%%", stats.getTodayAttendancePercentage()));
        attendanceCard.setSubtitle(stats.getTodayPresentCount() + " / " + stats.getTodayMarkedCount() + " marked today");
        pendingFeesCard.setValue(String.format("%,.2f", stats.getPendingFees()));
        feeCollectedCard.setValue(String.format("%,.2f", stats.getTotalFeeCollection()));
        examsCard.setValue(String.valueOf(stats.getUpcomingExaminationsCount()));

        enrollmentChart.setData(stats.getEnrollmentByClass());
        feeChart.setData(stats.getMonthlyFeeCollection());
        attendanceChart.setData(stats.getAttendanceTrend());

        recentStudentsModel.setRowCount(0);
        for (Student s : stats.getRecentStudents()) {
            recentStudentsModel.addRow(new Object[]{
                    s.getAdmissionNumber(),
                    s.getFullName(),
                    (s.getClassName() != null ? s.getClassName() : "-")
                            + (s.getSectionName() != null ? " " + s.getSectionName() : ""),
                    s.getAdmissionDate()
            });
        }

        recentFeesModel.setRowCount(0);
        for (FeePayment p : stats.getRecentPayments()) {
            recentFeesModel.addRow(new Object[]{
                    p.getReceiptNumber(),
                    p.getStudentName(),
                    String.format("%.2f", p.getAmountPaid()),
                    p.getPaymentMethod(),
                    p.getPaymentDate()
            });
        }

        upcomingEventsModel.setRowCount(0);
        for (Examination ex : stats.getUpcomingExams()) {
            upcomingEventsModel.addRow(new Object[]{
                    ex.getStartDate(),
                    "Exam (" + ex.getClassName() + ")",
                    ex.getExamName()
            });
        }
        for (SchoolEvent ev : stats.getUpcomingEvents()) {
            upcomingEventsModel.addRow(new Object[]{
                    ev.getEventDate(),
                    ev.getEventType(),
                    ev.getTitle()
            });
        }
    }
}
