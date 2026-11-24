package main.dao;

import main.database.DBConnection;
import main.model.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * UserDAO
 * Milestone 5 requirement: Data Access Object for users table.
 * Implements CRUD operations, PreparedStatement, ResultSet, and try-with-resources.
 */
public class UserDAO {

    public boolean save(User user) throws SQLException {
        String sql = "INSERT INTO users (user_id, name, email, password_hash, phone, role, status, " +
                "roll_number, department, academic_year, borrow_limit, active_bookings_count, reputation_score, " +
                "staff_id, contact_preference, total_resources_listed, admin_code, privilege_level) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getUserId());
            ps.setString(2, user.getName());
            ps.setString(3, user.getEmail().toLowerCase());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getRole().name());
            ps.setString(7, user.getStatus());

            if (user instanceof Student s) {
                ps.setString(8, s.getRollNumber());
                ps.setString(9, s.getDepartment());
                ps.setString(10, s.getAcademicYear());
                ps.setInt(11, s.getBorrowLimit());
                ps.setInt(12, s.getActiveBookingsCount());
                ps.setDouble(13, s.getReputationScore());
                ps.setNull(14, Types.VARCHAR);
                ps.setNull(15, Types.VARCHAR);
                ps.setNull(16, Types.INTEGER);
                ps.setNull(17, Types.VARCHAR);
                ps.setNull(18, Types.VARCHAR);
            } else if (user instanceof Owner o) {
                ps.setNull(8, Types.VARCHAR);
                ps.setString(9, o.getDepartment());
                ps.setNull(10, Types.VARCHAR);
                ps.setNull(11, Types.INTEGER);
                ps.setNull(12, Types.INTEGER);
                ps.setDouble(13, o.getReputationRating());
                ps.setString(14, o.getStaffOrStudentId());
                ps.setString(15, o.getContactPreference());
                ps.setInt(16, o.getTotalResourcesListed());
                ps.setNull(17, Types.VARCHAR);
                ps.setNull(18, Types.VARCHAR);
            } else if (user instanceof Admin a) {
                ps.setNull(8, Types.VARCHAR);
                ps.setString(9, a.getDepartment());
                ps.setNull(10, Types.VARCHAR);
                ps.setNull(11, Types.INTEGER);
                ps.setNull(12, Types.INTEGER);
                ps.setNull(13, Types.DECIMAL);
                ps.setNull(14, Types.VARCHAR);
                ps.setNull(15, Types.VARCHAR);
                ps.setNull(16, Types.INTEGER);
                ps.setString(17, a.getAdminCode());
                ps.setString(18, a.getPrivilegeLevel());
            }

            return ps.executeUpdate() > 0;
        }
    }

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM users WHERE LOWER(email) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public User findById(String userId) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, userId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public List<User> findAll() throws SQLException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY created_at ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToUser(rs));
            }
        }
        return list;
    }

    public boolean updateStatus(String userId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.toUpperCase());
            ps.setString(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(email) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        String roleStr = rs.getString("role");
        UserRole role = UserRole.valueOf(roleStr);

        String userId = rs.getString("user_id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String passHash = rs.getString("password_hash");
        String phone = rs.getString("phone");
        String status = rs.getString("status");
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime created = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        switch (role) {
            case STUDENT -> {
                String roll = rs.getString("roll_number");
                String dept = rs.getString("department");
                String year = rs.getString("academic_year");
                int limit = rs.getInt("borrow_limit");
                int active = rs.getInt("active_bookings_count");
                double rep = rs.getDouble("reputation_score");

                Student s = new Student(userId, name, email, passHash, phone, roll, dept, year, limit, active, rep);
                s.setStatus(status);
                s.setCreatedAt(created);
                return s;
            }
            case OWNER -> {
                String staffId = rs.getString("staff_id");
                String dept = rs.getString("department");
                String contactPref = rs.getString("contact_preference");
                double rating = rs.getDouble("reputation_score");
                int totalListed = rs.getInt("total_resources_listed");

                Owner o = new Owner(userId, name, email, passHash, phone, staffId, dept, contactPref, rating, totalListed);
                o.setStatus(status);
                o.setCreatedAt(created);
                return o;
            }
            case ADMIN -> {
                String adminCode = rs.getString("admin_code");
                String priv = rs.getString("privilege_level");
                String dept = rs.getString("department");

                Admin a = new Admin(userId, name, email, passHash, phone, adminCode, priv, dept);
                a.setStatus(status);
                a.setCreatedAt(created);
                return a;
            }
            default -> throw new SQLException("Unknown role: " + roleStr);
        }
    }
}