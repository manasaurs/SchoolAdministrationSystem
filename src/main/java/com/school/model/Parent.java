package com.school.model;

public class Parent {
    private int parentId;
    private String fullName;
    private String phone;
    private String alternatePhone;
    private String email;
    private String occupation;
    private String address;
    private int linkedStudentsCount;

    public int getParentId() {
        return parentId;
    }

    public void setParentId(int parentId) {
        this.parentId = parentId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAlternatePhone() {
        return alternatePhone;
    }

    public void setAlternatePhone(String alternatePhone) {
        this.alternatePhone = alternatePhone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getLinkedStudentsCount() {
        return linkedStudentsCount;
    }

    public void setLinkedStudentsCount(int linkedStudentsCount) {
        this.linkedStudentsCount = linkedStudentsCount;
    }

    @Override
    public String toString() {
        return fullName + " (" + phone + ")";
    }
}
