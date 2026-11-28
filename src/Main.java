import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * Central entry point and console controller for ShareSpace.
 * Handles all menus, user input, role routing, and calls to supporting model/DB classes.
 */
public class Main {
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   SHARESPACE - College Resource Sharing System   ");
        System.out.println("==================================================");

        if (!DBConnection.testConnection()) {
            System.out.println("  [ERROR] MySQL connection failed: " + DBConnection.getLastError());
            if (!DBConnection.isPropertiesConfigured()) {
                System.out.println("  [ERROR] Configure database.properties (see database.properties.example).");
            }
        }

        boolean running = true;
        while (running) {
            System.out.println("\nMAIN MENU");
            System.out.println("1. Register New Account");
            System.out.println("2. Login");
            System.out.println("3. Browse Available Resources");
            System.out.println("4. Search Resources");
            System.out.println("5. About ShareSpace");
            System.out.println("0. Exit");

            if (!scanner.hasNextLine()) break;
            int choice = readInt("Enter choice", 0, 5);
            System.out.println();

            switch (choice) {
                case 1:
                    registerMenu();
                    break;
                case 2:
                    loginMenu();
                    break;
                case 3:
                    browseAvailableResources();
                    break;
                case 4:
                    searchResources();
                    break;
                case 5:
                    showAbout();
                    break;
                case 0:
                    if (readYesNo("Are you sure you want to exit?")) {
                        running = false;
                    }
                    break;
            }
        }

        scanner.close();
        System.out.println("Thank you for using ShareSpace.");
    }

    // =========================================================================
    // REGISTRATION & LOGIN
    // =========================================================================

    private static void registerMenu() {
        System.out.println("USER REGISTRATION");
        System.out.println("1. Student Borrower");
        System.out.println("2. Resource Owner / Faculty");
        System.out.println("0. Back");

        int roleChoice = readInt("Select role", 0, 2);
        if (roleChoice == 0) return;

        String name = readText("Full Name", false);
        String email = readEmail("University Email");
        String password = readPassword("Create Password (min 6 chars)", 6);
        String phone = readPhone("Phone Number (10 digits)");

        try {
            if (roleChoice == 1) {
                String roll = readText("Roll Number", false);
                String dept = readText("Department", false);
                Student s = Student.register(name, email, password, phone, roll, dept);
                System.out.println("  [SUCCESS] Student registered! User ID: " + s.getUserId());
            } else {
                String dept = readText("Department", false);
                Owner o = Owner.register(name, email, password, phone, dept);
                System.out.println("  [SUCCESS] Resource Owner registered! User ID: " + o.getUserId());
            }
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] Registration failed: " + e.getMessage());
        }
        pause();
    }

    private static void loginMenu() {
        System.out.println("USER LOGIN");
        String email = readEmail("University Email");
        String password = readPassword("Password", 1);

        try {
            User user = User.login(email, password);
            System.out.println("  [SUCCESS] Welcome, " + user.getName() + " [" + user.getRole() + "]");

            if (user instanceof Student) {
                studentMenu((Student) user);
            } else if (user instanceof Owner) {
                ownerMenu((Owner) user);
            } else if (user instanceof Admin) {
                adminMenu((Admin) user);
            }
            System.out.println("  [INFO] Logged out.");
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] Authentication failed: " + e.getMessage());
            pause();
        }
    }

    private static void browseAvailableResources() {
        System.out.println("AVAILABLE RESOURCES");
        try {
            List<Resource> list = Resource.findAvailable();
            printResources(list);
            Set<String> categories = Resource.getActiveCategories(list);
            System.out.println("Active Categories: " + categories);
        } catch (SQLException e) {
            System.out.println("  [ERROR] Failed to load resources: " + e.getMessage());
        }
        pause();
    }

    private static void searchResources() {
        String keyword = readText("Enter keyword to search", false);
        try {
            printResources(Resource.search(keyword));
        } catch (SQLException e) {
            System.out.println("  [ERROR] Search failed: " + e.getMessage());
        }
        pause();
    }

    private static void showAbout() {
        System.out.println("ABOUT SHARESPACE");
        System.out.println("ShareSpace connects college students with faculty/lab resource owners.");
        System.out.println("All prices are in INR (₹) and payments are collected offline in CASH.");
        pause();
    }

    // =========================================================================
    // STUDENT MENU
    // =========================================================================

    private static void studentMenu(Student student) {
        boolean active = true;
        while (active) {
            try {
                User fresh = User.findById(student.getUserId());
                if (fresh instanceof Student) {
                    student = (Student) fresh;
                }
            } catch (SQLException e) {
                System.out.println("  [WARNING] Could not refresh profile: " + e.getMessage());
            }

            System.out.println("\nSTUDENT DASHBOARD - " + student.getName());
            System.out.println("Active Bookings: " + student.getActiveBookingsCount() + "/" + student.getBorrowLimit());
            System.out.println("1.  View My Profile");
            System.out.println("2.  Update My Profile");
            System.out.println("3.  Browse Available Resources");
            System.out.println("4.  Search / Filter / Sort Resources");
            System.out.println("5.  View Resource Details & Check Eligibility");
            System.out.println("6.  Request Resource Booking");
            System.out.println("7.  View My Bookings & Status");
            System.out.println("8.  Cancel Pending Booking");
            System.out.println("9.  Return Borrowed Resource");
            System.out.println("10. View My Transaction History");
            System.out.println("0.  Logout");

            int choice = readInt("Enter choice", 0, 10);
            System.out.println();

            switch (choice) {
                case 1:
                    student.displayProfile();
                    pause();
                    break;
                case 2:
                    updateStudentProfile(student);
                    break;
                case 3:
                    browseAvailableResources();
                    break;
                case 4:
                    searchFilterSortResources();
                    break;
                case 5:
                    viewResourceAndEligibility(student);
                    break;
                case 6:
                    requestBooking(student);
                    break;
                case 7:
                    viewStudentBookings(student);
                    break;
                case 8:
                    cancelStudentBooking(student);
                    break;
                case 9:
                    returnStudentBooking(student);
                    break;
                case 10:
                    viewStudentTransactions(student.getUserId());
                    break;
                case 0:
                    active = false;
                    break;
            }
        }
    }

    private static void updateStudentProfile(Student student) {
        while (true) {
            System.out.println("UPDATE PROFILE - " + student.getName());
            System.out.println("1. Update Name (" + student.getName() + ")");
            System.out.println("2. Update Email (" + student.getEmail() + ")");
            System.out.println("3. Update Phone Number (" + student.getPhone() + ")");
            System.out.println("4. Update Department (" + student.getDepartment() + ")");
            System.out.println("5. Update Roll Number (" + student.getRollNumber() + ")");
            System.out.println("0. Back to Profile Menu");

            int choice = readInt("Enter choice", 0, 5);
            System.out.println();
            if (choice == 0) {
                return;
            }
            if (choice == 5) {
                String roll = readText("New Roll Number", false);
                try {
                    student.updateRollNumber(roll);
                    System.out.println("  [SUCCESS] Roll number updated in database.");
                    pause();
                    return;
                } catch (InvalidUserException e) {
                    System.out.println("  [ERROR] " + e.getMessage());
                    pause();
                }
                continue;
            }
            if (handleCommonProfileUpdateChoice(student, choice)) {
                pause();
                return;
            }
            pause();
        }
    }

    private static boolean handleCommonProfileUpdateChoice(User user, int choice) {
        try {
            switch (choice) {
                case 1: {
                    String name = readText("New Full Name", false);
                    user.updateName(name);
                    System.out.println("  [SUCCESS] Name updated in database.");
                    return true;
                }
                case 2: {
                    String email = readText("New University Email", false).toLowerCase();
                    if (!User.isValidEmail(email)) {
                        System.out.println("  [ERROR] Invalid email format (example: name@college.edu).");
                        return false;
                    }
                    user.updateEmail(email);
                    System.out.println("  [SUCCESS] Email updated in database.");
                    return true;
                }
                case 3: {
                    String phone = readText("New Phone Number (10 digits)", false);
                    if (!User.isValidPhone(phone)) {
                        System.out.println("  [ERROR] Invalid phone number. Must contain exactly 10 digits (numbers only).");
                        return false;
                    }
                    user.updatePhone(phone);
                    System.out.println("  [SUCCESS] Phone number updated in database.");
                    return true;
                }
                case 4: {
                    String dept = readText("New Department", false);
                    user.updateDepartment(dept);
                    System.out.println("  [SUCCESS] Department updated in database.");
                    return true;
                }
                default:
                    return false;
            }
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] " + e.getMessage());
            return false;
        }
    }

    private static void searchFilterSortResources() {
        System.out.println("1. Search by Keyword");
        System.out.println("2. Filter by Category");
        System.out.println("3. Sort All by Name (Comparable)");
        System.out.println("4. Sort All by Price (Comparator)");
        System.out.println("5. Sort All by Availability (Comparator)");
        int ch = readInt("Choice", 1, 5);

        try {
            if (ch == 1) {
                String kw = readText("Keyword", false);
                printResources(Resource.search(kw));
            } else if (ch == 2) {
                Resource.Category cat = chooseCategory();
                printResources(Resource.findByCategory(cat));
            } else if (ch == 3) {
                printResources(Resource.sortByName(Resource.findAll()));
            } else if (ch == 4) {
                printResources(Resource.sortByPrice(Resource.findAll()));
            } else {
                printResources(Resource.sortByAvailability(Resource.findAll()));
            }
        } catch (SQLException e) {
            System.out.println("  [ERROR] Database error: " + e.getMessage());
        }
        pause();
    }

    private static void viewResourceAndEligibility(Student student) {
        String resId = readText("Enter Resource ID (e.g. RES-201)", false);
        try {
            Resource r = Resource.findById(resId);
            if (r == null) {
                System.out.println("  [ERROR] Resource not found.");
            } else {
                r.displayDetails();
                if (!r.isAvailable()) {
                    System.out.println("  [WARNING] Availability: OUT OF STOCK (0 available).");
                } else if (r.isEligible(student)) {
                    System.out.println("  [INFO] Eligibility: ELIGIBLE to borrow.");
                } else {
                    System.out.println("  [WARNING] Eligibility: NOT ELIGIBLE (borrow limit reached or account inactive).");
                }
            }
        } catch (SQLException e) {
            System.out.println("  [ERROR] Database error: " + e.getMessage());
        }
        pause();
    }

    private static void requestBooking(Student student) {
        String resId = readText("Enter Resource ID to request", false);
        try {
            Resource r = Resource.findById(resId);
            if (r == null) {
                System.out.println("  [ERROR] Resource not found.");
                pause();
                return;
            }
            r.displayDetails();
            if (!r.isAvailable()) {
                System.out.println("  [ERROR] Resource is currently unavailable (0 available).");
                pause();
                return;
            }
            if (!r.isEligible(student)) {
                System.out.println("  [ERROR] You are not eligible to borrow this resource (borrow limit reached or account inactive).");
                pause();
                return;
            }

            int quantity = readInt("Quantity to request", 1, r.getAvailableQuantity());
            Resource latest = Resource.findById(r.getResourceId());
            if (latest == null || !latest.isAvailable()) {
                System.out.println("  [ERROR] Resource is currently unavailable.");
                pause();
                return;
            }
            if (quantity > latest.getAvailableQuantity()) {
                System.out.println("  [ERROR] Sorry, this resource is no longer available in the requested quantity.");
                pause();
                return;
            }
            r = latest;

            int days = readInt("Number of days", 1, Booking.MAX_BOOKING_DAYS);
            LocalDate startDate = readFutureOrTodayDate("Start Date");
            String purpose = readText("Academic Purpose", false);

            double bookingAmount = Math.round(r.getPricePerDay() * days * quantity * 100.0) / 100.0;
            System.out.printf("%n  Calculated Booking Amount: ₹%.2f (₹%.2f/day x %d days x %d unit(s))%n",
                    bookingAmount, r.getPricePerDay(), days, quantity);
            System.out.println("  Payment Mode             : Offline CASH (Status starts as UNPAID)");
            if (!readYesNo("Confirm booking request?")) {
                System.out.println("  [INFO] Booking request cancelled.");
                pause();
                return;
            }

            Booking b = Booking.createRequest(student, r, startDate, days, quantity, purpose);
            System.out.println("  [SUCCESS] Booking request submitted! ID: " + b.getBookingId());
            System.out.println(b.buildReceipt());
        } catch (SQLException | BookingException e) {
            System.out.println("  [ERROR] Booking failed: " + e.getMessage());
        }
        pause();
    }

    private static void viewStudentBookings(Student student) {
        try {
            printBookings(Booking.findByStudent(student.getUserId()));
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load bookings: " + e.getMessage());
        }
        pause();
    }

    private static void cancelStudentBooking(Student student) {
        String bookingId = readText("Enter Booking ID to cancel", false);
        try {
            Booking.cancelBooking(bookingId, student.getUserId());
            System.out.println("  [SUCCESS] Booking cancelled and reserved availability restored.");
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void returnStudentBooking(Student student) {
        String bookingId = readText("Enter Booking ID to return", false);
        try {
            Booking.returnBooking(bookingId, student.getUserId());
            System.out.println("  [SUCCESS] Resource returned and availability restored.");
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void viewStudentTransactions(String studentId) {
        try {
            List<String> txns = Booking.getTransactionsByStudent(studentId);
            if (txns.isEmpty()) {
                System.out.println("  [INFO] No cash payment transactions found.");
            } else {
                for (String row : txns) {
                    System.out.println("  " + row);
                }
            }
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load transactions: " + e.getMessage());
        }
        pause();
    }

    // =========================================================================
    // RESOURCE OWNER / FACULTY MENU
    // =========================================================================

    private static void ownerMenu(Owner owner) {
        boolean active = true;
        while (active) {
            try {
                User fresh = User.findById(owner.getUserId());
                if (fresh instanceof Owner) {
                    owner = (Owner) fresh;
                }
            } catch (SQLException e) {
                System.out.println("  [WARNING] Could not refresh profile: " + e.getMessage());
            }

            System.out.println("\nOWNER DASHBOARD - " + owner.getName());
            System.out.println("Listed Resources: " + owner.getTotalResourcesListed());
            System.out.println("1.  View My Profile");
            System.out.println("2.  Update My Profile");
            System.out.println("3.  Add New Resource");
            System.out.println("4.  View My Listed Resources");
            System.out.println("5.  Update Resource Details / Availability");
            System.out.println("6.  Remove Resource");
            System.out.println("7.  View Pending Booking Requests");
            System.out.println("8.  Approve Booking Request");
            System.out.println("9.  Reject Booking Request");
            System.out.println("10. View All My Booking History");
            System.out.println("11. Record Cash Payment");
            System.out.println("12. View My Cash Transactions");
            System.out.println("0.  Logout");

            int choice = readInt("Enter choice", 0, 12);
            System.out.println();

            switch (choice) {
                case 1:
                    owner.displayProfile();
                    pause();
                    break;
                case 2:
                    updateOwnerProfile(owner);
                    break;
                case 3:
                    addOwnerResource(owner);
                    break;
                case 4:
                    viewOwnerResources(owner);
                    break;
                case 5:
                    updateOwnerResource(owner);
                    break;
                case 6:
                    deleteOwnerResource(owner);
                    break;
                case 7:
                    viewOwnerPendingRequests(owner);
                    break;
                case 8:
                    approveOwnerRequest(owner);
                    break;
                case 9:
                    rejectOwnerRequest(owner);
                    break;
                case 10:
                    viewOwnerBookingHistory(owner);
                    break;
                case 11:
                    recordCashPaymentFlow(owner.getUserId());
                    break;
                case 12:
                    viewOwnerTransactions(owner.getUserId());
                    break;
                case 0:
                    active = false;
                    break;
            }
        }
    }

    private static void updateOwnerProfile(Owner owner) {
        while (true) {
            System.out.println("UPDATE PROFILE - " + owner.getName());
            System.out.println("1. Update Name (" + owner.getName() + ")");
            System.out.println("2. Update Email (" + owner.getEmail() + ")");
            System.out.println("3. Update Phone Number (" + owner.getPhone() + ")");
            System.out.println("4. Update Department (" + owner.getDepartment() + ")");
            System.out.println("0. Back to Profile Menu");

            int choice = readInt("Enter choice", 0, 4);
            System.out.println();
            if (choice == 0) {
                return;
            }
            if (handleCommonProfileUpdateChoice(owner, choice)) {
                pause();
                return;
            }
            pause();
        }
    }

    private static void addOwnerResource(Owner owner) {
        String name = readText("Resource Name", false);
        Resource.Category category = chooseCategory();
        String description = readText("Short Description", false);
        int qty = readInt("Total Quantity", 1, 500);
        String location = readText("Location", false);
        double price = readDouble("Daily Fee in INR (₹0.00 for free)", 0.0, 50000.0);

        try {
            Resource r = Resource.addResource(name, category, description, owner.getUserId(),
                    qty, location, price);
            System.out.println("  [SUCCESS] Resource added! ID: " + r.getResourceId());
        } catch (InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void viewOwnerResources(Owner owner) {
        try {
            printResources(Resource.findByOwner(owner.getUserId()));
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load resources: " + e.getMessage());
        }
        pause();
    }

    private static void updateOwnerResource(Owner owner) {
        String resId = readText("Enter Resource ID", false);
        try {
            Resource r = Resource.findById(resId);
            if (r == null || !r.getOwnerId().equalsIgnoreCase(owner.getUserId())) {
                System.out.println("  [ERROR] Resource not found or not owned by you.");
                pause();
                return;
            }
            System.out.println("1. Update Description / Location / Daily Price (INR)");
            System.out.println("2. Update Total Quantity");
            int ch = readInt("Choice", 1, 2);

            if (ch == 1) {
                String desc = readText("New Description (blank to keep)", true);
                if (desc.isEmpty()) desc = r.getDescription();
                String loc = readText("New Location (blank to keep)", true);
                if (loc.isEmpty()) loc = r.getLocation();
                double price = readDouble("New Daily Fee (₹)", 0.0, 50000.0);
                Resource.updateDetails(resId, desc, loc, price);
            } else {
                System.out.println("Current: " + r.getAvailableQuantity() + " / " + r.getTotalQuantity());
                int newTotal = readInt("New Total Quantity", 0, 500);
                Resource.updateQuantity(resId, newTotal);
            }
            System.out.println("  [SUCCESS] Resource updated in database.");
        } catch (SQLException | InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void deleteOwnerResource(Owner owner) {
        String resId = readText("Enter Resource ID to remove", false);
        try {
            Resource r = Resource.findById(resId);
            if (r == null || !r.getOwnerId().equalsIgnoreCase(owner.getUserId())) {
                System.out.println("  [ERROR] Resource not found or not owned by you.");
                pause();
                return;
            }
            if (readYesNo("Delete '" + r.getName() + "'?")) {
                Resource.deleteResource(resId);
                System.out.println("  [SUCCESS] Resource removed.");
            }
        } catch (SQLException | InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void viewOwnerPendingRequests(Owner owner) {
        try {
            printBookings(Booking.findPendingByOwner(owner.getUserId()));
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load requests: " + e.getMessage());
        }
        pause();
    }

    private static void approveOwnerRequest(Owner owner) {
        String bookingId = readText("Enter Booking ID to approve", false);
        try {
            Booking.approveBooking(bookingId, owner.getUserId());
            System.out.println("  [SUCCESS] Booking approved. Payment status remains UNPAID until cash is collected.");
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void rejectOwnerRequest(Owner owner) {
        String bookingId = readText("Enter Booking ID to reject", false);
        try {
            Booking.rejectBooking(bookingId, owner.getUserId());
            System.out.println("  [SUCCESS] Booking rejected and reserved availability restored.");
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void viewOwnerBookingHistory(Owner owner) {
        try {
            printBookings(Booking.findByOwner(owner.getUserId()));
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load bookings: " + e.getMessage());
        }
        pause();
    }

    private static void viewOwnerTransactions(String ownerId) {
        try {
            List<String> txns = Booking.getTransactionsByOwner(ownerId);
            if (txns.isEmpty()) {
                System.out.println("  [INFO] No cash payment transactions found.");
            } else {
                for (String row : txns) {
                    System.out.println("  " + row);
                }
            }
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load transactions: " + e.getMessage());
        }
        pause();
    }

    private static void recordCashPaymentFlow(String recorderUserId) {
        String bookingId = readText("Enter Booking ID for cash payment", false);
        try {
            Booking b = Booking.findById(bookingId);
            if (b != null) {
                System.out.printf("  Booking %s | Status: %s | Payment: %s | Expected Amount: ₹%.2f%n",
                        b.getBookingId(), b.getStatus(), b.getPaymentStatus(), b.getBookingAmount());
            }
            double amount = readDouble("Enter cash amount received (₹)", 0.0, 500000.0);
            String txnId = Booking.recordCashPayment(bookingId, recorderUserId, amount);
            System.out.println("  [SUCCESS] Cash payment recorded! Transaction ID: " + txnId + " | Payment Status: PAID");
        } catch (SQLException | BookingException e) {
            System.out.println("  [ERROR] Cash payment failed: " + e.getMessage());
        }
        pause();
    }

    // =========================================================================
    // ADMIN MENU
    // =========================================================================

    private static void adminMenu(Admin admin) {
        boolean active = true;
        while (active) {
            System.out.println("\nADMIN DASHBOARD - " + admin.getName());
            System.out.println("1.  View All Users");
            System.out.println("2.  Activate / Suspend User");
            System.out.println("3.  View All Resources");
            System.out.println("4.  Remove Resource");
            System.out.println("5.  View All Bookings");
            System.out.println("6.  View All Transactions");
            System.out.println("7.  Generate & Save Executive Report");
            System.out.println("8.  Run Concurrency Demo (Threads, Producer-Consumer, Executor)");
            System.out.println("9.  Check MySQL Database Status");
            System.out.println("10. Record Cash Payment");
            System.out.println("0.  Logout");

            int choice = readInt("Enter choice", 0, 10);
            System.out.println();

            switch (choice) {
                case 1:
                    try {
                        printUsers(User.findAll());
                    } catch (SQLException e) {
                        System.out.println("  [ERROR] " + e.getMessage());
                    }
                    pause();
                    break;
                case 2:
                    manageUserStatus();
                    break;
                case 3:
                    try {
                        printResources(Resource.findAll());
                    } catch (SQLException e) {
                        System.out.println("  [ERROR] " + e.getMessage());
                    }
                    pause();
                    break;
                case 4:
                    String resId = readText("Enter Resource ID to remove", false);
                    try {
                        Resource target = Resource.findById(resId);
                        if (target == null) {
                            System.out.println("  [ERROR] Resource not found: " + resId);
                        } else if (readYesNo("Confirm removal of " + target.getName() + " (" + resId + ")?")) {
                            Resource.deleteResource(resId);
                            System.out.println("  [SUCCESS] Resource removed.");
                        }
                    } catch (SQLException | InvalidResourceException e) {
                        System.out.println("  [ERROR] " + e.getMessage());
                    }
                    pause();
                    break;
                case 5:
                    adminViewBookings();
                    break;
                case 6:
                    try {
                        List<String> txns = Booking.getAllTransactions();
                        if (txns.isEmpty()) System.out.println("  [INFO] No transactions found.");
                        for (String row : txns) System.out.println("  " + row);
                    } catch (SQLException e) {
                        System.out.println("  [ERROR] " + e.getMessage());
                    }
                    pause();
                    break;
                case 7:
                    try {
                        System.out.println(admin.generateAndSaveReport());
                        System.out.println("  [SUCCESS] Report saved to MySQL reports table.");
                    } catch (SQLException e) {
                        System.out.println("  [ERROR] Failed to generate/save report: " + e.getMessage());
                    }
                    pause();
                    break;
                case 8:
                    ConcurrencyDemo.runAllDemos();
                    pause();
                    break;
                case 9:
                    if (DBConnection.testConnection()) {
                        System.out.println("  [SUCCESS] MySQL connected: " + DBConnection.getDbUrl());
                        System.out.println("  [INFO] DB User: " + DBConnection.getDbUser());
                    } else {
                        System.out.println("  [ERROR] MySQL disconnected: " + DBConnection.getLastError());
                    }
                    pause();
                    break;
                case 10:
                    recordCashPaymentFlow(admin.getUserId());
                    break;
                case 0:
                    active = false;
                    break;
            }
        }
    }

    private static void manageUserStatus() {
        String userId = readText("Enter User ID", false);
        System.out.println("1. ACTIVE");
        System.out.println("2. SUSPENDED");
        int ch = readInt("Select status", 1, 2);
        String newStatus = (ch == 1) ? "ACTIVE" : "SUSPENDED";
        try {
            User.updateStatus(userId, newStatus);
            System.out.println("  [SUCCESS] User status updated to " + newStatus);
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void adminViewBookings() {
        System.out.println("1. All  2. PENDING  3. APPROVED  4. RETURNED  5. REJECTED  6. CANCELLED");
        int ch = readInt("Filter", 1, 6);
        try {
            List<Booking> all = Booking.findAll();
            List<Booking> filtered = new ArrayList<>();
            for (Booking b : all) {
                if (ch == 1
                        || (ch == 2 && b.getStatus() == Booking.Status.PENDING)
                        || (ch == 3 && b.getStatus() == Booking.Status.APPROVED)
                        || (ch == 4 && b.getStatus() == Booking.Status.RETURNED)
                        || (ch == 5 && b.getStatus() == Booking.Status.REJECTED)
                        || (ch == 6 && b.getStatus() == Booking.Status.CANCELLED)) {
                    filtered.add(b);
                }
            }
            printBookings(filtered);
        } catch (SQLException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    // =========================================================================
    // DISPLAY & INPUT HELPERS
    // =========================================================================

    private static void printUsers(List<User> users) {
        if (users.isEmpty()) {
            System.out.println("  [INFO] No users found.");
            return;
        }
        for (User u : users) {
            System.out.println("  " + u + " | " + u.getRoleSummary());
        }
    }

    private static void printResources(List<Resource> resources) {
        if (resources.isEmpty()) {
            System.out.println("  [INFO] No resources found.");
            return;
        }
        for (Resource r : resources) {
            System.out.printf("  [%s] %s | %s | Qty: %d/%d | %s | Loc: %s | Owner: %s (%s)%n",
                    r.getResourceId(), r.getName(), r.getCategory(),
                    r.getAvailableQuantity(), r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("₹%.2f/day", r.getPricePerDay()) : "Free",
                    r.getLocation(), r.getOwnerName(), r.getOwnerId());
        }
    }

    private static void printBookings(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            System.out.println("  [INFO] No bookings found.");
            return;
        }
        for (Booking b : bookings) {
            System.out.printf("  [%s] %s | Qty: %d | Student: %s (%s) | %s to %s (%dd) | Amount: ₹%.2f | Status: %s | Payment: %s | Purpose: %s%n",
                    b.getBookingId(), b.getResourceName(), b.getQuantity(), b.getStudentName(), b.getStudentId(),
                    b.getStartDate(), b.getEndDate(), b.getDurationDays(),
                    b.getBookingAmount(), b.getStatus(), b.getPaymentStatus(), b.getPurpose());
        }
    }

    private static Resource.Category chooseCategory() {
        Resource.Category[] cats = Resource.Category.values();
        for (int i = 0; i < cats.length; i++) {
            System.out.println("  " + (i + 1) + ". " + cats[i]);
        }
        return cats[readInt("Category", 1, cats.length) - 1];
    }

    private static String readText(String prompt, boolean allowEmpty) {
        while (true) {
            System.out.print(prompt + ": ");
            String val = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (!val.isEmpty() || allowEmpty) {
                return val;
            }
            System.out.println("  [ERROR] Input cannot be empty.");
        }
    }

    private static String readEmail(String prompt) {
        while (true) {
            String email = readText(prompt, false).toLowerCase();
            if (User.isValidEmail(email)) {
                return email;
            }
            System.out.println("  [ERROR] Invalid email format (example: name@college.edu).");
        }
    }

    private static String readPhone(String prompt) {
        while (true) {
            String phone = readText(prompt, false);
            if (User.isValidPhone(phone)) {
                return phone;
            }
            System.out.println("  [ERROR] Invalid phone number. Must contain exactly 10 digits (numbers only).");
        }
    }

    private static String readPassword(String prompt, int minLength) {
        while (true) {
            String pass = readText(prompt, false);
            if (pass.length() >= minLength) {
                return pass;
            }
            System.out.println("  [ERROR] Password must be at least " + minLength + " characters.");
        }
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " [" + min + "-" + max + "]: ");
            String raw = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            try {
                int num = Integer.parseInt(raw);
                if (num >= min && num <= max) {
                    return num;
                }
                System.out.println("  [ERROR] Enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  [ERROR] Please enter a valid integer.");
            }
        }
    }

    private static double readDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt + " [" + min + "-" + max + "]: ");
            String raw = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            try {
                double num = Double.parseDouble(raw);
                if (num >= min && num <= max) {
                    return num;
                }
                System.out.println("  [ERROR] Enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  [ERROR] Please enter a valid decimal number.");
            }
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String raw = scanner.hasNextLine() ? scanner.nextLine().trim().toLowerCase() : "";
            if ("y".equals(raw) || "yes".equals(raw)) return true;
            if ("n".equals(raw) || "no".equals(raw)) return false;
            System.out.println("  [ERROR] Enter 'y' or 'n'.");
        }
    }

    private static LocalDate readFutureOrTodayDate(String prompt) {
        while (true) {
            System.out.print(prompt + " (YYYY-MM-DD, blank for today): ");
            String raw = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (raw.isEmpty()) return LocalDate.now();
            try {
                LocalDate parsed = LocalDate.parse(raw);
                if (parsed.isBefore(LocalDate.now())) {
                    System.out.println("  [ERROR] Start date cannot be in the past.");
                } else {
                    return parsed;
                }
            } catch (DateTimeParseException e) {
                System.out.println("  [ERROR] Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    private static void pause() {
        System.out.print("\nPress Enter to continue...");
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }
}