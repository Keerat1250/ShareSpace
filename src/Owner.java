import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Resource Owner / Faculty model and owner-specific MySQL persistence operations.
 */
public class Owner extends User {
    private String staffId;
    private String department;
    private String contactPreference;
    private double reputationRating;
    private int totalResourcesListed;

    public Owner(String userId, String name, String email, String encodedPassword, String phone,
                 String staffId, String department, String contactPreference,
                 double reputationRating, int totalResourcesListed) {
        super(userId, name, email, encodedPassword, phone, Role.OWNER);
        this.staffId = staffId != null ? staffId.trim().toUpperCase() : "";
        this.department = department != null ? department.trim() : "";
        this.contactPreference = contactPreference != null ? contactPreference.trim().toUpperCase() : "EMAIL";
        this.reputationRating = reputationRating;
        this.totalResourcesListed = Math.max(0, totalResourcesListed);
    }

    public String getStaffId() { return staffId; }
    public String getDepartment() { return department; }
    public String getContactPreference() { return contactPreference; }
    public double getReputationRating() { return reputationRating; }
    public int getTotalResourcesListed() { return totalResourcesListed; }

    public static Owner register(String name, String email, String password, String phone,
                                 String staffId, String department, String contactPreference)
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
                "staff_id, department, contact_preference, reputation_score, total_resources_listed) " +
                "VALUES (?, ?, ?, ?, ?, 'OWNER', 'ACTIVE', ?, ?, ?, 5.00, 0)";

        try (Connection conn = DBConnection.getConnection()) {
            if (emailExists(normalizedEmail)) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail);
            }
            String newId = generateNextId(conn, "OWN-");
            Owner owner = new Owner(newId, normName, normalizedEmail, encodedPass, phone, staffId, department, contactPreference, 5.0, 0);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, owner.getUserId());
                ps.setString(2, owner.getName());
                ps.setString(3, owner.getEmail());
                ps.setString(4, owner.getEncodedPassword());
                ps.setString(5, owner.getPhone());
                ps.setString(6, owner.getStaffId());
                ps.setString(7, owner.getDepartment());
                ps.setString(8, owner.getContactPreference());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidUserException("Database failed to save owner account.");
                }
            }
            return owner;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new InvalidUserException("An account already exists with email: " + normalizedEmail, e);
            }
            throw new InvalidUserException("Database error registering owner: " + e.getMessage(), e);
        }
    }

    public void updateProfile(String newPhone, String newDepartment, String newContactPref) throws InvalidUserException {
        String updatedPhone = (newPhone != null && !newPhone.trim().isEmpty()) ? newPhone.trim() : this.phone;
        String updatedDept = (newDepartment != null && !newDepartment.trim().isEmpty()) ? newDepartment.trim() : this.department;
        String updatedPref = (newContactPref != null && !newContactPref.trim().isEmpty()) ? newContactPref.trim().toUpperCase() : this.contactPreference;

        String sql = "UPDATE users SET phone = ?, department = ?, contact_preference = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, updatedPhone);
            ps.setString(2, updatedDept);
            ps.setString(3, updatedPref);
            ps.setString(4, this.userId);
            if (ps.executeUpdate() == 0) {
                throw new InvalidUserException("Owner record not found in database.");
            }
            this.phone = updatedPhone;
            this.department = updatedDept;
            this.contactPreference = updatedPref;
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
        System.out.println("Staff ID        : " + staffId);
        System.out.println("Department      : " + department);
        System.out.println("Contact Pref    : " + contactPreference);
        System.out.println("Status          : " + status);
        System.out.println("Resources Listed: " + totalResourcesListed);
        System.out.printf("Owner Rating    : %.2f / 5.00%n", reputationRating);
        System.out.println("--------------------------------------------------");
    }

    @Override
    public String getRoleSummary() {
        return String.format("Staff ID: %s | Dept: %s | Listed: %d",
                staffId, department, totalResourcesListed);
    }
}
