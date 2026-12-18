-- ============================================================================
-- School Administration Management System (SAMS)
-- MySQL Normalized Relational Database Schema & Seed Data
-- Database: school_management_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS school_management_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE school_management_db;

-- ----------------------------------------------------------------------------
-- 1. roles
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    role_id INT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. users
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) UNIQUE,
    phone VARCHAR(20),
    role_id INT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(role_id) ON UPDATE CASCADE,
    INDEX idx_users_role (role_id),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 9. academic_years (created before dependent tables)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS academic_years (
    academic_year_id INT AUTO_INCREMENT PRIMARY KEY,
    year_name VARCHAR(30) NOT NULL UNIQUE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_academic_year_dates CHECK (end_date > start_date)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 7. classes
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classes (
    class_id INT AUTO_INCREMENT PRIMARY KEY,
    class_name VARCHAR(50) NOT NULL UNIQUE,
    display_order INT NOT NULL DEFAULT 0,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_classes_order (display_order)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. teachers
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS teachers (
    teacher_id INT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    user_id INT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    gender ENUM('Male', 'Female', 'Other') NOT NULL,
    date_of_birth DATE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    address TEXT,
    qualification VARCHAR(120) NOT NULL,
    specialization VARCHAR(120),
    joining_date DATE NOT NULL,
    salary DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    employment_status ENUM('Active', 'On Leave', 'Resigned', 'Terminated') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_teachers_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_teachers_name (full_name),
    INDEX idx_teachers_status (employment_status)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 8. sections
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sections (
    section_id INT AUTO_INCREMENT PRIMARY KEY,
    class_id INT NOT NULL,
    section_name VARCHAR(20) NOT NULL,
    class_teacher_id INT NULL,
    room_number VARCHAR(30),
    capacity INT NOT NULL DEFAULT 40,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sections_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_sections_teacher FOREIGN KEY (class_teacher_id) REFERENCES teachers(teacher_id) ON DELETE SET NULL ON UPDATE CASCADE,
    UNIQUE KEY uq_class_section (class_id, section_name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. students
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    admission_number VARCHAR(30) NOT NULL UNIQUE,
    first_name VARCHAR(60) NOT NULL,
    last_name VARCHAR(60) NOT NULL,
    gender ENUM('Male', 'Female', 'Other') NOT NULL,
    date_of_birth DATE NOT NULL,
    blood_group VARCHAR(10),
    guardian_name VARCHAR(120) NOT NULL,
    guardian_phone VARCHAR(20) NOT NULL,
    email VARCHAR(120),
    address TEXT NOT NULL,
    admission_date DATE NOT NULL,
    current_class_id INT NULL,
    current_section_id INT NULL,
    current_academic_year_id INT NULL,
    previous_school VARCHAR(150),
    photo_path VARCHAR(500),
    status ENUM('Active', 'Graduated', 'Transferred', 'Inactive') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_class FOREIGN KEY (current_class_id) REFERENCES classes(class_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_students_section FOREIGN KEY (current_section_id) REFERENCES sections(section_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_students_year FOREIGN KEY (current_academic_year_id) REFERENCES academic_years(academic_year_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_students_name (first_name, last_name),
    INDEX idx_students_class_sec (current_class_id, current_section_id),
    INDEX idx_students_status (status)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. parents
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS parents (
    parent_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(20) NOT NULL UNIQUE,
    alternate_phone VARCHAR(20),
    email VARCHAR(120),
    occupation VARCHAR(100),
    address TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_parents_name (full_name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. student_parents
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_parents (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    parent_id INT NOT NULL,
    relationship ENUM('Father', 'Mother', 'Guardian', 'Other') NOT NULL DEFAULT 'Guardian',
    is_primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sp_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_sp_parent FOREIGN KEY (parent_id) REFERENCES parents(parent_id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_student_parent (student_id, parent_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 10. subjects
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS subjects (
    subject_id INT AUTO_INCREMENT PRIMARY KEY,
    subject_code VARCHAR(20) NOT NULL UNIQUE,
    subject_name VARCHAR(100) NOT NULL,
    subject_type ENUM('Core', 'Elective', 'Lab', 'Co-Curricular') NOT NULL DEFAULT 'Core',
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_subjects_name (subject_name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 11. teacher_assignments
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS teacher_assignments (
    assignment_id INT AUTO_INCREMENT PRIMARY KEY,
    teacher_id INT NOT NULL,
    class_id INT NOT NULL,
    section_id INT NULL,
    subject_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ta_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ta_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ta_section FOREIGN KEY (section_id) REFERENCES sections(section_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ta_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ta_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_teacher_assignment (teacher_id, class_id, section_id, subject_id, academic_year_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 12. student_enrollments
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_enrollments (
    enrollment_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    class_id INT NOT NULL,
    section_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    roll_number VARCHAR(20),
    enrollment_date DATE NOT NULL,
    status ENUM('Active', 'Promoted', 'Retained', 'Withdrawn') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_se_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_se_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON UPDATE CASCADE,
    CONSTRAINT fk_se_section FOREIGN KEY (section_id) REFERENCES sections(section_id) ON UPDATE CASCADE,
    CONSTRAINT fk_se_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON UPDATE CASCADE,
    UNIQUE KEY uq_student_year_enrollment (student_id, academic_year_id),
    INDEX idx_enrollments_class_sec (class_id, section_id, academic_year_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 13. attendance
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS attendance (
    attendance_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    class_id INT NOT NULL,
    section_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    attendance_date DATE NOT NULL,
    status ENUM('Present', 'Absent', 'Late', 'Half-Day') NOT NULL,
    remarks VARCHAR(255),
    marked_by INT NULL,
    updated_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_att_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_att_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON UPDATE CASCADE,
    CONSTRAINT fk_att_section FOREIGN KEY (section_id) REFERENCES sections(section_id) ON UPDATE CASCADE,
    CONSTRAINT fk_att_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON UPDATE CASCADE,
    CONSTRAINT fk_att_marked_by FOREIGN KEY (marked_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_att_updated_by FOREIGN KEY (updated_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    UNIQUE KEY uq_student_attendance_date (student_id, attendance_date),
    INDEX idx_att_date_class (attendance_date, class_id, section_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 14. fee_categories
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 15. fee_structures
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_structures (
    structure_id INT AUTO_INCREMENT PRIMARY KEY,
    class_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    category_id INT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    due_date DATE NULL,
    frequency ENUM('Annual', 'Term', 'Monthly', 'One-Time') NOT NULL DEFAULT 'Annual',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fs_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fs_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fs_category FOREIGN KEY (category_id) REFERENCES fee_categories(category_id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_fee_structure (class_id, academic_year_id, category_id),
    CONSTRAINT chk_fee_amount CHECK (amount >= 0)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 16. fee_payments
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    receipt_number VARCHAR(40) NOT NULL UNIQUE,
    student_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    category_id INT NULL,
    amount_paid DECIMAL(12,2) NOT NULL,
    adjustment_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    is_authorized_adjustment BOOLEAN NOT NULL DEFAULT FALSE,
    payment_date DATE NOT NULL,
    payment_method ENUM('Cash', 'UPI', 'Bank Transfer', 'Card') NOT NULL,
    transaction_reference VARCHAR(100),
    remarks VARCHAR(255),
    collected_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fp_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fp_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON UPDATE CASCADE,
    CONSTRAINT fk_fp_category FOREIGN KEY (category_id) REFERENCES fee_categories(category_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_fp_collected_by FOREIGN KEY (collected_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_fp_student_year (student_id, academic_year_id),
    INDEX idx_fp_date (payment_date),
    CONSTRAINT chk_fp_amount CHECK (amount_paid >= 0)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 17. examinations
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS examinations (
    exam_id INT AUTO_INCREMENT PRIMARY KEY,
    exam_name VARCHAR(120) NOT NULL,
    exam_type ENUM('Unit Test', 'Mid-Term', 'Final', 'Other') NOT NULL,
    academic_year_id INT NOT NULL,
    class_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exam_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON UPDATE CASCADE,
    CONSTRAINT fk_exam_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON UPDATE CASCADE,
    UNIQUE KEY uq_exam_name_class_year (exam_name, class_id, academic_year_id),
    CONSTRAINT chk_exam_dates CHECK (end_date >= start_date)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 18. exam_subjects
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam_subjects (
    exam_subject_id INT AUTO_INCREMENT PRIMARY KEY,
    exam_id INT NOT NULL,
    subject_id INT NOT NULL,
    exam_date DATE NULL,
    max_marks DECIMAL(6,2) NOT NULL DEFAULT 100.00,
    pass_marks DECIMAL(6,2) NOT NULL DEFAULT 35.00,
    CONSTRAINT fk_es_exam FOREIGN KEY (exam_id) REFERENCES examinations(exam_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_es_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_exam_subject (exam_id, subject_id),
    CONSTRAINT chk_es_marks CHECK (max_marks > 0 AND pass_marks >= 0 AND pass_marks <= max_marks)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 19. exam_results
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam_results (
    result_id INT AUTO_INCREMENT PRIMARY KEY,
    exam_subject_id INT NOT NULL,
    student_id INT NOT NULL,
    marks_obtained DECIMAL(6,2) NOT NULL,
    grade VARCHAR(10) NOT NULL,
    is_pass BOOLEAN NOT NULL,
    remarks VARCHAR(255),
    entered_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_er_exam_subject FOREIGN KEY (exam_subject_id) REFERENCES exam_subjects(exam_subject_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_er_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_er_entered_by FOREIGN KEY (entered_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    UNIQUE KEY uq_exam_subject_student (exam_subject_id, student_id),
    INDEX idx_er_student (student_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 20. timetable
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS timetable (
    timetable_id INT AUTO_INCREMENT PRIMARY KEY,
    academic_year_id INT NOT NULL,
    class_id INT NOT NULL,
    section_id INT NOT NULL,
    day_of_week ENUM('Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday') NOT NULL,
    slot_number INT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    is_break BOOLEAN NOT NULL DEFAULT FALSE,
    break_label VARCHAR(50) NULL,
    subject_id INT NULL,
    teacher_id INT NULL,
    room_number VARCHAR(30) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tt_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_tt_class FOREIGN KEY (class_id) REFERENCES classes(class_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_tt_section FOREIGN KEY (section_id) REFERENCES sections(section_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_tt_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_tt_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id) ON DELETE SET NULL ON UPDATE CASCADE,
    UNIQUE KEY uq_timetable_slot (academic_year_id, class_id, section_id, day_of_week, slot_number),
    INDEX idx_tt_teacher_schedule (academic_year_id, day_of_week, start_time, end_time, teacher_id),
    INDEX idx_tt_room_schedule (academic_year_id, day_of_week, start_time, end_time, room_number),
    CONSTRAINT chk_tt_time CHECK (end_time > start_time)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 21. books
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS books (
    book_id INT AUTO_INCREMENT PRIMARY KEY,
    isbn VARCHAR(30) UNIQUE,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(120) NOT NULL,
    publisher VARCHAR(120),
    category VARCHAR(80) NOT NULL,
    total_copies INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    shelf_location VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_books_title (title),
    INDEX idx_books_author (author),
    INDEX idx_books_category (category),
    CONSTRAINT chk_book_copies CHECK (total_copies >= 0 AND available_copies >= 0 AND available_copies <= total_copies)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 22. book_issues
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS book_issues (
    issue_id INT AUTO_INCREMENT PRIMARY KEY,
    book_id INT NOT NULL,
    student_id INT NULL,
    teacher_id INT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE NULL,
    fine_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    status ENUM('Issued', 'Returned', 'Overdue', 'Lost') NOT NULL DEFAULT 'Issued',
    issued_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bi_book FOREIGN KEY (book_id) REFERENCES books(book_id) ON UPDATE CASCADE,
    CONSTRAINT fk_bi_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bi_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bi_issued_by FOREIGN KEY (issued_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_bi_status_due (status, due_date)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 23. vehicles
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    registration_number VARCHAR(30) NOT NULL UNIQUE,
    vehicle_type VARCHAR(50) NOT NULL DEFAULT 'School Bus',
    capacity INT NOT NULL DEFAULT 40,
    driver_name VARCHAR(120) NOT NULL,
    driver_phone VARCHAR(20) NOT NULL,
    driver_license VARCHAR(50),
    status ENUM('Active', 'Maintenance', 'Inactive') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 24. transport_routes
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transport_routes (
    route_id INT AUTO_INCREMENT PRIMARY KEY,
    route_name VARCHAR(120) NOT NULL UNIQUE,
    vehicle_id INT NULL,
    start_point VARCHAR(120) NOT NULL,
    end_point VARCHAR(120) NOT NULL,
    base_monthly_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    status ENUM('Active', 'Inactive') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tr_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 25. transport_stops
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transport_stops (
    stop_id INT AUTO_INCREMENT PRIMARY KEY,
    route_id INT NOT NULL,
    stop_name VARCHAR(120) NOT NULL,
    stop_order INT NOT NULL,
    pickup_time TIME NULL,
    drop_time TIME NULL,
    stop_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_ts_route FOREIGN KEY (route_id) REFERENCES transport_routes(route_id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_route_stop_order (route_id, stop_order)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 26. student_transport
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_transport (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    route_id INT NOT NULL,
    stop_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    monthly_fee DECIMAL(10,2) NOT NULL,
    assigned_date DATE NOT NULL,
    status ENUM('Active', 'Inactive') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_st_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_st_route FOREIGN KEY (route_id) REFERENCES transport_routes(route_id) ON UPDATE CASCADE,
    CONSTRAINT fk_st_stop FOREIGN KEY (stop_id) REFERENCES transport_stops(stop_id) ON UPDATE CASCADE,
    CONSTRAINT fk_st_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(academic_year_id) ON UPDATE CASCADE,
    UNIQUE KEY uq_student_transport_yr (student_id, academic_year_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 27. school_events
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS school_events (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    event_type ENUM('Academic', 'Holiday', 'Sports', 'Cultural', 'Examination', 'Meeting') NOT NULL DEFAULT 'Academic',
    event_date DATE NOT NULL,
    end_date DATE NULL,
    description TEXT,
    created_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_events_user FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_events_date (event_date)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 28. audit_logs
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    username VARCHAR(60),
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60),
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Supporting configuration tables (configurable grading & system settings)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS grade_scales (
    grade_id INT AUTO_INCREMENT PRIMARY KEY,
    grade_label VARCHAR(10) NOT NULL UNIQUE,
    min_percentage DECIMAL(5,2) NOT NULL,
    max_percentage DECIMAL(5,2) NOT NULL,
    grade_point DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    remarks VARCHAR(80),
    CONSTRAINT chk_grade_range CHECK (min_percentage >= 0 AND max_percentage <= 100 AND min_percentage <= max_percentage)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS system_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================================
-- SEED DATA
-- ============================================================================

INSERT IGNORE INTO roles (role_id, role_name, description) VALUES
(1, 'ADMIN', 'Full system administrator access'),
(2, 'TEACHER', 'Teacher access for classes, attendance, and examinations'),
(3, 'ACCOUNTANT', 'Financial management access for fees and reports');

-- Sample Academic Years
INSERT IGNORE INTO academic_years (academic_year_id, year_name, start_date, end_date, is_current) VALUES
(1, '2025-2026', '2025-04-01', '2026-03-31', FALSE),
(2, '2026-2027', '2026-04-01', '2027-03-31', TRUE);

-- Sample Classes (LKG to 10th)
INSERT IGNORE INTO classes (class_id, class_name, display_order, description) VALUES
(1, 'LKG', 1, 'Lower Kindergarten'),
(2, 'UKG', 2, 'Upper Kindergarten'),
(3, '1st', 3, 'Grade 1'),
(4, '2nd', 4, 'Grade 2'),
(5, '3rd', 5, 'Grade 3'),
(6, '4th', 6, 'Grade 4'),
(7, '5th', 7, 'Grade 5'),
(8, '6th', 8, 'Grade 6'),
(9, '7th', 9, 'Grade 7'),
(10, '8th', 10, 'Grade 8'),
(11, '9th', 11, 'Grade 9'),
(12, '10th', 12, 'Grade 10');

-- Sample Fee Categories
INSERT IGNORE INTO fee_categories (category_id, category_name, description) VALUES
(1, 'Tuition Fees', 'Annual/Term academic tuition fees'),
(2, 'Examination Fees', 'Term and final examination assessment fees'),
(3, 'Transport Fees', 'School bus and route transportation charges'),
(4, 'Library Fees', 'Library membership and resource access fee'),
(5, 'Other Fees', 'Lab, sports, and miscellaneous school charges');

-- Configurable Grade Scales
INSERT IGNORE INTO grade_scales (grade_id, grade_label, min_percentage, max_percentage, grade_point, remarks) VALUES
(1, 'A+', 90.00, 100.00, 10.00, 'Outstanding'),
(2, 'A',  80.00, 89.99,  9.00,  'Excellent'),
(3, 'B+', 70.00, 79.99,  8.00,  'Very Good'),
(4, 'B',  60.00, 69.99,  7.00,  'Good'),
(5, 'C',  50.00, 59.99,  6.00,  'Above Average'),
(6, 'D',  35.00, 49.99,  5.00,  'Pass'),
(7, 'F',  0.00,  34.99,  0.00,  'Fail');

-- System Settings
INSERT IGNORE INTO system_settings (setting_key, setting_value, description) VALUES
('school.name', 'Greenwood International Academy', 'Official school name shown on headers and reports'),
('school.address', '120 Academic Avenue, Knowledge Park', 'School street address'),
('school.phone', '+1-555-0199', 'Primary contact phone number'),
('school.email', 'info@greenwoodacademy.edu', 'Official school email address'),
('library.fine_per_day', '5.00', 'Overdue book fine charged per day'),
('library.max_issue_days', '14', 'Default number of days for book lending'),
('exam.default_pass_percentage', '35.00', 'Default minimum passing percentage');

-- Sample Subjects
INSERT IGNORE INTO subjects (subject_id, subject_code, subject_name, subject_type, description) VALUES
(1, 'ENG101', 'English', 'Core', 'English Language and Literature'),
(2, 'MAT101', 'Mathematics', 'Core', 'Core Mathematics'),
(3, 'SCI101', 'Science', 'Core', 'General Science and Inquiry'),
(4, 'SOC101', 'Social Studies', 'Core', 'History, Geography, and Civics'),
(5, 'CSC101', 'Computer Science', 'Lab', 'Programming and Digital Literacy'),
(6, 'PHY101', 'Physics', 'Core', 'High School Physics'),
(7, 'CHE101', 'Chemistry', 'Core', 'High School Chemistry');
