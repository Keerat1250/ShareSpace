import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Student borrower model and student-specific MySQL persistence operations.
 */
public class Student extends User {
    private String rollNumber;
    private int borrowLimit;
    private int activeBookingsCount;

    public Student(String userId, String name, String email, String encodedPassword, String phone,
                   String rollNumber, String department, int borrowLimit, int activeBookingsCount) {
        super(userId, name, email, encodedPassword, phone, Role.STUDENT, department);
        this.rollNumber = rollNumber != null ? rollNumber.trim().toUpperCase() : "";
        this.borrowLimit = borrowLimit > 0 ? borrowLimit : 3;
        this.activeBookingsCount = Math.max(0, activeBookingsCount);
    }

    public String getRollNumber() { return rollNumber; }
    public int getBorrowLimit() { return borrowLimit; }
    public int getActiveBookingsCount() { return activeBookingsCount; }

    public static Student register(String name, String email, String password, String phone,
                                   String rollNumber, String department)
            throws InvalidUserException {
        if (!isValidEmail(email)) {
            throw new InvalidUserException("Invalid email format.");
        }
        if (!isValidPhone(phone)) {
            throw new InvalidUserException("Invalid phone number. Must contain exactly 10 digits (numbers only).");
        }
        if (password == null || password.trim().length() < 6) {
            throw new InvalidUserException("Password must be at least 6 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        String normName = normalizeName(name);
        if (normName.isEmpty()) {
            throw new InvalidUserException("Student name cannot be empty.");
        }
        String encodedPass = encodePassword(password);

        String checkEmailSql = "SELECT 1 FROM users WHERE LOWER(email) = ? FOR UPDATE";
        String sql = "INSERT INTO users (user_id, name, email, password_encoded, phone, role, status, " +
                "roll_number, department, borrow_limit, active_bookings_count) " +
                "VALUES (?, ?, ?, ?, ?, 'STUDENT', 'ACTIVE', ?, ?, 3, 0)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psChk = conn.prepareStatement(checkEmailSql)) {
                psChk.setString(1, normalizedEmail);
                try (ResultSet rs = psChk.executeQuery()) {
                    if (rs.next()) {
                        throw new InvalidUserException("An account already exists with email: " + normalizedEmail);
                    }
                }
            }

            String newId = generateNextId(conn, "STU-");
            Student student = new Student(newId, normName, normalizedEmail, encodedPass, phone.trim(), rollNumber, department, 3, 0);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getUserId());
                ps.setString(2, student.getName());
                ps.setString(3, student.getEmail());
                ps.setString(4, student.getEncodedPassword());
                ps.setString(5, student.getPhone());
                ps.setString(6, student.getRollNumber());
                ps.setString(7, student.getDepartment());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidUserException("Database failed to save student account.");
                }
            }
            conn.commit();
            return student;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            if (e.getErrorCode() == 1062) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail, e);
            }
            throw new InvalidUserException("Database error registering student: " + e.getMessage(), e);
        } catch (InvalidUserException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public void updateProfile(String newPhone, String newDepartment) throws InvalidUserException {
        String updatedPhone = (newPhone != null && !newPhone.trim().isEmpty()) ? newPhone.trim() : this.phone;
        String updatedDept = (newDepartment != null && !newDepartment.trim().isEmpty()) ? newDepartment.trim() : this.department;

        if (!isValidPhone(updatedPhone)) {
            throw new InvalidUserException("Invalid phone number. Must contain exactly 10 digits (numbers only).");
        }

        String sql = "UPDATE users SET phone = ?, department = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, updatedPhone);
            ps.setString(2, updatedDept);
            ps.setString(3, this.userId);
            if (ps.executeUpdate() == 0) {
                throw new InvalidUserException("Student record not found in database.");
            }
            this.phone = updatedPhone;
            this.department = updatedDept;
        } catch (SQLException e) {
            throw new InvalidUserException("Database error updating profile: " + e.getMessage(), e);
        }
    }

    public void updateRollNumber(String newRollNumber) throws InvalidUserException {
        if (newRollNumber == null || newRollNumber.trim().isEmpty()) {
            throw new InvalidUserException("Roll number cannot be empty.");
        }
        String cleanRoll = newRollNumber.trim().toUpperCase();
        executeSingleFieldUpdate("roll_number", cleanRoll, "Student record not found in database.");
        this.rollNumber = cleanRoll;
    }

    @Override
    public void displayProfile() {
        System.out.println("--------------------------------------------------");
        System.out.println("STUDENT PROFILE");
        System.out.println("User ID         : " + userId);
        System.out.println("Name            : " + name);
        System.out.println("Email           : " + email);
        System.out.println("Phone           : " + phone);
        System.out.println("Roll Number     : " + rollNumber);
        System.out.println("Department      : " + department);
        System.out.println("Status          : " + status);
        System.out.println("Active Bookings : " + activeBookingsCount + " / " + borrowLimit);
        System.out.println("--------------------------------------------------");
    }

    @Override
    public String getRoleSummary() {
        return String.format("Roll: %s | Dept: %s | Bookings: %d/%d",
                rollNumber, department, activeBookingsCount, borrowLimit);
    }
}
