package main.model;

/**
 * Owner Class
 * Extends User, representing resource owners (faculty, lab in-charges, students) who list items for sharing.
 * Demonstrates:
 * - Inheritance: Extends User base class.
 * - Encapsulation: Protects owner-specific metadata (department, total resources, rating).
 * - Polymorphism: Concrete implementation of displayProfile() and getRoleSpecificSummary().
 */
public class Owner extends User {
    private String staffOrStudentId;
    private String department;
    private String contactPreference;
    private Double reputationRating;
    private Integer totalResourcesListed;

    public Owner() {
        super();
        this.role = UserRole.OWNER;
        this.contactPreference = "EMAIL";
        this.reputationRating = 5.0;
        this.totalResourcesListed = 0;
    }

    public Owner(String userId, String name, String email, String passwordHash, String phone,
                 String staffOrStudentId, String department, String contactPreference) {
        super(userId, name, email, passwordHash, phone, UserRole.OWNER);
        this.staffOrStudentId = (staffOrStudentId != null) ? staffOrStudentId.trim().toUpperCase() : "";
        this.department = (department != null) ? department.trim() : "";
        this.contactPreference = (contactPreference != null) ? contactPreference.trim().toUpperCase() : "EMAIL";
        this.reputationRating = 5.0;
        this.totalResourcesListed = 0;
    }

    // Full constructor
    public Owner(String userId, String name, String email, String passwordHash, String phone,
                 String staffOrStudentId, String department, String contactPreference,
                 Double reputationRating, Integer totalResourcesListed) {
        super(userId, name, email, passwordHash, phone, UserRole.OWNER);
        this.staffOrStudentId = (staffOrStudentId != null) ? staffOrStudentId.trim().toUpperCase() : "";
        this.department = (department != null) ? department.trim() : "";
        this.contactPreference = (contactPreference != null) ? contactPreference.trim().toUpperCase() : "EMAIL";
        this.reputationRating = (reputationRating != null) ? reputationRating : 5.0;
        this.totalResourcesListed = (totalResourcesListed != null) ? totalResourcesListed : 0;
    }

    public void incrementResourceCount() {
        this.totalResourcesListed++;
    }

    public void decrementResourceCount() {
        if (this.totalResourcesListed > 0) {
            this.totalResourcesListed--;
        }
    }

    // Getters and Setters
    public String getStaffOrStudentId() {
        return staffOrStudentId;
    }

    public void setStaffOrStudentId(String staffOrStudentId) {
        this.staffOrStudentId = (staffOrStudentId != null) ? staffOrStudentId.trim().toUpperCase() : "";
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = (department != null) ? department.trim() : "";
    }

    public String getContactPreference() {
        return contactPreference;
    }

    public void setContactPreference(String contactPreference) {
        this.contactPreference = (contactPreference != null) ? contactPreference.trim().toUpperCase() : "EMAIL";
    }

    public Double getReputationRating() {
        return reputationRating;
    }

    public void setReputationRating(Double reputationRating) {
        this.reputationRating = reputationRating;
    }

    public Integer getTotalResourcesListed() {
        return totalResourcesListed;
    }

    public void setTotalResourcesListed(Integer totalResourcesListed) {
        this.totalResourcesListed = totalResourcesListed;
    }

    // Polymorphic implementation
    @Override
    public void displayProfile() {
        System.out.println("+--------------------------------------------------------+");
        System.out.println("|                    OWNER PROFILE                       |");
        System.out.println("+--------------------------------------------------------+");
        System.out.printf("| User ID         : %-36s |%n", userId);
        System.out.printf("| Full Name       : %-36s |%n", name);
        System.out.printf("| University Email: %-36s |%n", email);
        System.out.printf("| Phone Number    : %-36s |%n", phone);
        System.out.printf("| Staff/Student ID: %-36s |%n", staffOrStudentId);
        System.out.printf("| Department      : %-36s |%n", department);
        System.out.printf("| Preferred Comm  : %-36s |%n", contactPreference);
        System.out.printf("| Account Status  : %-36s |%n", status);
        System.out.printf("| Resources Listed: %-36d |%n", totalResourcesListed);
        System.out.printf("| Owner Rating    : %-36.2f |%n", reputationRating);
        System.out.println("+--------------------------------------------------------+");
    }

    @Override
    public String getRoleSpecificSummary() {
        return String.format("Staff/ID: %s | Dept: %s | Listed Resources: %d | Rating: %.1f/5.0",
                staffOrStudentId, department, totalResourcesListed, reputationRating);
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" | Staff/ID: %s | Dept: %s | Listed: %d",
                staffOrStudentId, department, totalResourcesListed);
    }
}