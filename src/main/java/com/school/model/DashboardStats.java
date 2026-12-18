package com.school.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardStats {
    private int totalStudents;
    private int totalTeachers;
    private int totalClasses;
    private int totalSubjects;
    private double todayAttendancePercentage;
    private int todayPresentCount;
    private int todayMarkedCount;
    private BigDecimal pendingFees = BigDecimal.ZERO;
    private BigDecimal totalFeeCollection = BigDecimal.ZERO;
    private int upcomingExaminationsCount;

    private Map<String, Double> enrollmentByClass = new LinkedHashMap<>();
    private Map<String, Double> monthlyFeeCollection = new LinkedHashMap<>();
    private Map<String, Double> attendanceTrend = new LinkedHashMap<>();

    private List<Student> recentStudents = List.of();
    private List<FeePayment> recentPayments = List.of();
    private List<SchoolEvent> upcomingEvents = List.of();
    private List<Examination> upcomingExams = List.of();

    public int getTotalStudents() {
        return totalStudents;
    }

    public void setTotalStudents(int totalStudents) {
        this.totalStudents = totalStudents;
    }

    public int getTotalTeachers() {
        return totalTeachers;
    }

    public void setTotalTeachers(int totalTeachers) {
        this.totalTeachers = totalTeachers;
    }

    public int getTotalClasses() {
        return totalClasses;
    }

    public void setTotalClasses(int totalClasses) {
        this.totalClasses = totalClasses;
    }

    public int getTotalSubjects() {
        return totalSubjects;
    }

    public void setTotalSubjects(int totalSubjects) {
        this.totalSubjects = totalSubjects;
    }

    public double getTodayAttendancePercentage() {
        return todayAttendancePercentage;
    }

    public void setTodayAttendancePercentage(double todayAttendancePercentage) {
        this.todayAttendancePercentage = todayAttendancePercentage;
    }

    public int getTodayPresentCount() {
        return todayPresentCount;
    }

    public void setTodayPresentCount(int todayPresentCount) {
        this.todayPresentCount = todayPresentCount;
    }

    public int getTodayMarkedCount() {
        return todayMarkedCount;
    }

    public void setTodayMarkedCount(int todayMarkedCount) {
        this.todayMarkedCount = todayMarkedCount;
    }

    public BigDecimal getPendingFees() {
        return pendingFees;
    }

    public void setPendingFees(BigDecimal pendingFees) {
        this.pendingFees = pendingFees;
    }

    public BigDecimal getTotalFeeCollection() {
        return totalFeeCollection;
    }

    public void setTotalFeeCollection(BigDecimal totalFeeCollection) {
        this.totalFeeCollection = totalFeeCollection;
    }

    public int getUpcomingExaminationsCount() {
        return upcomingExaminationsCount;
    }

    public void setUpcomingExaminationsCount(int upcomingExaminationsCount) {
        this.upcomingExaminationsCount = upcomingExaminationsCount;
    }

    public Map<String, Double> getEnrollmentByClass() {
        return enrollmentByClass;
    }

    public void setEnrollmentByClass(Map<String, Double> enrollmentByClass) {
        this.enrollmentByClass = enrollmentByClass;
    }

    public Map<String, Double> getMonthlyFeeCollection() {
        return monthlyFeeCollection;
    }

    public void setMonthlyFeeCollection(Map<String, Double> monthlyFeeCollection) {
        this.monthlyFeeCollection = monthlyFeeCollection;
    }

    public Map<String, Double> getAttendanceTrend() {
        return attendanceTrend;
    }

    public void setAttendanceTrend(Map<String, Double> attendanceTrend) {
        this.attendanceTrend = attendanceTrend;
    }

    public List<Student> getRecentStudents() {
        return recentStudents;
    }

    public void setRecentStudents(List<Student> recentStudents) {
        this.recentStudents = recentStudents;
    }

    public List<FeePayment> getRecentPayments() {
        return recentPayments;
    }

    public void setRecentPayments(List<FeePayment> recentPayments) {
        this.recentPayments = recentPayments;
    }

    public List<SchoolEvent> getUpcomingEvents() {
        return upcomingEvents;
    }

    public void setUpcomingEvents(List<SchoolEvent> upcomingEvents) {
        this.upcomingEvents = upcomingEvents;
    }

    public List<Examination> getUpcomingExams() {
        return upcomingExams;
    }

    public void setUpcomingExams(List<Examination> upcomingExams) {
        this.upcomingExams = upcomingExams;
    }
}
