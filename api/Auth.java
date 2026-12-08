import io.javalin.http.Context;
import jakarta.servlet.http.HttpSession;
import java.sql.SQLException;

/**
 * Login sessions. Only the user ID is kept in the session, and the account is
 * re-read from the database on every request. The browser never tells the API
 * who it is acting as.
 */
public final class Auth {
    private static final String USER_ID = "userId";

    private Auth() {
    }

    public static void signIn(Context ctx, User user) {
        signOut(ctx);
        ctx.req().getSession(true).setAttribute(USER_ID, user.getUserId());
    }

    public static void signOut(Context ctx) {
        HttpSession session = ctx.req().getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public static User requireUser(Context ctx) throws SQLException {
        HttpSession session = ctx.req().getSession(false);
        String userId = session == null ? null : (String) session.getAttribute(USER_ID);
        User user = userId == null ? null : User.findById(userId);
        if (user == null || !user.isActive()) {
            signOut(ctx);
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
}
