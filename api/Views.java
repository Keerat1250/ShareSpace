import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The JSON shapes sent to the browser.
 * Backend objects are copied into these records so that fields such as the
 * encoded password can never be sent by accident.
 */
public final class Views {
    private Views() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Profile(String userId, String name, String email, String phone, String role,
                          String status, String department, String rollNumber, Integer borrowLimit,
                          Integer activeBookingsCount, Integer totalResourcesListed,
                          String registeredAt) {
    }

    public record ResourceView(String resourceId, String name, String category, String description,
                               String ownerId, String ownerName, int totalQuantity,
                               int availableQuantity, String location, double pricePerDay) {
    }

    public record BookingView(String bookingId, String studentId, String studentName,
                              String resourceId, String resourceName, String ownerId,
                              String ownerName, String startDate, String endDate, int durationDays,
                              int quantity, double bookingAmount, String purpose, String status,
                              String paymentStatus, String createdAt) {
    }

    public record TransactionView(String transactionId, String bookingId, double amount,
                                  String paymentMethod, String paymentStatus, String recordedBy,
                                  String createdAt) {
    }

    public record NotificationView(int id, String bookingId, String type, String message,
                                   boolean read, String createdAt) {
    }

    /** unread counts all unread notifications, not only the ones in items. */
    public record NotificationList(int unread, List<NotificationView> items) {
    }

    /** student holds the contact details of the borrower. */
    public record OverdueView(BookingView booking, long daysOverdue, Profile student) {
    }

    /** Matches the text line built by Booking.queryTransactions. */
    private static final Pattern TRANSACTION_LINE = Pattern.compile(
            "^(\\S+) \\| Booking: (\\S+) \\| Amount: \\D*(\\d+(?:[.,]\\d+)?) \\| Method: (\\S+) "
            + "\\| Status: (\\S+) \\| Recorded By: (\\S+) \\| Time: (\\S+) (\\d{2}:\\d{2}:\\d{2}).*$");

    public static BookingView booking(Booking b) {
        return new BookingView(b.getBookingId(), b.getStudentId(), b.getStudentName(),
                b.getResourceId(), b.getResourceName(), b.getOwnerId(), b.getOwnerName(),
                b.getStartDate().toString(), b.getEndDate().toString(), b.getDurationDays(),
                b.getQuantity(), b.getBookingAmount(), b.getPurpose(), b.getStatus().name(),
                b.getPaymentStatus().name(), b.getCreatedAt().toString());
    }

    public static List<BookingView> bookings(List<Booking> list) {
        return list.stream().map(Views::booking).toList();
    }

    /** The backend returns payments as formatted text, so split it back into fields. */
    public static TransactionView transaction(String line) {
        Matcher m = TRANSACTION_LINE.matcher(line);
        if (!m.matches()) {
            throw new IllegalStateException("Unexpected transaction format: " + line);
        }
        return new TransactionView(m.group(1), m.group(2),
                Double.parseDouble(m.group(3).replace(',', '.')),
                m.group(4), m.group(5), m.group(6), m.group(7) + "T" + m.group(8));
    }

    public static Profile profile(User user) {
        String rollNumber = null;
        Integer borrowLimit = null;
        Integer activeBookings = null;
        Integer resourcesListed = null;

        if (user instanceof Student student) {
            rollNumber = student.getRollNumber();
            borrowLimit = student.getBorrowLimit();
            activeBookings = student.getActiveBookingsCount();
        } else if (user instanceof Owner owner) {
            resourcesListed = owner.getTotalResourcesListed();
        }

        return new Profile(user.getUserId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getRole().name(), user.getStatus(), user.getDepartment(),
                rollNumber, borrowLimit, activeBookings, resourcesListed,
                user.getCreatedAt().toString());
    }

    public static Profile adminProfile(Admin admin) {
        return new Profile(admin.getUserId(), admin.getName(), admin.getEmail(), null, "ADMIN",
                "ACTIVE", null, null, null, null, null, null);
    }

    public static NotificationList notifications(int unread, List<Notification> list) {
        return new NotificationList(unread, list.stream()
                .map(n -> new NotificationView(n.id(), n.bookingId(), n.type().name(), n.message(),
                        n.read(), n.createdAt().toString()))
                .toList());
    }

    public static ResourceView resource(Resource r) {
        return new ResourceView(r.getResourceId(), r.getName(), r.getCategory().name(),
                r.getDescription(), r.getOwnerId(), r.getOwnerName(), r.getTotalQuantity(),
                r.getAvailableQuantity(), r.getLocation(), r.getPricePerDay());
    }

    public static List<ResourceView> resources(List<Resource> list) {
        return list.stream().map(Views::resource).toList();
    }
}
