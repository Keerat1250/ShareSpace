import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** One browser that has agreed to receive Web Push for a user. */
public record BrowserSubscription(String endpoint, String p256dh, String auth) {

    /**
     * Saves this browser for the user. A browser belongs to one account at a
     * time, so if someone else had enabled it, it is moved to this user.
     */
    public void save(String userId) throws SQLException {
        update("INSERT INTO push_subscriptions (endpoint, user_id, p256dh, auth) VALUES (?, ?, ?, ?) AS latest "
                        + "ON DUPLICATE KEY UPDATE user_id = latest.user_id, p256dh = latest.p256dh, auth = latest.auth",
                endpoint, userId, p256dh, auth);
    }

    public static List<BrowserSubscription> findByUser(String userId) throws SQLException {
        String sql = "SELECT endpoint, p256dh, auth FROM push_subscriptions WHERE user_id = ?";
        List<BrowserSubscription> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BrowserSubscription(
                            rs.getString("endpoint"), rs.getString("p256dh"), rs.getString("auth")));
                }
            }
        }
        return list;
    }

    /** Removes the user's own subscription. Another user's is left alone. */
    public static void delete(String endpoint, String userId) throws SQLException {
        update("DELETE FROM push_subscriptions WHERE endpoint = ? AND user_id = ?", endpoint, userId);
    }

    /** Removes a subscription the push service says no longer exists. */
    public static void deleteExpired(String endpoint) throws SQLException {
        update("DELETE FROM push_subscriptions WHERE endpoint = ?", endpoint);
    }

    private static void update(String sql, String... values) throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setString(i + 1, values[i]);
            }
            ps.executeUpdate();
        }
    }
}
