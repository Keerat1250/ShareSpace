import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * The single administrator account, and the overdue rule the administrator watches.
 * It is kept apart from User because an admin does not borrow or lend, and its
 * password is stored as a salted hash instead of the encoding used by User.
 */
public class Admin {
    private static final String HASH_NAME = "pbkdf2";
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000; // deliberately slow, to resist guessing
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private static final String SELECT_ADMIN =
            "SELECT user_id, name, email, password_encoded, status FROM users WHERE role = 'ADMIN'";

    private final String userId;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final String status;

    private Admin(ResultSet rs) throws SQLException {
        this.userId = rs.getString("user_id");
        this.name = rs.getString("name");
        this.email = rs.getString("email");
        this.passwordHash = rs.getString("password_encoded");
        this.status = rs.getString("status");
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }

    private boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    // ----- Passwords -----

    /** Returns "pbkdf2$iterations$salt$hash". A new random salt is used every time. */
    public static String hashPassword(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder base64 = Base64.getEncoder();
        return String.join("$", HASH_NAME, String.valueOf(ITERATIONS),
                base64.encodeToString(salt), base64.encodeToString(derive(password, salt, ITERATIONS)));
    }

    /** False for a wrong password, and for any stored value that is not one of our hashes. */
    public static boolean passwordMatches(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !HASH_NAME.equals(parts[0])) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(password, salt, Integer.parseInt(parts[1]));
            return MessageDigest.isEqual(expected, actual); // takes the same time either way
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available.", e);
        }
    }

    // ----- Account -----

    /** The admin account with this email, whatever its status, or null. */
    public static Admin findByEmail(String email) throws SQLException {
        return queryOne(SELECT_ADMIN + " AND LOWER(email) = ?", email.trim().toLowerCase());
    }

    /** True when the account is active and the password matches the stored hash. */
    public boolean acceptsPassword(String password) {
        return isActive() && passwordMatches(password, passwordHash);
    }

    /** The active admin with this ID, or null. */
    public static Admin findById(String userId) throws SQLException {
        Admin admin = queryOne(SELECT_ADMIN + " AND user_id = ?", userId);
        return admin != null && admin.isActive() ? admin : null;
    }

    /** Used by AdminSetup. There must be exactly one admin row. */
    public static Admin findOnlyAccount() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ADMIN);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("No admin account was found in the users table.");
            }
            Admin admin = new Admin(rs);
            if (rs.next()) {
                throw new SQLException("More than one admin account was found. There must be exactly one.");
            }
            return admin;
        }
    }

    public static void updateCredentials(String userId, String email, String password) throws SQLException {
        String sql = "UPDATE users SET email = ?, password_encoded = ? WHERE user_id = ? AND role = 'ADMIN'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, hashPassword(password));
            ps.setString(3, userId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The admin account was not updated.");
            }
        }
    }

    private static Admin queryOne(String sql, String value) throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Admin(rs) : null;
            }
        }
    }

    // ----- Overdue bookings -----

    /** Overdue means still APPROVED (not returned) after the end date. */
    public static boolean isOverdue(Booking booking, LocalDate today) {
        return booking.getStatus() == Booking.Status.APPROVED && booking.getEndDate().isBefore(today);
    }

    public static long daysOverdue(Booking booking, LocalDate today) {
        return ChronoUnit.DAYS.between(booking.getEndDate(), today);
    }

    /** Longest overdue first. Worked out on every call, so nothing has to be marked. */
    public static List<Booking> findOverdueBookings(LocalDate today) throws SQLException {
        return Booking.findAll().stream()
                .filter(booking -> isOverdue(booking, today))
                .sorted(Comparator.comparing(Booking::getEndDate))
                .toList();
    }
}
