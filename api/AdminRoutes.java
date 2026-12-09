import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Read-only views of users and bookings for the admin. Nothing here changes data. */
public final class AdminRoutes {
    private AdminRoutes() {
    }

    public static void users(Context ctx) throws SQLException {
        Auth.requireAdmin(ctx);
        ctx.json(User.findAll().stream().map(Views::profile).toList());
    }

    public static void bookings(Context ctx) throws SQLException {
        Auth.requireAdmin(ctx);
        ctx.json(Views.bookings(Booking.findAll()));
    }

    public static void overdue(Context ctx) throws SQLException {
        Auth.requireAdmin(ctx);
        LocalDate today = LocalDate.now();
        List<Views.OverdueView> rows = new ArrayList<>();
        for (Booking booking : Admin.findOverdueBookings(today)) {
            rows.add(new Views.OverdueView(Views.booking(booking), Admin.daysOverdue(booking, today),
                    Views.profile(findOr404(booking.getStudentId()))));
        }
        ctx.json(rows);
    }

    /** findById only returns students and owners. */
    private static User findOr404(String userId) throws SQLException {
        User user = User.findById(userId);
        if (user == null) {
            throw new ApiException(404, "User not found.");
        }
        return user;
    }
}
