package main.dao;

import main.database.DBConnection;
import main.exceptions.BookingException;
import main.exceptions.ResourceUnavailableException;
import main.model.Booking;
import main.model.BookingStatus;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * BookingDAO
 * Milestone 5 requirement: Data Access Object for bookings table.
 * Implements ACID database transactions, commit(), rollback(), locking, and conditional updates.
 */
public class BookingDAO {

    public boolean save(Booking booking) throws SQLException {
        String sql = "INSERT INTO bookings (booking_id, student_id, student_name, resource_id, resource_name, " +
                "owner_id, owner_name, request_date, start_date, end_date, duration_days, purpose, status, remarks) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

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

            return ps.executeUpdate() > 0;
        }
    }

    public Booking findById(String bookingId) throws SQLException {
        String sql = "SELECT * FROM bookings WHERE booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, bookingId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToBooking(rs);
                }
            }
        }
        return null;
    }

    public List<Booking> findByStudent(String studentId) throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM bookings WHERE student_id = ? ORDER BY request_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToBooking(rs));
                }
            }
        }
        return list;
    }

    public List<Booking> findByOwner(String ownerId) throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM bookings WHERE owner_id = ? ORDER BY request_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ownerId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToBooking(rs));
                }
            }
        }
        return list;
    }

    public List<Booking> findPendingByOwner(String ownerId) throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM bookings WHERE owner_id = ? AND status = 'PENDING' ORDER BY request_date ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ownerId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToBooking(rs));
                }
            }
        }
        return list;
    }

    public List<Booking> findAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM bookings ORDER BY request_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToBooking(rs));
            }
        }
        return list;
    }

    public boolean updateStatus(String bookingId, BookingStatus status, String remarks) throws SQLException {
        String sql = "UPDATE bookings SET status = ?, remarks = ?, updated_at = NOW() WHERE booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setString(2, remarks);
            ps.setString(3, bookingId);

            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Milestone 5 requirement: ACID Database Transaction with Commit & Rollback.
     * When approving a booking:
     * 1. Checks availability and locks resource record (SELECT FOR UPDATE).
     * 2. Verifies booking status is PENDING and owned by ownerId.
     * 3. Decrements resource available_quantity conditionally.
     * 4. Updates booking status to APPROVED.
     * 5. Increments student active_bookings_count.
     * 6. Commits transaction if successful, rolls back on any error.
     */
    public boolean approveBookingTransactional(String bookingId, String ownerId, String remarks)
            throws SQLException, BookingException, ResourceUnavailableException {

        String selectBookingSql = "SELECT resource_id, student_id, status FROM bookings WHERE booking_id = ? AND owner_id = ? FOR UPDATE";
        String selectResourceSql = "SELECT available_quantity FROM resources WHERE resource_id = ? FOR UPDATE";
        String decrementResourceSql = "UPDATE resources SET available_quantity = available_quantity - 1 WHERE resource_id = ? AND available_quantity > 0";
        String updateBookingSql = "UPDATE bookings SET status = 'APPROVED', remarks = ?, updated_at = NOW() WHERE booking_id = ?";
        String incrementStudentSql = "UPDATE users SET active_bookings_count = active_bookings_count + 1 WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            // Begin Transaction
            conn.setAutoCommit(false);

            String resourceId;
            String studentId;

            // Step 1: Check booking validity
            try (PreparedStatement psBooking = conn.prepareStatement(selectBookingSql)) {
                psBooking.setString(1, bookingId);
                psBooking.setString(2, ownerId);
                try (ResultSet rs = psBooking.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found or you are not authorized to approve it.");
                    }
                    String currentStatus = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(currentStatus)) {
                        throw new BookingException("Cannot approve: Booking is currently '" + currentStatus + "'. Only PENDING requests can be approved.");
                    }
                    resourceId = rs.getString("resource_id");
                    studentId = rs.getString("student_id");
                }
            }

            // Step 2: Check resource availability with lock
            try (PreparedStatement psResource = conn.prepareStatement(selectResourceSql)) {
                psResource.setString(1, resourceId);
                try (ResultSet rs = psResource.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceUnavailableException("Associated resource not found.");
                    }
                    int avail = rs.getInt("available_quantity");
                    if (avail <= 0) {
                        throw new ResourceUnavailableException("Resource is currently out of stock. Cannot approve.");
                    }
                }
            }

            // Step 3: Conditional atomic update to prevent race conditions & overbooking
            try (PreparedStatement psDec = conn.prepareStatement(decrementResourceSql)) {
                psDec.setString(1, resourceId);
                int updatedRows = psDec.executeUpdate();
                if (updatedRows == 0) {
                    throw new ResourceUnavailableException("Failed to reserve unit: Resource unavailable.");
                }
            }

            // Step 4: Update booking status
            try (PreparedStatement psUpdBkg = conn.prepareStatement(updateBookingSql)) {
                psUpdBkg.setString(1, remarks != null ? remarks : "Approved by resource owner.");
                psUpdBkg.setString(2, bookingId);
                psUpdBkg.executeUpdate();
            }

            // Step 5: Increment student's active booking count
            try (PreparedStatement psIncStu = conn.prepareStatement(incrementStudentSql)) {
                psIncStu.setString(1, studentId);
                psIncStu.executeUpdate();
            }

            // All steps succeeded -> Commit Transaction
            conn.commit();
            return true;

        } catch (SQLException | BookingException | ResourceUnavailableException e) {
            if (conn != null) {
                try {
                    // Milestone 5: Rollback on any failure
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    System.err.println("Rollback failed: " + rollbackEx.getMessage());
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Milestone 5 requirement: ACID Transaction for returning a resource.
     */
    public boolean returnBookingTransactional(String bookingId, String studentId)
            throws SQLException, BookingException {

        String selectSql = "SELECT resource_id, status FROM bookings WHERE booking_id = ? AND student_id = ? FOR UPDATE";
        String updateBkgSql = "UPDATE bookings SET status = 'RETURNED', remarks = 'Returned and verified', updated_at = NOW() WHERE booking_id = ?";
        String incResSql = "UPDATE resources SET available_quantity = LEAST(total_quantity, available_quantity + 1) WHERE resource_id = ?";
        String decStuSql = "UPDATE users SET active_bookings_count = GREATEST(0, active_bookings_count - 1) WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String resourceId;

            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setString(1, bookingId);
                psSelect.setString(2, studentId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingException("Booking not found or not owned by student.");
                    }
                    String status = rs.getString("status");
                    if (!"APPROVED".equalsIgnoreCase(status) && !"ACTIVE".equalsIgnoreCase(status)) {
                        throw new BookingException("Cannot return resource: Booking status is " + status);
                    }
                    resourceId = rs.getString("resource_id");
                }
            }

            // Restore inventory
            try (PreparedStatement psInc = conn.prepareStatement(incResSql)) {
                psInc.setString(1, resourceId);
                psInc.executeUpdate();
            }

            // Update booking status
            try (PreparedStatement psUpd = conn.prepareStatement(updateBkgSql)) {
                psUpd.setString(1, bookingId);
                psUpd.executeUpdate();
            }

            // Decrement student count
            try (PreparedStatement psDec = conn.prepareStatement(decStuSql)) {
                psDec.setString(1, studentId);
                psDec.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException | BookingException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private Booking mapRowToBooking(ResultSet rs) throws SQLException {
        String bkgId = rs.getString("booking_id");
        String stuId = rs.getString("student_id");
        String stuName = rs.getString("student_name");
        String resId = rs.getString("resource_id");
        String resName = rs.getString("resource_name");
        String ownId = rs.getString("owner_id");
        String ownName = rs.getString("owner_name");
        Date startDate = rs.getDate("start_date");
        Date endDate = rs.getDate("end_date");
        int duration = rs.getInt("duration_days");
        String purpose = rs.getString("purpose");
        BookingStatus status = BookingStatus.valueOf(rs.getString("status"));
        String remarks = rs.getString("remarks");
        Timestamp reqTs = rs.getTimestamp("request_date");
        Timestamp updTs = rs.getTimestamp("updated_at");

        Booking b = new Booking(bkgId, stuId, stuName, resId, resName, ownId, ownName,
                startDate.toLocalDate(), duration, purpose);
        b.setEndDate(endDate.toLocalDate());
        b.setStatus(status);
        b.setRemarks(remarks);
        if (reqTs != null) b.setRequestDate(reqTs.toLocalDateTime());
        if (updTs != null) b.setUpdatedAt(updTs.toLocalDateTime());

        return b;
    }
}