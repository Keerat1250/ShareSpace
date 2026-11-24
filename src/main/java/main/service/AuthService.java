package main.service;

import main.exceptions.InvalidUserException;
import main.model.User;
import main.model.UserRole;

/**
 * AuthService
 * Manages active user session, login state, and role authorization.
 */
public class AuthService {
    private final UserService userService;
    private User currentUser;
    private String lastLoginAttemptEmail;
    private boolean lastLoginSuccess;

    public AuthService(UserService userService) {
        this.userService = userService;
        this.currentUser = null;
    }

    /**
     * Authenticates credentials and starts user session.
     * Demonstrates try-finally to guarantee security audit recording regardless of outcome.
     */
    public User login(String email, String password) throws InvalidUserException {
        boolean success = false;
        try {
            User user = userService.authenticate(email, password);
            this.currentUser = user;
            success = true;
            return user;
        } finally {
            // Milestone 1 requirement: try-finally block ensures audit trail is persisted
            this.lastLoginAttemptEmail = (email != null ? email.trim().toLowerCase() : "UNKNOWN");
            this.lastLoginSuccess = success;
        }
    }

    public String getLastLoginAttemptEmail() {
        return lastLoginAttemptEmail;
    }

    public boolean isLastLoginSuccess() {
        return lastLoginSuccess;
    }

    /**
     * Clears session upon logout.
     */
    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean hasRole(UserRole expectedRole) {
        return currentUser != null && currentUser.getRole() == expectedRole;
    }
}
