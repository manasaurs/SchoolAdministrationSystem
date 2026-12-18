package com.school.service;

import com.school.dao.TimetableDAO;
import com.school.model.TimetableEntry;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;

public class TimetableService {

    private final TimetableDAO timetableDAO = new TimetableDAO();
    private final AuditService auditService = new AuditService();

    public List<TimetableEntry> getWeeklyTimetable(int academicYearId, int classId, int sectionId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return timetableDAO.findWeeklyTimetable(academicYearId, classId, sectionId);
    }

    public List<TimetableEntry> getDailyTimetable(int academicYearId, int classId, int sectionId, String dayOfWeek) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return timetableDAO.findDailyTimetable(academicYearId, classId, sectionId, dayOfWeek);
    }

    public void saveSlot(TimetableEntry entry) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(entry.getDayOfWeek(), "Day of Week");
        ValidationUtil.requireNonNull(entry.getStartTime(), "Start Time");
        ValidationUtil.requireNonNull(entry.getEndTime(), "End Time");
        if (!entry.getEndTime().isAfter(entry.getStartTime())) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        if (entry.getSlotNumber() <= 0) {
            throw new IllegalArgumentException("Slot number must be positive.");
        }

        if (entry.isBreak()) {
            ValidationUtil.requireNonBlank(entry.getBreakLabel(), "Break Label");
        } else {
            ValidationUtil.requireNonNull(entry.getSubjectId(), "Subject");
            ValidationUtil.requireNonNull(entry.getTeacherId(), "Teacher");

            Integer excludeId = entry.getTimetableId() > 0 ? entry.getTimetableId() : null;
            if (timetableDAO.hasTeacherConflict(entry.getAcademicYearId(), entry.getDayOfWeek(),
                    entry.getStartTime(), entry.getEndTime(), entry.getTeacherId(), excludeId)) {
                throw new IllegalStateException(
                        "Scheduling Conflict: Selected teacher is already assigned to another class at this time.");
            }
            if (timetableDAO.hasRoomConflict(entry.getAcademicYearId(), entry.getDayOfWeek(),
                    entry.getStartTime(), entry.getEndTime(), entry.getRoomNumber(), excludeId)) {
                throw new IllegalStateException(
                        "Scheduling Conflict: Room " + entry.getRoomNumber() + " is already occupied at this time.");
            }
        }

        timetableDAO.upsertSlot(entry);
        auditService.log("SAVE_TIMETABLE_SLOT", "TIMETABLE",
                entry.getClassId() + "-" + entry.getSectionId() + "-" + entry.getDayOfWeek(),
                "Saved slot #" + entry.getSlotNumber());
    }

    public void deleteSlot(int timetableId) {
        SessionManager.requireRole("ADMIN");
        timetableDAO.deleteSlot(timetableId);
        auditService.log("DELETE_TIMETABLE_SLOT", "TIMETABLE", String.valueOf(timetableId), "Deleted slot.");
    }
}
