package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.AcademicYearDAO;
import com.school.dao.ClassSectionDAO;
import com.school.dao.SubjectDAO;
import com.school.model.AcademicYear;
import com.school.model.SchoolClass;
import com.school.model.Section;
import com.school.model.Subject;
import com.school.model.TeacherAssignment;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

public class AcademicService {

    private final AcademicYearDAO academicYearDAO = new AcademicYearDAO();
    private final ClassSectionDAO classSectionDAO = new ClassSectionDAO();
    private final SubjectDAO subjectDAO = new SubjectDAO();
    private final AuditService auditService = new AuditService();

    // ---- Academic Years ----

    public List<AcademicYear> getAllAcademicYears() {
        return academicYearDAO.findAll();
    }

    public Optional<AcademicYear> getCurrentAcademicYear() {
        return academicYearDAO.findCurrent();
    }

    public int createAcademicYear(AcademicYear year) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(year.getYearName(), "Academic Year Name");
        ValidationUtil.requireNonNull(year.getStartDate(), "Start Date");
        ValidationUtil.requireNonNull(year.getEndDate(), "End Date");
        if (!year.getEndDate().isAfter(year.getStartDate())) {
            throw new IllegalArgumentException("End date must be after start date.");
        }
        year.setYearName(year.getYearName().trim());
        return DBConnection.executeInTransaction(() -> {
            if (year.isCurrent()) {
                academicYearDAO.clearCurrentFlag();
            }
            int id = academicYearDAO.create(year);
            auditService.log("CREATE_ACADEMIC_YEAR", "ACADEMIC_YEAR", String.valueOf(id),
                    "Created academic year " + year.getYearName());
            return id;
        });
    }

    public void setCurrentAcademicYear(int academicYearId) {
        SessionManager.requireRole("ADMIN");
        DBConnection.executeInTransaction(() -> {
            academicYearDAO.clearCurrentFlag();
            academicYearDAO.setCurrent(academicYearId);
            auditService.log("SET_CURRENT_YEAR", "ACADEMIC_YEAR", String.valueOf(academicYearId),
                    "Marked academic year as current.");
            return null;
        });
    }

    public void deleteAcademicYear(int academicYearId) {
        SessionManager.requireRole("ADMIN");
        academicYearDAO.delete(academicYearId);
        auditService.log("DELETE_ACADEMIC_YEAR", "ACADEMIC_YEAR", String.valueOf(academicYearId),
                "Deleted academic year.");
    }

    // ---- Classes & Sections ----

    public List<SchoolClass> getAllClasses() {
        return classSectionDAO.findAllClasses();
    }

    public int createClass(SchoolClass sc) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(sc.getClassName(), "Class Name");
        sc.setClassName(sc.getClassName().trim());
        sc.setDescription(ValidationUtil.safeTrim(sc.getDescription()));
        int id = classSectionDAO.createClass(sc);
        auditService.log("CREATE_CLASS", "CLASS", String.valueOf(id), "Created class " + sc.getClassName());
        return id;
    }

    public void updateClass(SchoolClass sc) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(sc.getClassName(), "Class Name");
        sc.setClassName(sc.getClassName().trim());
        sc.setDescription(ValidationUtil.safeTrim(sc.getDescription()));
        classSectionDAO.updateClass(sc);
        auditService.log("UPDATE_CLASS", "CLASS", String.valueOf(sc.getClassId()), "Updated class " + sc.getClassName());
    }

    public void deleteClass(int classId) {
        SessionManager.requireRole("ADMIN");
        classSectionDAO.deleteClass(classId);
        auditService.log("DELETE_CLASS", "CLASS", String.valueOf(classId), "Deleted class.");
    }

    public List<Section> getSections(Integer classId) {
        return classSectionDAO.findSectionsByClass(classId);
    }

    public int createSection(Section section) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(section.getSectionName(), "Section Name");
        if (section.getCapacity() <= 0) {
            throw new IllegalArgumentException("Section capacity must be greater than zero.");
        }
        section.setSectionName(section.getSectionName().trim().toUpperCase());
        section.setRoomNumber(ValidationUtil.safeTrim(section.getRoomNumber()));
        int id = classSectionDAO.createSection(section);
        auditService.log("CREATE_SECTION", "SECTION", String.valueOf(id),
                "Created section " + section.getSectionName() + " for classId=" + section.getClassId());
        return id;
    }

    public void updateSection(Section section) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(section.getSectionName(), "Section Name");
        if (section.getCapacity() <= 0) {
            throw new IllegalArgumentException("Section capacity must be greater than zero.");
        }
        section.setSectionName(section.getSectionName().trim().toUpperCase());
        section.setRoomNumber(ValidationUtil.safeTrim(section.getRoomNumber()));
        classSectionDAO.updateSection(section);
        auditService.log("UPDATE_SECTION", "SECTION", String.valueOf(section.getSectionId()),
                "Updated section " + section.getSectionName());
    }

    public void deleteSection(int sectionId) {
        SessionManager.requireRole("ADMIN");
        classSectionDAO.deleteSection(sectionId);
        auditService.log("DELETE_SECTION", "SECTION", String.valueOf(sectionId), "Deleted section.");
    }

    public int promoteStudents(int fromClassId, int fromSectionId, int fromYearId,
                               int toClassId, int toSectionId, int toYearId) {
        SessionManager.requireRole("ADMIN");
        if (fromClassId == toClassId && fromSectionId == toSectionId && fromYearId == toYearId) {
            throw new IllegalArgumentException("Source and target class/section/year cannot be identical.");
        }
        return DBConnection.executeInTransaction(() -> {
            int count = classSectionDAO.promoteClassStudents(
                    fromClassId, fromSectionId, fromYearId, toClassId, toSectionId, toYearId);
            auditService.log("PROMOTE_STUDENTS", "ENROLLMENT", toClassId + "-" + toSectionId,
                    "Promoted " + count + " students from class " + fromClassId + " to " + toClassId);
            return count;
        });
    }

    // ---- Subjects & Teacher Assignments ----

    public List<Subject> getSubjects(String search) {
        return subjectDAO.findAll(search);
    }

    public int createSubject(Subject subject) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(subject.getSubjectCode(), "Subject Code");
        ValidationUtil.requireNonBlank(subject.getSubjectName(), "Subject Name");
        subject.setSubjectCode(subject.getSubjectCode().trim().toUpperCase());
        subject.setSubjectName(subject.getSubjectName().trim());
        int id = subjectDAO.create(subject);
        auditService.log("CREATE_SUBJECT", "SUBJECT", String.valueOf(id),
                "Created subject " + subject.getSubjectCode() + " - " + subject.getSubjectName());
        return id;
    }

    public void updateSubject(Subject subject) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(subject.getSubjectCode(), "Subject Code");
        ValidationUtil.requireNonBlank(subject.getSubjectName(), "Subject Name");
        subject.setSubjectCode(subject.getSubjectCode().trim().toUpperCase());
        subject.setSubjectName(subject.getSubjectName().trim());
        subjectDAO.update(subject);
        auditService.log("UPDATE_SUBJECT", "SUBJECT", String.valueOf(subject.getSubjectId()),
                "Updated subject " + subject.getSubjectCode());
    }

    public void deleteSubject(int subjectId) {
        SessionManager.requireRole("ADMIN");
        subjectDAO.delete(subjectId);
        auditService.log("DELETE_SUBJECT", "SUBJECT", String.valueOf(subjectId), "Deleted subject.");
    }

    public List<TeacherAssignment> getTeacherAssignments(Integer teacherId, Integer classId, Integer academicYearId) {
        return subjectDAO.findAssignments(teacherId, classId, academicYearId);
    }

    public int assignTeacherSubject(TeacherAssignment ta) {
        SessionManager.requireRole("ADMIN");
        int id = subjectDAO.createAssignment(ta);
        auditService.log("ASSIGN_TEACHER_SUBJECT", "TEACHER_ASSIGNMENT", String.valueOf(id),
                "Assigned teacherId=" + ta.getTeacherId() + " subjectId=" + ta.getSubjectId()
                        + " classId=" + ta.getClassId());
        return id;
    }

    public void removeTeacherAssignment(int assignmentId) {
        SessionManager.requireRole("ADMIN");
        subjectDAO.deleteAssignment(assignmentId);
        auditService.log("REMOVE_ASSIGNMENT", "TEACHER_ASSIGNMENT", String.valueOf(assignmentId),
                "Removed teacher subject assignment.");
    }
}
