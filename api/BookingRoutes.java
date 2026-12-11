import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Booking requests, approvals, returns and cash payments. */
public final class BookingRoutes {
    private BookingRoutes() {
    }

    // ----- Student actions -----

    public static void create(Context ctx) throws SQLException, BookingException {
        Student student = Auth.requireStudent(ctx); // freshly read from the database
        Input in = Input.of(ctx);
        Resource resource = ResourceRoutes.findOr404(in.text("resourceId", "Resource", 50));

        Booking booking = Booking.createRequest(
                student,
                resource,
                parseDate(in.text("startDate", "Start date", 10)),
                in.wholeNumber("durationDays", "Duration", 1, Booking.MAX_BOOKING_DAYS),
                in.wholeNumber("quantity", "Quantity", 1, 500),
                in.text("purpose", "Purpose", 1000));

        Booking saved = Booking.findById(booking.getBookingId());
        ctx.status(201).json(Views.booking(saved));
        PushService.notifyUser(saved.getOwnerId(), saved.getBookingId(), Notification.Type.REQUESTED,
                saved.getStudentName() + " requested " + saved.getResourceName() + ".");
    }

    public static void mine(Context ctx) throws SQLException {
        Student student = Auth.requireStudent(ctx);
        ctx.json(Views.bookings(Booking.findByStudent(student.getUserId())));
    }

    public static void cancel(Context ctx) throws SQLException, BookingException {
        Student student = Auth.requireStudent(ctx);
        Booking.cancelBooking(ctx.pathParam("id"), student.getUserId());
        sendBooking(ctx);
    }

    public static void returnItem(Context ctx) throws SQLException, BookingException {
        Student student = Auth.requireStudent(ctx);
        Booking.returnBooking(ctx.pathParam("id"), student.getUserId());
        sendBooking(ctx);
    }

    // ----- Owner actions -----

    public static void forOwner(Context ctx) throws SQLException {
        Owner owner = Auth.requireOwner(ctx);
        ctx.json(Views.bookings(Booking.findByOwner(owner.getUserId())));
    }

    public static void pendingForOwner(Context ctx) throws SQLException {
        Owner owner = Auth.requireOwner(ctx);
        ctx.json(Views.bookings(Booking.findPendingByOwner(owner.getUserId())));
    }

    public static void approve(Context ctx) throws SQLException, BookingException {
        Owner owner = Auth.requireOwner(ctx);
        Booking.approveBooking(ctx.pathParam("id"), owner.getUserId());
        Booking booking = sendBooking(ctx);
        PushService.notifyUser(booking.getStudentId(), booking.getBookingId(), Notification.Type.APPROVED,
                "Your request for " + booking.getResourceName() + " was approved.");
    }

    public static void reject(Context ctx) throws SQLException, BookingException {
        Owner owner = Auth.requireOwner(ctx);
        Booking.rejectBooking(ctx.pathParam("id"), owner.getUserId());
        Booking booking = sendBooking(ctx);
        PushService.notifyUser(booking.getStudentId(), booking.getBookingId(), Notification.Type.REJECTED,
                "Your request for " + booking.getResourceName() + " was rejected.");
    }

    public static void recordPayment(Context ctx) throws SQLException, BookingException {
        Owner owner = Auth.requireOwner(ctx);
        double amount = Input.of(ctx).amount("amount", "Amount", 500000);
        String transactionId = Booking.recordCashPayment(ctx.pathParam("id"), owner.getUserId(), amount);

        Views.TransactionView recorded = Booking.getTransactionsByOwner(owner.getUserId()).stream()
                .map(Views::transaction)
                .filter(t -> t.transactionId().equals(transactionId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Saved payment not found: " + transactionId));
        ctx.status(201).json(recorded);
    }

    /** The owner confirms the item is back. */
    public static void confirmReturn(Context ctx) throws SQLException, BookingException {
        Owner owner = Auth.requireOwner(ctx);
        Booking booking = Booking.findById(ctx.pathParam("id"));
        if (booking == null || !owner.getUserId().equalsIgnoreCase(booking.getOwnerId())) {
            throw new ApiException(404, "Booking not found or not yours.");
        }
        Booking.returnBooking(booking.getBookingId(), booking.getStudentId());
        sendBooking(ctx);
        PushService.notifyUser(booking.getStudentId(), booking.getBookingId(), Notification.Type.RETURNED,
                booking.getOwnerName() + " confirmed the return of " + booking.getResourceName() + ".");
    }

    // ----- Either role -----

    /** One booking, visible only to its student and its owner. */
    public static void get(Context ctx) throws SQLException {
        User user = Auth.requireUser(ctx);
        Booking booking = Booking.findById(ctx.pathParam("id"));
        if (booking == null
                || !(user.getUserId().equalsIgnoreCase(booking.getStudentId())
                || user.getUserId().equalsIgnoreCase(booking.getOwnerId()))) {
            throw new ApiException(404, "Booking not found.");
        }
        ctx.json(Views.booking(booking));
    }

    public static void transactions(Context ctx) throws SQLException {
        User user = Auth.requireUser(ctx);
        List<String> rows = user instanceof Student
                ? Booking.getTransactionsByStudent(user.getUserId())
                : Booking.getTransactionsByOwner(user.getUserId());
        ctx.json(rows.stream().map(Views::transaction).toList());
    }

    // ----- Helpers -----

    /** Replies with the booking as it is now, and returns it. */
    private static Booking sendBooking(Context ctx) throws SQLException {
        Booking booking = Booking.findById(ctx.pathParam("id"));
        ctx.json(Views.booking(booking));
        return booking;
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new ApiException(400, "Invalid date format. Use YYYY-MM-DD.");
        }
    }
}
