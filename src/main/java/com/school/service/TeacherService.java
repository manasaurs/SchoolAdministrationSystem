package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.RoleDAO;
import com.school.dao.TeacherDAO;
import com.school.dao.UserDAO;
import com.school.model.Role;
import com.school.model.Teacher;
import com.school.model.User;
import com.school.util.PasswordUtil;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

public class TeacherService {

    private final TeacherDAO teacherDAO = new TeacherDAO();
    private final UserDAO userDAO = new UserDAO();
    private final RoleDAO roleDAO = new RoleDAO();
    private final AuditService auditService = new AuditService();

    public String previewNextEmployeeCode() {
        return teacherDAO.generateNextEmployeeCode();
    }

    public List<Teacher> searchTeachers(String query, String status) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return teacherDAO.search(query, status);
    }

    public Optional<Teacher> getTeacherById(int teacherId) {
        return teacherDAO.findById(teacherId);
    }

    public Optional<Teacher> getCurrentLoggedInTeacher() {
        Integer uid = SessionManager.getCurrentUserId();
        if (uid == null) {
            return Optional.empty();
        }
        return teacherDAO.findByUserId(uid);
    }

    public int createTeacher(Teacher teacher, String loginUsername, String loginPassword) {
        SessionManager.requireRole("ADMIN");
        validateTeacher(teacher);

        return DBConnection.executeInTransaction(() -> {
            if (teacher.getEmployeeCode() == null || teacher.getEmployeeCode().isBlank()) {
                teacher.setEmployeeCode(teacherDAO.generateNextEmployeeCode());
            }

            if (loginUsername != null && !loginUsername.isBlank()) {
                ValidationUtil.requireNonBlank(loginPassword, "Teacher Login Password");
                if (loginPassword.length() < 6) {
                    throw new IllegalArgumentException("Teacher login password must be at least 6 characters.");
                }
                if (userDAO.findByUsername(loginUsername.trim()).isPresent()) {
                    throw new IllegalArgumentException("Username '" + loginUsername.trim() + "' is already taken.");
                }
                Role teacherRole = roleDAO.findByName("TEACHER")
                        .orElseThrow(() -> new IllegalStateException("TEACHER role missing in database."));
                User u = new User();
                u.setUsername(loginUsername.trim());
                u.setPasswordHash(PasswordUtil.hashPassword(loginPassword));
                u.setFullName(teacher.getFullName());
                u.setEmail(teacher.getEmail());
                u.setPhone(teacher.getPhone());
                u.setRoleId(teacherRole.getRoleId());
                u.setActive(true);
                int userId = userDAO.create(u);
                teacher.setUserId(userId);
            }

            int id = teacherDAO.create(teacher);
            auditService.log("CREATE_TEACHER", "TEACHER", String.valueOf(id),
                    "Registered teacher " + teacher.getFullName() + " (" + teacher.getEmployeeCode() + ")");
            return id;
        });
    }

    public void updateTeacher(Teacher teacher) {
        SessionManager.requireRole("ADMIN");
        validateTeacher(teacher);

        DBConnection.executeInTransaction(() -> {
            teacherDAO.update(teacher);
            auditService.log("UPDATE_TEACHER", "TEACHER", String.valueOf(teacher.getTeacherId()),
                    "Updated teacher " + teacher.getFullName());
            return null;
        });
    }

    public void deleteTeacher(int teacherId) {
        SessionManager.requireRole("ADMIN");
        DBConnection.executeInTransaction(() -> {
            teacherDAO.delete(teacherId);
            auditService.log("DELETE_TEACHER", "TEACHER", String.valueOf(teacherId),
                    "Deleted teacher record.");
            return null;
        });
    }

    private void validateTeacher(Teacher t) {
        ValidationUtil.requireNonBlank(t.getFullName(), "Full Name");
        ValidationUtil.requireNonBlank(t.getGender(), "Gender");
        ValidationUtil.requireNonNull(t.getDateOfBirth(), "Date of Birth");
        ValidationUtil.requireDateNotFuture(t.getDateOfBirth(), "Date of Birth");
        ValidationUtil.requireValidPhone(t.getPhone(), "Phone Number", true);
        ValidationUtil.requireValidEmail(t.getEmail(), true);
        ValidationUtil.requireNonBlank(t.getQualification(), "Qualification");
        ValidationUtil.requireNonNull(t.getJoiningDate(), "Joining Date");
        ValidationUtil.requireNonNegative(t.getSalary(), "Salary");

        t.setFullName(t.getFullName().trim());
        t.setPhone(t.getPhone().trim());
        t.setEmail(t.getEmail().trim());
        t.setQualification(t.getQualification().trim());
        t.setSpecialization(ValidationUtil.safeTrim(t.getSpecialization()));
        t.setAddress(ValidationUtil.safeTrim(t.getAddress()));
    }
}
