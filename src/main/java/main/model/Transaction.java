package main.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Transaction Class
 * Represents financial or collateral transactions associated with resource bookings.
 * Demonstrates:
 * - String Manipulation & StringBuilder: Generates formatted financial slips.
 * - Encapsulation & Wrapper classes (Double for amounts).
 */
public class Transaction {
    private String transactionId;
    private String bookingId;
    private String userId;
    private TransactionType type;
    private Double amount;
    private String status; // SUCCESS, PENDING, REFUNDED, CANCELLED
    private String paymentMethod; // CAMPUS_WALLET, COLLEGE_ID, CASH, ONLINE
    private LocalDateTime timestamp;
    private String referenceCode;

    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Transaction() {
        this.status = "SUCCESS";
        this.timestamp = LocalDateTime.now();
        this.amount = 0.0;
        this.paymentMethod = "COLLEGE_ID";
    }

    public Transaction(String transactionId, String bookingId, String userId,
                       TransactionType type, Double amount, String paymentMethod, String referenceCode) {
        this.transactionId = (transactionId != null) ? transactionId.trim() : "";
        this.bookingId = (bookingId != null) ? bookingId.trim() : "";
        this.userId = (userId != null) ? userId.trim() : "";
        this.type = (type != null) ? type : TransactionType.WAIVED;
        this.amount = (amount != null && amount >= 0.0) ? amount : 0.0;
        this.status = "SUCCESS";
        this.paymentMethod = (paymentMethod != null) ? paymentMethod.trim().toUpperCase() : "COLLEGE_ID";
        this.timestamp = LocalDateTime.now();
        this.referenceCode = (referenceCode != null) ? referenceCode.trim() : "REF-" + System.currentTimeMillis();
    }

    public String generateReceipt() {
        StringBuilder sb = new StringBuilder(400);
        sb.append("============================================================\n");
        sb.append("             SHARESPACE - TRANSACTION RECEIPT              \n");
        sb.append("============================================================\n");
        sb.append(String.format(" Transaction Ref   : %s\n", transactionId));
        sb.append(String.format(" Booking Reference : %s\n", bookingId));
        sb.append(String.format(" User ID           : %s\n", userId));
        sb.append(String.format(" Transaction Type  : %s\n", type.getDescription()));
        sb.append(String.format(" Total Amount      : $%.2f\n", amount));
        sb.append(String.format(" Payment Channel   : %s\n", paymentMethod));
        sb.append(String.format(" Settlement Status : %s\n", status));
        sb.append(String.format(" Gateway Ref Code  : %s\n", referenceCode));
        sb.append(String.format(" Processed At      : %s\n", timestamp.format(FORMATTER)));
        sb.append("============================================================\n");
        return sb.toString();
    }

    // Getters and Setters
    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getReferenceCode() {
        return referenceCode;
    }

    public void setReferenceCode(String referenceCode) {
        this.referenceCode = referenceCode;
    }

    @Override
    public String toString() {
        return String.format("[%s] Booking: %s | Type: %s | Amount: $%.2f | Status: %s",
                transactionId, bookingId, type, amount, status);
    }
}