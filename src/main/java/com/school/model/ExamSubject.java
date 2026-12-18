package com.school.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExamSubject {
    private int examSubjectId;
    private int examId;
    private String examName;
    private int subjectId;
    private String subjectCode;
    private String subjectName;
    private LocalDate examDate;
    private BigDecimal maxMarks;
    private BigDecimal passMarks;

    public int getExamSubjectId() {
        return examSubjectId;
    }

    public void setExamSubjectId(int examSubjectId) {
        this.examSubjectId = examSubjectId;
    }

    public int getExamId() {
        return examId;
    }

    public void setExamId(int examId) {
        this.examId = examId;
    }

    public String getExamName() {
        return examName;
    }

    public void setExamName(String examName) {
        this.examName = examName;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(int subjectId) {
        this.subjectId = subjectId;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = subjectCode;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public void setExamDate(LocalDate examDate) {
        this.examDate = examDate;
    }

    public BigDecimal getMaxMarks() {
        return maxMarks;
    }

    public void setMaxMarks(BigDecimal maxMarks) {
        this.maxMarks = maxMarks;
    }

    public BigDecimal getPassMarks() {
        return passMarks;
    }

    public void setPassMarks(BigDecimal passMarks) {
        this.passMarks = passMarks;
    }

    @Override
    public String toString() {
        return subjectName + " (Max: " + maxMarks + ")";
    }
}
