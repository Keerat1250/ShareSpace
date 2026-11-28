import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Booking entity, JDBC booking lifecycle operations, ACID approval/return transactions,
 * and offline CASH payment transaction management.
 */
public class Booking implements Comparable<Booking> {
    public static final int MAX_BOOKING_DAYS = 7;

    public enum Status {
        PENDING, APPROVED, REJECTED, CANCELLED, RETURNED
    }

    public enum PaymentStatus {
        UNPAID, PAID
    }

    private String bookingId;
    private String studentId;
    private String studentName;
    private String resourceId;
    private String resourceName;
    private String ownerId;
    private String ownerName;
    private LocalDate startDate;
    private LocalDate endDate;
    private int durationDays;
    private int quantity;
    private int reservedQuantity;
    private double bookingAmount;
    private String purpose;
    private Status status;
    private PaymentStatus paymentStatus;
    private LocalDateTime createdAt;

    public Booking(String bookingId, String studentId, String studentName,
                   String resourceId, String resourceName, String ownerId, String ownerName,
                   LocalDate startDate, int durationDays, double bookingAmount, String purpose) {
        this(bookingId, studentId, studentName, resourceId, resourceName, ownerId, ownerName,
                startDate, durationDays, 1, bookingAmount, purpose);
    }

    public Booking(String bookingId, String studentId, String studentName,
                   String resourceId, String resourceName, String ownerId, String ownerName,
                   LocalDate startDate, int durationDays, int quantity, double bookingAmount, String purpose) {
        this.bookingId = bookingId;
        this.studentId = studentId;
        this.studentName = studentName;
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.startDate = startDate != null ? startDate : LocalDate.now();
        this.durationDays = Math.max(1, durationDays);
        this.endDate = this.startDate.plusDays(this.durationDays);
        this.quantity = Math.max(1, quantity);
        this.reservedQuantity = this.quantity;
        this.bookingAmount = Math.max(0.0, bookingAmount);
        this.purpose = purpose != null ? purpose.trim() : "";
        this.status = Status.PENDING;
        this.paymentStatus = PaymentStatus.UNPAID;
        this.createdAt = LocalDateTime.now();
    }

    public String getBookingId() { return bookingId; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getResourceId() { return resourceId; }
    public String getResourceName() { return resourceName; }
    public String getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getDurationDays() { return durationDays; }
    public int getQuantity() { return quantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public double getBookingAmount() { return bookingAmount; }
    public String getPurpose() { return purpose; }
    public Status getStatus() { return status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setReservedQuantity(int reservedQuantity) { this.reservedQuantity = Math.max(0, reservedQuantity); }
    public void setStatus(Status status) { this.status = status; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public int compareTo(Booking other) {
        if (this.createdAt == null || other.createdAt == null) return 0;
        return other.createdAt.compareTo(this.createdAt);
    }

    public String buildReceipt() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append("--------------------------------------------------\n");
        sb.append("BOOKING RECEIPT: ").append(bookingId).append("\n");
        sb.append("Status        : ").append(status).append("\n");
        sb.append("Payment Status: ").append(paymentStatus).append("\n");
        sb.append("Booking Amount: ").append(String.format("₹%.2f", bookingAmount)).append("\n");
        sb.append("Student       : ").append(studentName).append(" (").append(studentId).append(")\n");
        sb.append("Resource      : ").append(resourceName).append(" (").append(resourceId).append(")\n");
        sb.append("Owner         : ").append(ownerName).append(" (").append(ownerId).append(")\n");
        sb.append("Dates         : ").append(startDate).append(" to ").append(endDate)
          .append(" (").append(durationDays).append(" days)\n");
        sb.append("Quantity      : ").append(quantity).append("\n");
        sb.append("Purpose       : ").append(purpose).append("\n");
        sb.append("Requested At  : ").append(createdAt != null ? createdAt.format(fmt) : "").append("\n");
        sb.append("--------------------------------------------------");
        return sb.toString();
    }

    // --- Database Operations ---

    private static final String BASE_SELECT =
            "SELECT b.*, s.name AS student_name, r.name AS resource_name, o.name AS owner_name " +
            "FROM bookings b " +
            "JOIN users s ON b.student_id = s.user_id " +
            "JOIN resources r ON b.resource_id = r.resource_id " +
            "JOIN users o ON b.owner_id = o.user_id ";

    public static Booking createRequest(Student student, Resource resource,
                                        LocalDate startDate, int durationDays, String purpose)
            throws BookingException {
        return createRequest(student, resource, startDate, durationDays, 1, purpose);
    }

    /**
     * Creates a PENDING booking request and atomically reserves the requested quantity
     * inside a JDBC transaction so concurrent requests cannot overbook available stock.
     */
    public static Booking createRequest(Student student, Resource resource,
                                        LocalDate startDate, int durationDays,
                                        int requestedQuantity, String purpose)
            throws BookingException {
        if (student == null || resource == null) {
            throw new BookingException("Invalid student or resource.");
        }
        if (requestedQuantity <= 0) {
            throw new BookingException("Requested quantity must be greater than zero.");
        }
        if (startDate != null && startDate.isBefore(LocalDate.now())) {
            throw new BookingException("Start date cannot be in the past.");
        }
        if (durationDays <= 0 || durationDays > MAX_BOOKING_DAYS) {
            throw new BookingException("Duration must be between 1 and " + MAX_BOOKING_DAYS + " days.");
        }
        if (!resource.isEligible(student)) {
            throw new BookingException("You are not eligible to borrow this resource (check limit or status).");
        }

        // Lock order across all booking transactions: bookings -> resources -> users
        String duplicateSql = "SELECT 1 FROM bookings WHERE student_id = ? AND resource_id = ? AND status = 'PENDING' LIMIT 1";
        String resourceOwnerSql = "SELECT r.name AS resource_name, r.owner_id, r.price_per_day, r.available_quantity, " +
                "u.name AS owner_name, u.role AS owner_role, u.status AS owner_status " +
                "FROM resources r LEFT JOIN users u ON r.owner_id = u.user_id WHERE r.resource_id = ? FOR UPDATE";
        String reserveSql = "UPDATE resources SET available_quantity = available_quantity - ? " +
                "WHERE resource_id = ? AND available_quantity >= ?";
        String insertSql = "INSERT INTO bookings (booking_id, student_id, resource_id, owner_id, " +
                "start_date, end_date, duration_days, quantity, reserved_quantity, booking_amount, purpose, status, payment_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 'UNPAID')";
        String verifySql = "SELECT 1 FROM bookings WHERE booking_id = ?";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String newId = generateNextId(conn);

            try (PreparedStatement psDup = conn.prepareStatement(duplicateSql)) {
                psDup.setString(1, student.getUserId());
                psDup.setString(2, resource.getResourceId());
                try (ResultSet rs = psDup.executeQuery()) {
                    if (rs.next()) {
                        throw new BookingException("You already have a PENDING request for this resource.");
                    }
                }
            }

            String dbResourceName;
            String dbOwnerId;
            String dbOwnerName;
            double dbPricePerDay;

            try (PreparedStatement psRes = conn.prepareStatement(resourceOwnerSql)) {
                psRes.setString(1, resource.getResourceId());
                try (ResultSet rs = psRes.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Resource not found: " + resource.getResourceId());
                    }
                    int availableQty = rs.getInt("available_quantity");
                    if (availableQty < requestedQuantity) {
                        throw new BookingException("Sorry, this resource is no longer available in the requested quantity.");
                    }
                    dbResourceName = rs.getString("resource_name");
                    dbOwnerId = rs.getString("owner_id");
                    dbPricePerDay = rs.getDouble("price_per_day");
                    String ownerRole = rs.getString("owner_role");
                    String ownerStatus = rs.getString("owner_status");
                    if (ownerRole == null || !"OWNER".equalsIgnoreCase(ownerRole)) {
                        throw new BookingException("Cannot create booking: resource owner (" + dbOwnerId + ") does not have a valid OWNER account.");
                    }
                    if (!"ACTIVE".equalsIgnoreCase(ownerStatus)) {
                        throw new BookingException("Cannot create booking: resource owner (" + dbOwnerId + ") is not active.");
                    }
                    dbOwnerName = rs.getString("owner_name");
                }
            }

            try (PreparedStatement psReserve = conn.prepareStatement(reserveSql)) {
                psReserve.setInt(1, requestedQuantity);
                psReserve.setString(2, resource.getResourceId());
                psReserve.setInt(3, requestedQuantity);
                if (psReserve.executeUpdate() != 1) {
                    throw new BookingException("Sorry, this resource is no longer available in the requested quantity.");
                }
            }

            double calculatedAmount = Math.round(dbPricePerDay * durationDays * requestedQuantity * 100.0) / 100.0;
            Booking booking = new Booking(newId, student.getUserId(), student.getName(),
                    resource.getResourceId(), dbResourceName, dbOwnerId, dbOwnerName,
                    startDate, durationDays, requestedQuantity, calculatedAmount, purpose);

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, booking.getBookingId());
                ps.setString(2, booking.getStudentId());
                ps.setString(3, booking.getResourceId());
                ps.setString(4, booking.getOwnerId());
                ps.setDate(5, Date.valueOf(booking.getStartDate()));
                ps.setDate(6, Date.valueOf(booking.getEndDate()));
                ps.setInt(7, booking.getDurationDays());
                ps.setInt(8, booking.getQuantity());
                ps.setInt(9, booking.getReservedQuantity());
                ps.setDouble(10, booking.getBookingAmount());
                ps.setString(11, booking.getPurpose());
                if (ps.executeUpdate() != 1) {
                    throw new BookingException("Database failed to insert booking record.");
                }
            }

            conn.commit();
            committed = true;

            // Verify persisted booking exists in MySQL before reporting success
            try (PreparedStatement psVerify = conn.prepareStatement(verifySql)) {
                psVerify.setString(1, booking.getBookingId());
                try (ResultSet rs = psVerify.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking commit verification failed for ID: " + booking.getBookingId());
                    }
                }
            }
            return booking;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error creating booking: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
    }

    /**
     * Approves a PENDING booking inside a JDBC transaction.
     * Quantity was already reserved when the booking request was created, so approval
     * only transitions status to APPROVED without modifying available_quantity again.
     * Payment status remains UNPAID until offline CASH payment is recorded separately.
     */
    public static void approveBooking(String bookingId, String ownerId) throws BookingException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking ID cannot be empty.");
        }
        if (ownerId == null || ownerId.trim().isEmpty()) {
            throw new BookingException("Owner ID is required.");
        }

        String cleanBookingId = bookingId.trim();
        String cleanOwnerId = ownerId.trim();

        String selectBkgSql = "SELECT b.resource_id, b.student_id, b.owner_id AS booking_owner_id, " +
                "b.status, b.quantity, b.reserved_quantity, r.owner_id AS resource_owner_id " +
                "FROM bookings b JOIN resources r ON b.resource_id = r.resource_id " +
                "WHERE b.booking_id = ? FOR UPDATE";
        String reserveMissingSql = "UPDATE resources SET available_quantity = available_quantity - ? " +
                "WHERE resource_id = ? AND available_quantity >= ?";
        String selectStuSql = "SELECT status, active_bookings_count, borrow_limit FROM users WHERE user_id = ? FOR UPDATE";
        String updBkgSql = "UPDATE bookings SET status = 'APPROVED', reserved_quantity = ? " +
                "WHERE booking_id = ? AND status = 'PENDING'";
        String incStuSql = "UPDATE users SET active_bookings_count = COALESCE(active_bookings_count, 0) + 1 WHERE user_id = ?";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            String studentId;
            int requestedQty;
            int reservedQty;

            try (PreparedStatement ps = conn.prepareStatement(selectBkgSql)) {
                ps.setString(1, cleanBookingId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found: " + cleanBookingId);
                    }
                    String bookingOwnerId = rs.getString("booking_owner_id");
                    String resourceOwnerId = rs.getString("resource_owner_id");
                    if (!cleanOwnerId.equalsIgnoreCase(bookingOwnerId) || !cleanOwnerId.equalsIgnoreCase(resourceOwnerId)) {
                        throw new BookingException("Booking " + cleanBookingId + " belongs to owner "
                                + resourceOwnerId + ", not your account (" + cleanOwnerId + ").");
                    }
                    String status = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(status)) {
                        throw new BookingException("Only PENDING bookings can be approved (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                    studentId = rs.getString("student_id");
                    requestedQty = Math.max(1, rs.getInt("quantity"));
                    reservedQty = Math.max(0, rs.getInt("reserved_quantity"));
                }
            }

            // If this is a legacy pre-migration PENDING booking that did not reserve at request time,
            // reserve the missing units safely; normal bookings already have reservedQty == requestedQty.
            int missingQty = requestedQty - reservedQty;
            if (missingQty > 0) {
                try (PreparedStatement psRes = conn.prepareStatement(reserveMissingSql)) {
                    psRes.setInt(1, missingQty);
                    psRes.setString(2, resourceId);
                    psRes.setInt(3, missingQty);
                    if (psRes.executeUpdate() != 1) {
                        throw new BookingException("Sorry, this resource is no longer available in the requested quantity.");
                    }
                }
            }

            try (PreparedStatement psStu = conn.prepareStatement(selectStuSql)) {
                psStu.setString(1, studentId);
                try (ResultSet rs = psStu.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Student account not found.");
                    }
                    if (!"ACTIVE".equalsIgnoreCase(rs.getString("status"))) {
                        throw new BookingException("Student account is not active.");
                    }
                    int active = rs.getObject("active_bookings_count") != null ? rs.getInt("active_bookings_count") : 0;
                    int limit = rs.getObject("borrow_limit") != null ? rs.getInt("borrow_limit") : 3;
                    if (active >= limit) {
                        throw new BookingException("Student reached borrow limit (" + active + "/" + limit + ").");
                    }
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updBkgSql)) {
                psUpd.setInt(1, requestedQty);
                psUpd.setString(2, cleanBookingId);
                if (psUpd.executeUpdate() != 1) {
                    throw new BookingException("Only PENDING bookings can be approved.");
                }
            }

            try (PreparedStatement psInc = conn.prepareStatement(incStuSql)) {
                psInc.setString(1, studentId);
                psInc.executeUpdate();
            }

            conn.commit();
            committed = true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error approving booking: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
    }

    /**
     * Rejects a PENDING booking inside a JDBC transaction and releases any reserved quantity once.
     */
    public static void rejectBooking(String bookingId, String ownerId) throws BookingException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking ID cannot be empty.");
        }
        if (ownerId == null || ownerId.trim().isEmpty()) {
            throw new BookingException("Owner ID is required.");
        }

        String cleanBookingId = bookingId.trim();
        String cleanOwnerId = ownerId.trim();

        String selectSql = "SELECT resource_id, owner_id, status, reserved_quantity FROM bookings WHERE booking_id = ? FOR UPDATE";
        String updateSql = "UPDATE bookings SET status = 'REJECTED', reserved_quantity = 0 " +
                "WHERE booking_id = ? AND owner_id = ? AND status = 'PENDING'";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            int reservedQty;

            try (PreparedStatement psSel = conn.prepareStatement(selectSql)) {
                psSel.setString(1, cleanBookingId);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found: " + cleanBookingId);
                    }
                    String actualOwnerId = rs.getString("owner_id");
                    if (!cleanOwnerId.equalsIgnoreCase(actualOwnerId)) {
                        throw new BookingException("Booking " + cleanBookingId + " belongs to owner "
                                + actualOwnerId + ", not your account (" + cleanOwnerId + ").");
                    }
                    String status = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(status)) {
                        throw new BookingException("Only PENDING bookings can be rejected (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                    reservedQty = Math.max(0, rs.getInt("reserved_quantity"));
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updateSql)) {
                psUpd.setString(1, cleanBookingId);
                psUpd.setString(2, cleanOwnerId);
                if (psUpd.executeUpdate() != 1) {
                    throw new BookingException("Only PENDING bookings can be rejected.");
                }
            }

            restoreReservedQuantity(conn, resourceId, reservedQty);

            conn.commit();
            committed = true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error rejecting booking: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
    }

    /**
     * Cancels a student's PENDING booking inside a JDBC transaction and releases any reserved quantity once.
     */
    public static void cancelBooking(String bookingId, String studentId) throws BookingException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking ID cannot be empty.");
        }
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new BookingException("Student ID is required.");
        }

        String cleanBookingId = bookingId.trim();
        String cleanStudentId = studentId.trim();

        String selectSql = "SELECT resource_id, student_id, status, reserved_quantity FROM bookings WHERE booking_id = ? FOR UPDATE";
        String updateSql = "UPDATE bookings SET status = 'CANCELLED', reserved_quantity = 0 " +
                "WHERE booking_id = ? AND student_id = ? AND status = 'PENDING'";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            int reservedQty;

            try (PreparedStatement psSel = conn.prepareStatement(selectSql)) {
                psSel.setString(1, cleanBookingId);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Only your own PENDING bookings can be cancelled.");
                    }
                    String actualStudentId = rs.getString("student_id");
                    String status = rs.getString("status");
                    if (!cleanStudentId.equalsIgnoreCase(actualStudentId) || !"PENDING".equalsIgnoreCase(status)) {
                        throw new BookingException("Only your own PENDING bookings can be cancelled.");
                    }
                    resourceId = rs.getString("resource_id");
                    reservedQty = Math.max(0, rs.getInt("reserved_quantity"));
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updateSql)) {
                psUpd.setString(1, cleanBookingId);
                psUpd.setString(2, cleanStudentId);
                if (psUpd.executeUpdate() != 1) {
                    throw new BookingException("Only your own PENDING bookings can be cancelled.");
                }
            }

            restoreReservedQuantity(conn, resourceId, reservedQty);

            conn.commit();
            committed = true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error cancelling booking: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
    }

    /**
     * Returns a borrowed resource using a JDBC transaction: marks RETURNED,
     * restores reserved resource availability once, and decrements student active bookings count.
     */
    public static void returnBooking(String bookingId, String studentId) throws BookingException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking ID cannot be empty.");
        }
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new BookingException("Student ID is required.");
        }

        String cleanBookingId = bookingId.trim();
        String cleanStudentId = studentId.trim();

        String selectSql = "SELECT resource_id, status, reserved_quantity FROM bookings WHERE booking_id = ? AND student_id = ? FOR UPDATE";
        String updBkgSql = "UPDATE bookings SET status = 'RETURNED', reserved_quantity = 0 " +
                "WHERE booking_id = ? AND student_id = ? AND status = 'APPROVED'";
        String decStuSql = "UPDATE users SET active_bookings_count = GREATEST(0, COALESCE(active_bookings_count, 0) - 1) WHERE user_id = ?";

        Connection conn = null;
        boolean committed = false;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            int reservedQty;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setString(1, cleanBookingId);
                ps.setString(2, cleanStudentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found or does not belong to you.");
                    }
                    String status = rs.getString("status");
                    if (!"APPROVED".equalsIgnoreCase(status)) {
                        throw new BookingException("Only APPROVED bookings can be returned (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                    reservedQty = Math.max(0, rs.getInt("reserved_quantity"));
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updBkgSql)) {
                psUpd.setString(1, cleanBookingId);
                psUpd.setString(2, cleanStudentId);
                if (psUpd.executeUpdate() != 1) {
                    throw new BookingException("Only APPROVED bookings can be returned.");
                }
            }

            restoreReservedQuantity(conn, resourceId, reservedQty);

            try (PreparedStatement psDec = conn.prepareStatement(decStuSql)) {
                psDec.setString(1, cleanStudentId);
                psDec.executeUpdate();
            }

            conn.commit();
            committed = true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error returning resource: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
    }

    private static void restoreReservedQuantity(Connection conn, String resourceId, int reservedQty)
            throws SQLException, BookingException {
        if (reservedQty <= 0) {
            return;
        }
        String incResSql = "UPDATE resources SET available_quantity = available_quantity + ? " +
                "WHERE resource_id = ? AND available_quantity + ? <= total_quantity";
        try (PreparedStatement psInc = conn.prepareStatement(incResSql)) {
            psInc.setInt(1, reservedQty);
            psInc.setString(2, resourceId);
            psInc.setInt(3, reservedQty);
            if (psInc.executeUpdate() != 1) {
                throw new BookingException("Failed to restore resource quantity (would exceed total quantity).");
            }
        }
    }

    /**
     * Records an offline CASH payment for an APPROVED, UNPAID booking inside a JDBC transaction.
     * Allowed only for the resource's OWNER or an ADMIN.
     */
    public static String recordCashPayment(String bookingId, String recorderId, double amount)
            throws BookingException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking ID cannot be empty.");
        }
        if (recorderId == null || recorderId.trim().isEmpty()) {
            throw new BookingException("Recorder user ID is required.");
        }
        if (amount < 0) {
            throw new BookingException("Payment amount cannot be negative.");
        }

        String cleanBookingId = bookingId.trim();
        String cleanRecorderId = recorderId.trim();

        String selectRecSql = "SELECT role, status FROM users WHERE user_id = ?";
        String selectBkgSql = "SELECT owner_id, status, payment_status, booking_amount FROM bookings WHERE booking_id = ? FOR UPDATE";
        String dupTxnSql = "SELECT 1 FROM transactions WHERE booking_id = ? FOR UPDATE";
        String insertTxnSql = "INSERT INTO transactions (transaction_id, booking_id, amount, payment_method, payment_status, recorded_by) " +
                "VALUES (?, ?, ?, 'CASH', 'PAID', ?)";
        String updBkgPaySql = "UPDATE bookings SET payment_status = 'PAID' WHERE booking_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String recorderRole;
            try (PreparedStatement psRec = conn.prepareStatement(selectRecSql)) {
                psRec.setString(1, cleanRecorderId);
                try (ResultSet rs = psRec.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Recorder account not found: " + cleanRecorderId);
                    }
                    if (!"ACTIVE".equalsIgnoreCase(rs.getString("status"))) {
                        throw new BookingException("Recorder account is not active.");
                    }
                    recorderRole = rs.getString("role");
                    if (!"OWNER".equalsIgnoreCase(recorderRole) && !"ADMIN".equalsIgnoreCase(recorderRole)) {
                        throw new BookingException("Only an Owner or Admin can record cash payments.");
                    }
                }
            }

            double expectedAmount;
            try (PreparedStatement psBkg = conn.prepareStatement(selectBkgSql)) {
                psBkg.setString(1, cleanBookingId);
                try (ResultSet rs = psBkg.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found: " + cleanBookingId);
                    }
                    String bookingOwnerId = rs.getString("owner_id");
                    if ("OWNER".equalsIgnoreCase(recorderRole) && !cleanRecorderId.equalsIgnoreCase(bookingOwnerId)) {
                        throw new BookingException("Booking " + cleanBookingId + " belongs to owner " + bookingOwnerId + ", not your account (" + cleanRecorderId + ").");
                    }
                    String status = rs.getString("status");
                    if (!"APPROVED".equalsIgnoreCase(status)) {
                        throw new BookingException("Cash payment can only be recorded for APPROVED bookings (current: " + status + ").");
                    }
                    String payStatus = rs.getString("payment_status");
                    if ("PAID".equalsIgnoreCase(payStatus)) {
                        throw new BookingException("Booking " + cleanBookingId + " is already PAID.");
                    }
                    expectedAmount = rs.getDouble("booking_amount");
                }
            }

            try (PreparedStatement psDup = conn.prepareStatement(dupTxnSql)) {
                psDup.setString(1, cleanBookingId);
                try (ResultSet rs = psDup.executeQuery()) {
                    if (rs.next()) {
                        throw new BookingException("A payment transaction already exists for booking " + cleanBookingId + ".");
                    }
                }
            }

            if (Math.abs(amount - expectedAmount) > 0.01) {
                throw new BookingException(String.format(
                        "Payment amount ₹%.2f does not match booking amount ₹%.2f.", amount, expectedAmount));
            }

            String txnId = generateNextTransactionId(conn);
            try (PreparedStatement psIns = conn.prepareStatement(insertTxnSql)) {
                psIns.setString(1, txnId);
                psIns.setString(2, cleanBookingId);
                psIns.setDouble(3, expectedAmount);
                psIns.setString(4, cleanRecorderId);
                psIns.executeUpdate();
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updBkgPaySql)) {
                psUpd.setString(1, cleanBookingId);
                psUpd.executeUpdate();
            }

            conn.commit();
            return txnId;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            if (e.getErrorCode() == 1062) {
                throw new BookingException("Duplicate payment prevented for booking " + cleanBookingId + ".", e);
            }
            throw new BookingException("Database error recording cash payment: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeConnection(conn);
        }
    }

    public static Booking findById(String bookingId) throws SQLException {
        if (bookingId == null) return null;
        String sql = BASE_SELECT + "WHERE b.booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public static List<Booking> findByStudent(String studentId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE b.student_id = ? ORDER BY b.created_at DESC", studentId.trim());
    }

    public static List<Booking> findByOwner(String ownerId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE b.owner_id = ? ORDER BY b.created_at DESC", ownerId.trim());
    }

    public static List<Booking> findPendingByOwner(String ownerId) throws SQLException {
        return queryList(BASE_SELECT + "WHERE b.owner_id = ? AND b.status = 'PENDING' ORDER BY b.created_at ASC", ownerId.trim());
    }

    public static List<Booking> findAll() throws SQLException {
        return queryList(BASE_SELECT + "ORDER BY b.created_at DESC", null);
    }

    public static boolean hasActiveBookingsForResource(String resourceId) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE resource_id = ? AND status IN ('PENDING', 'APPROVED') LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resourceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static boolean hasAnyBookingsForResource(String resourceId) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE resource_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resourceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static List<String> getTransactionsByStudent(String studentId) throws SQLException {
        String sql = "SELECT t.transaction_id, t.booking_id, t.amount, t.payment_method, t.payment_status, " +
                "t.recorded_by, t.created_at " +
                "FROM transactions t JOIN bookings b ON t.booking_id = b.booking_id " +
                "WHERE b.student_id = ? ORDER BY t.created_at DESC";
        return queryTransactions(sql, studentId.trim());
    }

    public static List<String> getTransactionsByOwner(String ownerId) throws SQLException {
        String sql = "SELECT t.transaction_id, t.booking_id, t.amount, t.payment_method, t.payment_status, " +
                "t.recorded_by, t.created_at " +
                "FROM transactions t JOIN bookings b ON t.booking_id = b.booking_id " +
                "WHERE b.owner_id = ? ORDER BY t.created_at DESC";
        return queryTransactions(sql, ownerId.trim());
    }

    public static List<String> getAllTransactions() throws SQLException {
        String sql = "SELECT transaction_id, booking_id, amount, payment_method, payment_status, " +
                "recorded_by, created_at FROM transactions ORDER BY created_at DESC";
        return queryTransactions(sql, null);
    }

    private static List<String> queryTransactions(String sql, String param) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(String.format("%s | Booking: %s | Amount: ₹%.2f | Method: %s | Status: %s | Recorded By: %s | Time: %s",
                            rs.getString("transaction_id"),
                            rs.getString("booking_id"),
                            rs.getDouble("amount"),
                            rs.getString("payment_method"),
                            rs.getString("payment_status"),
                            rs.getString("recorded_by"),
                            rs.getTimestamp("created_at")));
                }
            }
        }
        return rows;
    }

    private static List<Booking> queryList(String sql, String param) throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private static String generateNextId(Connection conn) throws SQLException {
        int max = 1000;
        try (PreparedStatement ps = conn.prepareStatement("SELECT booking_id FROM bookings FOR UPDATE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String bid = rs.getString("booking_id");
                if (bid != null) {
                    String digits = bid.replaceAll("\\D", "");
                    if (!digits.isEmpty()) {
                        int num = Integer.parseInt(digits);
                        if (num > max) max = num;
                    }
                }
            }
        }
        return "BKG-" + (max + 1);
    }

    private static String generateNextTransactionId(Connection conn) throws SQLException {
        int max = 5000;
        try (PreparedStatement ps = conn.prepareStatement("SELECT transaction_id FROM transactions FOR UPDATE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String tid = rs.getString("transaction_id");
                if (tid != null) {
                    String digits = tid.replaceAll("\\D", "");
                    if (!digits.isEmpty()) {
                        int num = Integer.parseInt(digits);
                        if (num > max) max = num;
                    }
                }
            }
        }
        return "TXN-" + (max + 1);
    }

    private static Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking(
                rs.getString("booking_id"),
                rs.getString("student_id"),
                rs.getString("student_name"),
                rs.getString("resource_id"),
                rs.getString("resource_name"),
                rs.getString("owner_id"),
                rs.getString("owner_name"),
                rs.getDate("start_date").toLocalDate(),
                rs.getInt("duration_days"),
                Math.max(1, rs.getInt("quantity")),
                rs.getDouble("booking_amount"),
                rs.getString("purpose")
        );
        b.setEndDate(rs.getDate("end_date").toLocalDate());
        b.setReservedQuantity(rs.getInt("reserved_quantity"));
        b.setStatus(Status.valueOf(rs.getString("status")));
        b.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) b.setCreatedAt(createdTs.toLocalDateTime());
        return b;
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }

    private static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {}
        }
    }
}
