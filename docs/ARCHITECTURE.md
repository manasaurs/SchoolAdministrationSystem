# Architecture & Design Documentation

## 1. Layered MVC Architecture
The application cleanly separates responsibilities across six packages under `com.school`:

1. **`config`**: `AppConfig` loads externalized configuration (`application.properties` + `SAMS_CONFIG_PATH` + `SAMS_DB_*` environment variables). `DBConnection` manages MySQL JDBC connections and `ThreadLocal`-scoped ACID transactions (`executeInTransaction`).
2. **`model`**: Strongly typed Java domain models matching the 28+ MySQL tables (`Student`, `Teacher`, `Parent`, `Attendance`, `FeePayment`, `Examination`, `TimetableEntry`, `Book`, `Vehicle`, `DashboardStats`, etc.).
3. **`dao`**: Pure JDBC persistence classes extending `BaseDAO`. Every SQL query uses `PreparedStatement` with bound parameters (`?`) to prevent SQL injection.
4. **`service`**: Enforces role-based authorization (`SessionManager.requireRole`), validates inputs (`ValidationUtil`), coordinates multi-DAO transactions (`DBConnection.executeInTransaction`), and records security/audit trails (`AuditService`).
5. **`controller`**: Mediates UI actions for Login and Dashboard (`LoginController`, `DashboardController`).
6. **`view`**: Modern FlatLaf Swing interface (`LoginFrame`, `MainDashboardFrame`, `DashboardHomePanel`, and 11 functional module panels implementing `RefreshablePanel`).

## 2. Database Schema Summary (`school_management_db`)
All 28 core tables (`users`, `roles`, `students`, `parents`, `student_parents`, `teachers`, `classes`, `sections`, `academic_years`, `subjects`, `teacher_assignments`, `student_enrollments`, `attendance`, `fee_categories`, `fee_structures`, `fee_payments`, `examinations`, `exam_subjects`, `exam_results`, `timetable`, `books`, `book_issues`, `vehicles`, `transport_routes`, `transport_stops`, `student_transport`, `school_events`, `audit_logs`) plus `grade_scales` and `system_settings` use `InnoDB`, `AUTO_INCREMENT` PKs, `FOREIGN KEY` constraints, `UNIQUE` guards (e.g., `(student_id, attendance_date)`), and indexes on query columns.
