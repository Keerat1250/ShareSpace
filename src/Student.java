import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Student borrower model and student-specific MySQL persistence operations.
 */
public class Student extends User {
    private String rollNumber;
    private String department;
    private String academicYear;
    private int borrowLimit;
    private int activeBookingsCount;
    private double reputationScore;

    public Student(String userId, String name, String email, String encodedPassword, String phone,
                   String rollNumber, String department, String academicYear,
                   int borrowLimit, int activeBookingsCount, double reputationScore) {
        super(userId, name, email, encodedPassword, phone, Role.STUDENT);
        this.rollNumber = rollNumber != null ? rollNumber.trim().toUpperCase() : "";
        this.department = department != null ? department.trim() : "";
        this.academicYear = academicYear != null ? academicYear.trim() : "";
        this.borrowLimit = borrowLimit > 0 ? borrowLimit : 3;
        this.activeBookingsCount = Math.max(0, activeBookingsCount);
        this.reputationScore = reputationScore;
    }

    public String getRollNumber() { return rollNumber; }
    public String getDepartment() { return department; }
    public String getAcademicYear() { return academicYear; }
    public int getBorrowLimit() { return borrowLimit; }
    public int getActiveBookingsCount() { return activeBookingsCount; }
    public double getReputationScore() { return reputationScore; }

    public void setDepartment(String department) {
        if (department != null) this.department = department.trim();
    }

    public void setAcademicYear(String academicYear) {
        if (academicYear != null) this.academicYear = academicYear.trim();
    }

    public static Student register(String name, String email, String password, String phone,
                                   String rollNumber, String department, String academicYear)
            throws InvalidUserException {
        if (!isValidEmail(email)) {
            throw new InvalidUserException("Invalid email format.");
        }
        if (password == null || password.trim().length() < 6) {
            throw new InvalidUserException("Password must be at least 6 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        String normName = normalizeName(name);
        String encodedPass = encodePassword(password);

        String sql = "INSERT INTO users (user_id, name, email, password_hash, phone, role, status, " +
                "roll_number, department, academic_year, borrow_limit, active_bookings_count, reputation_score) " +
                "VALUES (?, ?, ?, ?, ?, 'STUDENT', 'ACTIVE', ?, ?, ?, 3, 0, 5.00)";

        try (Connection conn = DBConnection.getConnection()) {
            if (emailExists(normalizedEmail)) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail);
            }
            String newId = generateNextId(conn, "STU-");
            Student student = new Student(newId, normName, normalizedEmail, encodedPass, phone, rollNumber, department, academicYear, 3, 0, 5.0);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getUserId());
                ps.setString(2, student.getName());
                ps.setString(3, student.getEmail());
                ps.setString(4, student.getEncodedPassword());
                ps.setString(5, student.getPhone());
                ps.setString(6, student.getRollNumber());
                ps.setString(7, student.getDepartment());
                ps.setString(8, student.getAcademicYear());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidUserException("Database failed to save student account.");
                }
            }
            return student;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail, e);
            }
            throw new InvalidUserException("Database error registering student: " + e.getMessage(), e);
        }
    }

    public void updateProfile(String newPhone, String newDepartment, String newYear) throws InvalidUserException {
        String updatedPhone = (newPhone != null && !newPhone.trim().isEmpty()) ? newPhone.trim() : this.phone;
        String updatedDept = (newDepartment != null && !newDepartment.trim().isEmpty()) ? newDepartment.trim() : this.department;
        String updatedYear = (newYear != null && !newYear.trim().isEmpty()) ? newYear.trim() : this.academicYear;

        String sql = "UPDATE users SET phone = ?, department = ?, academic_year = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, updatedPhone);
            ps.setString(2, updatedDept);
            ps.setString(3, updatedYear);
            ps.setString(4, this.userId);
            if (ps.executeUpdate() == 0) {
                throw new InvalidUserException("Student record not found in database.");
            }
            this.phone = updatedPhone;
            this.department = updatedDept;
            this.academicYear = updatedYear;
        } catch (SQLException e) {
            throw new InvalidUserException("Database error updating profile: " + e.getMessage(), e);
        }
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
        System.out.println("Academic Year   : " + academicYear);
        System.out.println("Status          : " + status);
        System.out.println("Active Bookings : " + activeBookingsCount + " / " + borrowLimit);
        System.out.printf("Reputation Score: %.2f / 5.00%n", reputationScore);
        System.out.println("--------------------------------------------------");
    }

    @Override
    public String getRoleSummary() {
        return String.format("Roll: %s | Dept: %s (%s) | Bookings: %d/%d",
                rollNumber, department, academicYear, activeBookingsCount, borrowLimit);
    }
}
