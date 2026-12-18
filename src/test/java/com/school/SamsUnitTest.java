package com.school;

import com.school.config.DBConnection;
import com.school.model.GradeScale;
import com.school.model.User;
import com.school.service.ExamService;
import com.school.service.LibraryService;
import com.school.util.PasswordUtil;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for security, password hashing, RBAC, input validation,
 * grade calculation, library overdue fine calculation, and DB connectivity checks.
 */
class SamsUnitTest {

    @AfterEach
    void cleanupSession() {
        SessionManager.endSession();
    }

    @Test
    void bcryptPasswordHashingShouldVerifyAndRejectIncorrectPasswords() {
        String raw = "Admin@123";
        String hash = PasswordUtil.hashPassword(raw);

        assertNotEquals(raw, hash);
        assertTrue(PasswordUtil.verifyPassword(raw, hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPassword", hash));
        assertFalse(PasswordUtil.verifyPassword("", hash));
    }

    @Test
    void roleBasedSessionShouldEnforcePermissions() {
        assertFalse(SessionManager.isAuthenticated());
        assertThrows(SecurityException.class, () -> SessionManager.requireRole("ADMIN"));

        User teacher = new User();
        teacher.setUserId(2);
        teacher.setUsername("teacher1");
        teacher.setRoleName("TEACHER");
        SessionManager.startSession(teacher);

        assertTrue(SessionManager.isAuthenticated());
        assertTrue(SessionManager.isTeacher());
        assertFalse(SessionManager.isAdmin());
        SessionManager.requireRole("ADMIN", "TEACHER");
        assertThrows(SecurityException.class, () -> SessionManager.requireRole("ADMIN"));
        assertThrows(SecurityException.class, () -> SessionManager.requireRole("ACCOUNTANT"));
    }

    @Test
    void validationUtilShouldRejectInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireNonBlank("   ", "First Name"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireValidEmail("bad-email", true));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requireValidPhone("12", "Phone", true));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.requirePositive(BigDecimal.ZERO, "Amount"));
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtil.requireDateNotFuture(LocalDate.now().plusDays(1), "Date of Birth"));

        ValidationUtil.requireValidEmail("student@school.edu", true);
        ValidationUtil.requireValidPhone("+1-555-0199", "Phone", true);
    }

    @Test
    void libraryOverdueFineShouldCalculateCorrectly() {
        LibraryService service = new LibraryService();
        LocalDate due = LocalDate.of(2026, 5, 1);

        assertEquals(BigDecimal.ZERO, service.calculateOverdueFine(due, LocalDate.of(2026, 5, 1)));
        assertEquals(BigDecimal.ZERO, service.calculateOverdueFine(due, LocalDate.of(2026, 4, 28)));
        assertTrue(service.calculateOverdueFine(due, LocalDate.of(2026, 5, 4)).compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void examGradeResolutionShouldRespectPassFailAndScales() {
        ExamService examService = new ExamService();
        GradeScale aPlus = new GradeScale();
        aPlus.setGradeLabel("A+");
        aPlus.setMinPercentage(new BigDecimal("90.00"));
        aPlus.setMaxPercentage(new BigDecimal("100.00"));

        GradeScale b = new GradeScale();
        b.setGradeLabel("B");
        b.setMinPercentage(new BigDecimal("60.00"));
        b.setMaxPercentage(new BigDecimal("79.99"));

        List<GradeScale> scales = List.of(aPlus, b);

        assertEquals("A+", examService.resolveGrade(new BigDecimal("94.50"), true, scales));
        assertEquals("B", examService.resolveGrade(new BigDecimal("68.00"), true, scales));
        assertEquals("F", examService.resolveGrade(new BigDecimal("75.00"), false, scales));
    }

    @Test
    void databaseConnectivityCheckShouldHandleGracefullyWithoutCrashing() {
        String status = DBConnection.testConnectionWithDetails();
        assertTrue(status != null && !status.isBlank());
    }
}
