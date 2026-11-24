package main.service;

import main.dao.UserDAO;
import main.database.DBConnection;
import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidUserException;
import main.model.*;
import main.util.InputValidator;
import main.util.PasswordUtil;

import java.sql.SQLException;
import java.util.*;

/**
 * UserService
 * Manages user accounts, authentication, profile updates, and role-based listings.
 * Milestone 2 & Milestone 5 integration:
 * - HashMap: Quick lookups by User ID and Email.
 * - HashSet: Unique email validation.
 * - ArrayList: Sorting and filtering of user lists.
 * - UserDAO: MySQL database persistence with relational mapping.
 */
public class UserService {
    private final Map<String, User> userMap;        // Map User ID -> User
    private final Map<String, User> emailMap;       // Map Email -> User
    private final Set<String> registeredEmails;     // Set of unique emails
    private final UserDAO userDAO;
    private int userSequence = 104;

    public UserService() {
        this.userMap = new HashMap<>();
        this.emailMap = new HashMap<>();
        this.registeredEmails = new HashSet<>();
        this.userDAO = new UserDAO();
        seedInitialUsers();
        syncFromDatabase();
    }

    private void syncFromDatabase() {
        if (DBConnection.isAvailable()) {
            try {
                List<User> dbUsers = userDAO.findAll();
                for (User u : dbUsers) {
                    registeredEmails.add(u.getEmail().toLowerCase());
                    userMap.put(u.getUserId(), u);
                    emailMap.put(u.getEmail().toLowerCase(), u);
                    try {
                        String numPart = u.getUserId().replaceAll("\\D", "");
                        if (!numPart.isEmpty()) {
                            int val = Integer.parseInt(numPart);
                            if (val >= userSequence) {
                                userSequence = val;
                            }
                        }
                    } catch (Exception ignored) {}
                }
            } catch (SQLException ignored) {
            }
        }
    }

    private synchronized String generateUserId(UserRole role) {
        userSequence++;
        String prefix = switch (role) {
            case STUDENT -> "STU-";
            case OWNER -> "OWN-";
            case ADMIN -> "ADM-";
        };
        return prefix + userSequence;
    }

    private void seedInitialUsers() {
        try {
            // Seed Default System Admin
            Admin admin = new Admin(
                    "ADM-100",
                    "Dr. Arvind Sharma",
                    "admin@sharespace.edu",
                    PasswordUtil.hashPassword("Admin@123"),
                    "9876543210",
                    "ADM-SUPER-01",
                    "SUPER_ADMIN",
                    "Director of Academic Infrastructure"
            );
            registerUserInternal(admin);

            // Seed Sample Owner 1: Prof. Priya Nair
            Owner owner1 = new Owner(
                    "OWN-101",
                    "Prof. Priya Nair",
                    "priya@college.edu",
                    PasswordUtil.hashPassword("Priya@123"),
                    "9822334455",
                    "FAC-ECE-402",
                    "Electronics & Communication Engineering",
                    "EMAIL",
                    4.9,
                    3
            );
            registerUserInternal(owner1);

            // Seed Sample Owner 2: Amit Kumar (Media & Innovation Lab)
            Owner owner2 = new Owner(
                    "OWN-102",
                    "Amit Kumar",
                    "amit@college.edu",
                    PasswordUtil.hashPassword("Amit@123"),
                    "9833445566",
                    "STAFF-MED-12",
                    "Central Media & Innovation Lab",
                    "PHONE",
                    4.8,
                    3
            );
            registerUserInternal(owner2);

            // Seed Sample Student 1: Rahul Verma
            Student student1 = new Student(
                    "STU-103",
                    "Rahul Verma",
                    "rahul@college.edu",
                    PasswordUtil.hashPassword("Rahul@123"),
                    "9844556677",
                    "CS2023-045",
                    "Computer Science & Engineering",
                    "3rd Year",
                    3,
                    0,
                    4.9
            );
            registerUserInternal(student1);

            // Seed Sample Student 2: Sneha Patel
            Student student2 = new Student(
                    "STU-104",
                    "Sneha Patel",
                    "sneha@college.edu",
                    PasswordUtil.hashPassword("Sneha@123"),
                    "9855667788",
                    "ME2024-012",
                    "Mechanical Engineering",
                    "2nd Year",
                    3,
                    0,
                    4.7
            );
            registerUserInternal(student2);

        } catch (DuplicateRecordException | InvalidUserException e) {
            System.err.println("Error initializing seed users: " + e.getMessage());
        }
    }

    private void registerUserInternal(User user) throws DuplicateRecordException, InvalidUserException {
        if (user == null) {
            throw new InvalidUserException("User object cannot be null.");
        }
        String email = user.getEmail().toLowerCase();
        if (registeredEmails.contains(email)) {
            throw new DuplicateRecordException("A user with email '" + email + "' is already registered.");
        }
        registeredEmails.add(email);
        userMap.put(user.getUserId(), user);
        emailMap.put(email, user);
    }

    /**
     * Registers a new Student account after validation.
     */
    public Student registerStudent(String name, String email, String password, String phone,
                                   String rollNumber, String department, String academicYear)
            throws DuplicateRecordException, InvalidUserException {

        if (!InputValidator.isValidEmail(email)) {
            throw new InvalidUserException("Invalid email format provided.");
        }
        if (password == null || password.trim().length() < 6) {
            throw new InvalidUserException("Password must contain at least 6 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (registeredEmails.contains(normalizedEmail)) {
            throw new DuplicateRecordException("Account already exists with email: " + normalizedEmail);
        }

        String userId = generateUserId(UserRole.STUDENT);
        String passHash = PasswordUtil.hashPassword(password);
        String normName = InputValidator.normalizeName(name);

        Student student = new Student(userId, normName, normalizedEmail, passHash, phone, rollNumber, department, academicYear);
        registerUserInternal(student);

        if (DBConnection.isAvailable()) {
            try {
                userDAO.save(student);
            } catch (SQLException e) {
                registeredEmails.remove(normalizedEmail);
                userMap.remove(userId);
                emailMap.remove(normalizedEmail);
                throw new DuplicateRecordException("Database error saving student: " + e.getMessage(), e);
            }
        }
        return student;
    }

    /**
     * Registers a new Owner account after validation.
     */
    public Owner registerOwner(String name, String email, String password, String phone,
                               String staffOrStudentId, String department, String contactPreference)
            throws DuplicateRecordException, InvalidUserException {

        if (!InputValidator.isValidEmail(email)) {
            throw new InvalidUserException("Invalid email format provided.");
        }
        if (password == null || password.trim().length() < 6) {
            throw new InvalidUserException("Password must contain at least 6 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (registeredEmails.contains(normalizedEmail)) {
            throw new DuplicateRecordException("Account already exists with email: " + normalizedEmail);
        }

        String userId = generateUserId(UserRole.OWNER);
        String passHash = PasswordUtil.hashPassword(password);
        String normName = InputValidator.normalizeName(name);

        Owner owner = new Owner(userId, normName, normalizedEmail, passHash, phone, staffOrStudentId, department, contactPreference);
        registerUserInternal(owner);

        if (DBConnection.isAvailable()) {
            try {
                userDAO.save(owner);
            } catch (SQLException e) {
                registeredEmails.remove(normalizedEmail);
                userMap.remove(userId);
                emailMap.remove(normalizedEmail);
                throw new DuplicateRecordException("Database error saving owner: " + e.getMessage(), e);
            }
        }
        return owner;
    }

    /**
     * Authenticates a user given email and password.
     */
    public User authenticate(String email, String password) throws InvalidUserException {
        if (email == null || password == null) {
            throw new InvalidUserException("Email and password are required.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        User user = emailMap.get(normalizedEmail);
        if (user == null && DBConnection.isAvailable()) {
            try {
                user = userDAO.findByEmail(normalizedEmail);
                if (user != null) {
                    registeredEmails.add(user.getEmail().toLowerCase());
                    userMap.put(user.getUserId(), user);
                    emailMap.put(user.getEmail().toLowerCase(), user);
                }
            } catch (SQLException ignored) {
            }
        }
        if (user == null) {
            throw new InvalidUserException("No registered account found with email: " + normalizedEmail);
        }
        if (!user.isActive()) {
            throw new InvalidUserException("This account is currently " + user.getStatus() + ". Please contact administrator.");
        }
        if (!PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new InvalidUserException("Incorrect password. Please verify your credentials.");
        }
        return user;
    }

    public User getUserById(String userId) {
        if (userId == null) return null;
        return userMap.get(userId.trim());
    }

    public User getUserByEmail(String email) {
        if (email == null) return null;
        return emailMap.get(email.trim().toLowerCase());
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(userMap.values());
    }

    public List<Student> getAllStudents() {
        List<Student> students = new ArrayList<>();
        for (User u : userMap.values()) {
            if (u instanceof Student s) {
                students.add(s);
            }
        }
        return students;
    }

    public List<Owner> getAllOwners() {
        List<Owner> owners = new ArrayList<>();
        for (User u : userMap.values()) {
            if (u instanceof Owner o) {
                owners.add(o);
            }
        }
        return owners;
    }

    public boolean updateUserStatus(String userId, String newStatus) throws InvalidUserException {
        User user = getUserById(userId);
        if (user == null) {
            throw new InvalidUserException("User with ID '" + userId + "' does not exist.");
        }
        if (user.getRole() == UserRole.ADMIN) {
            throw new InvalidUserException("Cannot alter system administrator status.");
        }
        user.setStatus(newStatus);
        if (DBConnection.isAvailable()) {
            try {
                userDAO.updateStatus(userId, newStatus);
            } catch (SQLException ignored) {
            }
        }
        return true;
    }

    public int getTotalUsersCount() {
        return userMap.size();
    }
}
