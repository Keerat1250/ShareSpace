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
    private double bookingAmount;
    private String purpose;
    private Status status;
    private PaymentStatus paymentStatus;
    private LocalDateTime createdAt;

    public Booking(String bookingId, String studentId, String studentName,
                   String resourceId, String resourceName, String ownerId, String ownerName,
                   LocalDate startDate, int durationDays, double bookingAmount, String purpose) {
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
    public double getBookingAmount() { return bookingAmount; }
    public String getPurpose() { return purpose; }
    public Status getStatus() { return status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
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
        if (student == null || resource == null) {
            throw new BookingException("Invalid student or resource.");
        }
        if (startDate != null && startDate.isBefore(LocalDate.now())) {
            throw new BookingException("Start date cannot be in the past.");
        }
        if (durationDays <= 0 || durationDays > 30) {
            throw new BookingException("Duration must be between 1 and 30 days.");
        }
        if (!resource.isEligible(student)) {
            throw new BookingException("You are not eligible to borrow this resource (check limit or status).");
        }
        if (!resource.isAvailable()) {
            throw new BookingException("Resource is currently out of stock.");
        }

        String resourceOwnerSql = "SELECT r.name AS resource_name, r.owner_id, r.price_per_day, r.available_quantity, " +
                "u.name AS owner_name, u.role AS owner_role, u.status AS owner_status " +
                "FROM resources r LEFT JOIN users u ON r.owner_id = u.user_id WHERE r.resource_id = ?";
        String duplicateSql = "SELECT 1 FROM bookings WHERE student_id = ? AND resource_id = ? AND status = 'PENDING' LIMIT 1";
        String insertSql = "INSERT INTO bookings (booking_id, student_id, resource_id, owner_id, " +
                "start_date, end_date, duration_days, booking_amount, purpose, status, payment_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 'UNPAID')";
        String verifySql = "SELECT 1 FROM bookings WHERE booking_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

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
                    if (rs.getInt("available_quantity") <= 0) {
                        throw new BookingException("Resource is currently out of stock.");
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

            try (PreparedStatement psDup = conn.prepareStatement(duplicateSql)) {
                psDup.setString(1, student.getUserId());
                psDup.setString(2, resource.getResourceId());
                try (ResultSet rs = psDup.executeQuery()) {
                    if (rs.next()) {
                        throw new BookingException("You already have a PENDING request for this resource.");
                    }
                }
            }

            double calculatedAmount = Math.round(dbPricePerDay * durationDays * 100.0) / 100.0;
            String newId = generateNextId(conn);
            Booking booking = new Booking(newId, student.getUserId(), student.getName(),
                    resource.getResourceId(), dbResourceName, dbOwnerId, dbOwnerName,
                    startDate, durationDays, calculatedAmount, purpose);

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, booking.getBookingId());
                ps.setString(2, booking.getStudentId());
                ps.setString(3, booking.getResourceId());
                ps.setString(4, booking.getOwnerId());
                ps.setDate(5, Date.valueOf(booking.getStartDate()));
                ps.setDate(6, Date.valueOf(booking.getEndDate()));
                ps.setInt(7, booking.getDurationDays());
                ps.setDouble(8, booking.getBookingAmount());
                ps.setString(9, booking.getPurpose());
                if (ps.executeUpdate() != 1) {
                    throw new BookingException("Database failed to insert booking record.");
                }
            }

            conn.commit();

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
            closeConnection(conn);
        }
    }

    /**
     * Approves a PENDING booking inside a JDBC transaction.
     * Payment status remains UNPAID until offline CASH payment is recorded separately.
     */
    public static void approveBooking(String bookingId, String ownerId) throws BookingException {
        String selectBkgSql = "SELECT resource_id, student_id, status FROM bookings WHERE booking_id = ? AND owner_id = ? FOR UPDATE";
        String selectStuSql = "SELECT status, active_bookings_count, borrow_limit FROM users WHERE user_id = ? FOR UPDATE";
        String selectResSql = "SELECT available_quantity FROM resources WHERE resource_id = ? FOR UPDATE";
        String decResSql = "UPDATE resources SET available_quantity = available_quantity - 1 WHERE resource_id = ? AND available_quantity > 0";
        String updBkgSql = "UPDATE bookings SET status = 'APPROVED' WHERE booking_id = ?";
        String incStuSql = "UPDATE users SET active_bookings_count = COALESCE(active_bookings_count, 0) + 1 WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            String studentId;

            try (PreparedStatement ps = conn.prepareStatement(selectBkgSql)) {
                ps.setString(1, bookingId.trim());
                ps.setString(2, ownerId.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException(buildBookingOwnershipError(conn, bookingId.trim(), ownerId.trim()));
                    }
                    String status = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(status)) {
                        throw new BookingException("Only PENDING bookings can be approved (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                    studentId = rs.getString("student_id");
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

            try (PreparedStatement psRes = conn.prepareStatement(selectResSql)) {
                psRes.setString(1, resourceId);
                try (ResultSet rs = psRes.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Resource not found.");
                    }
                    if (rs.getInt("available_quantity") <= 0) {
                        throw new BookingException("Resource is out of stock.");
                    }
                }
            }

            try (PreparedStatement psDec = conn.prepareStatement(decResSql)) {
                psDec.setString(1, resourceId);
                if (psDec.executeUpdate() == 0) {
                    throw new BookingException("Failed to reserve resource unit.");
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updBkgSql)) {
                psUpd.setString(1, bookingId.trim());
                psUpd.executeUpdate();
            }

            try (PreparedStatement psInc = conn.prepareStatement(incStuSql)) {
                psInc.setString(1, studentId);
                psInc.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error approving booking: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeConnection(conn);
        }
    }

    public static void rejectBooking(String bookingId, String ownerId) throws BookingException {
        String sql = "UPDATE bookings SET status = 'REJECTED' WHERE booking_id = ? AND owner_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingId.trim());
            ps.setString(2, ownerId.trim());
            if (ps.executeUpdate() == 0) {
                throw new BookingException(buildBookingOwnershipError(conn, bookingId.trim(), ownerId.trim()));
            }
        } catch (SQLException e) {
            throw new BookingException("Database error rejecting booking: " + e.getMessage(), e);
        }
    }

    public static void cancelBooking(String bookingId, String studentId) throws BookingException {
        String sql = "UPDATE bookings SET status = 'CANCELLED' WHERE booking_id = ? AND student_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingId.trim());
            ps.setString(2, studentId.trim());
            if (ps.executeUpdate() == 0) {
                throw new BookingException("Only your own PENDING bookings can be cancelled.");
            }
        } catch (SQLException e) {
            throw new BookingException("Database error cancelling booking: " + e.getMessage(), e);
        }
    }

    /**
     * Returns a borrowed resource using a JDBC transaction: marks RETURNED,
     * restores resource availability, and decrements student active bookings count.
     */
    public static void returnBooking(String bookingId, String studentId) throws BookingException {
        String selectSql = "SELECT resource_id, status FROM bookings WHERE booking_id = ? AND student_id = ? FOR UPDATE";
        String incResSql = "UPDATE resources SET available_quantity = LEAST(total_quantity, available_quantity + 1) WHERE resource_id = ?";
        String updBkgSql = "UPDATE bookings SET status = 'RETURNED' WHERE booking_id = ?";
        String decStuSql = "UPDATE users SET active_bookings_count = GREATEST(0, COALESCE(active_bookings_count, 0) - 1) WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setString(1, bookingId.trim());
                ps.setString(2, studentId.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found or does not belong to you.");
                    }
                    String status = rs.getString("status");
                    if (!"APPROVED".equalsIgnoreCase(status)) {
                        throw new BookingException("Only APPROVED bookings can be returned (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                }
            }

            try (PreparedStatement psInc = conn.prepareStatement(incResSql)) {
                psInc.setString(1, resourceId);
                psInc.executeUpdate();
            }

            try (PreparedStatement psUpd = conn.prepareStatement(updBkgSql)) {
                psUpd.setString(1, bookingId.trim());
                psUpd.executeUpdate();
            }

            try (PreparedStatement psDec = conn.prepareStatement(decStuSql)) {
                psDec.setString(1, studentId.trim());
                psDec.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new BookingException("Database error returning resource: " + e.getMessage(), e);
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeConnection(conn);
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

    private static String buildBookingOwnershipError(Connection conn, String bookingId, String ownerId) throws SQLException {
        String checkSql = "SELECT owner_id, status FROM bookings WHERE booking_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Booking not found: " + bookingId;
                }
                String actualOwnerId = rs.getString("owner_id");
                String status = rs.getString("status");
                if (!ownerId.equalsIgnoreCase(actualOwnerId)) {
                    return "Booking " + bookingId + " belongs to owner " + actualOwnerId + ", not your account (" + ownerId + ").";
                }
                return "Only PENDING bookings can be modified (current: " + status + ").";
            }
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
                rs.getDouble("booking_amount"),
                rs.getString("purpose")
        );
        b.setEndDate(rs.getDate("end_date").toLocalDate());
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
