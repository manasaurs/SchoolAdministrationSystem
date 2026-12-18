package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoleDAO extends BaseDAO {

    public List<Role> findAll() {
        String sql = "SELECT role_id, role_name, description, created_at FROM roles ORDER BY role_id";
        List<Role> roles = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    roles.add(mapRow(rs));
                }
            }
            return roles;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading roles: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<Role> findByName(String roleName) {
        String sql = "SELECT role_id, role_name, description, created_at FROM roles WHERE UPPER(role_name) = UPPER(?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, roleName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding role: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private Role mapRow(ResultSet rs) throws SQLException {
        Role r = new Role();
        r.setRoleId(rs.getInt("role_id"));
        r.setRoleName(rs.getString("role_name"));
        r.setDescription(rs.getString("description"));
        r.setCreatedAt(getLocalDateTime(rs, "created_at"));
        return r;
    }
}
