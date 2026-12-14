import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HandlerType;
import jakarta.servlet.SessionTrackingMode;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import org.eclipse.jetty.ee10.servlet.SessionHandler;
import org.eclipse.jetty.http.HttpCookie;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApiServer {
    private static final Logger LOG = LoggerFactory.getLogger(ApiServer.class);
    private static final int PORT = 7070;

    static final Object BACKEND_LOCK = new Object();

    public static void main(String[] args) {
        if (!DBConnection.testConnection()) {
            LOG.warn("MySQL connection failed: {}", DBConnection.getLastError());
        }
        PushService.loadKeys();
        PushService.startOverdueChecks();
        Javalin.create(ApiServer::configure).start();
    }

    private static void configure(JavalinConfig config) {
        config.jetty.host = "127.0.0.1";
        config.jetty.port = PORT;

        config.jetty.modifyServletContextHandler(handler -> {
            SessionHandler sessions = handler.getSessionHandler();
            sessions.setHttpOnly(true);
            sessions.setSameSite(HttpCookie.SameSite.STRICT);
            sessions.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
            sessions.setMaxInactiveInterval(30 * 60);
        });

        config.routes.before(ApiServer::requireJson);

        config.routes.post("/api/auth/register/student", inTurn(AuthRoutes::registerStudent));
        config.routes.post("/api/auth/register/owner", inTurn(AuthRoutes::registerOwner));
        config.routes.post("/api/auth/login", inTurn(AuthRoutes::login));
        config.routes.post("/api/auth/logout", inTurn(AuthRoutes::logout));
        config.routes.get("/api/me", inTurn(AuthRoutes::me));
        config.routes.patch("/api/me", inTurn(AuthRoutes::updateMe));

        config.routes.get("/api/resources", inTurn(ResourceRoutes::list));
        config.routes.get("/api/resources/{id}", inTurn(ResourceRoutes::get));
        config.routes.get("/api/resources/{id}/eligibility", inTurn(ResourceRoutes::eligibility));

        config.routes.get("/api/owner/resources", inTurn(ResourceRoutes::mine));
        config.routes.post("/api/resources", inTurn(ResourceRoutes::create));
        config.routes.patch("/api/resources/{id}", inTurn(ResourceRoutes::updateDetails));
        config.routes.patch("/api/resources/{id}/quantity", inTurn(ResourceRoutes::updateQuantity));
        config.routes.delete("/api/resources/{id}", inTurn(ResourceRoutes::delete));

        config.routes.post("/api/bookings", inTurn(BookingRoutes::create));
        config.routes.get("/api/bookings/mine", inTurn(BookingRoutes::mine));
        config.routes.get("/api/bookings/{id}", inTurn(BookingRoutes::get));
        config.routes.post("/api/bookings/{id}/cancel", inTurn(BookingRoutes::cancel));
        config.routes.post("/api/bookings/{id}/return", inTurn(BookingRoutes::returnItem));
        config.routes.post("/api/bookings/{id}/approve", inTurn(BookingRoutes::approve));
        config.routes.post("/api/bookings/{id}/reject", inTurn(BookingRoutes::reject));
        config.routes.post("/api/bookings/{id}/payment", inTurn(BookingRoutes::recordPayment));
        config.routes.post("/api/bookings/{id}/confirm-return", inTurn(BookingRoutes::confirmReturn));
        config.routes.get("/api/owner/bookings", inTurn(BookingRoutes::forOwner));
        config.routes.get("/api/owner/requests", inTurn(BookingRoutes::pendingForOwner));
        config.routes.get("/api/transactions", inTurn(BookingRoutes::transactions));

        config.routes.get("/api/notifications", inTurn(NotificationRoutes::list));
        config.routes.post("/api/notifications/read-all", inTurn(NotificationRoutes::markAllRead));
        config.routes.post("/api/notifications/{id}/read", inTurn(NotificationRoutes::markRead));
        config.routes.get("/api/push/public-key", inTurn(NotificationRoutes::publicKey));
        config.routes.post("/api/push/subscribe", inTurn(NotificationRoutes::subscribe));
        config.routes.post("/api/push/unsubscribe", inTurn(NotificationRoutes::unsubscribe));

        config.routes.get("/api/admin/users", inTurn(AdminRoutes::users));
        config.routes.get("/api/admin/bookings", inTurn(AdminRoutes::bookings));
        config.routes.get("/api/admin/overdue", inTurn(AdminRoutes::overdue));

        config.routes.exception(ApiException.class, (e, ctx) -> error(ctx, e.getStatus(), e.getMessage()));
        config.routes.exception(InvalidUserException.class, (e, ctx) -> backendError(ctx, e));
        config.routes.exception(InvalidResourceException.class, (e, ctx) -> backendError(ctx, e));
        config.routes.exception(BookingException.class, (e, ctx) -> backendError(ctx, e));
        config.routes.exception(SQLException.class, (e, ctx) -> serverError(ctx, e));
        config.routes.exception(Exception.class, (e, ctx) -> serverError(ctx, e));
    }

    private static void requireJson(Context ctx) {
        if (ctx.method() == HandlerType.POST || ctx.method() == HandlerType.PATCH) {
            String type = ctx.contentType();
            if (type == null || !type.toLowerCase().startsWith("application/json")) {
                throw new ApiException(415, "Send the request as application/json.");
            }
            ctx.body();
        }
    }

    private static Handler inTurn(Handler handler) {
        return ctx -> {
            synchronized (BACKEND_LOCK) {
                handler.handle(ctx);
            }
        };
    }

    private static void backendError(Context ctx, Exception e) {
        String message = e.getMessage();
        if (message.startsWith("An account already exists")) {
            error(ctx, 409, message);
        } else if (e.getCause() instanceof SQLException) {
            serverError(ctx, e);
        } else if (message.startsWith("Resource not found")) {
            error(ctx, 404, message);
        } else {
            error(ctx, 400, message);
        }
    }

    private static void serverError(Context ctx, Exception e) {
        LOG.error("Request failed: {} {}", ctx.method(), ctx.path(), e);
        error(ctx, 500, "Something went wrong on the server. Please try again.");
    }

    private static void error(Context ctx, int status, String message) {
        ctx.status(status).json(Map.of("error", message));
    }
}
