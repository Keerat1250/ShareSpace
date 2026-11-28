import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Resource Owner / Faculty model and owner-specific MySQL persistence operations.
 */
public class Owner extends User {

    public Owner(String userId, String name, String email, String encodedPassword,
                 String phone, String department) {
        super(userId, name, email, encodedPassword, phone, Role.OWNER, department);
    }

    public int getTotalResourcesListed() {
        try {
            return Resource.countByOwner(this.userId);
        } catch (SQLException e) {
            return 0;
        }
    }

    public static Owner register(String name, String email, String password,
                                 String phone, String department)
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
            throw new InvalidUserException("Owner name cannot be empty.");
        }
        String encodedPass = encodePassword(password);

        String checkEmailSql = "SELECT 1 FROM users WHERE LOWER(email) = ? FOR UPDATE";
        String sql = "INSERT INTO users (user_id, name, email, password_encoded, phone, role, status, department) " +
                "VALUES (?, ?, ?, ?, ?, 'OWNER', 'ACTIVE', ?)";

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

            String newId = generateNextId(conn, "OWN-");
            Owner owner = new Owner(newId, normName, normalizedEmail, encodedPass, phone.trim(), department);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, owner.getUserId());
                ps.setString(2, owner.getName());
                ps.setString(3, owner.getEmail());
                ps.setString(4, owner.getEncodedPassword());
                ps.setString(5, owner.getPhone());
                ps.setString(6, owner.getDepartment());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidUserException("Database failed to save owner account.");
                }
            }
            conn.commit();
            return owner;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            if (e.getErrorCode() == 1062) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail, e);
            }
            throw new InvalidUserException("Database error registering owner: " + e.getMessage(), e);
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
                throw new InvalidUserException("Owner record not found in database.");
            }
            this.phone = updatedPhone;
            this.department = updatedDept;
        } catch (SQLException e) {
            throw new InvalidUserException("Database error updating profile: " + e.getMessage(), e);
        }
    }

    @Override
    public void displayProfile() {
        System.out.println("--------------------------------------------------");
        System.out.println("RESOURCE OWNER PROFILE");
        System.out.println("User ID         : " + userId);
        System.out.println("Name            : " + name);
        System.out.println("Email           : " + email);
        System.out.println("Phone           : " + phone);
        System.out.println("Department      : " + department);
        System.out.println("Status          : " + status);
        System.out.println("Resources Listed: " + getTotalResourcesListed());
        System.out.println("--------------------------------------------------");
    }

    @Override
    public String getRoleSummary() {
        return String.format("Dept: %s | Listed: %d", department, getTotalResourcesListed());
    }
}
