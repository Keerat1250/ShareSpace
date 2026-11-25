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

        if (DBConnection.testConnection()) {
            System.out.println("  [INFO] Connected to MySQL (" + DBConnection.getDbUrl() + ")");
        } else {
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
        String phone = readText("Phone Number", false);

        try {
            if (roleChoice == 1) {
                String roll = readText("Roll Number", false);
                String dept = readText("Department", false);
                String year = readText("Academic Year (e.g. 2nd Year)", false);
                Student s = Student.register(name, email, password, phone, roll, dept, year);
                System.out.println("  [SUCCESS] Student registered! User ID: " + s.getUserId());
            } else {
                String staffId = readText("Staff / Faculty ID", false);
                String dept = readText("Department / Lab", false);
                String pref = readText("Preferred Contact (EMAIL/PHONE)", false);
                Owner o = Owner.register(name, email, password, phone, staffId, dept, pref);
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
        System.out.println("Data is stored permanently in MySQL using JDBC and PreparedStatements.");
        pause();
    }

    // =========================================================================
    // STUDENT MENU
    // =========================================================================

    private static void studentMenu(Student student) {
        boolean active = true;
        while (active) {
            // Reload latest student data (e.g. active booking count) from MySQL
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
                    viewUserTransactions(student.getUserId());
                    break;
                case 0:
                    active = false;
                    break;
            }
        }
    }

    private static void updateStudentProfile(Student student) {
        System.out.println("Leave blank to keep current value.");
        String phone = readText("New Phone (" + student.getPhone() + ")", true);
        if (!phone.isEmpty() && !User.isValidPhone(phone)) {
            System.out.println("  [ERROR] Invalid phone format.");
            pause();
            return;
        }
        String dept = readText("New Department (" + student.getDepartment() + ")", true);
        String year = readText("New Academic Year (" + student.getAcademicYear() + ")", true);
        try {
            student.updateProfile(phone, dept, year);
            System.out.println("  [SUCCESS] Profile updated in database.");
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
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
                if (r.isEligible(student)) {
                    System.out.println("  [INFO] Eligibility: ELIGIBLE to borrow.");
                } else {
                    System.out.println("  [WARNING] Eligibility: NOT ELIGIBLE (check limit/reputation).");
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
            int days = readInt("Duration in days", 1, 30);
            LocalDate startDate = readDate("Start Date");
            String purpose = readText("Academic Purpose", false);

            Booking b = Booking.createRequest(student, r, startDate, days, purpose);
            System.out.println("  [SUCCESS] Booking request submitted! ID: " + b.getBookingId());
            System.out.println(b.buildReceipt());
        } catch (SQLException | BookingException e) {
            System.out.println("  [ERROR] Booking failed: " + e.getMessage());
        }
        pause();
    }

    private static void viewStudentBookings(Student student) {
        try {
            List<Booking> list = Booking.findByStudent(student.getUserId());
            printBookings(list);
        } catch (SQLException e) {
            System.out.println("  [ERROR] Could not load bookings: " + e.getMessage());
        }
        pause();
    }

    private static void cancelStudentBooking(Student student) {
        String bookingId = readText("Enter Booking ID to cancel", false);
        try {
            Booking.cancelBooking(bookingId, student.getUserId());
            System.out.println("  [SUCCESS] Booking cancelled.");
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

    private static void viewUserTransactions(String userId) {
        try {
            List<String> txns = Booking.getTransactionsByUser(userId);
            if (txns.isEmpty()) {
                System.out.println("  [INFO] No transactions found.");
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
            System.out.println("0.  Logout");

            int choice = readInt("Enter choice", 0, 10);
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
                case 0:
                    active = false;
                    break;
            }
        }
    }

    private static void updateOwnerProfile(Owner owner) {
        System.out.println("Leave blank to keep current value.");
        String phone = readText("New Phone (" + owner.getPhone() + ")", true);
        if (!phone.isEmpty() && !User.isValidPhone(phone)) {
            System.out.println("  [ERROR] Invalid phone format.");
            pause();
            return;
        }
        String dept = readText("New Department (" + owner.getDepartment() + ")", true);
        String pref = readText("New Contact Preference (" + owner.getContactPreference() + ")", true);
        try {
            owner.updateProfile(phone, dept, pref);
            System.out.println("  [SUCCESS] Profile updated in database.");
        } catch (InvalidUserException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void addOwnerResource(Owner owner) {
        String name = readText("Resource Name", false);
        Resource.Category category = chooseCategory();
        String description = readText("Description", false);
        int qty = readInt("Total Quantity", 1, 500);
        String location = readText("Location", false);
        Resource.Condition condition = chooseCondition();
        boolean reqApproval = readYesNo("Require approval before checkout?");
        double price = readDouble("Daily Fee ($0.00 for free)", 0.0, 5000.0);

        try {
            Resource r = Resource.addResource(name, category, description, owner.getUserId(), owner.getName(),
                    qty, location, condition, reqApproval, price);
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
            System.out.println("1. Update Description / Condition / Location / Price");
            System.out.println("2. Update Total Quantity");
            int ch = readInt("Choice", 1, 2);

            if (ch == 1) {
                String desc = readText("New Description (blank to keep)", true);
                if (desc.isEmpty()) desc = r.getDescription();
                Resource.Condition cond = chooseCondition();
                String loc = readText("New Location (blank to keep)", true);
                if (loc.isEmpty()) loc = r.getLocation();
                double price = readDouble("New Daily Fee", 0.0, 5000.0);
                Resource.updateDetails(resId, desc, cond, loc, price);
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
        String remarks = readText("Approval Remarks (optional)", true);
        try {
            Booking.approveBooking(bookingId, owner.getUserId(), remarks);
            System.out.println("  [SUCCESS] Booking approved and inventory updated.");
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        pause();
    }

    private static void rejectOwnerRequest(Owner owner) {
        String bookingId = readText("Enter Booking ID to reject", false);
        String reason = readText("Rejection Reason", false);
        try {
            Booking.rejectBooking(bookingId, owner.getUserId(), reason);
            System.out.println("  [SUCCESS] Booking rejected.");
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

    // =========================================================================
    // ADMIN MENU
    // =========================================================================

    private static void adminMenu(Admin admin) {
        boolean active = true;
        while (active) {
            System.out.println("\nADMIN DASHBOARD - " + admin.getName());
            System.out.println("1. View All Users");
            System.out.println("2. Activate / Suspend User");
            System.out.println("3. View All Resources");
            System.out.println("4. Remove Resource");
            System.out.println("5. View All Bookings");
            System.out.println("6. View All Transactions");
            System.out.println("7. Generate & Save Executive Report");
            System.out.println("8. Run Concurrency Demo (Threads, Producer-Consumer, Executor)");
            System.out.println("9. Check MySQL Database Status");
            System.out.println("0. Logout");

            int choice = readInt("Enter choice", 0, 9);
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
                        if (readYesNo("Confirm removal of " + resId + "?")) {
                            Resource.deleteResource(resId);
                            System.out.println("  [SUCCESS] Resource removed.");
                        }
                    } catch (InvalidResourceException e) {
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
        System.out.println("1. All  2. PENDING  3. APPROVED  4. RETURNED");
        int ch = readInt("Filter", 1, 4);
        try {
            List<Booking> all = Booking.findAll();
            List<Booking> filtered = new ArrayList<>();
            for (Booking b : all) {
                if (ch == 1
                        || (ch == 2 && b.getStatus() == Booking.Status.PENDING)
                        || (ch == 3 && b.getStatus() == Booking.Status.APPROVED)
                        || (ch == 4 && b.getStatus() == Booking.Status.RETURNED)) {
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
            System.out.printf("  [%s] %s | %s | Qty: %d/%d | %s | Loc: %s | Owner: %s%n",
                    r.getResourceId(), r.getName(), r.getCategory(),
                    r.getAvailableQuantity(), r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("$%.2f/day", r.getPricePerDay()) : "Free",
                    r.getLocation(), r.getOwnerName());
        }
    }

    private static void printBookings(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            System.out.println("  [INFO] No bookings found.");
            return;
        }
        for (Booking b : bookings) {
            System.out.printf("  [%s] %s | Student: %s | Start: %s (%dd) | Status: %s | Remarks: %s%n",
                    b.getBookingId(), b.getResourceName(), b.getStudentName(),
                    b.getStartDate(), b.getDurationDays(), b.getStatus(),
                    b.getRemarks() != null ? b.getRemarks() : "");
        }
    }

    private static Resource.Category chooseCategory() {
        Resource.Category[] cats = Resource.Category.values();
        for (int i = 0; i < cats.length; i++) {
            System.out.println("  " + (i + 1) + ". " + cats[i]);
        }
        return cats[readInt("Category", 1, cats.length) - 1];
    }

    private static Resource.Condition chooseCondition() {
        Resource.Condition[] conds = Resource.Condition.values();
        for (int i = 0; i < conds.length; i++) {
            System.out.println("  " + (i + 1) + ". " + conds[i]);
        }
        return conds[readInt("Condition", 1, conds.length) - 1];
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

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt + " (YYYY-MM-DD, blank for today): ");
            String raw = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            if (raw.isEmpty()) return LocalDate.now();
            try {
                return LocalDate.parse(raw);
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
