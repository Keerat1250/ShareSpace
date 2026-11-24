package main.model;

/**
 * Student Class
 * Extends User, representing student borrowers in the ShareSpace system.
 * Demonstrates:
 * - Inheritance: Inherits attributes and authentication from User.
 * - Encapsulation: Manages student-specific fields (rollNumber, department, borrowLimit).
 * - Polymorphism: Concrete implementation of displayProfile() and getRoleSpecificSummary().
 * - Wrapper Classes: Uses Integer for borrowLimit and Double for reputationScore.
 */
public class Student extends User {
    private String rollNumber;
    private String department;
    private String academicYear;
    private Integer borrowLimit;       // Wrapper class Integer
    private Integer activeBookingsCount; // Wrapper class Integer
    private Double reputationScore;     // Wrapper class Double

    public Student() {
        super();
        this.role = UserRole.STUDENT;
        this.borrowLimit = 3;
        this.activeBookingsCount = 0;
        this.reputationScore = 5.0;
    }

    public Student(String userId, String name, String email, String passwordHash, String phone,
                   String rollNumber, String department, String academicYear) {
        super(userId, name, email, passwordHash, phone, UserRole.STUDENT);
        this.rollNumber = (rollNumber != null) ? rollNumber.trim().toUpperCase() : "";
        this.department = (department != null) ? department.trim() : "";
        this.academicYear = (academicYear != null) ? academicYear.trim() : "";
        this.borrowLimit = 3;
        this.activeBookingsCount = 0;
        this.reputationScore = 5.0;
    }

    // Full constructor
    public Student(String userId, String name, String email, String passwordHash, String phone,
                   String rollNumber, String department, String academicYear,
                   Integer borrowLimit, Integer activeBookingsCount, Double reputationScore) {
        super(userId, name, email, passwordHash, phone, UserRole.STUDENT);
        this.rollNumber = (rollNumber != null) ? rollNumber.trim().toUpperCase() : "";
        this.department = (department != null) ? department.trim() : "";
        this.academicYear = (academicYear != null) ? academicYear.trim() : "";
        this.borrowLimit = (borrowLimit != null && borrowLimit > 0) ? borrowLimit : 3;
        this.activeBookingsCount = (activeBookingsCount != null && activeBookingsCount >= 0) ? activeBookingsCount : 0;
        this.reputationScore = (reputationScore != null) ? reputationScore : 5.0;
    }

    public boolean canBorrow() {
        return isActive() && (activeBookingsCount < borrowLimit);
    }

    public void incrementActiveBookings() {
        this.activeBookingsCount++;
    }

    public void decrementActiveBookings() {
        if (this.activeBookingsCount > 0) {
            this.activeBookingsCount--;
        }
    }

    // Getters and Setters
    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = (rollNumber != null) ? rollNumber.trim().toUpperCase() : "";
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = (department != null) ? department.trim() : "";
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = (academicYear != null) ? academicYear.trim() : "";
    }

    public Integer getBorrowLimit() {
        return borrowLimit;
    }

    public void setBorrowLimit(Integer borrowLimit) {
        this.borrowLimit = borrowLimit;
    }

    public Integer getActiveBookingsCount() {
        return activeBookingsCount;
    }

    public void setActiveBookingsCount(Integer activeBookingsCount) {
        this.activeBookingsCount = activeBookingsCount;
    }

    public Double getReputationScore() {
        return reputationScore;
    }

    public void setReputationScore(Double reputationScore) {
        this.reputationScore = reputationScore;
    }

    // Polymorphic implementation
    @Override
    public void displayProfile() {
        System.out.println("+--------------------------------------------------------+");
        System.out.println("|                   STUDENT PROFILE                      |");
        System.out.println("+--------------------------------------------------------+");
        System.out.printf("| User ID         : %-36s |%n", userId);
        System.out.printf("| Full Name       : %-36s |%n", name);
        System.out.printf("| University Email: %-36s |%n", email);
        System.out.printf("| Phone Number    : %-36s |%n", phone);
        System.out.printf("| Roll / Reg No   : %-36s |%n", rollNumber);
        System.out.printf("| Department      : %-36s |%n", department);
        System.out.printf("| Academic Year   : %-36s |%n", academicYear);
        System.out.printf("| Account Status  : %-36s |%n", status);
        System.out.printf("| Borrow Limit    : %-36d |%n", borrowLimit);
        System.out.printf("| Active Bookings : %-36d |%n", activeBookingsCount);
        System.out.printf("| Reputation      : %-36.2f |%n", reputationScore);
        System.out.println("+--------------------------------------------------------+");
    }

    @Override
    public String getRoleSpecificSummary() {
        return String.format("Roll: %s | Dept: %s (%s) | Active Bookings: %d/%d",
                rollNumber, department, academicYear, activeBookingsCount, borrowLimit);
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" | Roll: %s | Dept: %s | Active: %d/%d",
                rollNumber, department, activeBookingsCount, borrowLimit);
    }
}