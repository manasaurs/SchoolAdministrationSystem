package com.school.dao;

import com.school.config.DataAccessException;
import com.school.model.AcademicYear;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AcademicYearDAO extends BaseDAO {

    public List<AcademicYear> findAll() {
        String sql = "SELECT academic_year_id, year_name, start_date, end_date, is_current " +
                     "FROM academic_years ORDER BY start_date DESC";
        List<AcademicYear> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error loading academic years: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public Optional<AcademicYear> findCurrent() {
        String sql = "SELECT academic_year_id, year_name, start_date, end_date, is_current " +
                     "FROM academic_years WHERE is_current = TRUE LIMIT 1";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Error finding current academic year: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public int create(AcademicYear year) {
        String sql = "INSERT INTO academic_years (year_name, start_date, end_date, is_current) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = prepareInsertWithKeys(conn, sql)) {
                ps.setString(1, year.getYearName());
                ps.setDate(2, Date.valueOf(year.getStartDate()));
                ps.setDate(3, Date.valueOf(year.getEndDate()));
                ps.setBoolean(4, year.isCurrent());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                year.setAcademicYearId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error creating academic year: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void clearCurrentFlag() {
        String sql = "UPDATE academic_years SET is_current = FALSE";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error resetting current academic year: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void setCurrent(int academicYearId) {
        String sql = "UPDATE academic_years SET is_current = TRUE WHERE academic_year_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error setting current academic year: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    public void delete(int academicYearId) {
        String sql = "DELETE FROM academic_years WHERE academic_year_id = ?";
        Connection conn = null;
        try {
            conn = getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, academicYearId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete academic year in use: " + e.getMessage(), e);
        } finally {
            release(conn);
        }
    }

    private AcademicYear mapRow(ResultSet rs) throws SQLException {
        AcademicYear y = new AcademicYear();
        y.setAcademicYearId(rs.getInt("academic_year_id"));
        y.setYearName(rs.getString("year_name"));
        y.setStartDate(getLocalDate(rs, "start_date"));
        y.setEndDate(getLocalDate(rs, "end_date"));
        y.setCurrent(rs.getBoolean("is_current"));
        return y;
    }
}
