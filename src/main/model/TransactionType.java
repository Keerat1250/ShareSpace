package main.model;

/**
 * TransactionType
 * Represents various transaction categories associated with resource bookings.
 */
public enum TransactionType {
    SECURITY_DEPOSIT("Security Deposit"),
    BOOKING_FEE("Booking Service Fee"),
    RETURN_VERIFICATION("Return Clearance"),
    PENALTY("Late Return / Damage Penalty"),
    REFUND("Deposit Refund"),
    WAIVED("Academic Fee Waived");

    private final String description;

    TransactionType(String description) {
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