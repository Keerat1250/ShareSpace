import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Abstract base class for all ShareSpace users (Student, Owner, Admin).
 * Contains shared user attributes, validation, ASCII +5 password encoding/decoding, and user JDBC operations.
 */
public abstract class User {
    public enum Role {
        STUDENT, OWNER, ADMIN
    }

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9]{10,13}$");

    protected String userId;
    protected String name;
    protected String email;
    protected String encodedPassword;
    protected String phone;
    protected Role role;
    protected String status;
    protected LocalDateTime createdAt;

    public User(String userId, String name, String email, String encodedPassword, String phone, Role role) {
        this.userId = userId != null ? userId.trim() : "";
        this.name = name != null ? name.trim() : "";
        this.email = email != null ? email.trim().toLowerCase() : "";
        this.encodedPassword = encodedPassword;
        this.phone = phone != null ? phone.trim() : "";
        this.role = role;
        this.status = "ACTIVE";
        this.createdAt = LocalDateTime.now();
    }

    public abstract void displayProfile();

    public abstract String getRoleSummary();

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getEncodedPassword() { return encodedPassword; }
    public String getPhone() { return phone; }
    public Role getRole() { return role; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setPhone(String phone) {
        if (phone != null) this.phone = phone.trim();
    }

    public void setStatus(String status) {
        this.status = status != null ? status.trim().toUpperCase() : "ACTIVE";
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(this.status);
    }

    // --- Validation & Password Helpers ---

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String cleaned = phone.trim().replaceAll("[\\s-]", "");
        return PHONE_PATTERN.matcher(cleaned).matches();
    }

    public static String normalizeName(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) return "";
        String[] words = rawName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                sb.append(w.substring(1).toLowerCase());
                if (i < words.length - 1) sb.append(" ");
            }
        }
        return sb.toString();
    }

    /**
     * Encodes a password by shifting each character's ASCII/Unicode value by +5.
     */
    public static String encodePassword(String password) {
        if (password == null) {
            return "";
        }
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            encoded.append((char) (ch + 5));
        }
        return encoded.toString();
    }

    /**
     * Decodes a stored password by shifting each character's ASCII/Unicode value by -5.
     */
    public static String decodePassword(String encodedPassword) {
        if (encodedPassword == null) {
            return "";
        }
        StringBuilder decoded = new StringBuilder();
        for (int i = 0; i < encodedPassword.length(); i++) {
            char ch = encodedPassword.charAt(i);
            decoded.append((char) (ch - 5));
        }
        return decoded.toString();
    }

    // --- Database Operations ---

    public static User login(String email, String password) throws InvalidUserException {
        if (email == null || password == null) {
            throw new InvalidUserException("Email and password are required.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        String sql = "SELECT * FROM users WHERE LOWER(email) = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedEmail);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidUserException("No registered account found with email: " + normalizedEmail);
                }
                User user = mapRow(rs);
                if (!user.isActive()) {
                    throw new InvalidUserException("Account is " + user.getStatus() + ". Contact administrator.");
                }
                String decodedPassword = decodePassword(user.getEncodedPassword());
                if (!decodedPassword.equals(password)) {
                    throw new InvalidUserException("Incorrect password.");
                }
                return user;
            }
        } catch (SQLException e) {
            throw new InvalidUserException("Database error during login: " + e.getMessage(), e);
        }
    }

    public static boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(email) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static User findById(String userId) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        Set<String> seenEmails = new HashSet<>(); // Ensures unique email tracking
        String sql = "SELECT * FROM users ORDER BY created_at ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User u = mapRow(rs);
                if (seenEmails.add(u.getEmail().toLowerCase())) {
                    users.add(u);
                }
            }
        }
        return users;
    }

    public static void updateStatus(String userId, String newStatus) throws InvalidUserException {
        try {
            User target = findById(userId);
            if (target == null) {
                throw new InvalidUserException("User not found with ID: " + userId);
            }
            if (target.getRole() == Role.ADMIN) {
                throw new InvalidUserException("Administrator status cannot be modified.");
            }
            String sql = "UPDATE users SET status = ? WHERE user_id = ?";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newStatus.trim().toUpperCase());
                ps.setString(2, userId.trim());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidUserException("User status update failed.");
                }
            }
        } catch (SQLException e) {
            throw new InvalidUserException("Database error updating status: " + e.getMessage(), e);
        }
    }

    protected static String generateNextId(Connection conn, String prefix) throws SQLException {
        int max = 104;
        String sql = "SELECT user_id FROM users";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String uid = rs.getString("user_id");
                if (uid != null) {
                    String digits = uid.replaceAll("\\D", "");
                    if (!digits.isEmpty()) {
                        int num = Integer.parseInt(digits);
                        if (num > max) max = num;
                    }
                }
            }
        }
        return prefix + (max + 1);
    }

    protected static User mapRow(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        String userId = rs.getString("user_id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String encodedPassword = rs.getString("password_hash");
        String phone = rs.getString("phone");
        String status = rs.getString("status");
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime created = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        User user;
        if (role == Role.STUDENT) {
            int borrowLimit = rs.getObject("borrow_limit") != null ? rs.getInt("borrow_limit") : 3;
            int activeCount = rs.getObject("active_bookings_count") != null ? rs.getInt("active_bookings_count") : 0;
            double rep = rs.getObject("reputation_score") != null ? rs.getDouble("reputation_score") : 5.0;
            user = new Student(
                    userId, name, email, encodedPassword, phone,
                    rs.getString("roll_number"), rs.getString("department"), rs.getString("academic_year"),
                    borrowLimit, activeCount, rep
            );
        } else if (role == Role.OWNER) {
            double rep = rs.getObject("reputation_score") != null ? rs.getDouble("reputation_score") : 5.0;
            int totalListed = rs.getObject("total_resources_listed") != null ? rs.getInt("total_resources_listed") : 0;
            user = new Owner(
                    userId, name, email, encodedPassword, phone,
                    rs.getString("staff_id"), rs.getString("department"), rs.getString("contact_preference"),
                    rep, totalListed
            );
        } else {
            user = new Admin(
                    userId, name, email, encodedPassword, phone,
                    rs.getString("admin_code"), rs.getString("privilege_level"), rs.getString("department")
            );
        }

        user.setStatus(status);
        user.setCreatedAt(created);
        return user;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | %s | %s | Status: %s", role, userId, name, email, status);
    }
}
