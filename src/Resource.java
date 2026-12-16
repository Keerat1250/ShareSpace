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

public class Resource implements Eligible, Comparable<Resource> {
    public enum Category {
        LAPTOPS, CAMERAS, PROJECTORS, BOOKS, LAB_EQUIPMENT, SPORTS, STUDY_SPACES, OTHER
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
    private double pricePerDay;
    private LocalDateTime createdAt;
    private String imageFilename; // null when the owner added no photo

    public Resource(String resourceId, String name, Category category, String description,
                    String ownerId, String ownerName, int totalQuantity, int availableQuantity,
                    String location, double pricePerDay) {
        this.resourceId = resourceId != null ? resourceId.trim() : "";
        this.name = name != null ? name.trim() : "";
        this.category = category != null ? category : Category.OTHER;
        this.description = description != null ? description.trim() : "";
        this.ownerId = ownerId != null ? ownerId.trim() : "";
        this.ownerName = ownerName != null ? ownerName.trim() : "";
        this.totalQuantity = Math.max(0, totalQuantity);
        this.availableQuantity = Math.max(0, availableQuantity);
        this.location = location != null ? location.trim() : "";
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
    public double getPricePerDay() { return pricePerDay; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getImageFilename() { return imageFilename; }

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
        return student.getActiveBookingsCount() < student.getBorrowLimit();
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
        System.out.println("Availability: " + availableQuantity + " / " + totalQuantity);
        System.out.printf("Daily Rate  : %s%n", pricePerDay > 0 ? String.format("₹%.2f/day", pricePerDay) : "Free");
        System.out.println("Description : " + description);
        System.out.println("--------------------------------------------------");
    }


    public static List<Resource> sortByName(List<Resource> list) {
        List<Resource> copy = new ArrayList<>(list);
        Collections.sort(copy);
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


    private static final String BASE_SELECT =
            "SELECT r.*, u.name AS owner_name FROM resources r " +
            "JOIN users u ON r.owner_id = u.user_id ";

    public static Resource addResource(String name, Category category, String description,
                                       String ownerId, int totalQuantity,
                                       String location, double pricePerDay)
            throws InvalidResourceException {
        return addResource(name, category, description, ownerId, totalQuantity, location, pricePerDay, null);
    }

    /** imageFilename names a photo that is already stored, or is null for no photo. */
    public static Resource addResource(String name, Category category, String description,
                                       String ownerId, int totalQuantity,
                                       String location, double pricePerDay, String imageFilename)
            throws InvalidResourceException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidResourceException("Resource name cannot be empty.");
        }
        if (ownerId == null || ownerId.trim().isEmpty()) {
            throw new InvalidResourceException("Owner ID cannot be empty.");
        }
        if (totalQuantity <= 0) {
            throw new InvalidResourceException("Total quantity must be at least 1.");
        }
        if (pricePerDay < 0) {
            throw new InvalidResourceException("Price per day cannot be negative.");
        }

        String cleanOwnerId = ownerId.trim();
        String insertSql = "INSERT INTO resources (resource_id, name, category, description, owner_id, " +
                "total_quantity, available_quantity, location, price_per_day, image_filename) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String authoritativeOwnerName = validateActiveOwner(conn, cleanOwnerId);
            String newId = generateNextId(conn);
            Resource res = new Resource(newId, name, category, description, cleanOwnerId, authoritativeOwnerName,
                    totalQuantity, totalQuantity, location, pricePerDay);
            res.imageFilename = imageFilename;

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, res.getResourceId());
                ps.setString(2, res.getName());
                ps.setString(3, res.getCategory().name());
                ps.setString(4, res.getDescription());
                ps.setString(5, res.getOwnerId());
                ps.setInt(6, res.getTotalQuantity());
                ps.setInt(7, res.getAvailableQuantity());
                ps.setString(8, res.getLocation());
                ps.setDouble(9, res.getPricePerDay());
                ps.setString(10, res.getImageFilename());
                ps.executeUpdate();
            }

            conn.commit();
            return res;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new InvalidResourceException("Database error adding resource: " + e.getMessage(), e);
        } catch (InvalidResourceException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeConnection(conn);
        }
    }

    public static Resource findById(String resourceId) throws SQLException {
        if (resourceId == null) return null;
        String sql = BASE_SELECT + "WHERE r.resource_id = ?";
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
        return queryList(BASE_SELECT + "ORDER BY r.resource_id ASC", null);
    }

    public static List<Resource> findAvailable() throws SQLException {
        return queryList(BASE_SELECT + "WHERE r.available_quantity > 0 ORDER BY r.resource_id ASC", null);
    }

    public static List<Resource> findByOwner(String ownerId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE r.owner_id = ? ORDER BY r.resource_id ASC", ownerId.trim());
    }

    public static int countByOwner(String ownerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM resources WHERE owner_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public static List<Resource> findByCategory(Category category) throws SQLException {
        return queryList(BASE_SELECT + "WHERE r.category = ? ORDER BY r.resource_id ASC", category.name());
    }

    public static List<Resource> search(String keyword) throws SQLException {
        String sql = BASE_SELECT + "WHERE LOWER(r.name) LIKE ? OR LOWER(r.description) LIKE ? OR LOWER(r.location) LIKE ? ORDER BY r.resource_id ASC";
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

    public static void updateDetails(String resourceId, String description,
                                     String location, double pricePerDay) throws InvalidResourceException {
        if (pricePerDay < 0) {
            throw new InvalidResourceException("Price per day cannot be negative.");
        }
        String sql = "UPDATE resources SET description = ?, location = ?, price_per_day = ? WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, description.trim());
            ps.setString(2, location.trim());
            ps.setDouble(3, pricePerDay);
            ps.setString(4, resourceId.trim());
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

    public static void updateOwner(String resourceId, String newOwnerId) throws InvalidResourceException {
        if (resourceId == null || resourceId.trim().isEmpty()) {
            throw new InvalidResourceException("Resource ID cannot be empty.");
        }
        if (newOwnerId == null || newOwnerId.trim().isEmpty()) {
            throw new InvalidResourceException("New owner ID cannot be empty.");
        }

        String cleanResId = resourceId.trim();
        String cleanNewOwnerId = newOwnerId.trim();

        try {
            if (Booking.hasActiveBookingsForResource(cleanResId)) {
                throw new InvalidResourceException("Cannot reassign owner while resource has PENDING or APPROVED bookings.");
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error checking active bookings: " + e.getMessage(), e);
        }

        String selectResSql = "SELECT owner_id FROM resources WHERE resource_id = ? FOR UPDATE";
        String updateResSql = "UPDATE resources SET owner_id = ? WHERE resource_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psSel = conn.prepareStatement(selectResSql)) {
                psSel.setString(1, cleanResId);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next()) {
                        throw new InvalidResourceException("Resource not found: " + cleanResId);
                    }
                }
            }

            validateActiveOwner(conn, cleanNewOwnerId);

            try (PreparedStatement psUpd = conn.prepareStatement(updateResSql)) {
                psUpd.setString(1, cleanNewOwnerId);
                psUpd.setString(2, cleanResId);
                psUpd.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new InvalidResourceException("Database error updating resource owner: " + e.getMessage(), e);
        } catch (InvalidResourceException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeConnection(conn);
        }
    }

    public static void deleteResource(String resourceId) throws InvalidResourceException {
        try {
            if (Booking.hasActiveBookingsForResource(resourceId)) {
                throw new InvalidResourceException("Cannot delete resource with PENDING or APPROVED bookings.");
            }
            if (Booking.hasAnyBookingsForResource(resourceId)) {
                throw new InvalidResourceException("Cannot delete resource with existing booking history.");
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error checking bookings: " + e.getMessage(), e);
        }

        String deleteSql = "DELETE FROM resources WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement psDel = conn.prepareStatement(deleteSql)) {
            psDel.setString(1, resourceId.trim());
            if (psDel.executeUpdate() == 0) {
                throw new InvalidResourceException("Resource not found: " + resourceId);
            }
        } catch (SQLException e) {
            throw new InvalidResourceException("Database error deleting resource: " + e.getMessage(), e);
        }
    }

    private static String validateActiveOwner(Connection conn, String ownerId)
            throws SQLException, InvalidResourceException {
        String sql = "SELECT name, role, status FROM users WHERE user_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidResourceException("Owner account does not exist: " + ownerId);
                }
                String role = rs.getString("role");
                if (!"OWNER".equalsIgnoreCase(role)) {
                    throw new InvalidResourceException("User " + ownerId + " is not a Resource Owner (role: " + role + ").");
                }
                String status = rs.getString("status");
                if (!"ACTIVE".equalsIgnoreCase(status)) {
                    throw new InvalidResourceException("Owner account " + ownerId + " is " + status + " and cannot be assigned resources.");
                }
                return rs.getString("name");
            }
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
        int max = 200;
        try (PreparedStatement ps = conn.prepareStatement("SELECT resource_id FROM resources FOR UPDATE");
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
                rs.getDouble("price_per_day")
        );
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) r.setCreatedAt(ts.toLocalDateTime());
        r.imageFilename = rs.getString("image_filename");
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
