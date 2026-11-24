package main.model;

/**
 * UserRole
 * Represents the primary authorization roles in the ShareSpace platform.
 */
public enum UserRole {
    STUDENT("Student"),
    OWNER("Resource Owner"),
    ADMIN("System Administrator");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}