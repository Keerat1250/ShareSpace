package main.ui;

import main.exceptions.InvalidResourceException;
import main.exceptions.InvalidUserException;
import main.model.*;
import main.service.BookingService;
import main.service.ReportService;
import main.service.ResourceService;
import main.service.UserService;
import main.util.ConsoleFormatter;
import main.util.InputValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.Future;

/**
 * AdminMenu
 * Handles all administrator workflows in a plain console interface:
 * Viewing users, inventory, bookings, reports, managing account status,
 * and running milestone concurrency and database demonstrations.
 */
public class AdminMenu {
    private final Admin admin;
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final ReportService reportService;
    private final Scanner scanner;

    public AdminMenu(Admin admin, UserService userService,
                     ResourceService resourceService, BookingService bookingService,
                     ReportService reportService, Scanner scanner) {
        this.admin = admin;
        this.userService = userService;
        this.resourceService = resourceService;
        this.bookingService = bookingService;
        this.reportService = reportService;
        this.scanner = scanner;
    }

    public void display() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("SHARESPACE - ADMINISTRATOR CONTROL PANEL");
            System.out.println("----------------------------------------------------------------");
            System.out.printf("Admin: %s | Code: %s | Privilege: %s%n",
                    admin.getName(), admin.getAdminCode(), admin.getPrivilegeLevel());
            System.out.printf("Total Users: %d | Total Resources: %d | Total Bookings: %d%n",
                    userService.getTotalUsersCount(),
                    resourceService.getTotalResourceCount(),
                    bookingService.getTotalBookingsCount());
            System.out.println("----------------------------------------------------------------");
            System.out.println("1.  View Platform Overview & Key Metrics");
            System.out.println("2.  View All Registered Users");
            System.out.println("3.  View All Students");
            System.out.println("4.  View All Resource Owners");
            System.out.println("5.  View All Resources (Platform Inventory)");
            System.out.println("6.  Search Users & Resources");
            System.out.println("7.  Manage User Account Status (Activate/Suspend)");
            System.out.println("8.  Remove / Deactivate Resource");
            System.out.println("9.  View All Bookings (Audit & Status Filter)");
            System.out.println("10. Generate Platform Executive Report");
            System.out.println("11. Sort & Analyze Resources (Name, Price, Category, Availability)");
            System.out.println("12. View Top 5 Resources (Most Available / Best Rate)");
            System.out.println("13. Concurrency Simulation: 5 Students for 2 Slots (Milestone 3)");
            System.out.println("14. Producer-Consumer Booking Queue Demo (Milestone 4)");
            System.out.println("15. ExecutorService & Callable Analytics Task (Milestone 4)");
            System.out.println("16. Database Status & MySQL Health Check (Milestone 5)");
            System.out.println("0.  Logout");
            System.out.println("----------------------------------------------------------------");

            int choice = InputValidator.readInt(scanner, "Enter your choice", 0, 16);
            System.out.println();

            switch (choice) {
                case 1 -> reportService.displayPlatformMetrics();
                case 2 -> viewAllUsers();
                case 3 -> viewAllStudents();
                case 4 -> viewAllOwners();
                case 5 -> viewAllResources();
                case 6 -> searchUsersAndResources();
                case 7 -> manageUserStatus();
                case 8 -> removeResource();
                case 9 -> viewAllBookings();
                case 10 -> generateExecutiveReport();
                case 11 -> sortResources();
                case 12 -> viewTop5Resources();
                case 13 -> main.concurrency.ConcurrencySimulation.displayTerminalSimulation();
                case 14 -> main.concurrency.ProducerConsumerDemo.displayTerminalDemo();
                case 15 -> runExecutorAnalyticsDemo();
                case 16 -> displayDatabaseHealth();
                case 0 -> {
                    System.out.println("  [INFO] Logging out administrator session...");
                    running = false;
                }
            }
            if (choice != 0) {
                ConsoleFormatter.pause();
            }
        }
    }

    public void viewAllUsers() {
        System.out.println("ALL REGISTERED USERS");
        System.out.println("----------------------------------------------------------------");
        List<User> users = userService.getAllUsers();
        displayUsersTable(users);
    }

    public void viewAllStudents() {
        System.out.println("REGISTERED STUDENTS");
        System.out.println("----------------------------------------------------------------");
        List<Student> students = userService.getAllStudents();
        List<User> userList = new ArrayList<>(students);
        displayUsersTable(userList);
    }

    public void viewAllOwners() {
        System.out.println("REGISTERED RESOURCE OWNERS");
        System.out.println("----------------------------------------------------------------");
        List<Owner> owners = userService.getAllOwners();
        List<User> userList = new ArrayList<>(owners);
        displayUsersTable(userList);
    }

    public void viewAllResources() {
        System.out.println("ALL PLATFORM RESOURCES");
        System.out.println("----------------------------------------------------------------");
        List<Resource> list = resourceService.getAllResources();
        displayResourceTable(list);
    }

    public void searchUsersAndResources() {
        System.out.println("ADMIN SEARCH");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Search Users by Name / Email");
        System.out.println("2. Search Resources by Name / Keyword");
        int sub = InputValidator.readInt(scanner, "Choice", 1, 2);
        String q = InputValidator.readString(scanner, "Query", false);

        if (sub == 1) {
            List<User> matches = new ArrayList<>();
            for (User u : userService.getAllUsers()) {
                if (u.getName().toLowerCase().contains(q.toLowerCase()) ||
                    u.getEmail().toLowerCase().contains(q.toLowerCase())) {
                    matches.add(u);
                }
            }
            displayUsersTable(matches);
        } else {
            List<Resource> matches = resourceService.searchByName(q);
            displayResourceTable(matches);
        }
    }

    public void manageUserStatus() {
        System.out.println("MANAGE USER ACCOUNT STATUS");
        System.out.println("----------------------------------------------------------------");
        String uid = InputValidator.readString(scanner, "Enter User ID (e.g. STU-103)", false);
        User user = userService.getUserById(uid);
        if (user == null) {
            System.out.println("  [ERROR] User not found with ID: " + uid);
            return;
        }

        System.out.println("User: " + user.getName() + " | Current Status: " + user.getStatus());
        System.out.println("1. ACTIVE");
        System.out.println("2. SUSPENDED");
        int choice = InputValidator.readInt(scanner, "Select new status", 1, 2);
        String newStatus = (choice == 1) ? "ACTIVE" : "SUSPENDED";

        try {
            userService.updateUserStatus(uid, newStatus);
            System.out.println("  [SUCCESS] User status updated to " + newStatus);
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
    }

    public void removeResource() {
        System.out.println("REMOVE / DEACTIVATE RESOURCE");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null) {
            System.out.println("  [ERROR] Resource not found with ID: " + resId);
            return;
        }

        if (bookingService.hasActiveBookingsForResource(resId)) {
            System.out.println("  [ERROR] Cannot remove resource: Active borrowings exist!");
            return;
        }

        boolean confirm = InputValidator.readConfirmation(scanner, "Confirm deletion of " + res.getName() + "?");
        if (confirm) {
            try {
                resourceService.deleteResource(resId);
                System.out.println("  [SUCCESS] Resource successfully removed.");
            } catch (InvalidResourceException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            }
        }
    }

    public void viewAllBookings() {
        System.out.println("ALL PLATFORM BOOKINGS");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. All Bookings");
        System.out.println("2. PENDING Only");
        System.out.println("3. APPROVED Only");
        System.out.println("4. RETURNED Only");
        int filterChoice = InputValidator.readInt(scanner, "Filter Choice", 1, 4);

        List<Booking> all = bookingService.getAllBookings();
        List<Booking> filtered = new ArrayList<>();
        BookingStatus targetStatus = switch (filterChoice) {
            case 2 -> BookingStatus.PENDING;
            case 3 -> BookingStatus.APPROVED;
            case 4 -> BookingStatus.RETURNED;
            default -> null;
        };

        for (Booking b : all) {
            if (targetStatus == null || b.getStatus() == targetStatus) {
                filtered.add(b);
            }
        }
        displayBookingTable(filtered);
    }

    public void generateExecutiveReport() {
        System.out.println("PLATFORM EXECUTIVE REPORT");
        System.out.println("----------------------------------------------------------------");
        String report = reportService.generatePlatformSummaryReport();
        System.out.println(report);
    }

    public void sortResources() {
        System.out.println("SORT & ANALYZE INVENTORY");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Natural Order: Name (A-Z) [Comparable]");
        System.out.println("2. Reverse Order: Name (Z-A) [Comparator]");
        System.out.println("3. Daily Rental Fee (Lowest First)");
        System.out.println("4. Daily Rental Fee (Highest First)");
        System.out.println("5. Category (Alphabetical)");
        System.out.println("6. Available Quantity (Highest First)");
        int choice = InputValidator.readInt(scanner, "Choice", 1, 6);

        List<Resource> sorted = switch (choice) {
            case 1 -> resourceService.getResourcesSortedByName();
            case 2 -> resourceService.getResourcesSortedByName(false);
            case 3 -> resourceService.getResourcesSortedByPrice(true);
            case 4 -> resourceService.getResourcesSortedByPrice(false);
            case 5 -> resourceService.getResourcesSortedByCategory();
            case 6 -> resourceService.getResourcesSortedByAvailability();
            default -> resourceService.getAllResources();
        };

        displayResourceTable(sorted);
    }

    public void viewTop5Resources() {
        System.out.println("TOP 5 RECORDS EXTRACTION");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Top 5 Most Available Resources");
        System.out.println("2. Top 5 Most Affordable Resources");
        int choice = InputValidator.readInt(scanner, "Choice", 1, 2);

        List<Resource> list = (choice == 1)
                ? resourceService.getTop5AvailableResources()
                : resourceService.getTop5AffordableResources();

        displayResourceTable(list);
    }

    public void runExecutorAnalyticsDemo() {
        System.out.println("EXECUTORSERVICE & CALLABLE ANALYTICS DEMO (MILESTONE 4)");
        System.out.println("----------------------------------------------------------------");
        System.out.println("Submitting asynchronous InventoryAnalyticsTask to ExecutorService fixed thread pool...");

        main.concurrency.ExecutorAnalyticsService execService = new main.concurrency.ExecutorAnalyticsService(3);
        try {
            Future<Map<String, Object>> future = execService.submitAnalyticsTask(
                    resourceService.getAllResources(),
                    bookingService.getAllBookings()
            );

            System.out.println("Task submitted. Waiting for Future.get()...");
            Map<String, Object> results = future.get();

            System.out.println("  [SUCCESS] Analytics Computed Asynchronously via Worker Thread:");
            System.out.println("  - Worker Thread Name    : " + results.get("computedByThread"));
            System.out.println("  - Distinct Items        : " + results.get("totalDistinctResources"));
            System.out.println("  - Total Physical Units  : " + results.get("totalPhysicalUnits"));
            System.out.println("  - Available Units       : " + results.get("availableUnits"));
            System.out.println("  - Checked Out Units     : " + results.get("checkedOutUnits"));
            System.out.printf("  - Utilization Rate      : %.2f%%%n", results.get("utilizationPercentage"));
            System.out.println("  - Pending Queue Requests: " + results.get("pendingBookingRequests"));

        } catch (Exception e) {
            System.out.println("  [ERROR] Analytics execution failed: " + e.getMessage());
        } finally {
            execService.shutdown(2);
            System.out.println("  [INFO] ExecutorService shutdown completed.");
        }
    }

    public void displayDatabaseHealth() {
        System.out.println("DATABASE HEALTH CHECK (MILESTONE 5)");
        System.out.println("----------------------------------------------------------------");
        boolean ok = main.database.DBConnection.isAvailable();
        if (ok) {
            System.out.println("  [SUCCESS] Live connection established to MySQL Database.");
            System.out.println("  [INFO] Tables Verified: users, resources, bookings, transactions, reports.");
        } else {
            System.out.println("  [WARNING] MySQL Database connection offline.");
            System.out.println("  [INFO] Application is operating in resilient in-memory collections mode.");
        }
    }

    public void displayUsersTable(List<User> users) {
        String[] headers = {"User ID", "Full Name", "University Email", "Role", "Status", "Phone"};
        int[] widths = {10, 20, 26, 10, 10, 13};
        List<String[]> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(new String[]{
                    u.getUserId(),
                    u.getName(),
                    u.getEmail(),
                    u.getRole().name(),
                    u.getStatus(),
                    u.getPhone()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }

    public void displayResourceTable(List<Resource> list) {
        String[] headers = {"ID", "Resource Name", "Category", "Available", "Rate/Day", "Owner", "Location"};
        int[] widths = {9, 26, 14, 11, 10, 16, 16};
        List<String[]> rows = new ArrayList<>();
        for (Resource r : list) {
            rows.add(new String[]{
                    r.getResourceId(),
                    r.getName(),
                    r.getCategory().name(),
                    r.getAvailableQuantity() + " / " + r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("$%.2f", r.getPricePerDay()) : "Free",
                    r.getOwnerName(),
                    r.getLocation()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }

    public void displayBookingTable(List<Booking> bookings) {
        String[] headers = {"Booking ID", "Student Name", "Resource Name", "Start Date", "Status", "Owner"};
        int[] widths = {12, 18, 24, 12, 11, 16};
        List<String[]> rows = new ArrayList<>();
        for (Booking b : bookings) {
            rows.add(new String[]{
                    b.getBookingId(),
                    b.getStudentName(),
                    b.getResourceName(),
                    b.getStartDate().toString(),
                    b.getStatus().name(),
                    b.getOwnerName()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }
}