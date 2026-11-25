import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Resource entity and JDBC persistence operations.
 * Implements Eligible for student eligibility checks and Comparable for sorting by name.
 */
public class Resource implements Eligible, Comparable<Resource> {
    public enum Category {
        LAPTOPS, CAMERAS, PROJECTORS, BOOKS, LAB_EQUIPMENT, SPORTS, STUDY_SPACES, OTHER
    }

    public enum Condition {
        NEW, EXCELLENT, GOOD, FAIR
    }

    private String resourceId;
    private String name;
    private Category category;
    private String description;
    private String ownerId;
    private String ownerName;
    private int totalQuantity;
    private int availableQuantity;
    private String location;
    private Condition condition;
    private boolean requiresApproval;
    private double pricePerDay;
    private LocalDateTime createdAt;

    public Resource(String resourceId, String name, Category category, String description,
                    String ownerId, String ownerName, int totalQuantity, int availableQuantity,
                    String location, Condition condition, boolean requiresApproval, double pricePerDay) {
        this.resourceId = resourceId != null ? resourceId.trim() : "";
        this.name = name != null ? name.trim() : "";
        this.category = category != null ? category : Category.OTHER;
        this.description = description != null ? description.trim() : "";
        this.ownerId = ownerId != null ? ownerId.trim() : "";
        this.ownerName = ownerName != null ? ownerName.trim() : "";
        this.totalQuantity = Math.max(0, totalQuantity);
        this.availableQuantity = Math.max(0, availableQuantity);
        this.location = location != null ? location.trim() : "";
        this.condition = condition != null ? condition : Condition.GOOD;
        this.requiresApproval = requiresApproval;
        this.pricePerDay = Math.max(0.0, pricePerDay);
        this.createdAt = LocalDateTime.now();
    }

    public String getResourceId() { return resourceId; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public String getDescription() { return description; }
    public String getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getAvailableQuantity() { return availableQuantity; }
    public String getLocation() { return location; }
    public Condition getCondition() { return condition; }
    public boolean isRequiresApproval() { return requiresApproval; }
    public double getPricePerDay() { return pricePerDay; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isAvailable() {
        return availableQuantity > 0;
    }

    @Override
    public boolean isEligible(Student student) {
        if (student == null || !student.isActive()) {
            return false;
        }
        if (student.getActiveBookingsCount() >= student.getBorrowLimit()) {
            return false;
        }
        // High-value equipment requires a minimum reputation score of 3.0
        if ((category == Category.CAMERAS || category == Category.LAB_EQUIPMENT)
                && student.getReputationScore() < 3.0) {
            return false;
        }
        return true;
    }

    @Override
    public int compareTo(Resource other) {
        return this.name.compareToIgnoreCase(other.name);
    }

    public void displayDetails() {
        System.out.println("--------------------------------------------------");
        System.out.println("RESOURCE DETAILS");
        System.out.println("ID          : " + resourceId);
        System.out.println("Name        : " + name);
        System.out.println("Category    : " + category);
        System.out.println("Owner       : " + ownerName + " (" + ownerId + ")");
        System.out.println("Location    : " + location);
        System.out.println("Condition   : " + condition);
        System.out.println("Availability: " + availableQuantity + " / " + totalQuantity);
        System.out.printf("Daily Rate  : %s%n", pricePerDay > 0 ? String.format("$%.2f", pricePerDay) : "Free");
        System.out.println("Approval    : " + (requiresApproval ? "Owner Approval Required" : "Standard"));
        System.out.println("Description : " + description);
        System.out.println("--------------------------------------------------");
    }

    // --- Sorting & Collections Helpers ---

    public static List<Resource> sortByName(List<Resource> list) {
        List<Resource> copy = new ArrayList<>(list);
        Collections.sort(copy); // Uses Comparable<Resource>
        return copy;
    }

    public static List<Resource> sortByPrice(List<Resource> list) {
        List<Resource> copy = new ArrayList<>(list);
        copy.sort(new Comparator<Resource>() {
            @Override
            public int compare(Resource a, Resource b) {
                return Double.compare(a.getPricePerDay(), b.getPricePerDay());
            }
        });
        return copy;
    }

    public static List<Resource> sortByAvailability(List<Resource> list) {
        List<Resource> copy = new ArrayList<>(list);
        copy.sort(new Comparator<Resource>() {
            @Override
            public int compare(Resource a, Resource b) {
                return Integer.compare(b.getAvailableQuantity(), a.getAvailableQuantity());
            }
        });
        return copy;
    }

    public static Set<String> getActiveCategories(List<Resource> list) {
        Set<String> categories = new HashSet<>();
        Iterator<Resource> it = list.iterator();
        while (it.hasNext()) {
            categories.add(it.next().getCategory().name());
        }
        return categories;
    }

    // --- Database Operations ---

    public static Resource addResource(String name, Category category, String description,
                                       String ownerId, String ownerName, int totalQuantity,
                                       String location, Condition condition, boolean requiresApproval,
                                       double pricePerDay)
            throws InvalidResourceException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidResourceException("Resource name cannot be empty.");
        }
        if (totalQuantity <= 0) {
            throw new InvalidResourceException("Total quantity must be at least 1.");
        }
        if (pricePerDay < 0) {
            throw new InvalidResourceException("Price per day cannot be negative.");
        }

        String insertSql = "INSERT INTO resources (resource_id, name, category, description, owner_id, owner_name, " +
                "total_quantity, available_quantity, location, item_condition, requires_approval, price_per_day) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateOwnerSql = "UPDATE users SET total_resources_listed = COALESCE(total_resources_listed, 0) + 1 WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String newId = generateNextId(conn);
            Resource res = new Resource(newId, name, category, description, ownerId, ownerName,
                    totalQuantity, totalQuantity, location, condition, requiresApproval, pricePerDay);

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, res.getResourceId());
                ps.setString(2, res.getName());
                ps.setString(3, res.getCategory().name());
                ps.setString(4, res.getDescription());
                ps.setString(5, res.getOwnerId());
                ps.setString(6, res.getOwnerName());
                ps.setInt(7, res.getTotalQuantity());
                ps.setInt(8, res.getAvailableQuantity());
                ps.setString(9, res.getLocation());
                ps.setString(10, res.getCondition().name());
                ps.setBoolean(11, res.isRequiresApproval());
                ps.setDouble(12, res.getPricePerDay());
                ps.executeUpdate();
            }

            try (PreparedStatement psOwner = conn.prepareStatement(updateOwnerSql)) {
                psOwner.setString(1, ownerId);
                psOwner.executeUpdate();
            }

            conn.commit();
            return res;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new InvalidResourceException("Database error adding resource: " + e.getMessage(), e);
        } finally {
            closeConnection(conn);
        }
    }

    public static Resource findById(String resourceId) throws SQLException {
        if (resourceId == null) return null;
        String sql = "SELECT * FROM resources WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resourceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static List<Resource> findAll() throws SQLException {
        return queryList("SELECT * FROM resources ORDER BY name ASC", null);
    }

    public static List<Resource> findAvailable() throws SQLException {
        return queryList("SELECT * FROM resources WHERE available_quantity > 0 ORDER BY name ASC", null);
    }

    public static List<Resource> findByOwner(String ownerId) throws SQLException {
        String sql = "SELECT * FROM resources WHERE owner_id = ? ORDER BY name ASC";
        List<Resource> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public static List<Resource> findByCategory(Category category) throws SQLException {
        String sql = "SELECT * FROM resources WHERE category = ? ORDER BY name ASC";
        List<Resource> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public static List<Resource> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM resources WHERE LOWER(name) LIKE ? OR LOWER(description) LIKE ? OR LOWER(location) LIKE ? ORDER BY name ASC";
        String pattern = "%" + keyword.trim().toLowerCase() + "%";
        List<Resource> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public static void updateDetails(String resourceId, String description, Condition condition,
                                     String location, double pricePerDay) throws InvalidResourceException {
        if (pricePerDay < 0) {
            throw new InvalidResourceException("Price per day cannot be negative.");
        }
        String sql = "UPDATE resources SET description = ?, item_condition = ?, location = ?, price_per_day = ? WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, description.trim());
            ps.setString(2, condition.name());
            ps.setString(3, location.trim());
            ps.setDouble(4, pricePerDay);
            ps.setString(5, resourceId.trim());
            if (ps.executeUpdate() == 0) {
                throw new InvalidResourceException("Resource not found: " + resourceId);
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error updating resource: " + e.getMessage(), e);
        }
    }

    public static void updateQuantity(String resourceId, int newTotalQuantity) throws InvalidResourceException {
        if (newTotalQuantity < 0) {
            throw new InvalidResourceException("Quantity cannot be negative.");
        }
        try {
            Resource current = findById(resourceId);
            if (current == null) {
                throw new InvalidResourceException("Resource not found: " + resourceId);
            }
            int checkedOut = Math.max(0, current.getTotalQuantity() - current.getAvailableQuantity());
            if (newTotalQuantity < checkedOut) {
                throw new InvalidResourceException("Total quantity cannot be less than borrowed units (" + checkedOut + ").");
            }
            int newAvailable = newTotalQuantity - checkedOut;

            String sql = "UPDATE resources SET total_quantity = ?, available_quantity = ? WHERE resource_id = ?";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, newTotalQuantity);
                ps.setInt(2, newAvailable);
                ps.setString(3, resourceId.trim());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error updating quantity: " + e.getMessage(), e);
        }
    }

    public static void deleteResource(String resourceId) throws InvalidResourceException {
        try {
            if (Booking.hasActiveBookingsForResource(resourceId)) {
                throw new InvalidResourceException("Cannot delete resource with PENDING or APPROVED bookings.");
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error checking active bookings: " + e.getMessage(), e);
        }

        String selectOwnerSql = "SELECT owner_id FROM resources WHERE resource_id = ? FOR UPDATE";
        String deleteSql = "DELETE FROM resources WHERE resource_id = ?";
        String decOwnerSql = "UPDATE users SET total_resources_listed = GREATEST(0, COALESCE(total_resources_listed, 0) - 1) WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String ownerId = null;
            try (PreparedStatement psSel = conn.prepareStatement(selectOwnerSql)) {
                psSel.setString(1, resourceId.trim());
                try (ResultSet rs = psSel.executeQuery()) {
                    if (rs.next()) ownerId = rs.getString("owner_id");
                }
            }
            if (ownerId == null) {
                throw new InvalidResourceException("Resource not found: " + resourceId);
            }

            try (PreparedStatement psDel = conn.prepareStatement(deleteSql)) {
                psDel.setString(1, resourceId.trim());
                psDel.executeUpdate();
            }

            try (PreparedStatement psDec = conn.prepareStatement(decOwnerSql)) {
                psDec.setString(1, ownerId);
                psDec.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new InvalidResourceException("Database error deleting resource: " + e.getMessage(), e);
        } finally {
            closeConnection(conn);
        }
    }

    private static List<Resource> queryList(String sql, String param) throws SQLException {
        List<Resource> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private static String generateNextId(Connection conn) throws SQLException {
        int max = 206;
        try (PreparedStatement ps = conn.prepareStatement("SELECT resource_id FROM resources");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String rid = rs.getString("resource_id");
                if (rid != null) {
                    String digits = rid.replaceAll("\\D", "");
                    if (!digits.isEmpty()) {
                        int num = Integer.parseInt(digits);
                        if (num > max) max = num;
                    }
                }
            }
        }
        return "RES-" + (max + 1);
    }

    private static Resource mapRow(ResultSet rs) throws SQLException {
        Category cat = Category.valueOf(rs.getString("category"));
        Condition cond = Condition.valueOf(rs.getString("item_condition"));
        Resource r = new Resource(
                rs.getString("resource_id"),
                rs.getString("name"),
                cat,
                rs.getString("description"),
                rs.getString("owner_id"),
                rs.getString("owner_name"),
                rs.getInt("total_quantity"),
                rs.getInt("available_quantity"),
                rs.getString("location"),
                cond,
                rs.getBoolean("requires_approval"),
                rs.getDouble("price_per_day")
        );
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) r.setCreatedAt(ts.toLocalDateTime());
        return r;
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }

    private static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {}
        }
    }
}
