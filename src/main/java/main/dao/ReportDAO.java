package main.dao;

import main.database.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ReportDAO
 * Milestone 5 requirement: Data Access Object for reports table.
 */
public class ReportDAO {

    public boolean save(String reportId, String reportType, String generatedBy,
                        int totalUsers, int totalResources, int totalBookings,
                        double utilizationRate, String summaryContent) throws SQLException {

        String sql = "INSERT INTO reports (report_id, report_type, generated_by, total_users, " +
                "total_resources, total_bookings, utilization_rate, summary_content) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, reportId);
            ps.setString(2, reportType);
            ps.setString(3, generatedBy);
            ps.setInt(4, totalUsers);
            ps.setInt(5, totalResources);
            ps.setInt(6, totalBookings);
            ps.setDouble(7, utilizationRate);
            ps.setString(8, summaryContent);

            return ps.executeUpdate() > 0;
        }
    }

    public List<String> findAllSummaryHeaders() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT report_id, report_type, generated_by, generated_at, utilization_rate FROM reports ORDER BY generated_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String entry = String.format("[%s] Type: %s | By: %s | Date: %s | Utilization: %.2f%%",
                        rs.getString("report_id"),
                        rs.getString("report_type"),
                        rs.getString("generated_by"),
                        rs.getTimestamp("generated_at"),
                        rs.getDouble("utilization_rate"));
                list.add(entry);
            }
        }
        return list;
    }
}