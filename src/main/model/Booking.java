package main.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Booking Class
 * Represents a resource reservation request submitted by a student.
 * Demonstrates:
 * - Natural Ordering: Implements Comparable<Booking> for chronological ordering.
 * - String Manipulation & StringBuilder: Generates structured receipts using StringBuilder.
 * - Encapsulation: Protects booking lifecycle and state mutations.
 * - Wrapper Classes: Uses Integer for durationDays.
 */
public class Booking implements Comparable<Booking> {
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
    private Integer durationDays;
    private String purpose;
    private BookingStatus status;
    private String remarks;
    private LocalDateTime updatedAt;

    public static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public Booking() {
        this.status = BookingStatus.PENDING;
        this.requestDate = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.durationDays = 1;
    }

    public Booking(String bookingId, String studentId, String studentName,
                   String resourceId, String resourceName, String ownerId, String ownerName,
                   LocalDate startDate, Integer durationDays, String purpose) {
        this.bookingId = (bookingId != null) ? bookingId.trim() : "";
        this.studentId = (studentId != null) ? studentId.trim() : "";
        this.studentName = (studentName != null) ? studentName.trim() : "";
        this.resourceId = (resourceId != null) ? resourceId.trim() : "";
        this.resourceName = (resourceName != null) ? resourceName.trim() : "";
        this.ownerId = (ownerId != null) ? ownerId.trim() : "";
        this.ownerName = (ownerName != null) ? ownerName.trim() : "";
        this.requestDate = LocalDateTime.now();
        this.startDate = (startDate != null) ? startDate : LocalDate.now();
        this.durationDays = (durationDays != null && durationDays > 0) ? durationDays : 1;
        this.endDate = this.startDate.plusDays(this.durationDays);
        this.purpose = (purpose != null) ? purpose.trim() : "Academic Resource Borrowing";
        this.status = BookingStatus.PENDING;
        this.remarks = "Awaiting owner review";
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Comparable implementation: sorts most recent bookings first.
     */
    @Override
    public int compareTo(Booking other) {
        if (other == null || other.getRequestDate() == null) return -1;
        if (this.requestDate == null) return 1;
        return other.requestDate.compareTo(this.requestDate);
    }

    /**
     * Milestone 1 requirement: StringBuilder for receipt generation.
     */
    public String generateReceipt() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("============================================================\n");
        sb.append("                SHARESPACE - BOOKING RECEIPT               \n");
        sb.append("============================================================\n");
        sb.append(String.format(" Booking Reference : %s\n", bookingId));
        sb.append(String.format(" Request Timestamp : %s\n", requestDate != null ? requestDate.format(TIME_FMT) : "N/A"));
        sb.append(String.format(" Current Status    : %s\n", status.getDescription()));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(" Borrower (Student): %s [%s]\n", studentName, studentId));
        sb.append(String.format(" Resource Reserved : %s [%s]\n", resourceName, resourceId));
        sb.append(String.format(" Equipment Owner   : %s [%s]\n", ownerName, ownerId));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(" Start Date        : %s\n", startDate != null ? startDate.format(DATE_FMT) : "N/A"));
        sb.append(String.format(" Expected Return   : %s\n", endDate != null ? endDate.format(DATE_FMT) : "N/A"));
        sb.append(String.format(" Duration          : %d Day(s)\n", durationDays));
        sb.append(String.format(" Stated Purpose    : %s\n", purpose));
        sb.append(String.format(" Owner Remarks     : %s\n", remarks != null ? remarks : "None"));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(" Last Updated      : %s\n", updatedAt != null ? updatedAt.format(TIME_FMT) : "N/A"));
        sb.append("============================================================\n");
        return sb.toString();
    }

    // Getters and Setters
    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public LocalDateTime getRequestDate() {
        return requestDate;
    }

    public void setRequestDate(LocalDateTime requestDate) {
        this.requestDate = requestDate;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
        if (this.startDate != null && this.durationDays != null) {
            this.endDate = this.startDate.plusDays(this.durationDays);
        }
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Integer getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(Integer durationDays) {
        this.durationDays = (durationDays != null && durationDays > 0) ? durationDays : 1;
        if (this.startDate != null) {
            this.endDate = this.startDate.plusDays(this.durationDays);
        }
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Booking booking = (Booking) o;
        return Objects.equals(bookingId, booking.bookingId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingId);
    }

    @Override
    public String toString() {
        return String.format("[%s] Res: %s | Student: %s | Status: %s | Duration: %dd",
                bookingId, resourceName, studentName, status, durationDays);
    }
}