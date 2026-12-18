package com.school.model;

public class SchoolClass {
    private int classId;
    private String className;
    private int displayOrder;
    private String description;
    private int studentStrength;

    public int getClassId() {
        return classId;
    }

    public void setClassId(int classId) {
        this.classId = classId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getStudentStrength() {
        return studentStrength;
    }

    public void setStudentStrength(int studentStrength) {
        this.studentStrength = studentStrength;
    }

    @Override
    public String toString() {
        return className;
    }
}
