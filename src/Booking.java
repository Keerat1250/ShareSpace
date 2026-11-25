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
import java.util.UUID;

/**
 * Booking entity, JDBC booking lifecycle operations, ACID approval/return transactions,
 * and transaction ledger queries.
 */
public class Booking implements Comparable<Booking> {
    public enum Status {
        PENDING, APPROVED, REJECTED, CANCELLED, ACTIVE, RETURNED
    }

    private String bookingId;
    private String studentId;
    private String studentName;
    private String resourceId;
    private String resourceName;
    private String ownerId;
    private String ownerName;
    private LocalDateTime requestDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private int durationDays;
    private String purpose;
    private Status status;
    private String remarks;

    public Booking(String bookingId, String studentId, String studentName,
                   String resourceId, String resourceName, String ownerId, String ownerName,
                   LocalDate startDate, int durationDays, String purpose) {
        this.bookingId = bookingId;
        this.studentId = studentId;
        this.studentName = studentName;
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.requestDate = LocalDateTime.now();
        this.startDate = startDate != null ? startDate : LocalDate.now();
        this.durationDays = Math.max(1, durationDays);
        this.endDate = this.startDate.plusDays(this.durationDays);
        this.purpose = purpose != null ? purpose.trim() : "";
        this.status = Status.PENDING;
        this.remarks = "Awaiting owner review";
    }

    public String getBookingId() { return bookingId; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getResourceId() { return resourceId; }
    public String getResourceName() { return resourceName; }
    public String getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public LocalDateTime getRequestDate() { return requestDate; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getDurationDays() { return durationDays; }
    public String getPurpose() { return purpose; }
    public Status getStatus() { return status; }
    public String getRemarks() { return remarks; }

    public void setRequestDate(LocalDateTime requestDate) { this.requestDate = requestDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setStatus(Status status) { this.status = status; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    @Override
    public int compareTo(Booking other) {
        if (this.requestDate == null || other.requestDate == null) return 0;
        return other.requestDate.compareTo(this.requestDate);
    }

    public String buildReceipt() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append("--------------------------------------------------\n");
        sb.append("BOOKING RECEIPT: ").append(bookingId).append("\n");
        sb.append("Status      : ").append(status).append("\n");
        sb.append("Student     : ").append(studentName).append(" (").append(studentId).append(")\n");
        sb.append("Resource    : ").append(resourceName).append(" (").append(resourceId).append(")\n");
        sb.append("Owner       : ").append(ownerName).append(" (").append(ownerId).append(")\n");
        sb.append("Dates       : ").append(startDate).append(" to ").append(endDate)
          .append(" (").append(durationDays).append(" days)\n");
        sb.append("Purpose     : ").append(purpose).append("\n");
        sb.append("Remarks     : ").append(remarks != null ? remarks : "").append("\n");
        sb.append("Requested At: ").append(requestDate != null ? requestDate.format(fmt) : "").append("\n");
        sb.append("--------------------------------------------------");
        return sb.toString();
    }

    // --- Database Operations ---

    public static Booking createRequest(Student student, Resource resource,
                                        LocalDate startDate, int durationDays, String purpose)
            throws BookingException {
        if (student == null || resource == null) {
            throw new BookingException("Invalid student or resource.");
        }
        if (durationDays <= 0 || durationDays > 30) {
            throw new BookingException("Duration must be between 1 and 30 days.");
        }
        if (!resource.isEligible(student)) {
            throw new BookingException("You are not eligible to borrow this resource (check limit or reputation).");
        }
        if (!resource.isAvailable()) {
            throw new BookingException("Resource is currently out of stock.");
        }

        String duplicateSql = "SELECT 1 FROM bookings WHERE student_id = ? AND resource_id = ? AND status = 'PENDING' LIMIT 1";
        String insertSql = "INSERT INTO bookings (booking_id, student_id, student_name, resource_id, resource_name, " +
                "owner_id, owner_name, request_date, start_date, end_date, duration_days, purpose, status, remarks) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement psDup = conn.prepareStatement(duplicateSql)) {
                psDup.setString(1, student.getUserId());
                psDup.setString(2, resource.getResourceId());
                try (ResultSet rs = psDup.executeQuery()) {
                    if (rs.next()) {
                        throw new BookingException("You already have a PENDING request for this resource.");
                    }
                }
            }

            String newId = generateNextId(conn);
            Booking booking = new Booking(newId, student.getUserId(), student.getName(),
                    resource.getResourceId(), resource.getName(),
                    resource.getOwnerId(), resource.getOwnerName(),
                    startDate, durationDays, purpose);

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, booking.getBookingId());
                ps.setString(2, booking.getStudentId());
                ps.setString(3, booking.getStudentName());
                ps.setString(4, booking.getResourceId());
                ps.setString(5, booking.getResourceName());
                ps.setString(6, booking.getOwnerId());
                ps.setString(7, booking.getOwnerName());
                ps.setTimestamp(8, Timestamp.valueOf(booking.getRequestDate()));
                ps.setDate(9, Date.valueOf(booking.getStartDate()));
                ps.setDate(10, Date.valueOf(booking.getEndDate()));
                ps.setInt(11, booking.getDurationDays());
                ps.setString(12, booking.getPurpose());
                ps.setString(13, booking.getStatus().name());
                ps.setString(14, booking.getRemarks());
                ps.executeUpdate();
            }
            return booking;
        } catch (SQLException e) {
            throw new BookingException("Database error creating booking: " + e.getMessage(), e);
        }
    }

    /**
     * Approves a booking using a JDBC transaction: updates booking status, decrements availability,
     * increments student active bookings, and inserts a transaction record.
     */
    public static void approveBooking(String bookingId, String ownerId, String remarks) throws BookingException {
        String selectBkgSql = "SELECT resource_id, student_id, status, duration_days FROM bookings WHERE booking_id = ? AND owner_id = ? FOR UPDATE";
        String selectStuSql = "SELECT status, active_bookings_count, borrow_limit FROM users WHERE user_id = ? FOR UPDATE";
        String selectResSql = "SELECT available_quantity, price_per_day FROM resources WHERE resource_id = ? FOR UPDATE";
        String decResSql = "UPDATE resources SET available_quantity = available_quantity - 1 WHERE resource_id = ? AND available_quantity > 0";
        String updBkgSql = "UPDATE bookings SET status = 'APPROVED', remarks = ?, updated_at = NOW() WHERE booking_id = ?";
        String incStuSql = "UPDATE users SET active_bookings_count = COALESCE(active_bookings_count, 0) + 1 WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;
            String studentId;
            int durationDays;

            try (PreparedStatement ps = conn.prepareStatement(selectBkgSql)) {
                ps.setString(1, bookingId.trim());
                ps.setString(2, ownerId.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found or does not belong to you.");
                    }
                    String status = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(status)) {
                        throw new BookingException("Only PENDING bookings can be approved (current: " + status + ").");
                    }
                    resourceId = rs.getString("resource_id");
                    studentId = rs.getString("student_id");
                    durationDays = Math.max(1, rs.getInt("duration_days"));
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

            double pricePerDay;
            try (PreparedStatement psRes = conn.prepareStatement(selectResSql)) {
                psRes.setString(1, resourceId);
                try (ResultSet rs = psRes.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Resource not found.");
                    }
                    if (rs.getInt("available_quantity") <= 0) {
                        throw new BookingException("Resource is out of stock.");
                    }
                    pricePerDay = rs.getDouble("price_per_day");
                }
            }

            try (PreparedStatement psDec = conn.prepareStatement(decResSql)) {
                psDec.setString(1, resourceId);
                if (psDec.executeUpdate() == 0) {
                    throw new BookingException("Failed to reserve resource unit.");
                }
            }

            String finalRemarks = (remarks != null && !remarks.trim().isEmpty()) ? remarks.trim() : "Approved by owner.";
            try (PreparedStatement psUpd = conn.prepareStatement(updBkgSql)) {
                psUpd.setString(1, finalRemarks);
                psUpd.setString(2, bookingId.trim());
                psUpd.executeUpdate();
            }

            try (PreparedStatement psInc = conn.prepareStatement(incStuSql)) {
                psInc.setString(1, studentId);
                psInc.executeUpdate();
            }

            double totalFee = Math.max(0.0, pricePerDay * durationDays);
            String txnType = totalFee > 0 ? "BOOKING_FEE" : "WAIVED";
            insertTransactionIfMissing(conn, bookingId.trim(), studentId, txnType, totalFee, "REF-APP-");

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

    public static void rejectBooking(String bookingId, String ownerId, String reason) throws BookingException {
        String sql = "UPDATE bookings SET status = 'REJECTED', remarks = ?, updated_at = NOW() " +
                "WHERE booking_id = ? AND owner_id = ? AND status = 'PENDING'";
        String cleanReason = (reason != null && !reason.trim().isEmpty()) ? reason.trim() : "Rejected by owner.";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cleanReason);
            ps.setString(2, bookingId.trim());
            ps.setString(3, ownerId.trim());
            if (ps.executeUpdate() == 0) {
                throw new BookingException("Pending booking not found or unauthorized.");
            }
        } catch (SQLException e) {
            throw new BookingException("Database error rejecting booking: " + e.getMessage(), e);
        }
    }

    public static void cancelBooking(String bookingId, String studentId) throws BookingException {
        String sql = "UPDATE bookings SET status = 'CANCELLED', remarks = 'Cancelled by student', updated_at = NOW() " +
                "WHERE booking_id = ? AND student_id = ? AND status = 'PENDING'";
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
     * Returns a borrowed resource using a JDBC transaction: marks RETURNED, restores availability,
     * decrements student active bookings, and logs a RETURN_VERIFICATION transaction.
     */
    public static void returnBooking(String bookingId, String studentId) throws BookingException {
        String selectSql = "SELECT resource_id, status FROM bookings WHERE booking_id = ? AND student_id = ? FOR UPDATE";
        String incResSql = "UPDATE resources SET available_quantity = LEAST(total_quantity, available_quantity + 1) WHERE resource_id = ?";
        String updBkgSql = "UPDATE bookings SET status = 'RETURNED', remarks = 'Returned and verified', updated_at = NOW() WHERE booking_id = ?";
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
                    if (!"APPROVED".equalsIgnoreCase(status) && !"ACTIVE".equalsIgnoreCase(status)) {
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

            insertTransactionIfMissing(conn, bookingId.trim(), studentId.trim(), "RETURN_VERIFICATION", 0.0, "REF-RET-");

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

    public static Booking findById(String bookingId) throws SQLException {
        if (bookingId == null) return null;
        String sql = "SELECT * FROM bookings WHERE booking_id = ?";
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
        return queryList("SELECT * FROM bookings WHERE student_id = ? ORDER BY request_date DESC", studentId.trim());
    }

    public static List<Booking> findByOwner(String ownerId) throws SQLException {
        return queryList("SELECT * FROM bookings WHERE owner_id = ? ORDER BY request_date DESC", ownerId.trim());
    }

    public static List<Booking> findPendingByOwner(String ownerId) throws SQLException {
        return queryList("SELECT * FROM bookings WHERE owner_id = ? AND status = 'PENDING' ORDER BY request_date ASC", ownerId.trim());
    }

    public static List<Booking> findAll() throws SQLException {
        return queryList("SELECT * FROM bookings ORDER BY request_date DESC", null);
    }

    public static boolean hasActiveBookingsForResource(String resourceId) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE resource_id = ? AND status IN ('PENDING', 'APPROVED', 'ACTIVE') LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resourceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static List<String> getTransactionsByUser(String userId) throws SQLException {
        String sql = "SELECT transaction_id, booking_id, transaction_type, amount, status, timestamp, reference_code " +
                "FROM transactions WHERE user_id = ? ORDER BY timestamp DESC";
        return queryTransactions(sql, userId.trim());
    }

    public static List<String> getAllTransactions() throws SQLException {
        String sql = "SELECT transaction_id, booking_id, transaction_type, amount, status, timestamp, reference_code " +
                "FROM transactions ORDER BY timestamp DESC";
        return queryTransactions(sql, null);
    }

    private static List<String> queryTransactions(String sql, String param) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(String.format("%s | Booking: %s | Type: %s | Amount: $%.2f | Status: %s | Time: %s | Ref: %s",
                            rs.getString("transaction_id"),
                            rs.getString("booking_id"),
                            rs.getString("transaction_type"),
                            rs.getDouble("amount"),
                            rs.getString("status"),
                            rs.getTimestamp("timestamp"),
                            rs.getString("reference_code")));
                }
            }
        }
        return rows;
    }

    private static void insertTransactionIfMissing(Connection conn, String bookingId, String userId,
                                                   String txnType, double amount, String refPrefix) throws SQLException {
        String existsSql = "SELECT 1 FROM transactions WHERE booking_id = ? AND transaction_type = ?";
        try (PreparedStatement ps = conn.prepareStatement(existsSql)) {
            ps.setString(1, bookingId);
            ps.setString(2, txnType);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return;
            }
        }

        String insertTxnSql = "INSERT INTO transactions (transaction_id, booking_id, user_id, transaction_type, " +
                "amount, status, payment_method, timestamp, reference_code) VALUES (?, ?, ?, ?, ?, 'SUCCESS', 'COLLEGE_ID', NOW(), ?)";
        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String refCode = refPrefix + bookingId + "-" + System.currentTimeMillis();

        try (PreparedStatement ps = conn.prepareStatement(insertTxnSql)) {
            ps.setString(1, txnId);
            ps.setString(2, bookingId);
            ps.setString(3, userId);
            ps.setString(4, txnType);
            ps.setDouble(5, amount);
            ps.setString(6, refCode);
            ps.executeUpdate();
        }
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
        int max = 1002;
        try (PreparedStatement ps = conn.prepareStatement("SELECT booking_id FROM bookings");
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
                rs.getString("purpose")
        );
        b.setEndDate(rs.getDate("end_date").toLocalDate());
        b.setStatus(Status.valueOf(rs.getString("status")));
        b.setRemarks(rs.getString("remarks"));
        Timestamp reqTs = rs.getTimestamp("request_date");
        if (reqTs != null) b.setRequestDate(reqTs.toLocalDateTime());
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
