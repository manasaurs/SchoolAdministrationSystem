# Testing Documentation - School Administration Management System

## 1. Automated Unit Tests (`mvn test`)
Implemented in `src/test/java/com/school/SamsUnitTest.java`:
- **BCrypt Password Hashing**: Verifies `PasswordUtil.hashPassword` produces salted hashes, validates matching passwords, and rejects wrong or empty passwords.
- **Role-Based Session Control**: Verifies `SessionManager.requireRole(...)` blocks unauthenticated users and enforces `ADMIN`, `TEACHER`, and `ACCOUNTANT` boundaries.
- **Input Validation**: Verifies `ValidationUtil` rejects blank strings, malformed emails/phones, non-positive amounts, and future dates of birth.
- **Library Overdue Fine Calculation**: Verifies zero fine on or before due date and positive daily fines after due date.
- **Examination Grade Scale Resolution**: Verifies configurable grade band matching and automatic `F` grade on fail status.
- **Database Disconnection Gracefulness**: Verifies `DBConnection.testConnectionWithDetails()` returns a clear diagnostic message without crashing when DB is offline.

## 2. Manual & End-to-End Integration Test Matrix

| Area | Test Case | Expected Result |
|---|---|---|
| **DB Connectivity** | Click `Test DB` on `LoginFrame` with valid & invalid credentials | Displays green `DB Online` or red `DB Offline` with tooltip error details |
| **Authentication** | Login as `admin`, `teacher1`, `accountant1` | Redirects to `MainDashboardFrame` with role-filtered sidebar items & logs `LOGIN_SUCCESS` in `audit_logs` |
| **Student CRUD** | Add student (auto `ADM-YYYY-XXXX`), filter by class/section, update, export profile PDF, delete | Persists in `students` and `student_enrollments`; `JTable` refreshes immediately |
| **Teacher & Parent** | Register teacher with optional login user; register parent & link student | Creates linked user & teacher; parent tab shows child's attendance, results & fees |
| **Class & Promotion** | Create class/section/subject; promote active students to next class/year | Updates `students` and `student_enrollments` atomically in a single transaction |
| **Attendance** | Mark class register twice for same date without & with `Allow Authorized Correction` | Duplicate insert skipped; correction updates `status`, `remarks`, and `updated_by` |
| **Fee Management** | Attempt overpayment without `Authorized Adjustment`; record partial payment; export receipt PDF | Blocks overpayment; partial payment updates balance & generates unique `RCP-YYYY-XXXXX` PDF |
| **Examinations** | Create exam, assign subject, enter marks > max or valid marks, export mark sheet PDF | Rejects out-of-range marks; computes `%`, configurable grade, and Pass/Fail status |
| **Timetable** | Assign same teacher or room to overlapping slot on same day/year | Blocks save with explicit scheduling conflict error |
| **Library** | Issue book (`available_copies` > 0), then return past due date | Decrements `available_copies` on issue; restores copy and records overdue fine on return |
| **Transport** | Add vehicle, route, stops, and assign student | Assigns stop fee and persists in `student_transport` |
| **Reports** | Generate all 9 reports and export `.pdf` and `.xlsx` | Creates formatted OpenPDF documents and Apache POI Excel spreadsheets |
