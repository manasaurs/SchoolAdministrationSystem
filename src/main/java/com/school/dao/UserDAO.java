package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO extends BaseDAO {

    private static final String BASE_SELECT =
            "SELECT u.user_id, u.username, u.password_hash, u.full_name, u.email, u.phone, " +
            "u.role_id, r.role_name, t.teacher_id AS linked_teacher_id, u.is_active, " +
            "u.last_login, u.created_at, u.updated_at " +
            "FROM users u " +
            "JOIN roles r ON u.role_id = r.role_id " +
            "LEFT JOIN teachers t ON t.user_id = u.user_id ";

    public Optional<User> findByUsername(String username) {
        String sql = BASE_SELECT + "WHERE u.username = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error querying user by username: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<User> findById(int userId) {
        String sql = BASE_SELECT + "WHERE u.user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error querying user by ID: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public List<User> findAll(String search) {
        String sql = BASE_SELECT +
                "WHERE (? IS NULL OR ? = '' OR u.username LIKE ? OR u.full_name LIKE ? OR r.role_name LIKE ? OR u.email LIKE ?) " +
                "ORDER BY u.user_id DESC";
        List<User> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String pattern = search == null ? "" : "%" + search.trim() + "%";
                ps.setString(1, search);
                ps.setString(2, search == null ? "" : search.trim());
                ps.setString(3, pattern);
                ps.setString(4, pattern);
                ps.setString(5, pattern);
                ps.setString(6, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error listing users: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(User user) {
        String sql = "INSERT INTO users (username, password_hash, full_name, email, phone, role_id, is_active) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getEmail());
                ps.setString(5, user.getPhone());
                ps.setInt(6, user.getRoleId());
                ps.setBoolean(7, user.isActive());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                user.setUserId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating user: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void update(User user) {
        String sql = "UPDATE users SET full_name = ?, email = ?, phone = ?, role_id = ?, is_active = ? WHERE user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName());
                ps.setString(2, user.getEmail());
                ps.setString(3, user.getPhone());
                ps.setInt(4, user.getRoleId());
                ps.setBoolean(5, user.isActive());
                ps.setInt(6, user.getUserId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating user: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void updatePassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newPasswordHash);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating user password: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating last login: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting user: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        u.setRoleId(rs.getInt("role_id"));
        u.setRoleName(rs.getString("role_name"));
        u.setLinkedTeacherId(getNullableInt(rs, "linked_teacher_id"));
        u.setActive(rs.getBoolean("is_active"));
        u.setLastLogin(getLocalDateTime(rs, "last_login"));
        u.setCreatedAt(getLocalDateTime(rs, "created_at"));
        u.setUpdatedAt(getLocalDateTime(rs, "updated_at"));
        return u;
    }
}
