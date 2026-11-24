package main.ui;

import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidUserException;
import main.model.*;
import main.service.AuthService;
import main.service.BookingService;
import main.service.ReportService;
import main.service.ResourceService;
import main.service.UserService;
import main.util.ConsoleFormatter;
import main.util.InputValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * MainMenu
 * Top-level plain console menu for ShareSpace.
 * Provides account registration, login, resource browsing, and search.
 */
public class MainMenu {
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final AuthService authService;
    private final ReportService reportService;
    private final Scanner scanner;

    public MainMenu(UserService userService, ResourceService resourceService,
                    BookingService bookingService, AuthService authService,
                    ReportService reportService, Scanner scanner) {
        this.userService = userService;
        this.resourceService = resourceService;
        this.bookingService = bookingService;
        this.authService = authService;
        this.reportService = reportService;
        this.scanner = scanner;
    }

    public void display() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("SHARESPACE");
            System.out.println("College Resource Sharing Management System");
            System.out.println();
            System.out.println("MAIN MENU");
            System.out.println();
            System.out.println("1. Register New Account");
            System.out.println("2. Login");
            System.out.println("3. Browse Available Resources");
            System.out.println("4. Search Resources");
            System.out.println("5. About ShareSpace");
            System.out.println("0. Exit");
            System.out.println();

            int choice = InputValidator.readInt(scanner, "Enter your choice", 0, 5);
            System.out.println();

            switch (choice) {
                case 1 -> register();
                case 2 -> login();
                case 3 -> browseResources();
                case 4 -> searchResources();
                case 5 -> showAbout();
                case 0 -> {
                    boolean confirm = InputValidator.readConfirmation(scanner, "Are you sure you want to exit ShareSpace?");
                    if (confirm) {
                        System.out.println("\nThank you for using ShareSpace.");
                        running = false;
                    }
                }
            }
        }
    }

    public void register() {
        System.out.println("USER REGISTRATION - SHARESPACE");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Student Borrower");
        System.out.println("2. Resource Owner / Faculty");
        System.out.println("3. Administrator (Restricted)");
        System.out.println("0. Back to Main Menu");
        System.out.println();

        int roleChoice = InputValidator.readInt(scanner, "Enter role choice", 0, 3);
        if (roleChoice == 0) return;

        if (roleChoice == 3) {
            System.out.println("  [ERROR] Administrator accounts cannot be self-registered.");
            System.out.println("  [INFO] Please use the predefined administrator account.");
            ConsoleFormatter.pause();
            return;
        }

        String name = InputValidator.readString(scanner, "Full Legal Name", false);
        String email = InputValidator.readEmail(scanner, "University Email");
        String password = InputValidator.readPassword(scanner, "Create Password (min 6 characters)", 6);
        String phone = InputValidator.readString(scanner, "Phone Number", false);

        if (roleChoice == 1) {
            String rollNumber = InputValidator.readString(scanner, "Roll / Registration Number", false);
            String department = InputValidator.readString(scanner, "Academic Department (e.g. Computer Science)", false);
            String year = InputValidator.readString(scanner, "Academic Year (e.g. 1st, 2nd, 3rd, 4th Year)", false);

            try {
                Student student = userService.registerStudent(name, email, password, phone, rollNumber, department, year);
                System.out.println("  [SUCCESS] Student registered successfully! Assigned User ID: " + student.getUserId());
                System.out.println("  [INFO] You can now log in using your email and password.");
            } catch (DuplicateRecordException | InvalidUserException e) {
                System.out.println("  [ERROR] Registration failed: " + e.getMessage());
            }
        } else {
            String staffId = InputValidator.readString(scanner, "Staff / Faculty ID", false);
            String department = InputValidator.readString(scanner, "Department / Facility", false);
            String contactPref = InputValidator.readString(scanner, "Preferred Contact Channel (EMAIL/PHONE)", false);

            try {
                Owner owner = userService.registerOwner(name, email, password, phone, staffId, department, contactPref);
                System.out.println("  [SUCCESS] Resource Owner registered successfully! Assigned User ID: " + owner.getUserId());
                System.out.println("  [INFO] You can now log in to list resources.");
            } catch (DuplicateRecordException | InvalidUserException e) {
                System.out.println("  [ERROR] Registration failed: " + e.getMessage());
            }
        }
        ConsoleFormatter.pause();
    }

    public void login() {
        System.out.println("USER LOGIN - SHARESPACE");
        System.out.println("----------------------------------------------------------------");
        String email = InputValidator.readEmail(scanner, "University Email");
        String password = InputValidator.readPassword(scanner, "Password", 1);

        try {
            User user = authService.login(email, password);
            System.out.println("  [SUCCESS] Login successful! Welcome, " + user.getName() + " [" + user.getRole() + "]");

            switch (user.getRole()) {
                case STUDENT -> {
                    StudentMenu sMenu = new StudentMenu((Student) user, userService, resourceService, bookingService, scanner);
                    sMenu.display();
                }
                case OWNER -> {
                    OwnerMenu oMenu = new OwnerMenu((Owner) user, userService, resourceService, bookingService, scanner);
                    oMenu.display();
                }
                case ADMIN -> {
                    AdminMenu aMenu = new AdminMenu((Admin) user, userService, resourceService, bookingService, reportService, scanner);
                    aMenu.display();
                }
            }

            authService.logout();

        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] Authentication failed: " + e.getMessage());
            ConsoleFormatter.pause();
        }
    }

    public void browseResources() {
        System.out.println("AVAILABLE CAMPUS RESOURCES");
        System.out.println("----------------------------------------------------------------");
        List<Resource> list = resourceService.getAvailableResources();
        displayPublicResourceTable(list);
        ConsoleFormatter.pause();
    }

    public void searchResources() {
        System.out.println("SEARCH RESOURCES");
        System.out.println("----------------------------------------------------------------");
        String query = InputValidator.readString(scanner, "Enter resource name or keyword to search", false);
        List<Resource> results = resourceService.searchByName(query);
        displayPublicResourceTable(results);
        ConsoleFormatter.pause();
    }

    public void showAbout() {
        System.out.println("ABOUT SHARESPACE");
        System.out.println("----------------------------------------------------------------");
        System.out.println("ShareSpace is a College Resource Sharing Management System.");
        System.out.println("It allows college students, faculty and staff to share, borrow and");
        System.out.println("manage academic resources such as laptops, lab equipment, books and spaces.");
        System.out.println();
        System.out.println("Key Modules:");
        System.out.println("1. Milestone 1: OOP, Inheritance, Polymorphism, Eligible Interface, Exceptions");
        System.out.println("2. Milestone 2: Collections (ArrayList, HashMap, HashSet, Iterators, Comparators)");
        System.out.println("3. Milestone 3: Multithreading & Synchronization (Thread safety, Race prevention)");
        System.out.println("4. Milestone 4: Producer-Consumer Booking Queue & ExecutorService Analytics");
        System.out.println("5. Milestone 5: JDBC & MySQL Database Persistence with ACID Transactions");
        System.out.println("----------------------------------------------------------------");
        ConsoleFormatter.pause();
    }

    public void displayPublicResourceTable(List<Resource> list) {
        String[] headers = {"ID", "Resource Name", "Category", "Available", "Rate/Day", "Location", "Owner"};
        int[] widths = {9, 26, 14, 11, 10, 18, 16};
        List<String[]> rows = new ArrayList<>();
        for (Resource r : list) {
            rows.add(new String[]{
                    r.getResourceId(),
                    r.getName(),
                    r.getCategory().name(),
                    r.getAvailableQuantity() + " / " + r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("$%.2f", r.getPricePerDay()) : "Free",
                    r.getLocation(),
                    r.getOwnerName()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }
}