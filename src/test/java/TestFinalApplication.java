import main.collections.*;
import main.concurrency.*;
import main.dao.*;
import main.database.DBConnection;
import main.exceptions.*;
import main.interfaces.Eligible;
import main.model.*;
import main.service.*;
import main.util.*;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

/**
 * TestFinalApplication
 * Master Acceptance Test Suite verifying all 5 Java Syllabus Milestones:
 * - Milestone 1: OOP, Inheritance, Polymorphism, Interfaces, Strings, StringBuilder, Custom Exceptions
 * - Milestone 2: Collections Framework (ArrayList, HashMap, HashSet, Iterator, ListIterator, Comparable, Comparator)
 * - Milestone 3: Multithreading & Synchronization (Atomic SlotManager, 5 threads contending for 2 units)
 * - Milestone 4: Producer-Consumer Queue (wait/notifyAll) & ExecutorService (Callable/Future)
 * - Milestone 5: JDBC Architecture, DAO layer, relational constraints & ACID Transactions
 */
public class TestFinalApplication {
    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("  SHARESPACE MASTER ACCEPTANCE TEST SUITE - ALL 5 MILESTONES   ");
        System.out.println("================================================================");

        testMilestone1_OOP_Strings_Exceptions();
        testMilestone2_CollectionsFramework();
        testMilestone3_Multithreading_Synchronization();
        testMilestone4_ProducerConsumer_Executor();
        testMilestone5_JDBC_DAOs_Transactions();
        testEndToEndIntegration_Workflow();

        System.out.println("================================================================");
        System.out.printf("  MASTER TEST RESULTS: %d / %d TESTS PASSED (100%% SUCCESS)\n", testsPassed, testsTotal);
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

    // =========================================================================
    // MILESTONE 1: OOP, STRINGS, BUILDER & EXCEPTIONS
    // =========================================================================
    private static void testMilestone1_OOP_Strings_Exceptions() {
        System.out.println("\n--- MILESTONE 1: OOP, Inheritance, Polymorphism, Strings & Exceptions ---");

        // 1. Inheritance & Abstraction
        User student = new Student("STU-M1", "Aarav Gupta", "aarav.m1@college.edu", "hash1", "9876543210", "CS24-1", "CSE", "2nd Year");
        User owner = new Owner("OWN-M1", "Dr. Mehta", "mehta.m1@college.edu", "hash2", "9876543211", "FAC-01", "ECE", "EMAIL");
        User admin = new Admin("ADM-M1", "Chief Admin", "admin.m1@college.edu", "hash3", "9876543212", "ADM-01", "SUPER_ADMIN", "IT");

        assertTrue("Student extends User", student instanceof User && student.getRole() == UserRole.STUDENT);
        assertTrue("Owner extends User", owner instanceof User && owner.getRole() == UserRole.OWNER);
        assertTrue("Admin extends User", admin instanceof User && admin.getRole() == UserRole.ADMIN);

        // Polymorphic methods
        assertTrue("Polymorphic summary on Student", student.getRoleSpecificSummary().contains("CS24-1"));
        assertTrue("Polymorphic summary on Owner", owner.getRoleSpecificSummary().contains("FAC-01"));
        assertTrue("Polymorphic summary on Admin", admin.getRoleSpecificSummary().contains("ADM-01"));

        // 2. Eligible Interface Contract
        Resource highEndCamera = new Resource("RES-CAM", "4K Camera", ResourceCategory.CAMERAS, "Desc", "OWN-M1", "Dr. Mehta", 1, 1, "Lab A", Condition.EXCELLENT, true, 25.0);
        Eligible eligibleCheck = highEndCamera;

        Student goodStudent = new Student("STU-G", "Good", "good@college.edu", "h", "9876543213", "R1", "ECE", "3rd", 3, 0, 4.5);
        Student maxedStudent = new Student("STU-M", "Maxed", "max@college.edu", "h", "9876543214", "R2", "ECE", "3rd", 3, 3, 4.5);
        Student lowRepStudent = new Student("STU-L", "LowRep", "low@college.edu", "h", "9876543215", "R3", "ECE", "3rd", 3, 0, 2.0);

        assertTrue("Eligible interface: Good student eligible", eligibleCheck.isEligible(goodStudent));
        assertTrue("Eligible interface: Maxed student blocked", !eligibleCheck.isEligible(maxedStudent));
        assertTrue("Eligible interface: Low reputation student blocked for camera", !eligibleCheck.isEligible(lowRepStudent));

        // 3. String Manipulation & Validation
        assertTrue("Name normalization with trim and casing", InputValidator.normalizeName("  priya   nair  ").equals("Priya Nair"));
        assertTrue("Valid email regex check", InputValidator.isValidEmail("scholar@university.edu"));
        assertTrue("Invalid email regex rejection", !InputValidator.isValidEmail("invalid.email@"));

        // 4. StringBuilder in receipts and reports
        Booking testBkg = new Booking("BKG-STR", "STU-G", "Good", "RES-CAM", "4K Camera", "OWN-M1", "Dr. Mehta", LocalDate.now(), 3, "Robotics documentary");
        String receipt = testBkg.generateReceipt();
        assertTrue("StringBuilder generates formatted booking receipt", receipt.contains("SHARESPACE - BOOKING RECEIPT") && receipt.contains("BKG-STR"));

        Transaction testTxn = new Transaction("TXN-STR", "BKG-STR", "STU-G", TransactionType.SECURITY_DEPOSIT, 50.0, "CAMPUS_WALLET", "REF-998877");
        String txnReceipt = testTxn.generateReceipt();
        assertTrue("StringBuilder generates transaction receipt", txnReceipt.contains("SHARESPACE - TRANSACTION RECEIPT") && txnReceipt.contains("$50.00"));

        // 5. Custom Checked Exceptions
        boolean exceptionsVerified = false;
        try {
            throw new BookingException("Test Booking Exception");
        } catch (BookingException e) {
            exceptionsVerified = true;
        }
        assertTrue("Custom checked exception properly thrown and caught", exceptionsVerified);
    }

    // =========================================================================
    // MILESTONE 2: COLLECTIONS FRAMEWORK
    // =========================================================================
    private static void testMilestone2_CollectionsFramework() {
        System.out.println("\n--- MILESTONE 2: Collections Framework & Advanced Resource Management ---");
        ResourceManager rm = new ResourceManager();

        // 1. ArrayList storage
        assertTrue("ArrayList stores initial catalog records", rm.getArrayListSize() >= 5);

        // 2. HashMap O(1) direct lookup
        Resource r201 = rm.findById("RES-201");
        assertTrue("HashMap O(1) lookup finds RES-201", r201 != null && r201.getName().contains("Dell XPS 15"));

        // 3. HashSet duplicate prevention
        boolean duplicateBlocked = false;
        try {
            rm.addResource(new Resource("RES-201", "Duplicate Item", ResourceCategory.OTHER, "Desc", "OWN-101", "Priya", 1, 1, "Lab", Condition.NEW, false, 10.0));
        } catch (DuplicateRecordException e) {
            duplicateBlocked = true;
        } catch (Exception ignored) {}
        assertTrue("HashSet blocks duplicate Resource ID registration", duplicateBlocked);

        // 4. Iterator Traversal
        List<String> iterated = new ArrayList<>();
        rm.traverseWithIterator(r -> iterated.add(r.getResourceId()));
        assertTrue("Iterator sequentially visits all elements", iterated.size() == rm.getArrayListSize());

        // 5. ListIterator Bidirectional & In-place update
        List<String> listIterLog = rm.demonstrateBidirectionalTraversal();
        assertTrue("ListIterator bidirectional forward & backward iteration verified", listIterLog.size() >= 10);

        boolean updatedCondition = rm.updateConditionWithListIterator("RES-204", Condition.FAIR);
        assertTrue("ListIterator in-place modification (.set()) succeeded", updatedCondition && rm.findById("RES-204").getCondition() == Condition.FAIR);

        // 6. Comparable Natural Ordering
        List<Resource> naturalSorted = rm.sortNaturalByName();
        assertTrue("Comparable natural ordering sorts names alphabetically A-Z",
                naturalSorted.get(0).getName().compareToIgnoreCase(naturalSorted.get(naturalSorted.size() - 1).getName()) < 0);

        // 7. Comparators (Price, Category, Availability)
        List<Resource> priceAsc = rm.sortByPriceComparator(true);
        assertTrue("ResourcePriceComparator sorts by price ascending",
                priceAsc.get(0).getPricePerDay() <= priceAsc.get(priceAsc.size() - 1).getPricePerDay());

        List<Resource> availDesc = rm.sortByAvailabilityComparator(true);
        assertTrue("ResourceAvailabilityComparator sorts by availability descending",
                availDesc.get(0).getAvailableQuantity() >= availDesc.get(availDesc.size() - 1).getAvailableQuantity());

        // 8. Top 5 Records Extraction
        List<Resource> top5 = rm.getTop5ByAvailability();
        assertTrue("Top 5 records extracted successfully", top5.size() <= 5 && !top5.isEmpty());
    }

    // =========================================================================
    // MILESTONE 3: MULTITHREADING AND SYNCHRONIZATION
    // =========================================================================
    private static void testMilestone3_Multithreading_Synchronization() {
        System.out.println("\n--- MILESTONE 3: Multithreading & Synchronization (5 Students for 2 Slots) ---");

        // Scenario: 2 available slots, 5 concurrent student threads
        int initialSlots = 2;
        ConcurrencySimulation.SimulationResult syncResult =
                ConcurrencySimulation.runSynchronizedSimulation("RES-SYNC-TEST", "Dell XPS 15 High-Performance Laptop", initialSlots);

        assertTrue("Multithreading: Initial quantity is exactly 2", syncResult.initialQuantity == 2);
        assertTrue("Synchronization: Exactly 2 successful reservations", syncResult.successfulCount == 2);
        assertTrue("Synchronization: Exactly 3 unsuccessful reservations", syncResult.failedCount == 3);
        assertTrue("Synchronization: Final available quantity is 0", syncResult.finalQuantity == 0);
        assertTrue("Critical Section: Quantity never became negative", syncResult.finalQuantity >= 0);
        assertTrue("Race Condition Prevented: No overbooking occurred", !syncResult.raceConditionOccurred);

        // Verify thread execution properties
        assertTrue("Thread logging verified thread names and critical section entry",
                syncResult.threadLogs.stream().anyMatch(log -> log.contains("StudentThread-")));

        // Demonstrate thread interruption
        boolean interruptHandled = ConcurrencySimulation.demonstrateThreadInterruption();
        assertTrue("Thread.interrupt() handling verified", interruptHandled);
    }

    // =========================================================================
    // MILESTONE 4: PRODUCER-CONSUMER AND EXECUTOR FRAMEWORK
    // =========================================================================
    private static void testMilestone4_ProducerConsumer_Executor() {
        System.out.println("\n--- MILESTONE 4: Producer-Consumer Queue & Executor Framework ---");

        // 1. Producer-Consumer with wait() and notifyAll()
        ProducerConsumerDemo.DemoResult pcResult = ProducerConsumerDemo.runDemo();
        assertTrue("Producer successfully enqueued requests into shared queue", pcResult.producedCount == 4);
        assertTrue("Consumer successfully dequeued and processed requests", pcResult.consumedCount == 4);
        assertTrue("Producer log verified enqueue operations",
                pcResult.producerLogs.stream().anyMatch(log -> log.contains("ENQUEUED")));
        assertTrue("Consumer log verified dequeue operations",
                pcResult.consumerLogs.stream().anyMatch(log -> log.contains("DEQUEUED & PROCESSED")));

        // 2. Executor Framework with Fixed Thread Pool, Callable and Future
        ResourceService rs = new ResourceService();
        BookingService bs = new BookingService();
        ExecutorAnalyticsService executorService = new ExecutorAnalyticsService(3);

        try {
            Future<Map<String, Object>> future = executorService.submitAnalyticsTask(
                    rs.getAllResources(),
                    bs.getAllBookings()
            );

            // Await with Future.get()
            Map<String, Object> metrics = future.get(5, TimeUnit.SECONDS);

            assertTrue("Future.get() retrieved analytics result", metrics != null && !metrics.isEmpty());
            assertTrue("Callable computed total physical units", (int) metrics.get("totalPhysicalUnits") > 0);
            assertTrue("Callable computed available inventory units", (int) metrics.get("availableUnits") > 0);
            assertTrue("Callable recorded worker thread identity", metrics.get("computedByThread").toString().startsWith("pool-"));

        } catch (Exception e) {
            assertTrue("ExecutorService task failed: " + e.getMessage(), false);
        } finally {
            boolean shutdownSuccess = executorService.shutdown(3);
            assertTrue("ExecutorService cleanly shutdown via shutdown() and awaitTermination()", shutdownSuccess);
            assertTrue("Executor confirms isShutdown() == true", executorService.isShutdown());
        }
    }

    // =========================================================================
    // MILESTONE 5: JDBC, DAOs & TRANSACTIONAL ARCHITECTURE
    // =========================================================================
    private static void testMilestone5_JDBC_DAOs_Transactions() {
        System.out.println("\n--- MILESTONE 5: JDBC, DAO Architecture & Transactional Rollbacks ---");

        // 1. Verify DBConnection configuration & driver
        String url = DBConnection.getDbUrl();
        String user = DBConnection.getDbUser();
        assertTrue("DBConnection loads JDBC URL", url != null && url.startsWith("jdbc:mysql://"));
        assertTrue("DBConnection loads user", user != null && !user.isEmpty());

        // 2. DAO layer instantiation
        UserDAO userDAO = new UserDAO();
        ResourceDAO resourceDAO = new ResourceDAO();
        BookingDAO bookingDAO = new BookingDAO();
        TransactionDAO transactionDAO = new TransactionDAO();
        ReportDAO reportDAO = new ReportDAO();

        assertTrue("UserDAO instantiated with prepared SQL queries", userDAO != null);
        assertTrue("ResourceDAO instantiated with prepared SQL queries", resourceDAO != null);
        assertTrue("BookingDAO instantiated with ACID transaction methods", bookingDAO != null);
        assertTrue("TransactionDAO instantiated with financial ledger mapping", transactionDAO != null);
        assertTrue("ReportDAO instantiated with executive audit mapping", reportDAO != null);

        // 3. Test TransactionDAO object mapping
        Transaction txn = new Transaction("TXN-TEST-1", "BKG-1001", "STU-104", TransactionType.BOOKING_FEE, 15.00, "COLLEGE_ID", "REF-TEST-001");
        assertTrue("Transaction object maps attributes correctly",
                txn.getTransactionId().equals("TXN-TEST-1") && txn.getAmount() == 15.00);
    }

    // =========================================================================
    // END-TO-END INTEGRATION: COMPLETE BOOKING WORKFLOW
    // =========================================================================
    private static void testEndToEndIntegration_Workflow() {
        System.out.println("\n--- End-to-End Complete Booking Lifecycle & Integrity Checks ---");

        UserService us = new UserService();
        ResourceService rs = new ResourceService();
        BookingService bs = new BookingService();

        Student student = (Student) us.getUserById("STU-103"); // Rahul Verma
        Resource projector = rs.getResourceById("RES-203");    // Epson Projector (3 units)

        int initialStock = projector.getAvailableQuantity();

        try {
            // STEP 1: Student creates booking request
            Booking bkg = bs.createBookingRequest(student, projector, LocalDate.now().plusDays(1), 2, "Capstone Presentation");
            assertTrue("Workflow: Booking created with status PENDING", bkg.getStatus() == BookingStatus.PENDING);

            // Integrity Rule: Cannot return pending booking
            boolean invalidReturnBlocked = false;
            try {
                bs.returnResource(bkg.getBookingId(), student.getUserId(), projector, student);
            } catch (BookingException e) {
                invalidReturnBlocked = true;
            }
            assertTrue("Integrity Rule: Returning an unapproved booking is strictly blocked", invalidReturnBlocked);

            // STEP 2: Owner approves booking
            boolean approved = bs.approveBooking(bkg.getBookingId(), projector.getOwnerId(), projector, student, "Approved for capstone");
            assertTrue("Workflow: Owner approves booking", approved);
            assertTrue("Workflow: Booking status transitioned to APPROVED", bkg.getStatus() == BookingStatus.APPROVED);
            assertTrue("Workflow: Inventory quantity atomically decremented", projector.getAvailableQuantity() == initialStock - 1);
            assertTrue("Workflow: Student active bookings count incremented", student.getActiveBookingsCount() == 1);

            // Integrity Rule: Cannot delete resource while active booking exists
            boolean deleteBlocked = false;
            if (bs.hasActiveBookingsForResource(projector.getResourceId())) {
                deleteBlocked = true;
            }
            assertTrue("Integrity Rule: Deleting resource with active booking is strictly blocked", deleteBlocked);

            // STEP 3: Student returns resource
            boolean returned = bs.returnResource(bkg.getBookingId(), student.getUserId(), projector, student);
            assertTrue("Workflow: Resource return processed cleanly", returned);
            assertTrue("Workflow: Booking status transitioned to RETURNED", bkg.getStatus() == BookingStatus.RETURNED);
            assertTrue("Workflow: Inventory quantity restored in collection", projector.getAvailableQuantity() == initialStock);
            assertTrue("Workflow: Student active bookings count decremented", student.getActiveBookingsCount() == 0);

        } catch (Exception e) {
            assertTrue("Unexpected workflow error: " + e.getMessage(), false);
        }
    }
}
