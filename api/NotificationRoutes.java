import io.javalin.http.Context;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Map;

/**
 * Notification history and this browser's Web Push subscription.
 * The user always comes from the session, so nobody can reach another account.
 */
public final class NotificationRoutes {
    private NotificationRoutes() {
    }

    // ----- History -----

    public static void list(Context ctx) throws SQLException {
        String userId = Auth.requireUser(ctx).getUserId();
        ctx.json(Views.notifications(Notification.countUnread(userId), Notification.findByUser(userId)));
    }

    public static void markRead(Context ctx) throws SQLException {
        String userId = Auth.requireUser(ctx).getUserId();
        String id = ctx.pathParam("id");
        // Up to nine digits always fits in an int.
        if (!id.matches("\\d{1,9}") || !Notification.markRead(Integer.parseInt(id), userId)) {
            throw new ApiException(404, "Notification not found.");
        }
        ctx.status(204);
    }

    public static void markAllRead(Context ctx) throws SQLException {
        Notification.markAllRead(Auth.requireUser(ctx).getUserId());
        ctx.status(204);
    }

    // ----- Web Push -----

    public static void publicKey(Context ctx) throws SQLException {
        Auth.requireUser(ctx);
        String key = PushService.publicKey();
        if (key == null) {
            throw new ApiException(503, "Push notifications are not available on this server.");
        }
        ctx.json(Map.of("publicKey", key));
    }

    public static void subscribe(Context ctx) throws SQLException {
        String userId = Auth.requireUser(ctx).getUserId();
        Input in = Input.of(ctx);
        BrowserSubscription browser = new BrowserSubscription(
                in.text("endpoint", "Endpoint", 700),
                in.text("p256dh", "Browser key", 100),
                in.text("auth", "Browser secret", 50));
        if (!PushService.isPushServiceAddress(browser.endpoint())
                || !isBase64Url(browser.p256dh(), 65) || !isBase64Url(browser.auth(), 16)) {
            throw new ApiException(400, "This is not a valid push subscription.");
        }
        browser.save(userId);
        ctx.status(204);
    }

    public static void unsubscribe(Context ctx) throws SQLException {
        String userId = Auth.requireUser(ctx).getUserId();
        BrowserSubscription.delete(Input.of(ctx).text("endpoint", "Endpoint", 700), userId);
        ctx.status(204);
    }

    private static boolean isBase64Url(String value, int bytes) {
        try {
            return Base64.getUrlDecoder().decode(value).length == bytes;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
