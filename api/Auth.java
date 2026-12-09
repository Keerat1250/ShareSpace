import io.javalin.http.Context;
import jakarta.servlet.http.HttpSession;
import java.sql.SQLException;

/**
 * Login sessions. Only the account ID is kept in the session, and the account is
 * re-read from the database on every request. The browser never tells the API
 * who it is acting as.
 */
public final class Auth {
    private static final String USER_ID = "userId";
    private static final String ADMIN_ID = "adminId"; // kept apart from students and owners

    private Auth() {
    }

    public static void signIn(Context ctx, User user) {
        signOut(ctx);
        ctx.req().getSession(true).setAttribute(USER_ID, user.getUserId());
    }

    public static void signInAdmin(Context ctx, Admin admin) {
        signOut(ctx);
        ctx.req().getSession(true).setAttribute(ADMIN_ID, admin.getUserId());
    }

    public static void signOut(Context ctx) {
        HttpSession session = ctx.req().getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public static User requireUser(Context ctx) throws SQLException {
        String userId = sessionValue(ctx, USER_ID);
        User user = userId == null ? null : User.findById(userId);
        if (user == null || !user.isActive()) {
            if (userId != null) {
                signOut(ctx); // the account is gone or no longer active
            }
            throw new ApiException(401, "Please log in to continue.");
        }
        return user;
    }

    public static Student requireStudent(Context ctx) throws SQLException {
        if (requireUser(ctx) instanceof Student student) {
            return student;
        }
        throw new ApiException(403, "Only students can do this.");
    }

    public static Owner requireOwner(Context ctx) throws SQLException {
        if (requireUser(ctx) instanceof Owner owner) {
            return owner;
        }
        throw new ApiException(403, "Only resource owners can do this.");
    }

    /** The signed-in admin, or null. */
    public static Admin currentAdmin(Context ctx) throws SQLException {
        String adminId = sessionValue(ctx, ADMIN_ID);
        return adminId == null ? null : Admin.findById(adminId);
    }

    /** 401 when nobody is logged in, 403 for students and owners. */
    public static Admin requireAdmin(Context ctx) throws SQLException {
        Admin admin = currentAdmin(ctx);
        if (admin != null) {
            return admin;
        }
        requireUser(ctx);
        throw new ApiException(403, "Only the administrator can do this.");
    }

    private static String sessionValue(Context ctx, String key) {
        HttpSession session = ctx.req().getSession(false);
        return session == null ? null : (String) session.getAttribute(key);
    }
}
