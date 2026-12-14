import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * One entry in a user's notification history.
 * Every read and change is limited to the given user's own rows.
 */
public record Notification(int id, String bookingId, Type type, String message,
                           boolean read, LocalDateTime createdAt) {

    public enum Type {
        REQUESTED, APPROVED, REJECTED, DUE_SOON, OVERDUE, RETURNED
    }

    private static final int HISTORY_LIMIT = 50;
    private static final int DUPLICATE_KEY = 1062; // MySQL error code

    /** Saves a notification. False if the user already has this one for the booking. */
    public static boolean create(String userId, String bookingId, Type type, String message)
            throws SQLException {
        String sql = "INSERT INTO notifications (user_id, booking_id, type, message) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, bookingId);
            ps.setString(3, type.name());
            ps.setString(4, message);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            if (e.getErrorCode() == DUPLICATE_KEY) {
                return false;
            }
            throw e;
        }
    }

    /** The user's latest notifications, newest first. */
    public static List<Notification> findByUser(String userId) throws SQLException {
        String sql = "SELECT * FROM notifications WHERE user_id = ? ORDER BY notification_id DESC LIMIT "
                + HISTORY_LIMIT;
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Notification(
                            rs.getInt("notification_id"),
                            rs.getString("booking_id"),
                            Type.valueOf(rs.getString("type")),
                            rs.getString("message"),
                            rs.getBoolean("is_read"),
                            rs.getTimestamp("created_at").toLocalDateTime()));
                }
            }
        }
        return list;
    }

    /** Counts every unread notification, including ones older than the history shown. */
    public static int countUnread(String userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** False if there is no such notification or it belongs to someone else. */
    public static boolean markRead(int id, String userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, userId);
            return ps.executeUpdate() == 1; // counts matched rows, so already-read is still true
        }
    }

    public static void markAllRead(String userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.executeUpdate();
        }
    }
}
