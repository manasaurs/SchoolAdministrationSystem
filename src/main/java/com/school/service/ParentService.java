package com.school.service;

import com.school.config.DBConnection;
import com.school.dao.ParentDAO;
import com.school.model.Parent;
import com.school.model.StudentParentLink;
import com.school.util.SessionManager;
import com.school.util.ValidationUtil;

import java.util.List;

public class ParentService {

    private final ParentDAO parentDAO = new ParentDAO();
    private final AuditService auditService = new AuditService();

    public List<Parent> searchParents(String query) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return parentDAO.search(query);
    }

    public int createParent(Parent parent) {
        SessionManager.requireRole("ADMIN");
        validateParent(parent);
        return DBConnection.executeInTransaction(() -> {
            int id = parentDAO.create(parent);
            auditService.log("CREATE_PARENT", "PARENT", String.valueOf(id),
                    "Created parent " + parent.getFullName());
            return id;
        });
    }

    public void updateParent(Parent parent) {
        SessionManager.requireRole("ADMIN");
        validateParent(parent);
        DBConnection.executeInTransaction(() -> {
            parentDAO.update(parent);
            auditService.log("UPDATE_PARENT", "PARENT", String.valueOf(parent.getParentId()),
                    "Updated parent " + parent.getFullName());
            return null;
        });
    }

    public void deleteParent(int parentId) {
        SessionManager.requireRole("ADMIN");
        DBConnection.executeInTransaction(() -> {
            parentDAO.delete(parentId);
            auditService.log("DELETE_PARENT", "PARENT", String.valueOf(parentId),
                    "Deleted parent record.");
            return null;
        });
    }

    public void linkStudentToParent(int studentId, int parentId, String relationship, boolean primaryContact) {
        SessionManager.requireRole("ADMIN");
        ValidationUtil.requireNonBlank(relationship, "Relationship");
        DBConnection.executeInTransaction(() -> {
            parentDAO.linkStudent(studentId, parentId, relationship, primaryContact);
            auditService.log("LINK_PARENT_STUDENT", "STUDENT_PARENT", parentId + "-" + studentId,
                    "Linked studentId=" + studentId + " to parentId=" + parentId + " (" + relationship + ")");
            return null;
        });
    }

    public void unlinkStudentFromParent(int linkId) {
        SessionManager.requireRole("ADMIN");
        parentDAO.unlinkStudent(linkId);
        auditService.log("UNLINK_PARENT_STUDENT", "STUDENT_PARENT", String.valueOf(linkId),
                "Unlinked student from parent.");
    }

    public List<StudentParentLink> getLinkedChildren(int parentId) {
        SessionManager.requireRole("ADMIN", "TEACHER");
        return parentDAO.findLinkedChildren(parentId);
    }

    private void validateParent(Parent p) {
        ValidationUtil.requireNonBlank(p.getFullName(), "Parent Full Name");
        ValidationUtil.requireValidPhone(p.getPhone(), "Phone Number", true);
        ValidationUtil.requireValidPhone(p.getAlternatePhone(), "Alternate Phone", false);
        ValidationUtil.requireValidEmail(p.getEmail(), false);

        p.setFullName(p.getFullName().trim());
        p.setPhone(p.getPhone().trim());
        p.setAlternatePhone(ValidationUtil.safeTrim(p.getAlternatePhone()));
        p.setEmail(ValidationUtil.safeTrim(p.getEmail()));
        p.setOccupation(ValidationUtil.safeTrim(p.getOccupation()));
        p.setAddress(ValidationUtil.safeTrim(p.getAddress()));
    }
}
