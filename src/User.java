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
 * Abstract base class for ShareSpace users (Student and Owner).
 * Contains shared attributes, input validation, reversible +5 ASCII character-shift
 * password encoding/decoding for academic demonstration, and user JDBC operations.
 */
public abstract class User {
    public enum Role {
        STUDENT, OWNER
    }

    private static final Pattern LOCAL_PART_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+$");
    private static final Pattern DOMAIN_LABEL_PATTERN = Pattern.compile("^[A-Za-z0-9-]+$");
    private static final Pattern TLD_PATTERN = Pattern.compile("^[A-Za-z]{2,15}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10}$");

    protected String userId;
    protected String name;
    protected String email;
    protected String encodedPassword;
    protected String phone;
    protected Role role;
    protected String status;
    protected String department;
    protected LocalDateTime createdAt;

    public User(String userId, String name, String email, String encodedPassword,
                String phone, Role role, String department) {
        this.userId = userId != null ? userId.trim() : "";
        this.name = name != null ? name.trim() : "";
        this.email = email != null ? email.trim().toLowerCase() : "";
        this.encodedPassword = encodedPassword;
        this.phone = phone != null ? phone.trim() : "";
        this.role = role;
        this.status = "ACTIVE";
        this.department = department != null ? department.trim() : "";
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
    public String getDepartment() { return department; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setPhone(String phone) {
        if (phone != null) this.phone = phone.trim();
    }

    public void setStatus(String status) {
        this.status = status != null ? status.trim().toUpperCase() : "ACTIVE";
    }

    public void setDepartment(String department) {
        if (department != null) this.department = department.trim();
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(this.status);
    }

    // --- Validation & Reversible +5 Character-Shift Encoding ---

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.startsWith(".") || trimmed.endsWith(".")) {
            return false;
        }

        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex != trimmed.lastIndexOf('@') || atIndex == trimmed.length() - 1) {
            return false;
        }

        String local = trimmed.substring(0, atIndex);
        String domain = trimmed.substring(atIndex + 1);
        if (local.startsWith(".") || local.endsWith(".") || !LOCAL_PART_PATTERN.matcher(local).matches()) {
            return false;
        }
        if (domain.startsWith(".") || domain.endsWith(".") || domain.startsWith("-") || domain.endsWith("-")) {
            return false;
        }

        String[] labels = domain.split("\\.", -1);
        if (labels.length < 2) {
            return false;
        }
        for (int i = 0; i < labels.length; i++) {
            String label = labels[i];
            if (label.isEmpty() || label.startsWith("-") || label.endsWith("-")
                    || !DOMAIN_LABEL_PATTERN.matcher(label).matches()) {
                return false;
            }
            if (i == labels.length - 1 && !TLD_PATTERN.matcher(label).matches()) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        return PHONE_PATTERN.matcher(phone.trim()).matches();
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
     * Reversible academic encoding: shifts each character forward by +5.
     */
    public static String encodePassword(String password) {
        if (password == null) {
            return "";
        }
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < password.length(); i++) {
            encoded.append((char) (password.charAt(i) + 5));
        }
        return encoded.toString();
    }

    /**
     * Reversible academic decoding: shifts each character backward by -5.
     */
    public static String decodePassword(String encodedPassword) {
        if (encodedPassword == null) {
            return "";
        }
        StringBuilder decoded = new StringBuilder();
        for (int i = 0; i < encodedPassword.length(); i++) {
            decoded.append((char) (encodedPassword.charAt(i) - 5));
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
                String roleStr = rs.getString("role");
                if (!"STUDENT".equalsIgnoreCase(roleStr) && !"OWNER".equalsIgnoreCase(roleStr)) {
                    throw new InvalidUserException("Account role (" + roleStr + ") is not supported.");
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
        if (userId == null) return null;
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String roleStr = rs.getString("role");
                    if ("STUDENT".equalsIgnoreCase(roleStr) || "OWNER".equalsIgnoreCase(roleStr)) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

    public static List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        Set<String> seenEmails = new HashSet<>();
        String sql = "SELECT * FROM users WHERE role IN ('STUDENT', 'OWNER') ORDER BY created_at ASC";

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

    public void updateName(String newName) throws InvalidUserException {
        String normalized = normalizeName(newName);
        if (normalized.isEmpty()) {
            throw new InvalidUserException("Name cannot be empty.");
        }
        executeSingleFieldUpdate("name", normalized, "User record not found in database.");
        this.name = normalized;
    }

    public void updateEmail(String newEmail) throws InvalidUserException {
        if (!isValidEmail(newEmail)) {
            throw new InvalidUserException("Invalid email format (example: name@college.edu).");
        }
        String normalizedEmail = newEmail.trim().toLowerCase();
        String checkSql = "SELECT 1 FROM users WHERE LOWER(email) = ? AND user_id <> ? FOR UPDATE";
        String updateSql = "UPDATE users SET email = ? WHERE user_id = ?";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psChk = conn.prepareStatement(checkSql)) {
                psChk.setString(1, normalizedEmail);
                psChk.setString(2, this.userId);
                try (ResultSet rs = psChk.executeQuery()) {
                    if (rs.next()) {
                        throw new InvalidUserException("An account already exists with email: " + normalizedEmail);
                    }
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updateSql)) {
                psUpd.setString(1, normalizedEmail);
                psUpd.setString(2, this.userId);
                if (psUpd.executeUpdate() == 0) {
                    throw new InvalidUserException("User record not found in database.");
                }
            }

            conn.commit();
            committed = true;
            this.email = normalizedEmail;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            if (e.getErrorCode() == 1062) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail, e);
            }
            throw new InvalidUserException("Database error updating email: " + e.getMessage(), e);
        } catch (InvalidUserException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw e;
        } finally {
            if (conn != null) {
                if (!committed) {
                    try { conn.rollback(); } catch (SQLException ignored) {}
                }
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public void updatePhone(String newPhone) throws InvalidUserException {
        if (!isValidPhone(newPhone)) {
            throw new InvalidUserException("Invalid phone number. Must contain exactly 10 digits (numbers only).");
        }
        String cleanPhone = newPhone.trim();
        executeSingleFieldUpdate("phone", cleanPhone, "User record not found in database.");
        this.phone = cleanPhone;
    }

    public void updateDepartment(String newDepartment) throws InvalidUserException {
        if (newDepartment == null || newDepartment.trim().isEmpty()) {
            throw new InvalidUserException("Department cannot be empty.");
        }
        String cleanDept = newDepartment.trim();
        executeSingleFieldUpdate("department", cleanDept, "User record not found in database.");
        this.department = cleanDept;
    }

    protected void executeSingleFieldUpdate(String columnName, String value, String notFoundMessage)
            throws InvalidUserException {
        String sql = "UPDATE users SET " + columnName + " = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.setString(2, this.userId);
            if (ps.executeUpdate() == 0) {
                throw new InvalidUserException(notFoundMessage);
            }
        } catch (SQLException e) {
            throw new InvalidUserException("Database error updating profile: " + e.getMessage(), e);
        }
    }

    public static void updateStatus(String userId, String newStatus) throws InvalidUserException {
        try {
            User target = findById(userId);
            if (target == null) {
                throw new InvalidUserException("User not found with ID: " + userId);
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
        int max = 100;
        String[] queries = {
                "SELECT user_id AS id FROM users FOR UPDATE",
                "SELECT owner_id AS id FROM resources",
                "SELECT student_id AS id FROM bookings",
                "SELECT owner_id AS id FROM bookings",
                "SELECT recorded_by AS id FROM transactions"
        };
        for (String sql : queries) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String uid = rs.getString("id");
                    if (uid != null && uid.startsWith(prefix)) {
                        String digits = uid.replaceAll("\\D", "");
                        if (!digits.isEmpty()) {
                            int num = Integer.parseInt(digits);
                            if (num > max) max = num;
                        }
                    }
                }
            }
        }
        return prefix + (max + 1);
    }

    protected static User mapRow(ResultSet rs) throws SQLException {
        String roleStr = rs.getString("role");
        if (!"STUDENT".equalsIgnoreCase(roleStr) && !"OWNER".equalsIgnoreCase(roleStr)) {
            throw new SQLException("Unsupported user role: " + roleStr);
        }
        Role role = Role.valueOf(roleStr.toUpperCase());
        String userId = rs.getString("user_id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String encodedPassword = rs.getString("password_encoded");
        String phone = rs.getString("phone");
        String status = rs.getString("status");
        String department = rs.getString("department");
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime created = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        User user;
        if (role == Role.STUDENT) {
            int borrowLimit = rs.getObject("borrow_limit") != null ? rs.getInt("borrow_limit") : 3;
            int activeCount = rs.getObject("active_bookings_count") != null ? rs.getInt("active_bookings_count") : 0;
            user = new Student(
                    userId, name, email, encodedPassword, phone,
                    rs.getString("roll_number"), department, borrowLimit, activeCount
            );
        } else {
            user = new Owner(userId, name, email, encodedPassword, phone, department);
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
