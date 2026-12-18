package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.ClassSectionDAO;
import com.school.dao.StudentDAO;
import com.school.model.Student;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class StudentService {

    private final StudentDAO studentDAO = new StudentDAO();
    private final ClassSectionDAO classSectionDAO = new ClassSectionDAO();
    private final AuditService auditService = new AuditService();

    public String previewNextAdmissionNumber() {
        return studentDAO.generateNextAdmissionNumber();
    }

    public List<Student> searchStudents(String query, Integer classId, Integer sectionId, String status) {
        SessionManager.requireRole("ADMIN", "TEACHER", "ACCOUNTANT");
        return studentDAO.search(query, classId, sectionId, status);
    }

    public Optional<Student> getStudentById(int studentId) {
        SessionManager.requireRole("ADMIN", "TEACHER", "ACCOUNTANT");
        return studentDAO.findById(studentId);
    }

    public int createStudent(Student student) {
        SessionManager.requireRole("ADMIN");
        validateStudent(student);

        return DBConnection.executeInTransaction(() -> {
            if (student.getAdmissionNumber() == null || student.getAdmissionNumber().isBlank()) {
                student.setAdmissionNumber(studentDAO.generateNextAdmissionNumber());
            }
            int id = studentDAO.create(student);
            if (student.getCurrentClassId() != null && student.getCurrentSectionId() != null
                    && student.getCurrentAcademicYearId() != null) {
                classSectionDAO.upsertStudentEnrollment(
                        id,
                        student.getCurrentClassId(),
                        student.getCurrentSectionId(),
                        student.getCurrentAcademicYearId(),
                        student.getAdmissionDate() != null ? student.getAdmissionDate() : LocalDate.now(),
                        "Active"
                );
            }
            auditService.log("CREATE_STUDENT", "STUDENT", String.valueOf(id),
                    "Admitted student " + student.getFullName() + " (" + student.getAdmissionNumber() + ")");
            return id;
        });
    }

    public void updateStudent(Student student) {
        SessionManager.requireRole("ADMIN");
        validateStudent(student);

        DBConnection.executeInTransaction(() -> {
            studentDAO.update(student);
            if (student.getCurrentClassId() != null && student.getCurrentSectionId() != null
                    && student.getCurrentAcademicYearId() != null) {
                String enrollStatus = "Active".equalsIgnoreCase(student.getStatus()) ? "Active" : "Withdrawn";
                classSectionDAO.upsertStudentEnrollment(
                        student.getStudentId(),
                        student.getCurrentClassId(),
                        student.getCurrentSectionId(),
                        student.getCurrentAcademicYearId(),
                        student.getAdmissionDate() != null ? student.getAdmissionDate() : LocalDate.now(),
                        enrollStatus
                );
            }
            auditService.log("UPDATE_STUDENT", "STUDENT", String.valueOf(student.getStudentId()),
                    "Updated student " + student.getFullName());
            return null;
        });
    }

    public void deleteStudent(int studentId) {
        SessionManager.requireRole("ADMIN");
        DBConnection.executeInTransaction(() -> {
            studentDAO.delete(studentId);
            auditService.log("DELETE_STUDENT", "STUDENT", String.valueOf(studentId),
                    "Deleted student record.");
            return null;
        });
    }

    private void validateStudent(Student s) {
        ValidationUtil.requireNonBlank(s.getFirstName(), "First Name");
        ValidationUtil.requireNonBlank(s.getLastName(), "Last Name");
        ValidationUtil.requireNonBlank(s.getGender(), "Gender");
        ValidationUtil.requireNonNull(s.getDateOfBirth(), "Date of Birth");
        ValidationUtil.requireDateNotFuture(s.getDateOfBirth(), "Date of Birth");
        ValidationUtil.requireNonBlank(s.getGuardianName(), "Parent/Guardian Name");
        ValidationUtil.requireValidPhone(s.getGuardianPhone(), "Parent Contact Number", true);
        ValidationUtil.requireValidEmail(s.getEmail(), false);
        ValidationUtil.requireNonBlank(s.getAddress(), "Address");
        ValidationUtil.requireNonNull(s.getAdmissionDate(), "Admission Date");
        ValidationUtil.requireNonNull(s.getCurrentClassId(), "Class");
        ValidationUtil.requireNonNull(s.getCurrentSectionId(), "Section");
        ValidationUtil.requireNonNull(s.getCurrentAcademicYearId(), "Academic Year");

        s.setFirstName(s.getFirstName().trim());
        s.setLastName(s.getLastName().trim());
        s.setGuardianName(s.getGuardianName().trim());
        s.setGuardianPhone(s.getGuardianPhone().trim());
        s.setEmail(ValidationUtil.safeTrim(s.getEmail()));
        s.setAddress(s.getAddress().trim());
        s.setPreviousSchool(ValidationUtil.safeTrim(s.getPreviousSchool()));
    }
}
