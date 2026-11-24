package main.model;

/**
 * Admin Class
 * Extends User, representing system administrators with full platform governance privileges.
 * Predefined account only; cannot be registered by regular public users.
 */
public class Admin extends User {
    private String adminCode;
    private String privilegeLevel;
    private String department;

    public Admin() {
        super();
        this.role = UserRole.ADMIN;
        this.privilegeLevel = "SUPER_ADMIN";
        this.department = "Campus Resource Administration";
    }

    public Admin(String userId, String name, String email, String passwordHash, String phone,
                 String adminCode, String privilegeLevel, String department) {
        super(userId, name, email, passwordHash, phone, UserRole.ADMIN);
        this.adminCode = (adminCode != null) ? adminCode.trim() : "ADM-001";
        this.privilegeLevel = (privilegeLevel != null) ? privilegeLevel.trim() : "SUPER_ADMIN";
        this.department = (department != null) ? department.trim() : "Campus Resource Administration";
    }

    public String getAdminCode() {
        return adminCode;
    }

    public void setAdminCode(String adminCode) {
        this.adminCode = (adminCode != null) ? adminCode.trim() : "";
    }

    public String getPrivilegeLevel() {
        return privilegeLevel;
    }

    public void setPrivilegeLevel(String privilegeLevel) {
        this.privilegeLevel = privilegeLevel;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    @Override
    public void displayProfile() {
        System.out.println("+--------------------------------------------------------+");
        System.out.println("|                  ADMINISTRATOR PROFILE                 |");
        System.out.println("+--------------------------------------------------------+");
        System.out.printf("| User ID         : %-36s |%n", userId);
        System.out.printf("| Full Name       : %-36s |%n", name);
        System.out.printf("| University Email: %-36s |%n", email);
        System.out.printf("| Phone Number    : %-36s |%n", phone);
        System.out.printf("| Admin Code      : %-36s |%n", adminCode);
        System.out.printf("| Privilege Level : %-36s |%n", privilegeLevel);
        System.out.printf("| Department      : %-36s |%n", department);
        System.out.printf("| Status          : %-36s |%n", status);
        System.out.println("+--------------------------------------------------------+");
    }

    @Override
    public String getRoleSpecificSummary() {
        return String.format("Admin Code: %s | Level: %s | Division: %s",
                adminCode, privilegeLevel, department);
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" | AdminCode: %s | Level: %s", adminCode, privilegeLevel);
    }
}