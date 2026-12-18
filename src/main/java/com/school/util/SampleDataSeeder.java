package com.school.util;

import com.school.config.AppConfig;
import com.school.config.DBConnection;
import com.school.dao.RoleDAO;
import com.school.dao.UserDAO;
import com.school.model.Role;
import com.school.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Idempotent database seeder that creates role-based login accounts
 * (using live BCrypt hashing) and at least 5 sample records for every module.
 *
 * Can be invoked directly via:
 *   java -cp target/school-administration-system-1.0.0.jar com.school.util.SampleDataSeeder
 */
public final class SampleDataSeeder {

    private SampleDataSeeder() {
    }

    public static void main(String[] args) {
        AppConfig.load();
        System.out.println(DBConnection.testConnectionWithDetails());
        seedAll();
        System.out.println("Sample data seeding completed.");
    }

    /**
     * Connects to the MySQL server, executes database/school_management.sql to create
     * school_management_db and all tables, saves config/application.properties, and seeds sample data.
     */
    public static void initializeDatabaseAndSeed(String dbUrlWithDb, String username, String password)
            throws IOException, SQLException {
        Path sqlPath = Path.of("database", "school_management.sql");
        if (!Files.isRegularFile(sqlPath)) {
            throw new IOException("Schema script not found at " + sqlPath.toAbsolutePath());
        }
        String rawSql = Files.readString(sqlPath, StandardCharsets.UTF_8);

        String serverUrl = dbUrlWithDb.replace("/school_management_db", "/");
        try (Connection conn = DriverManager.getConnection(serverUrl, username, password);
             Statement stmt = conn.createStatement()) {
            StringBuilder current = new StringBuilder();
            for (String line : rawSql.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                    continue;
                }
                current.append(line).append('\n');
                if (trimmed.endsWith(";")) {
                    String sql = current.toString().trim();
                    if (sql.endsWith(";")) {
                        sql = sql.substring(0, sql.length() - 1).trim();
                    }
                    if (!sql.isEmpty()) {
                        stmt.execute(sql);
                    }
                    current.setLength(0);
                }
            }
        }

        AppConfig.saveExternalConfig(dbUrlWithDb, username, password);
        seedAll();
    }

    public static void seedDefaultUsersIfEmpty() {
        try {
            UserDAO userDAO = new UserDAO();
            RoleDAO roleDAO = new RoleDAO();
            Role adminRole = roleDAO.findByName("ADMIN").orElse(null);
            Role teacherRole = roleDAO.findByName("TEACHER").orElse(null);
            Role accRole = roleDAO.findByName("ACCOUNTANT").orElse(null);
            if (adminRole == null || teacherRole == null || accRole == null) {
                return;
            }

            DBConnection.executeInTransaction(() -> {
                createUserIfAbsent(userDAO, "admin", "Admin@123", "System Administrator",
                        "admin@greenwoodacademy.edu", "+1-555-0100", adminRole.getRoleId());
                createUserIfAbsent(userDAO, "teacher1", "Teacher@123", "Dr. Priya Sharma",
                        "priya.sharma@greenwoodacademy.edu", "+1-555-0101", teacherRole.getRoleId());
                createUserIfAbsent(userDAO, "teacher2", "Teacher@123", "Mr. David Miller",
                        "david.miller@greenwoodacademy.edu", "+1-555-0103", teacherRole.getRoleId());
                createUserIfAbsent(userDAO, "teacher3", "Teacher@123", "Ms. Kavita Rao",
                        "kavita.rao@greenwoodacademy.edu", "+1-555-0104", teacherRole.getRoleId());
                createUserIfAbsent(userDAO, "accountant1", "Accountant@123", "Rajesh Verma",
                        "accounts@greenwoodacademy.edu", "+1-555-0102", accRole.getRoleId());
                createUserIfAbsent(userDAO, "accountant2", "Accountant@123", "Sneha Kulkarni",
                        "billing@greenwoodacademy.edu", "+1-555-0105", accRole.getRoleId());
                return null;
            });
        } catch (Exception e) {
            System.err.println("Default user bootstrap skipped: " + e.getMessage());
        }
    }

    public static void seedAll() {
        seedDefaultUsersIfEmpty();

        DBConnection.executeInTransaction(() -> {
            Connection conn = DBConnection.getConnection();

            // 1. Academic Years (>= 5)
            execUpdate(conn,
                    "INSERT IGNORE INTO academic_years (year_name, start_date, end_date, is_current) VALUES " +
                    "('2022-2023', '2022-04-01', '2023-03-31', FALSE), " +
                    "('2023-2024', '2023-04-01', '2024-03-31', FALSE), " +
                    "('2024-2025', '2024-04-01', '2025-03-31', FALSE)");

            // 2. Teachers (>= 5)
            Integer t1Uid = findUserId(conn, "teacher1");
            Integer t2Uid = findUserId(conn, "teacher2");
            Integer t3Uid = findUserId(conn, "teacher3");
            execUpdate(conn,
                    "INSERT IGNORE INTO teachers (employee_code, user_id, full_name, gender, date_of_birth, phone, email, address, qualification, specialization, joining_date, salary, employment_status) VALUES " +
                    "('TCH-0001', ?, 'Dr. Priya Sharma', 'Female', '1986-05-14', '+1-555-0101', 'priya.sharma@greenwoodacademy.edu', '45 Oak Street', 'Ph.D. Mathematics', 'Mathematics', '2020-06-01', 62000.00, 'Active'), " +
                    "('TCH-0002', ?, 'Mr. David Miller', 'Male', '1989-11-22', '+1-555-0103', 'david.miller@greenwoodacademy.edu', '78 Pine Ave', 'M.Sc. Physics', 'Physics & Science', '2021-07-15', 54000.00, 'Active'), " +
                    "('TCH-0003', ?, 'Ms. Kavita Rao', 'Female', '1991-02-09', '+1-555-0104', 'kavita.rao@greenwoodacademy.edu', '19 Willow Way', 'M.A. English Literature', 'English', '2022-04-10', 50000.00, 'Active'), " +
                    "('TCH-0004', NULL, 'Mr. Arjun Mehta', 'Male', '1988-09-30', '+1-555-0106', 'arjun.mehta@greenwoodacademy.edu', '22 Elm Court', 'M.Tech Computer Science', 'Computer Science', '2022-08-01', 58000.00, 'Active'), " +
                    "('TCH-0005', NULL, 'Mrs. Sunita Nair', 'Female', '1985-12-03', '+1-555-0107', 'sunita.nair@greenwoodacademy.edu', '91 Cedar Park', 'M.Sc. Chemistry', 'Chemistry', '2019-06-15', 56000.00, 'Active')",
                    t1Uid, t2Uid, t3Uid);

            // 3. Sections (>= 6)
            execUpdate(conn,
                    "INSERT IGNORE INTO sections (class_id, section_name, class_teacher_id, room_number, capacity) VALUES " +
                    "((SELECT class_id FROM classes WHERE class_name='8th'), 'A', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0003'), 'R-801', 40), " +
                    "((SELECT class_id FROM classes WHERE class_name='8th'), 'B', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0004'), 'R-802', 40), " +
                    "((SELECT class_id FROM classes WHERE class_name='9th'), 'A', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0005'), 'R-901', 40), " +
                    "((SELECT class_id FROM classes WHERE class_name='9th'), 'B', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0002'), 'R-902', 40), " +
                    "((SELECT class_id FROM classes WHERE class_name='10th'), 'A', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0001'), 'R-1001', 40), " +
                    "((SELECT class_id FROM classes WHERE class_name='10th'), 'B', (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0002'), 'R-1002', 40)");

            // 4. Teacher Assignments (>= 6)
            execUpdate(conn,
                    "INSERT IGNORE INTO teacher_assignments (teacher_id, class_id, section_id, subject_id, academic_year_id) VALUES " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0001'), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='MAT101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1)), " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0002'), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='PHY101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1)), " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0003'), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='ENG101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1)), " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0004'), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='CSC101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1)), " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0005'), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='CHE101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1)), " +
                    "((SELECT teacher_id FROM teachers WHERE employee_code='TCH-0001'), (SELECT class_id FROM classes WHERE class_name='9th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='9th' AND sec.section_name='A'), (SELECT subject_id FROM subjects WHERE subject_code='MAT101'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1))");

            // 5. Students (>= 8) & Student Enrollments
            execUpdate(conn,
                    "INSERT IGNORE INTO students (admission_number, first_name, last_name, gender, date_of_birth, blood_group, guardian_name, guardian_phone, email, address, admission_date, current_class_id, current_section_id, current_academic_year_id, previous_school, status) VALUES " +
                    "('ADM-2026-0001', 'Aarav', 'Patel', 'Male', '2011-03-12', 'O+', 'Suresh Patel', '+1-555-0201', 'aarav.patel@student.edu', '12 Maple Rd', '2026-04-02', (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Sunrise Middle School', 'Active'), " +
                    "('ADM-2026-0002', 'Ananya', 'Nair', 'Female', '2011-08-25', 'A+', 'Meera Nair', '+1-555-0202', 'ananya.nair@student.edu', '88 Cedar Lane', '2026-04-03', (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Oakridge School', 'Active'), " +
                    "('ADM-2026-0003', 'Liam', 'Johnson', 'Male', '2012-01-19', 'B+', 'Robert Johnson', '+1-555-0203', 'liam.j@student.edu', '304 Birch St', '2026-04-05', (SELECT class_id FROM classes WHERE class_name='9th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='9th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'St. Xavier Academy', 'Active'), " +
                    "('ADM-2026-0004', 'Diya', 'Verma', 'Female', '2011-06-14', 'AB+', 'Anil Verma', '+1-555-0204', 'diya.verma@student.edu', '55 Lakeview Blvd', '2026-04-06', (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'National Public School', 'Active'), " +
                    "('ADM-2026-0005', 'Rohan', 'Kapoor', 'Male', '2011-11-02', 'O-', 'Vikram Kapoor', '+1-555-0205', 'rohan.k@student.edu', '17 Hillcrest Ave', '2026-04-07', (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='B'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Delhi Public School', 'Active'), " +
                    "('ADM-2026-0006', 'Sophia', 'Fernandes', 'Female', '2012-04-21', 'B-', 'Maria Fernandes', '+1-555-0206', 'sophia.f@student.edu', '92 Garden St', '2026-04-08', (SELECT class_id FROM classes WHERE class_name='9th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='9th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Sacred Heart School', 'Active'), " +
                    "('ADM-2026-0007', 'Kabir', 'Singh', 'Male', '2013-02-11', 'A-', 'Harpreet Singh', '+1-555-0207', 'kabir.s@student.edu', '14 Park Row', '2026-04-10', (SELECT class_id FROM classes WHERE class_name='8th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='8th' AND sec.section_name='A'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Heritage Academy', 'Active'), " +
                    "('ADM-2026-0008', 'Maya', 'Reddy', 'Female', '2013-09-29', 'O+', 'Karthik Reddy', '+1-555-0208', 'maya.r@student.edu', '61 Blossom Dr', '2026-04-11', (SELECT class_id FROM classes WHERE class_name='8th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='8th' AND sec.section_name='B'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 'Lotus Valley School', 'Active')");

            execUpdate(conn,
                    "INSERT IGNORE INTO student_enrollments (student_id, class_id, section_id, academic_year_id, roll_number, enrollment_date, status) " +
                    "SELECT s.student_id, s.current_class_id, s.current_section_id, s.current_academic_year_id, CONCAT('R-', LPAD(s.student_id, 3, '0')), s.admission_date, 'Active' " +
                    "FROM students s WHERE s.current_class_id IS NOT NULL AND s.current_section_id IS NOT NULL AND s.current_academic_year_id IS NOT NULL");

            // 6. Parents (>= 5) & Student-Parent Links (>= 5)
            execUpdate(conn,
                    "INSERT IGNORE INTO parents (full_name, phone, alternate_phone, email, occupation, address) VALUES " +
                    "('Suresh Patel', '+1-555-0201', '+1-555-1201', 'suresh.patel@mail.com', 'Software Architect', '12 Maple Rd'), " +
                    "('Meera Nair', '+1-555-0202', '+1-555-1202', 'meera.nair@mail.com', 'Pediatrician', '88 Cedar Lane'), " +
                    "('Robert Johnson', '+1-555-0203', '+1-555-1203', 'robert.j@mail.com', 'Civil Engineer', '304 Birch St'), " +
                    "('Anil Verma', '+1-555-0204', '+1-555-1204', 'anil.verma@mail.com', 'Chartered Accountant', '55 Lakeview Blvd'), " +
                    "('Vikram Kapoor', '+1-555-0205', '+1-555-1205', 'vikram.k@mail.com', 'Business Owner', '17 Hillcrest Ave'), " +
                    "('Maria Fernandes', '+1-555-0206', '+1-555-1206', 'maria.f@mail.com', 'Professor', '92 Garden St')");

            execUpdate(conn,
                    "INSERT IGNORE INTO student_parents (student_id, parent_id, relationship, is_primary_contact) " +
                    "SELECT s.student_id, p.parent_id, 'Guardian', TRUE " +
                    "FROM students s JOIN parents p ON s.guardian_phone = p.phone");

            // 7. Attendance (>= 15 across recent dates including today)
            Integer adminUid = findUserId(conn, "admin");
            execUpdate(conn,
                    "INSERT IGNORE INTO attendance (student_id, class_id, section_id, academic_year_id, attendance_date, status, remarks, marked_by) " +
                    "SELECT s.student_id, s.current_class_id, s.current_section_id, s.current_academic_year_id, CURRENT_DATE, " +
                    "CASE WHEN s.student_id % 5 = 0 THEN 'Late' WHEN s.student_id % 7 = 0 THEN 'Absent' ELSE 'Present' END, 'Morning roll call', ? " +
                    "FROM students s WHERE s.status='Active'", adminUid);
            execUpdate(conn,
                    "INSERT IGNORE INTO attendance (student_id, class_id, section_id, academic_year_id, attendance_date, status, remarks, marked_by) " +
                    "SELECT s.student_id, s.current_class_id, s.current_section_id, s.current_academic_year_id, DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), " +
                    "CASE WHEN s.student_id % 4 = 0 THEN 'Half-Day' WHEN s.student_id % 6 = 0 THEN 'Absent' ELSE 'Present' END, 'Previous day log', ? " +
                    "FROM students s WHERE s.status='Active'", adminUid);
            execUpdate(conn,
                    "INSERT IGNORE INTO attendance (student_id, class_id, section_id, academic_year_id, attendance_date, status, remarks, marked_by) " +
                    "SELECT s.student_id, s.current_class_id, s.current_section_id, s.current_academic_year_id, DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), " +
                    "'Present', 'Regular attendance', ? " +
                    "FROM students s WHERE s.status='Active'", adminUid);

            // 8. Fee Structures (>= 9) & Fee Payments (>= 6)
            execUpdate(conn,
                    "INSERT IGNORE INTO fee_structures (class_id, academic_year_id, category_id, amount, due_date, frequency) " +
                    "SELECT c.class_id, ay.academic_year_id, fc.category_id, " +
                    "CASE WHEN fc.category_name='Tuition Fees' THEN 25000.00 WHEN fc.category_name='Examination Fees' THEN 2500.00 ELSE 1500.00 END, " +
                    "'2026-06-30', 'Annual' " +
                    "FROM classes c CROSS JOIN academic_years ay CROSS JOIN fee_categories fc " +
                    "WHERE c.class_name IN ('8th','9th','10th') AND ay.is_current = TRUE AND fc.category_name IN ('Tuition Fees','Examination Fees','Library Fees')");

            Integer accUid = findUserId(conn, "accountant1");
            execUpdate(conn,
                    "INSERT IGNORE INTO fee_payments (receipt_number, student_id, academic_year_id, category_id, amount_paid, adjustment_amount, is_authorized_adjustment, payment_date, payment_method, transaction_reference, remarks, collected_by) VALUES " +
                    "('RCP-2026-00001', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0001'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1, 15000.00, 0.00, FALSE, DATE_SUB(CURRENT_DATE, INTERVAL 60 DAY), 'UPI', 'UPI-901244', 'First installment tuition', ?), " +
                    "('RCP-2026-00002', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0002'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1, 25000.00, 0.00, FALSE, DATE_SUB(CURRENT_DATE, INTERVAL 45 DAY), 'Bank Transfer', 'NEFT-77210', 'Full tuition settled', ?), " +
                    "('RCP-2026-00003', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0003'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1, 12000.00, 0.00, FALSE, DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY), 'Card', 'CARD-55182', 'Term 1 fee', ?), " +
                    "('RCP-2026-00004', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0004'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 2, 2500.00, 0.00, FALSE, DATE_SUB(CURRENT_DATE, INTERVAL 20 DAY), 'Cash', 'CASH-004', 'Exam fee paid', ?), " +
                    "('RCP-2026-00005', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0005'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1, 20000.00, 1000.00, TRUE, DATE_SUB(CURRENT_DATE, INTERVAL 10 DAY), 'UPI', 'UPI-994121', 'Merit scholarship discount', ?), " +
                    "('RCP-2026-00006', (SELECT student_id FROM students WHERE admission_number='ADM-2026-0007'), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1, 18000.00, 0.00, FALSE, DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), 'Bank Transfer', 'IMPS-33019', 'Partial annual fee', ?)",
                    accUid, accUid, accUid, accUid, accUid, accUid);

            // 9. Examinations (>= 5), Exam Subjects (>= 6), Exam Results (>= 10)
            execUpdate(conn,
                    "INSERT IGNORE INTO examinations (exam_name, exam_type, academic_year_id, class_id, start_date, end_date, description) VALUES " +
                    "('Unit Test 1 - 10th', 'Unit Test', (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), DATE_SUB(CURRENT_DATE, INTERVAL 25 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 20 DAY), 'First monthly assessment'), " +
                    "('Mid-Term Exam - 10th', 'Mid-Term', (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), DATE_ADD(CURRENT_DATE, INTERVAL 10 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 18 DAY), 'Half-yearly board prep exam'), " +
                    "('Unit Test 1 - 9th', 'Unit Test', (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='9th'), DATE_SUB(CURRENT_DATE, INTERVAL 22 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 18 DAY), 'Grade 9 unit test'), " +
                    "('Mid-Term Exam - 9th', 'Mid-Term', (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='9th'), DATE_ADD(CURRENT_DATE, INTERVAL 12 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 19 DAY), 'Grade 9 half-yearly exam'), " +
                    "('Annual Final - 8th', 'Final', (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='8th'), DATE_ADD(CURRENT_DATE, INTERVAL 45 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 55 DAY), 'Grade 8 final examination')");

            execUpdate(conn,
                    "INSERT IGNORE INTO exam_subjects (exam_id, subject_id, exam_date, max_marks, pass_marks) VALUES " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 10th'), (SELECT subject_id FROM subjects WHERE subject_code='MAT101'), DATE_SUB(CURRENT_DATE, INTERVAL 24 DAY), 100.00, 35.00), " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 10th'), (SELECT subject_id FROM subjects WHERE subject_code='ENG101'), DATE_SUB(CURRENT_DATE, INTERVAL 23 DAY), 100.00, 35.00), " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 10th'), (SELECT subject_id FROM subjects WHERE subject_code='PHY101'), DATE_SUB(CURRENT_DATE, INTERVAL 22 DAY), 100.00, 35.00), " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 10th'), (SELECT subject_id FROM subjects WHERE subject_code='CSC101'), DATE_SUB(CURRENT_DATE, INTERVAL 21 DAY), 100.00, 35.00), " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 9th'), (SELECT subject_id FROM subjects WHERE subject_code='MAT101'), DATE_SUB(CURRENT_DATE, INTERVAL 21 DAY), 100.00, 35.00), " +
                    "((SELECT exam_id FROM examinations WHERE exam_name='Unit Test 1 - 9th'), (SELECT subject_id FROM subjects WHERE subject_code='SCI101'), DATE_SUB(CURRENT_DATE, INTERVAL 20 DAY), 100.00, 35.00)");

            execUpdate(conn,
                    "INSERT IGNORE INTO exam_results (exam_subject_id, student_id, marks_obtained, grade, is_pass, remarks, entered_by) " +
                    "SELECT es.exam_subject_id, s.student_id, " +
                    "CASE WHEN s.student_id % 3 = 0 THEN 92.00 WHEN s.student_id % 2 = 0 THEN 81.50 ELSE 74.00 END, " +
                    "CASE WHEN s.student_id % 3 = 0 THEN 'A+' WHEN s.student_id % 2 = 0 THEN 'A' ELSE 'B+' END, " +
                    "TRUE, 'Good performance', ? " +
                    "FROM exam_subjects es JOIN examinations e ON es.exam_id = e.exam_id " +
                    "JOIN students s ON s.current_class_id = e.class_id AND s.status='Active'", adminUid);

            // 10. Timetable (>= 6 slots for 10th-A)
            execUpdate(conn,
                    "INSERT IGNORE INTO timetable (academic_year_id, class_id, section_id, day_of_week, slot_number, start_time, end_time, is_break, break_label, subject_id, teacher_id, room_number) VALUES " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Monday', 1, '09:00:00', '09:45:00', FALSE, NULL, (SELECT subject_id FROM subjects WHERE subject_code='MAT101'), (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0001'), 'R-1001'), " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Monday', 2, '09:45:00', '10:30:00', FALSE, NULL, (SELECT subject_id FROM subjects WHERE subject_code='PHY101'), (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0002'), 'R-1001'), " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Monday', 3, '10:30:00', '10:45:00', TRUE, 'Morning Break', NULL, NULL, NULL), " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Monday', 4, '10:45:00', '11:30:00', FALSE, NULL, (SELECT subject_id FROM subjects WHERE subject_code='ENG101'), (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0003'), 'R-1001'), " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Tuesday', 1, '09:00:00', '09:45:00', FALSE, NULL, (SELECT subject_id FROM subjects WHERE subject_code='CSC101'), (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0004'), 'LAB-1'), " +
                    "((SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), (SELECT class_id FROM classes WHERE class_name='10th'), (SELECT sec.section_id FROM sections sec JOIN classes c ON sec.class_id=c.class_id WHERE c.class_name='10th' AND sec.section_name='A'), 'Tuesday', 2, '09:45:00', '10:30:00', FALSE, NULL, (SELECT subject_id FROM subjects WHERE subject_code='CHE101'), (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0005'), 'R-1001')");

            // 11. Library Books (>= 6) & Book Issues (>= 5)
            execUpdate(conn,
                    "INSERT IGNORE INTO books (isbn, title, author, publisher, category, total_copies, available_copies, shelf_location) VALUES " +
                    "('978-0134685991', 'Effective Java', 'Joshua Bloch', 'Addison-Wesley', 'Computer Science', 5, 4, 'CS-01'), " +
                    "('978-0201633610', 'Design Patterns', 'Gamma et al.', 'Addison-Wesley', 'Computer Science', 4, 3, 'CS-02'), " +
                    "('978-0198534532', 'Higher Algebra', 'Hall & Knight', 'Oxford Press', 'Mathematics', 8, 7, 'MATH-01'), " +
                    "('978-0321573513', 'Algorithms', 'Robert Sedgewick', 'Addison-Wesley', 'Computer Science', 6, 5, 'CS-03'), " +
                    "('978-0141439518', 'Pride and Prejudice', 'Jane Austen', 'Penguin Classics', 'Literature', 10, 10, 'LIT-01'), " +
                    "('978-0471320357', 'Concepts of Physics', 'H.C. Verma', 'Bharati Bhawan', 'Physics', 7, 7, 'PHY-01')");

            if (countRows(conn, "book_issues") < 5) {
                execUpdate(conn,
                        "INSERT INTO book_issues (book_id, student_id, teacher_id, issue_date, due_date, return_date, fine_amount, status, issued_by) VALUES " +
                        "((SELECT book_id FROM books WHERE isbn='978-0134685991'), (SELECT student_id FROM students WHERE admission_number='ADM-2026-0001'), NULL, DATE_SUB(CURRENT_DATE, INTERVAL 5 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 9 DAY), NULL, 0.00, 'Issued', ?), " +
                        "((SELECT book_id FROM books WHERE isbn='978-0201633610'), (SELECT student_id FROM students WHERE admission_number='ADM-2026-0002'), NULL, DATE_SUB(CURRENT_DATE, INTERVAL 20 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 6 DAY), NULL, 30.00, 'Overdue', ?), " +
                        "((SELECT book_id FROM books WHERE isbn='978-0198534532'), (SELECT student_id FROM students WHERE admission_number='ADM-2026-0003'), NULL, DATE_SUB(CURRENT_DATE, INTERVAL 18 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 4 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 5 DAY), 0.00, 'Returned', ?), " +
                        "((SELECT book_id FROM books WHERE isbn='978-0321573513'), NULL, (SELECT teacher_id FROM teachers WHERE employee_code='TCH-0004'), DATE_SUB(CURRENT_DATE, INTERVAL 3 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 11 DAY), NULL, 0.00, 'Issued', ?), " +
                        "((SELECT book_id FROM books WHERE isbn='978-0141439518'), (SELECT student_id FROM students WHERE admission_number='ADM-2026-0004'), NULL, DATE_SUB(CURRENT_DATE, INTERVAL 12 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), CURRENT_DATE, 10.00, 'Returned', ?)",
                        adminUid, adminUid, adminUid, adminUid, adminUid);
            }

            // 12. Vehicles (>= 5), Routes (>= 5), Stops (>= 6), Student Transport (>= 5)
            execUpdate(conn,
                    "INSERT IGNORE INTO vehicles (registration_number, vehicle_type, capacity, driver_name, driver_phone, driver_license, status) VALUES " +
                    "('KA-01-SC-1001', 'School Bus', 42, 'Ramesh Kumar', '+1-555-0301', 'DL-998811', 'Active'), " +
                    "('KA-01-SC-1002', 'Mini Bus', 24, 'Sanjay Rao', '+1-555-0302', 'DL-998822', 'Active'), " +
                    "('KA-01-SC-1003', 'School Bus', 45, 'Mahesh Gowda', '+1-555-0303', 'DL-998833', 'Active'), " +
                    "('KA-01-SC-1004', 'Van', 14, 'Prakash Shetty', '+1-555-0304', 'DL-998844', 'Active'), " +
                    "('KA-01-SC-1005', 'School Bus', 40, 'Suresh Babu', '+1-555-0305', 'DL-998855', 'Maintenance')");

            execUpdate(conn,
                    "INSERT IGNORE INTO transport_routes (route_name, vehicle_id, start_point, end_point, base_monthly_fee, status) VALUES " +
                    "('North Campus Express', (SELECT vehicle_id FROM vehicles WHERE registration_number='KA-01-SC-1001'), 'North Gate', 'Greenwood Campus', 1500.00, 'Active'), " +
                    "('South City Shuttle', (SELECT vehicle_id FROM vehicles WHERE registration_number='KA-01-SC-1002'), 'South Plaza', 'Greenwood Campus', 1200.00, 'Active'), " +
                    "('East Tech Corridor', (SELECT vehicle_id FROM vehicles WHERE registration_number='KA-01-SC-1003'), 'East Metro', 'Greenwood Campus', 1600.00, 'Active'), " +
                    "('West Lake Line', (SELECT vehicle_id FROM vehicles WHERE registration_number='KA-01-SC-1004'), 'Lakefront', 'Greenwood Campus', 1350.00, 'Active'), " +
                    "('Central Park Loop', (SELECT vehicle_id FROM vehicles WHERE registration_number='KA-01-SC-1005'), 'Central Park', 'Greenwood Campus', 1400.00, 'Active')");

            execUpdate(conn,
                    "INSERT IGNORE INTO transport_stops (route_id, stop_name, stop_order, pickup_time, drop_time, stop_fee) VALUES " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='North Campus Express'), 'Central Park', 1, '07:30:00', '15:45:00', 1500.00), " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='North Campus Express'), 'Oakwood Circle', 2, '07:45:00', '15:30:00', 1300.00), " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='South City Shuttle'), 'South Plaza', 1, '07:25:00', '15:50:00', 1200.00), " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='East Tech Corridor'), 'East Metro Station', 1, '07:20:00', '15:55:00', 1600.00), " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='West Lake Line'), 'Lakeview Pier', 1, '07:35:00', '15:40:00', 1350.00), " +
                    "((SELECT route_id FROM transport_routes WHERE route_name='Central Park Loop'), 'Civic Center', 1, '07:40:00', '15:35:00', 1400.00)");

            execUpdate(conn,
                    "INSERT IGNORE INTO student_transport (student_id, route_id, stop_id, academic_year_id, monthly_fee, assigned_date, status) VALUES " +
                    "((SELECT student_id FROM students WHERE admission_number='ADM-2026-0001'), (SELECT route_id FROM transport_routes WHERE route_name='North Campus Express'), (SELECT stop_id FROM transport_stops WHERE stop_name='Central Park' LIMIT 1), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1500.00, '2026-04-05', 'Active'), " +
                    "((SELECT student_id FROM students WHERE admission_number='ADM-2026-0002'), (SELECT route_id FROM transport_routes WHERE route_name='North Campus Express'), (SELECT stop_id FROM transport_stops WHERE stop_name='Oakwood Circle' LIMIT 1), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1300.00, '2026-04-05', 'Active'), " +
                    "((SELECT student_id FROM students WHERE admission_number='ADM-2026-0003'), (SELECT route_id FROM transport_routes WHERE route_name='South City Shuttle'), (SELECT stop_id FROM transport_stops WHERE stop_name='South Plaza' LIMIT 1), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1200.00, '2026-04-06', 'Active'), " +
                    "((SELECT student_id FROM students WHERE admission_number='ADM-2026-0004'), (SELECT route_id FROM transport_routes WHERE route_name='East Tech Corridor'), (SELECT stop_id FROM transport_stops WHERE stop_name='East Metro Station' LIMIT 1), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1600.00, '2026-04-07', 'Active'), " +
                    "((SELECT student_id FROM students WHERE admission_number='ADM-2026-0006'), (SELECT route_id FROM transport_routes WHERE route_name='West Lake Line'), (SELECT stop_id FROM transport_stops WHERE stop_name='Lakeview Pier' LIMIT 1), (SELECT academic_year_id FROM academic_years WHERE is_current=TRUE LIMIT 1), 1350.00, '2026-04-08', 'Active')");

            // 13. School Events (>= 5)
            if (countRows(conn, "school_events") < 5) {
                execUpdate(conn,
                        "INSERT INTO school_events (title, event_type, event_date, end_date, description, created_by) VALUES " +
                        "('Annual Science Exhibition', 'Academic', DATE_ADD(CURRENT_DATE, INTERVAL 14 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 15 DAY), 'Student STEM showcase in main auditorium', ?), " +
                        "('Inter-House Sports Day', 'Sports', DATE_ADD(CURRENT_DATE, INTERVAL 28 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 28 DAY), 'Track and field athletics', ?), " +
                        "('Parent-Teacher Conference', 'Meeting', DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), 'Mid-term academic progress review', ?), " +
                        "('Cultural Harmony Fest', 'Cultural', DATE_ADD(CURRENT_DATE, INTERVAL 35 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 36 DAY), 'Music, drama, and art festival', ?), " +
                        "('Founders Day Holiday', 'Holiday', DATE_ADD(CURRENT_DATE, INTERVAL 21 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 21 DAY), 'School closed for Founders Day observance', ?)",
                        adminUid, adminUid, adminUid, adminUid, adminUid);
            }

            // 14. Audit Logs (>= 5)
            if (countRows(conn, "audit_logs") < 5) {
                execUpdate(conn,
                        "INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, details) VALUES " +
                        "(?, 'admin', 'SEED_DATABASE', 'SYSTEM', 'GLOBAL', 'Initialized academic years, classes, and faculty'), " +
                        "(?, 'admin', 'CREATE_STUDENT', 'STUDENT', 'ADM-2026-0001', 'Admitted batch of sample students'), " +
                        "(?, 'admin', 'SAVE_ATTENDANCE', 'ATTENDANCE', 'BATCH', 'Recorded sample attendance logs'), " +
                        "(?, 'accountant1', 'RECORD_FEE_PAYMENT', 'FEE_PAYMENT', 'RCP-2026-00001', 'Recorded sample fee receipts'), " +
                        "(?, 'admin', 'CREATE_EXAM', 'EXAMINATION', '1', 'Scheduled Unit Test, Mid-Term, and Final exams')",
                        adminUid, adminUid, adminUid, accUid, adminUid);
            }

            return null;
        });
    }

    private static void createUserIfAbsent(UserDAO userDAO, String username, String password,
                                           String fullName, String email, String phone, int roleId) {
        if (userDAO.findByUsername(username).isPresent()) {
            return;
        }
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(PasswordUtil.hashPassword(password));
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone(phone);
        u.setRoleId(roleId);
        u.setActive(true);
        userDAO.create(u);
    }

    private static int countRows(Connection conn, String table) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static Integer findUserId(Connection conn, String username) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT user_id FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static void execUpdate(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
