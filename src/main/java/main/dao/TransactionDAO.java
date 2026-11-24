package main.dao;

import main.database.DBConnection;
import main.model.Transaction;
import main.model.TransactionType;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionDAO
 * Milestone 5 requirement: Data Access Object for transactions table.
 */
public class TransactionDAO {

    public boolean save(Transaction txn) throws SQLException {
        String sql = "INSERT INTO transactions (transaction_id, booking_id, user_id, transaction_type, " +
                "amount, status, payment_method, timestamp, reference_code) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, txn.getTransactionId());
            ps.setString(2, txn.getBookingId());
            ps.setString(3, txn.getUserId());
            ps.setString(4, txn.getType().name());
            ps.setDouble(5, txn.getAmount());
            ps.setString(6, txn.getStatus());
            ps.setString(7, txn.getPaymentMethod());
            ps.setTimestamp(8, Timestamp.valueOf(txn.getTimestamp()));
            ps.setString(9, txn.getReferenceCode());

            return ps.executeUpdate() > 0;
        }
    }

    public Transaction findById(String transactionId) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE transaction_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, transactionId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToTransaction(rs);
                }
            }
        }
        return null;
    }

    public List<Transaction> findByBookingId(String bookingId) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE booking_id = ? ORDER BY timestamp DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, bookingId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToTransaction(rs));
                }
            }
        }
        return list;
    }

    public List<Transaction> findAll() throws SQLException {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions ORDER BY timestamp DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToTransaction(rs));
            }
        }
        return list;
    }

    private Transaction mapRowToTransaction(ResultSet rs) throws SQLException {
        String txnId = rs.getString("transaction_id");
        String bkgId = rs.getString("booking_id");
        String userId = rs.getString("user_id");
        TransactionType type = TransactionType.valueOf(rs.getString("transaction_type"));
        double amount = rs.getDouble("amount");
        String status = rs.getString("status");
        String method = rs.getString("payment_method");
        Timestamp ts = rs.getTimestamp("timestamp");
        String ref = rs.getString("reference_code");

        Transaction txn = new Transaction(txnId, bkgId, userId, type, amount, method, ref);
        txn.setStatus(status);
        if (ts != null) txn.setTimestamp(ts.toLocalDateTime());
        return txn;
    }
}