package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.AttendanceDAO;
import com.school.model.Attendance;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AttendanceService {

    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final AuditService auditService = new AuditService();

    public List<Attendance> loadClassRegister(int classId, int sectionId, LocalDate date) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        ValidationUtil.requireNonNull(date, "Attendance Date");
        return attendanceDAO.findClassRegister(classId, sectionId, date);
    }

    /**
     * Saves class attendance while preventing duplicate records for the same student and date.
     * Existing records are only updated when allowCorrection is explicitly enabled by authorized users.
     */
    public SaveResult saveClassAttendance(List<Attendance> entries, boolean allowCorrection) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        ValidationUtil.requireNonNull(entries, "Attendance entries");

        Integer currentUserId = SessionManager.getCurrentUserId();
        return DBConnection.executeInTransaction(() -> {
            int inserted = 0;
            int updated = 0;
            int skippedDuplicates = 0;

            for (Attendance entry : entries) {
                ValidationUtil.requireNonNull(entry.getAttendanceDate(), "Attendance Date");
                ValidationUtil.requireNonBlank(entry.getStatus(), "Attendance Status");

                Optional<Attendance> existingOpt = attendanceDAO.findByStudentAndDate(
                        entry.getStudentId(), entry.getAttendanceDate());

                if (existingOpt.isEmpty()) {
                    entry.setMarkedBy(currentUserId);
                    attendanceDAO.insert(entry);
                    inserted++;
                } else if (allowCorrection) {
                    Attendance existing = existingOpt.get();
                    existing.setStatus(entry.getStatus());
                    existing.setRemarks(entry.getRemarks());
                    existing.setUpdatedBy(currentUserId);
                    attendanceDAO.update(existing);
                    updated++;
                } else {
                    skippedDuplicates++;
                }
            }

            auditService.log("SAVE_ATTENDANCE", "ATTENDANCE",
                    entries.isEmpty() ? "NONE" : String.valueOf(entries.get(0).getAttendanceDate()),
                    String.format("Inserted=%d, Corrected=%d, SkippedDuplicates=%d", inserted, updated, skippedDuplicates));
            return new SaveResult(inserted, updated, skippedDuplicates);
        });
    }

    public List<Attendance> searchHistory(Integer classId, Integer sectionId, LocalDate fromDate,
                                          LocalDate toDate, String studentSearch) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return attendanceDAO.searchHistory(classId, sectionId, fromDate, toDate, studentSearch);
    }

    public List<Attendance> getStudentAttendanceHistory(int studentId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return attendanceDAO.findByStudentId(studentId);
    }

    public Map<String, Object> getStudentSummary(int studentId, LocalDate fromDate, LocalDate toDate) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return attendanceDAO.getStudentSummary(studentId, fromDate, toDate);
    }

    public List<Map<String, Object>> getMonthlyReport(int year, int month, Integer classId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return attendanceDAO.getMonthlyAttendanceReport(year, month, classId);
    }

    public record SaveResult(int inserted, int updated, int skippedDuplicates) {
    }
}
