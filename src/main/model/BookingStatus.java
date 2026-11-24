package main.model;

/**
 * BookingStatus
 * Enumeration representing the formal lifecycle stages of a resource reservation.
 */
public enum BookingStatus {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled by Student"),
    ACTIVE("Active / In Use"),
    RETURNED("Returned & Verified"),
    COMPLETED("Completed");

    private final String description;

    BookingStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return description;
    }
}