package main.dao;

import main.database.DBConnection;
import main.model.Condition;
import main.model.Resource;
import main.model.ResourceCategory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ResourceDAO
 * Milestone 5 requirement: Data Access Object for resources table.
 * Implements CRUD operations, PreparedStatement, and try-with-resources.
 */
public class ResourceDAO {

    public boolean save(Resource resource) throws SQLException {
        String sql = "INSERT INTO resources (resource_id, name, category, description, owner_id, owner_name, " +
                "total_quantity, available_quantity, location, item_condition, requires_approval, price_per_day) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, resource.getResourceId());
            ps.setString(2, resource.getName());
            ps.setString(3, resource.getCategory().name());
            ps.setString(4, resource.getDescription());
            ps.setString(5, resource.getOwnerId());
            ps.setString(6, resource.getOwnerName());
            ps.setInt(7, resource.getTotalQuantity());
            ps.setInt(8, resource.getAvailableQuantity());
            ps.setString(9, resource.getLocation());
            ps.setString(10, resource.getCondition().name());
            ps.setBoolean(11, resource.getRequiresApproval());
            ps.setDouble(12, resource.getPricePerDay());

            return ps.executeUpdate() > 0;
        }
    }

    public Resource findById(String resourceId) throws SQLException {
        String sql = "SELECT * FROM resources WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, resourceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToResource(rs);
                }
            }
        }
        return null;
    }

    public List<Resource> findAll() throws SQLException {
        List<Resource> list = new ArrayList<>();
        String sql = "SELECT * FROM resources ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToResource(rs));
            }
        }
        return list;
    }

    public List<Resource> findAvailable() throws SQLException {
        List<Resource> list = new ArrayList<>();
        String sql = "SELECT * FROM resources WHERE available_quantity > 0 ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToResource(rs));
            }
        }
        return list;
    }

    public List<Resource> findByOwner(String ownerId) throws SQLException {
        List<Resource> list = new ArrayList<>();
        String sql = "SELECT * FROM resources WHERE owner_id = ? ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ownerId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToResource(rs));
                }
            }
        }
        return list;
    }

    public List<Resource> searchByName(String keyword) throws SQLException {
        List<Resource> list = new ArrayList<>();
        String sql = "SELECT * FROM resources WHERE LOWER(name) LIKE ? OR LOWER(description) LIKE ? OR LOWER(resource_id) LIKE ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToResource(rs));
                }
            }
        }
        return list;
    }

    public boolean updateDetails(Resource resource) throws SQLException {
        String sql = "UPDATE resources SET description = ?, item_condition = ?, location = ?, price_per_day = ? WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, resource.getDescription());
            ps.setString(2, resource.getCondition().name());
            ps.setString(3, resource.getLocation());
            ps.setDouble(4, resource.getPricePerDay());
            ps.setString(5, resource.getResourceId());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateQuantity(String resourceId, int totalQty, int availQty) throws SQLException {
        String sql = "UPDATE resources SET total_quantity = ?, available_quantity = ? WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, totalQty);
            ps.setInt(2, availQty);
            ps.setString(3, resourceId);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(String resourceId) throws SQLException {
        String sql = "DELETE FROM resources WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, resourceId);
            return ps.executeUpdate() > 0;
        }
    }

    private Resource mapRowToResource(ResultSet rs) throws SQLException {
        String resId = rs.getString("resource_id");
        String name = rs.getString("name");
        ResourceCategory cat = ResourceCategory.valueOf(rs.getString("category"));
        String desc = rs.getString("description");
        String ownerId = rs.getString("owner_id");
        String ownerName = rs.getString("owner_name");
        int total = rs.getInt("total_quantity");
        int avail = rs.getInt("available_quantity");
        String loc = rs.getString("location");
        Condition cond = Condition.valueOf(rs.getString("item_condition"));
        boolean reqApproval = rs.getBoolean("requires_approval");
        double price = rs.getDouble("price_per_day");
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime created = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        Resource r = new Resource(resId, name, cat, desc, ownerId, ownerName, total, avail, loc, cond, reqApproval, price);
        r.setCreatedAt(created);
        return r;
    }
}