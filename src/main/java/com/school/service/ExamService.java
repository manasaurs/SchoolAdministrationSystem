package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.ExamDAO;
import com.school.model.ExamResult;
import com.school.model.ExamSubject;
import com.school.model.Examination;
import com.school.model.GradeScale;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExamService {

    private final ExamDAO examDAO = new ExamDAO();
    private final AuditService auditService = new AuditService();

    public List<Examination> getExaminations(Integer classId, Integer academicYearId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return examDAO.findAllExams(classId, academicYearId);
    }

    public int createExamination(Examination ex) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(ex.getExamName(), "Examination Name");
        ValidationUtil.requireNonBlank(ex.getExamType(), "Examination Type");
        ValidationUtil.requireNonNull(ex.getStartDate(), "Start Date");
        ValidationUtil.requireNonNull(ex.getEndDate(), "End Date");
        if (ex.getEndDate().isBefore(ex.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        ex.setExamName(ex.getExamName().trim());
        int id = examDAO.createExam(ex);
        auditService.log("CREATE_EXAM", "EXAMINATION", String.valueOf(id),
                "Created exam " + ex.getExamName());
        return id;
    }

    public void deleteExamination(int examId) {
        SessionManager.requireRole("ADMIN");
        examDAO.deleteExam(examId);
        auditService.log("DELETE_EXAM", "EXAMINATION", String.valueOf(examId), "Deleted examination.");
    }

    public List<ExamSubject> getExamSubjects(int examId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return examDAO.findExamSubjects(examId);
    }

    public void assignExamSubject(ExamSubject es) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requirePositive(es.getMaxMarks(), "Max Marks");
        ValidationUtil.requireNonNegative(es.getPassMarks(), "Pass Marks");
        if (es.getPassMarks().compareTo(es.getMaxMarks()) > 0) {
            throw new IllegalArgumentException("Pass marks cannot exceed max marks.");
        }
        examDAO.upsertExamSubject(es);
        auditService.log("ASSIGN_EXAM_SUBJECT", "EXAM_SUBJECT",
                es.getExamId() + "-" + es.getSubjectId(),
                "Assigned subject to examId=" + es.getExamId());
    }

    public List<ExamResult> getMarksEntrySheet(int examId, int examSubjectId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return examDAO.findResultsForExamSubject(examId, examSubjectId);
    }

    public void saveMarksBatch(int examSubjectId, List<ExamResult> entries) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        ExamSubject es = examDAO.findExamSubjectById(examSubjectId)
                .orElseThrow(() -> new IllegalArgumentException("Exam subject configuration not found."));
        List<GradeScale> scales = examDAO.findAllGradeScales();
        Integer userId = SessionManager.getCurrentUserId();

        DBConnection.executeInTransaction(() -> {
            for (ExamResult er : entries) {
                if (er.getMarksObtained() == null) {
                    continue;
                }
                if (er.getMarksObtained().compareTo(BigDecimal.ZERO) < 0
                        || er.getMarksObtained().compareTo(es.getMaxMarks()) > 0) {
                    throw new IllegalArgumentException("Marks for " + er.getStudentName()
                            + " must be between 0 and " + es.getMaxMarks());
                }

                BigDecimal pct = er.getMarksObtained()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(es.getMaxMarks(), 2, RoundingMode.HALF_UP);
                boolean pass = er.getMarksObtained().compareTo(es.getPassMarks()) >= 0;
                String grade = resolveGrade(pct, pass, scales);

                er.setExamSubjectId(examSubjectId);
                er.setPercentage(pct);
                er.setPass(pass);
                er.setGrade(grade);
                er.setEnteredBy(userId);
                examDAO.upsertResult(er);
            }
            auditService.log("SAVE_EXAM_MARKS", "EXAM_RESULT", String.valueOf(examSubjectId),
                    "Saved marks for " + entries.size() + " students.");
            return null;
        });
    }

    public List<ExamResult> getStudentResults(int studentId, Integer examId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return examDAO.findResultsByStudent(studentId, examId);
    }

    public List<StudentExamSummary> getClassResultSummaries(int examId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        List<ExamResult> raw = examDAO.findClassResults(examId);
        List<GradeScale> scales = examDAO.findAllGradeScales();

        Map<Integer, StudentExamSummary> grouped = new LinkedHashMap<>();
        for (ExamResult r : raw) {
            StudentExamSummary sum = grouped.computeIfAbsent(r.getStudentId(), id -> {
                StudentExamSummary s = new StudentExamSummary();
                s.studentId = r.getStudentId();
                s.admissionNumber = r.getAdmissionNumber();
                s.studentName = r.getStudentName();
                return s;
            });
            sum.subjectsCount++;
            sum.totalObtained = sum.totalObtained.add(r.getMarksObtained());
            sum.totalMax = sum.totalMax.add(r.getMaxMarks());
            if (!r.isPass()) {
                sum.allPassed = false;
            }
        }

        List<StudentExamSummary> out = new ArrayList<>(grouped.values());
        for (StudentExamSummary s : out) {
            if (s.totalMax.compareTo(BigDecimal.ZERO) > 0) {
                s.percentage = s.totalObtained.multiply(BigDecimal.valueOf(100))
                        .divide(s.totalMax, 2, RoundingMode.HALF_UP);
            }
            s.overallGrade = resolveGrade(s.percentage, s.allPassed, scales);
        }
        return out;
    }

    public List<GradeScale> getGradeScales() {
        return examDAO.findAllGradeScales();
    }

    public void saveGradeScale(GradeScale gs) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(gs.getGradeLabel(), "Grade Label");
        ValidationUtil.requireNonNegative(gs.getMinPercentage(), "Min Percentage");
        ValidationUtil.requireNonNegative(gs.getMaxPercentage(), "Max Percentage");
        if (gs.getMinPercentage().compareTo(gs.getMaxPercentage()) > 0
                || gs.getMaxPercentage().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Percentage range must be valid between 0 and 100.");
        }
        examDAO.upsertGradeScale(gs);
        auditService.log("SAVE_GRADE_SCALE", "GRADE_SCALE", gs.getGradeLabel(),
                "Updated grade scale " + gs.getGradeLabel());
    }

    public String resolveGrade(BigDecimal percentage, boolean isPass, List<GradeScale> scales) {
        if (!isPass) {
            return "F";
        }
        for (GradeScale gs : scales) {
            if (percentage.compareTo(gs.getMinPercentage()) >= 0
                    && percentage.compareTo(gs.getMaxPercentage()) <= 0) {
                return gs.getGradeLabel();
            }
        }
        return percentage.compareTo(BigDecimal.valueOf(35)) >= 0 ? "D" : "F";
    }

    public static class StudentExamSummary {
        public int studentId;
        public String admissionNumber;
        public String studentName;
        public int subjectsCount;
        public BigDecimal totalObtained = BigDecimal.ZERO;
        public BigDecimal totalMax = BigDecimal.ZERO;
        public BigDecimal percentage = BigDecimal.ZERO;
        public String overallGrade = "-";
        public boolean allPassed = true;
    }
}
