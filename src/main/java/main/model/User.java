package main.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * User (Abstract Base Class)
 * Demonstrates:
 * - Abstraction: Cannot be directly instantiated; defines role-specific abstract behaviors.
 * - Encapsulation: Strict private fields with validated getters and setters.
 * - Polymorphism: Extended by Student, Owner, and Admin.
 * - String Manipulation: trim(), toLowerCase(), equalsIgnoreCase().
 */
public abstract class User {
    protected String userId;
    protected String name;
    protected String email;
    protected String passwordHash;
    protected String phone;
    protected UserRole role;
    protected String status; // ACTIVE, SUSPENDED, PENDING
    protected LocalDateTime createdAt;

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Default Constructor
    public User() {
        this.status = "ACTIVE";
        this.createdAt = LocalDateTime.now();
    }

    // Parameterized Constructor
    public User(String userId, String name, String email, String passwordHash, String phone, UserRole role) {
        this.userId = (userId != null) ? userId.trim() : null;
        this.name = (name != null) ? name.trim() : "";
        this.email = (email != null) ? email.trim().toLowerCase() : "";
        this.passwordHash = passwordHash;
        this.phone = (phone != null) ? phone.trim() : "";
        this.role = role;
        this.status = "ACTIVE";
        this.createdAt = LocalDateTime.now();
    }

    // Abstract methods demonstrating Abstraction & Polymorphism
    public abstract void displayProfile();
    public abstract String getRoleSpecificSummary();

    // Encapsulation: Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = (userId != null) ? userId.trim() : null;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null) {
            this.name = name.trim();
        }
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null) {
            this.email = email.trim().toLowerCase();
        }
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone != null) {
            this.phone = phone.trim();
        }
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = (status != null) ? status.trim().toUpperCase() : "ACTIVE";
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(this.status);
    }

    // Method Overriding
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(email != null ? email.toLowerCase() : "", 
                              user.email != null ? user.email.toLowerCase() : "");
    }

    @Override
    public int hashCode() {
        return Objects.hash(email != null ? email.toLowerCase() : "");
    }

    @Override
    public String toString() {
        return String.format("[%s] ID: %s | Name: %s | Email: %s | Status: %s",
                role != null ? role.getDisplayName() : "Unknown", userId, name, email, status);
    }
}