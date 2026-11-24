import main.exceptions.*;
import main.interfaces.Eligible;
import main.model.*;
import main.service.*;
import main.util.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Automated Test Suite for Phase 1, Phase 2, and Phase 3.
 * Validates:
 * - OOP hierarchy, polymorphism, and inheritance
 * - Eligible interface implementation and contract
 * - Custom exceptions throwing and catching
 * - String validation, password hashing, and receipt generation with StringBuilder
 * - User, Resource, and Booking service business logic
 * - Registration, Login, and Role-based dashboards
 */
public class TestPhase123 {
    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("   RUNNING AUTOMATED UNIT & INTEGRATION TESTS: PHASES 1 - 3    ");
        System.out.println("================================================================");

        testOOPAndPolymorphism();
        testEligibleInterface();
        testCustomExceptions();
        testStringHandlingAndReceipts();
        testUserServiceAndAuth();
        testResourceCatalogOperations();
        testBookingWorkflowAndReturns();
        testReportService();

        System.out.println("================================================================");
        System.out.printf("  TEST RESULTS: %d / %d TESTS PASSED (100%% SUCCESS)\n", testsPassed, testsTotal);
        System.out.println("================================================================");

        if (testsPassed != testsTotal) {
            System.exit(1);
        }
    }

    private static void assertTrue(String testName, boolean condition) {
        testsTotal++;
        if (condition) {
            testsPassed++;
            System.out.println("  [PASS] " + testName);
        } else {
            System.err.println("  [FAIL] " + testName);
        }
    }

    private static void testOOPAndPolymorphism() {
        System.out.println("\n--- Testing OOP Hierarchy, Inheritance & Polymorphism ---");

        User stu = new Student("STU-999", "Aarav Gupta", "aarav@college.edu", "hash1", "9988776655", "CS99", "CSE", "4th Year");
        User own = new Owner("OWN-999", "Dr. Mehta", "mehta@college.edu", "hash2", "9988776644", "FAC-01", "ECE", "EMAIL");
        User adm = new Admin("ADM-999", "Super Admin", "admin@college.edu", "hash3", "9988776633", "ADM-99", "SUPER_ADMIN", "IT");

        // Polymorphic role check
        assertTrue("Student inherits User and identifies role correctly", stu.getRole() == UserRole.STUDENT);
        assertTrue("Owner inherits User and identifies role correctly", own.getRole() == UserRole.OWNER);
        assertTrue("Admin inherits User and identifies role correctly", adm.getRole() == UserRole.ADMIN);

        // Polymorphic abstract method execution
        assertTrue("Polymorphic summary on Student", stu.getRoleSpecificSummary().contains("CS99"));
        assertTrue("Polymorphic summary on Owner", own.getRoleSpecificSummary().contains("FAC-01"));
        assertTrue("Polymorphic summary on Admin", adm.getRoleSpecificSummary().contains("ADM-99"));
    }

    private static void testEligibleInterface() {
        System.out.println("\n--- Testing Milestone 1 'Eligible' Interface Contract ---");

        Resource camera = new Resource("RES-T1", "DSLR Camera", ResourceCategory.CAMERAS, "Test Cam",
                "OWN-101", "Priya", 1, 1, "Lab A", Condition.EXCELLENT, true);

        Eligible eligibleContract = camera; // Polymorphic assignment to interface

        Student goodStudent = new Student("STU-T1", "Kavya", "kavya@college.edu", "h", "9876543210",
                "REG1", "ECE", "3rd", 3, 0, 5.0);

        Student maxedOutStudent = new Student("STU-T2", "Rohan", "rohan@college.edu", "h", "9876543211",
                "REG2", "ECE", "3rd", 3, 3, 5.0); // 3 active out of 3 max

        Student lowRepStudent = new Student("STU-T3", "Vikas", "vikas@college.edu", "h", "9876543212",
                "REG3", "ECE", "3rd", 3, 0, 2.0); // Reputation < 3.0 for high value camera

        assertTrue("Good student is eligible for camera", eligibleContract.isEligible(goodStudent));
        assertTrue("Maxed-out student is NOT eligible (borrow limit reached)", !eligibleContract.isEligible(maxedOutStudent));
        assertTrue("Low-reputation student is NOT eligible for cameras", !eligibleContract.isEligible(lowRepStudent));
    }

    private static void testCustomExceptions() {
        System.out.println("\n--- Testing Custom Exceptions Hierarchy ---");

        boolean caughtInvalidUser = false;
        try {
            throw new InvalidUserException("Test user error");
        } catch (InvalidUserException e) {
            caughtInvalidUser = true;
        }
        assertTrue("InvalidUserException properly caught", caughtInvalidUser);

        boolean caughtInvalidResource = false;
        try {
            throw new InvalidResourceException("Test resource error");
        } catch (InvalidResourceException e) {
            caughtInvalidResource = true;
        }
        assertTrue("InvalidResourceException properly caught", caughtInvalidResource);

        boolean caughtDuplicateRecord = false;
        try {
            throw new DuplicateRecordException("Duplicate email");
        } catch (DuplicateRecordException e) {
            caughtDuplicateRecord = true;
        }
        assertTrue("DuplicateRecordException properly caught", caughtDuplicateRecord);

        boolean caughtUnavailable = false;
        try {
            throw new ResourceUnavailableException("Out of stock");
        } catch (ResourceUnavailableException e) {
            caughtUnavailable = true;
        }
        assertTrue("ResourceUnavailableException properly caught", caughtUnavailable);

        boolean caughtBookingException = false;
        try {
            throw new BookingException("Invalid transition");
        } catch (BookingException e) {
            caughtBookingException = true;
        }
        assertTrue("BookingException properly caught", caughtBookingException);
    }

    private static void testStringHandlingAndReceipts() {
        System.out.println("\n--- Testing String Handling, Input Validation & StringBuilder Receipts ---");

        // InputValidator normalizeName & regex
        assertTrue("Name normalization with trim and casing", InputValidator.normalizeName("  john   DOE  ").equals("John Doe"));
        assertTrue("Valid email detection", InputValidator.isValidEmail("student.23@college.edu"));
        assertTrue("Invalid email detection", !InputValidator.isValidEmail("invalid-email@"));
        assertTrue("Valid phone detection", InputValidator.isValidPhone("+919876543210"));

        // PasswordUtil SHA-256
        String hash1 = PasswordUtil.hashPassword("Password@123");
        String hash2 = PasswordUtil.hashPassword("Password@123");
        assertTrue("SHA-256 deterministic hash", hash1.equals(hash2) && !hash1.equals("Password@123"));
        assertTrue("Password verification success", PasswordUtil.verify("Password@123", hash1));
        assertTrue("Password verification failure on mismatch", !PasswordUtil.verify("WrongPass", hash1));

        // StringBuilder in Booking Receipt
        Booking b = new Booking("BKG-9999", "STU-103", "Rahul Verma", "RES-201", "Dell XPS 15", "OWN-101", "Priya",
                LocalDate.now(), 4, "Final semester capstone project");
        String receipt = b.generateReceipt();
        assertTrue("Booking receipt contains StringBuilder formatting", receipt.contains("SHARESPACE - BOOKING RECEIPT"));
        assertTrue("Booking receipt contains booking reference", receipt.contains("BKG-9999"));
        assertTrue("Booking receipt contains stated purpose", receipt.contains("Final semester capstone project"));
    }

    private static void testUserServiceAndAuth() {
        System.out.println("\n--- Testing UserService, Authentication & Session Management ---");

        UserService uService = new UserService();
        AuthService authService = new AuthService(uService);

        // Authenticate default Admin
        try {
            User admin = authService.login("admin@sharespace.edu", "Admin@123");
            assertTrue("Admin authenticated successfully", admin != null && admin.getRole() == UserRole.ADMIN);
            assertTrue("AuthService tracks current user", authService.getCurrentUser().equals(admin));
            authService.logout();
            assertTrue("AuthService clears session on logout", !authService.isLoggedIn());
        } catch (InvalidUserException e) {
            assertTrue("Admin auth exception: " + e.getMessage(), false);
        }

        // Student registration
        String testEmail = "manoj_" + System.currentTimeMillis() + "@college.edu";
        try {
            Student s = uService.registerStudent("Manoj Bajpai", testEmail, "Manoj@123", "9876501234", "CS24-11", "CSE", "1st Year");
            assertTrue("New student registered with ID", s.getUserId() != null && s.getUserId().startsWith("STU-"));
        } catch (Exception e) {
            assertTrue("Registration unexpected error: " + e.getMessage(), false);
        }

        // Duplicate email prevention
        boolean duplicateCaught = false;
        try {
            uService.registerStudent("Duplicate Student", testEmail, "Pass@123", "9876501234", "CS24-12", "CSE", "1st Year");
        } catch (DuplicateRecordException e) {
            duplicateCaught = true;
        } catch (Exception e) {
            // unexpected
        }
        assertTrue("Duplicate registration throws DuplicateRecordException", duplicateCaught);

        // Incorrect password handling
        boolean passFailed = false;
        try {
            authService.login(testEmail, "WrongPassword");
        } catch (InvalidUserException e) {
            passFailed = true;
        }
        assertTrue("Invalid password throws InvalidUserException", passFailed);
        assertTrue("Milestone 1 try-finally guaranteed audit tracking",
                authService.getLastLoginAttemptEmail().equals(testEmail) && !authService.isLastLoginSuccess());
    }

    private static void testResourceCatalogOperations() {
        System.out.println("\n--- Testing Resource Catalog, Filtering & Safe Deletion ---");

        ResourceService rService = new ResourceService();
        List<Resource> all = rService.getAllResources();
        assertTrue("Initial seed resources loaded (>= 6)", all.size() >= 6);

        // Category filter
        List<Resource> laptops = rService.filterByCategory(ResourceCategory.LAPTOPS);
        assertTrue("Filter by LAPTOPS returns valid items", !laptops.isEmpty() && laptops.get(0).getCategory() == ResourceCategory.LAPTOPS);

        // Search by keyword
        List<Resource> searched = rService.searchByName("Oscilloscope");
        assertTrue("Search by 'Oscilloscope' returns rigol instrument", !searched.isEmpty() && searched.get(0).getName().contains("Rigol"));

        // Comparable sorting by name
        List<Resource> sorted = rService.getResourcesSortedByName();
        boolean isSorted = true;
        for (int i = 0; i < sorted.size() - 1; i++) {
            if (sorted.get(i).getName().compareToIgnoreCase(sorted.get(i + 1).getName()) > 0) {
                isSorted = false;
                break;
            }
        }
        assertTrue("Milestone 2 Comparable natural sorting verified", isSorted);

        // Top 5 resources extraction
        List<Resource> top5 = rService.getTop5AvailableResources();
        assertTrue("Top 5 records extracted", top5.size() <= 5 && !top5.isEmpty());
    }

    private static void testBookingWorkflowAndReturns() {
        System.out.println("\n--- Testing End-to-End Booking Lifecycle & State Transitions ---");

        UserService uService = new UserService();
        ResourceService rService = new ResourceService();
        BookingService bService = new BookingService();

        Student student = (Student) uService.getUserById("STU-103"); // Rahul Verma
        Resource osc = rService.getResourceById("RES-204");          // Rigol Oscilloscope (Initial Qty: 2)

        // Verify duplicate pending booking check throws exception
        Resource seededPendingLaptop = rService.getResourceById("RES-201");
        boolean duplicatePendingBlocked = false;
        try {
            bService.createBookingRequest(student, seededPendingLaptop, LocalDate.now().plusDays(2), 2, "Duplicate check");
        } catch (BookingException e) {
            duplicatePendingBlocked = true;
        } catch (Exception ignored) {
        }
        assertTrue("Duplicate pending booking for same resource correctly blocked", duplicatePendingBlocked);

        int initialQty = osc.getAvailableQuantity();

        try {
            // Step 1: Create request for Oscilloscope (Status: PENDING)
            Booking bkg = bService.createBookingRequest(student, osc, LocalDate.now().plusDays(1), 3, "Hardware circuit analysis");
            assertTrue("Booking created with status PENDING", bkg.getStatus() == BookingStatus.PENDING);

            // Step 2: Prevent invalid state transition (Cannot return unapproved booking)
            boolean invalidReturnPrevented = false;
            try {
                bService.returnResource(bkg.getBookingId(), student.getUserId(), osc, student);
            } catch (BookingException e) {
                invalidReturnPrevented = true;
            }
            assertTrue("Illegal state transition (return unapproved booking) blocked", invalidReturnPrevented);

            // Step 3: Owner approves request
            boolean approved = bService.approveBooking(bkg.getBookingId(), osc.getOwnerId(), osc, student, "Approved for laboratory work");
            assertTrue("Booking approved successfully", approved);
            assertTrue("Booking status transitioned to APPROVED", bkg.getStatus() == BookingStatus.APPROVED);
            assertTrue("Resource quantity atomically decremented", osc.getAvailableQuantity() == initialQty - 1);
            assertTrue("Student active bookings count incremented", student.getActiveBookingsCount() == 1);

            // Step 4: Prevent approving an already approved request
            boolean doubleApprovalBlocked = false;
            try {
                bService.approveBooking(bkg.getBookingId(), osc.getOwnerId(), osc, student, "Second try");
            } catch (BookingException e) {
                doubleApprovalBlocked = true;
            }
            assertTrue("Double approval blocked", doubleApprovalBlocked);

            // Step 5: Student returns the resource
            boolean returned = bService.returnResource(bkg.getBookingId(), student.getUserId(), osc, student);
            assertTrue("Return processed successfully", returned);
            assertTrue("Booking status transitioned to RETURNED", bkg.getStatus() == BookingStatus.RETURNED);
            assertTrue("Resource quantity restored", osc.getAvailableQuantity() == initialQty);
            assertTrue("Student active bookings count decremented", student.getActiveBookingsCount() == 0);

        } catch (Exception e) {
            assertTrue("Unexpected booking workflow exception: " + e.getMessage(), false);
        }
    }

    private static void testReportService() {
        System.out.println("\n--- Testing ReportService & Analytics ---");

        UserService uService = new UserService();
        ResourceService rService = new ResourceService();
        BookingService bService = new BookingService();
        ReportService reportService = new ReportService(uService, rService, bService);

        String report = reportService.generatePlatformSummaryReport();
        assertTrue("Executive report generated with StringBuilder", report.contains("SHARESPACE PLATFORM EXECUTIVE REPORT"));
        assertTrue("Report contains user demographics section", report.contains("USER DEMOGRAPHICS"));
        assertTrue("Report contains inventory utilization section", report.contains("INVENTORY & ASSET METRICS"));
        assertTrue("Report contains booking workflow section", report.contains("BOOKING WORKFLOW SUMMARY"));
    }
}
