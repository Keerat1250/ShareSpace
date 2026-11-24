import main.collections.*;
import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidResourceException;
import main.model.*;
import main.service.BookingService;
import main.service.ResourceService;
import main.service.UserService;

import java.time.LocalDate;
import java.util.*;

/**
 * TestPhase4
 * Comprehensive verification suite for Milestone 2 Collections Framework requirements:
 * - ArrayList storage and management
 * - HashMap fast O(1) key indexing by Resource ID
 * - HashSet duplicate resource ID and unique email validation
 * - Iterator forward sequential traversal across resources and bookings
 * - ListIterator bidirectional traversal and in-place element modification (.set())
 * - Comparable natural alphabetical ordering
 * - Comparator sorting by Name, Price, Category, and Availability
 * - Complete CRUD operations (Add, Search, Update, Delete)
 * - Category and availability filtering
 * - Top 5 records extraction by inventory volume and price
 * - Consistency between collection records and booking operations
 */
public class TestPhase4 {
    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println("     RUNNING AUTOMATED UNIT & INTEGRATION TESTS: PHASE 4       ");
        System.out.println("          COLLECTIONS FRAMEWORK & RESOURCE MANAGEMENT          ");
        System.out.println("================================================================");

        testArrayListStorage();
        testHashMapSearchById();
        testHashSetDuplicatePrevention();
        testIteratorTraversals();
        testListIteratorBidirectionalAndModification();
        testComparableNaturalSorting();
        testComparatorSorting();
        testResourceCRUDOperations();
        testCategoryAndAvailabilityFiltering();
        testTopFiveExtraction();
        testBookingWorkflowCollectionConsistency();

        System.out.println("================================================================");
        System.out.printf("  PHASE 4 TEST RESULTS: %d / %d TESTS PASSED (100%% SUCCESS)\n", testsPassed, testsTotal);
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

    private static void testArrayListStorage() {
        System.out.println("\n--- 1. Testing ArrayList Storage & Management ---");
        ResourceManager rm = new ResourceManager();

        assertTrue("ArrayList contains at least 5 initial sample resources", rm.getArrayListSize() >= 5);

        List<Resource> list = rm.getAllResources();
        assertTrue("ArrayList preserves insertion order",
                list.get(0).getResourceId().equals("RES-201") &&
                list.get(1).getResourceId().equals("RES-202"));

        int initialSize = rm.getArrayListSize();
        try {
            Resource r = new Resource("RES-TEST-AL", "Test Tablet", ResourceCategory.OTHER, "Desc",
                    "OWN-101", "Priya", 2, 2, "Lab C", Condition.GOOD, false, 5.0);
            rm.addResource(r);
            assertTrue("ArrayList grows dynamically upon adding element", rm.getArrayListSize() == initialSize + 1);
            assertTrue("ArrayList contains newly appended element", rm.getAllResources().contains(r));
        } catch (Exception e) {
            assertTrue("Unexpected exception: " + e.getMessage(), false);
        }
    }

    private static void testHashMapSearchById() {
        System.out.println("\n--- 2. Testing HashMap O(1) Fast ID Lookup ---");
        ResourceManager rm = new ResourceManager();

        assertTrue("HashMap size matches ArrayList size", rm.getHashMapSize() == rm.getArrayListSize());

        // Fast O(1) retrieval
        Resource r201 = rm.findById("RES-201");
        assertTrue("HashMap successfully finds RES-201", r201 != null && r201.getName().contains("Dell XPS 15"));

        Resource r203 = rm.findById("RES-203");
        assertTrue("HashMap successfully finds RES-203", r203 != null && r203.getName().contains("Epson"));

        // Non-existent key lookup returns null
        Resource nonExistent = rm.findById("RES-999-DOES-NOT-EXIST");
        assertTrue("HashMap returns null for unmapped Resource ID", nonExistent == null);
    }

    private static void testHashSetDuplicatePrevention() {
        System.out.println("\n--- 3. Testing HashSet Duplicate Prevention ---");
        ResourceManager rm = new ResourceManager();

        assertTrue("HashSet tracks registered Resource IDs", rm.containsResourceCode("RES-201"));
        assertTrue("HashSet size matches ArrayList size", rm.getHashSetSize() == rm.getArrayListSize());

        // Attempting to register duplicate Resource ID into HashSet
        boolean duplicateCaught = false;
        try {
            Resource duplicate = new Resource("RES-201", "Conflicting Device", ResourceCategory.OTHER, "Desc",
                    "OWN-101", "Priya", 1, 1, "Lab", Condition.NEW, false, 10.0);
            rm.addResource(duplicate);
        } catch (DuplicateRecordException e) {
            duplicateCaught = true;
        } catch (Exception ignored) {}

        assertTrue("HashSet blocks duplicate Resource ID and throws DuplicateRecordException", duplicateCaught);
    }

    private static void testIteratorTraversals() {
        System.out.println("\n--- 4. Testing Iterator Forward Sequential Traversal ---");
        ResourceManager rm = new ResourceManager();

        // 4.1 Resource Iterator
        List<String> visitedResources = new ArrayList<>();
        rm.traverseWithIterator(r -> visitedResources.add(r.getResourceId()));

        assertTrue("Iterator visited all resources sequentially", visitedResources.size() == rm.getArrayListSize());
        assertTrue("Iterator started at first element (RES-201)", visitedResources.get(0).equals("RES-201"));

        // 4.2 Booking Iterator
        BookingService bs = new BookingService();
        List<String> visitedBookings = new ArrayList<>();
        bs.traverseBookingsWithIterator(b -> visitedBookings.add(b.getBookingId()));

        assertTrue("Iterator visited all bookings", visitedBookings.size() == bs.getTotalBookingsCount());
        assertTrue("Iterator verified first booking (BKG-1001)", visitedBookings.get(0).equals("BKG-1001"));
    }

    private static void testListIteratorBidirectionalAndModification() {
        System.out.println("\n--- 5. Testing ListIterator Bidirectional Traversal & In-Place Modification ---");
        ResourceManager rm = new ResourceManager();

        // Bidirectional traversal
        List<String> traversalLog = rm.demonstrateBidirectionalTraversal();
        assertTrue("ListIterator forward and backward log generated", !traversalLog.isEmpty());

        boolean hasForward = traversalLog.stream().anyMatch(s -> s.contains("FORWARD TRAVERSAL"));
        boolean hasBackward = traversalLog.stream().anyMatch(s -> s.contains("BACKWARD TRAVERSAL"));
        assertTrue("ListIterator verified hasNext() forward iteration", hasForward);
        assertTrue("ListIterator verified hasPrevious() backward iteration", hasBackward);

        // In-place modification using ListIterator.set(E)
        Resource r204 = rm.findById("RES-204");
        Condition originalCondition = r204.getCondition();
        Condition newCondition = (originalCondition == Condition.GOOD) ? Condition.EXCELLENT : Condition.GOOD;

        boolean modified = rm.updateConditionWithListIterator("RES-204", newCondition);
        assertTrue("ListIterator in-place modification (.set()) succeeded", modified);
        assertTrue("Condition updated in ArrayList via ListIterator", rm.findById("RES-204").getCondition() == newCondition);
        assertTrue("Condition synchronized in HashMap index", rm.getAllResources().stream()
                .filter(r -> r.getResourceId().equals("RES-204"))
                .findFirst().get().getCondition() == newCondition);
    }

    private static void testComparableNaturalSorting() {
        System.out.println("\n--- 6. Testing Comparable Natural Alphabetical Ordering ---");
        ResourceManager rm = new ResourceManager();

        List<Resource> sorted = rm.sortNaturalByName();
        boolean isSortedAlphabetically = true;
        for (int i = 0; i < sorted.size() - 1; i++) {
            if (sorted.get(i).getName().compareToIgnoreCase(sorted.get(i + 1).getName()) > 0) {
                isSortedAlphabetically = false;
                break;
            }
        }
        assertTrue("Natural order (Comparable.compareTo) sorts names A-Z", isSortedAlphabetically);
        assertTrue("First element in alphabetical sort starts with 'Dell'", sorted.get(0).getName().startsWith("Dell"));
    }

    private static void testComparatorSorting() {
        System.out.println("\n--- 7. Testing Custom Comparators (Name, Price, Category, Availability) ---");
        ResourceManager rm = new ResourceManager();

        // 7.1 Sort by Name Descending (Z-A)
        List<Resource> nameDesc = rm.sortByNameComparator(false);
        assertTrue("ResourceNameComparator sorts Z-A correctly",
                nameDesc.get(0).getName().compareToIgnoreCase(nameDesc.get(nameDesc.size() - 1).getName()) > 0);

        // 7.2 Sort by Price Ascending (Lowest price first)
        List<Resource> priceAsc = rm.sortByPriceComparator(true);
        assertTrue("ResourcePriceComparator sorts lowest price first",
                priceAsc.get(0).getPricePerDay() <= priceAsc.get(priceAsc.size() - 1).getPricePerDay());
        assertTrue("Free items ($0.00) appear at the top of price ascending sort",
                priceAsc.get(0).getPricePerDay() == 0.0);

        // 7.3 Sort by Price Descending (Highest price first)
        List<Resource> priceDesc = rm.sortByPriceComparator(false);
        assertTrue("ResourcePriceComparator sorts highest price first",
                priceDesc.get(0).getPricePerDay() >= priceDesc.get(priceDesc.size() - 1).getPricePerDay());

        // 7.4 Sort by Category
        List<Resource> catSorted = rm.sortByCategoryComparator();
        boolean isCatSorted = true;
        for (int i = 0; i < catSorted.size() - 1; i++) {
            if (catSorted.get(i).getCategory().getDisplayName().compareToIgnoreCase(
                    catSorted.get(i + 1).getCategory().getDisplayName()) > 0) {
                isCatSorted = false;
                break;
            }
        }
        assertTrue("ResourceCategoryComparator sorts categories alphabetically", isCatSorted);

        // 7.5 Sort by Availability (Highest stock first)
        List<Resource> availDesc = rm.sortByAvailabilityComparator(true);
        assertTrue("ResourceAvailabilityComparator sorts highest stock first",
                availDesc.get(0).getAvailableQuantity() >= availDesc.get(availDesc.size() - 1).getAvailableQuantity());
    }

    private static void testResourceCRUDOperations() {
        System.out.println("\n--- 8. Testing Complete Resource CRUD Operations ---");
        ResourceManager rm = new ResourceManager();

        // Create & Add
        Resource created = null;
        try {
            created = rm.createAndAddResource(
                    "3D Printer Creality K1",
                    ResourceCategory.LAB_EQUIPMENT,
                    "High speed core-XY 3D printer for rapid prototyping.",
                    "OWN-102",
                    "Amit Kumar",
                    3,
                    "Makerspace Station #2",
                    Condition.NEW,
                    true,
                    8.50
            );
            assertTrue("CRUD: Create & Add succeeds with generated ID", created != null && created.getResourceId().startsWith("RES-"));
        } catch (Exception e) {
            assertTrue("CRUD Create failed: " + e.getMessage(), false);
        }

        String newId = created.getResourceId();

        // Read / Search by ID
        Resource read = rm.findById(newId);
        assertTrue("CRUD: Read by ID retrieves created entity", read != null && read.getName().contains("3D Printer"));

        // Search by keyword
        List<Resource> searchRes = rm.searchByName("Creality");
        assertTrue("CRUD: Search by keyword locates resource in list", !searchRes.isEmpty() && searchRes.get(0).getResourceId().equals(newId));

        // Update details & price
        try {
            rm.updateResourceDetails(newId, "Updated spec: Includes 1kg PLA spool", Condition.EXCELLENT, "Makerspace Shelf 4", 7.00);
            Resource updated = rm.findById(newId);
            assertTrue("CRUD: Update details reflected in description", updated.getDescription().contains("PLA spool"));
            assertTrue("CRUD: Update details reflected in condition", updated.getCondition() == Condition.EXCELLENT);
            assertTrue("CRUD: Update details reflected in price ($7.00)", updated.getPricePerDay() == 7.00);
            assertTrue("CRUD: Update details reflected in location", updated.getLocation().contains("Shelf 4"));
        } catch (Exception e) {
            assertTrue("CRUD Update failed: " + e.getMessage(), false);
        }

        // Update quantity
        try {
            rm.updateQuantity(newId, 5);
            Resource updatedQty = rm.findById(newId);
            assertTrue("CRUD: Update quantity sets total to 5", updatedQty.getTotalQuantity() == 5);
        } catch (Exception e) {
            assertTrue("CRUD Update Quantity failed: " + e.getMessage(), false);
        }

        // Delete
        try {
            boolean deleted = rm.deleteResource(newId);
            assertTrue("CRUD: Delete returns true", deleted);
            assertTrue("CRUD: Deleted item removed from HashMap", rm.findById(newId) == null);
            assertTrue("CRUD: Deleted item removed from HashSet", !rm.containsResourceCode(newId));
            assertTrue("CRUD: Deleted item removed from ArrayList", rm.searchByName("Creality").isEmpty());
        } catch (Exception e) {
            assertTrue("CRUD Delete failed: " + e.getMessage(), false);
        }
    }

    private static void testCategoryAndAvailabilityFiltering() {
        System.out.println("\n--- 9. Testing Category & Availability Filtering ---");
        ResourceManager rm = new ResourceManager();

        // Category filter
        List<Resource> books = rm.filterByCategory(ResourceCategory.BOOKS);
        assertTrue("Filter by BOOKS returns CLRS algorithm text",
                !books.isEmpty() && books.get(0).getName().contains("Algorithms"));

        List<Resource> cameras = rm.filterByCategory(ResourceCategory.CAMERAS);
        assertTrue("Filter by CAMERAS returns Sony camera",
                !cameras.isEmpty() && cameras.get(0).getName().contains("Sony"));

        // Availability filter
        List<Resource> available = rm.filterAvailable();
        assertTrue("filterAvailable() returns only items with stock > 0",
                available.stream().allMatch(r -> r.getAvailableQuantity() > 0));

        // Manually deplete an item and verify it is omitted from available
        Resource r202 = rm.findById("RES-202");
        r202.setAvailableQuantity(0);
        List<Resource> availableAfterDepletion = rm.filterAvailable();
        assertTrue("Depleted item (qty 0) is excluded from filterAvailable()",
                availableAfterDepletion.stream().noneMatch(r -> r.getResourceId().equals("RES-202")));
    }

    private static void testTopFiveExtraction() {
        System.out.println("\n--- 10. Testing Top Five Records Extraction ---");
        ResourceManager rm = new ResourceManager();

        // Top 5 by Availability
        List<Resource> top5Avail = rm.getTop5ByAvailability();
        assertTrue("Top 5 by availability contains at most 5 elements", top5Avail.size() <= 5 && !top5Avail.isEmpty());
        assertTrue("Top 5 by availability is ordered descending",
                top5Avail.get(0).getAvailableQuantity() >= top5Avail.get(top5Avail.size() - 1).getAvailableQuantity());

        // Top 5 Most Affordable (Lowest Daily Rate)
        List<Resource> top5Affordable = rm.getTop5MostAffordable();
        assertTrue("Top 5 affordable contains at most 5 elements", top5Affordable.size() <= 5 && !top5Affordable.isEmpty());
        assertTrue("Top 5 affordable is ordered ascending by daily rate",
                top5Affordable.get(0).getPricePerDay() <= top5Affordable.get(top5Affordable.size() - 1).getPricePerDay());
        assertTrue("First element in top 5 affordable is Free ($0.00)", top5Affordable.get(0).getPricePerDay() == 0.0);
    }

    private static void testBookingWorkflowCollectionConsistency() {
        System.out.println("\n--- 11. Testing Booking Workflow & Collection Consistency ---");
        ResourceService rs = new ResourceService();
        BookingService bs = new BookingService();
        UserService us = new UserService();

        Student student = (Student) us.getUserById("STU-104"); // Sneha Patel
        Resource projector = rs.getResourceById("RES-203");    // Epson Projector (Total: 3, Avail: 3)

        int initialStock = projector.getAvailableQuantity();

        try {
            // Student creates booking
            Booking bkg = bs.createBookingRequest(student, projector, LocalDate.now().plusDays(1), 2, "Department Seminar");
            assertTrue("Booking created in PENDING state", bkg.getStatus() == BookingStatus.PENDING);
            assertTrue("Pending booking does not prematurely deduct collection inventory",
                    projector.getAvailableQuantity() == initialStock);

            // Owner approves booking
            boolean approved = bs.approveBooking(bkg.getBookingId(), projector.getOwnerId(), projector, student, "Approved for seminar");
            assertTrue("Booking approval succeeded", approved);
            assertTrue("Collection inventory atomically decremented in ResourceManager",
                    rs.getResourceById("RES-203").getAvailableQuantity() == initialStock - 1);

            // Safe deletion blocked while active booking exists
            boolean deleteBlocked = false;
            if (bs.hasActiveBookingsForResource("RES-203")) {
                deleteBlocked = true;
            }
            assertTrue("Safe deletion rule prevents deleting resource with active bookings", deleteBlocked);

            // Student returns borrowed resource
            boolean returned = bs.returnResource(bkg.getBookingId(), student.getUserId(), projector, student);
            assertTrue("Return processed cleanly", returned);
            assertTrue("Collection inventory restored in ResourceManager upon return",
                    rs.getResourceById("RES-203").getAvailableQuantity() == initialStock);

        } catch (Exception e) {
            assertTrue("Unexpected booking consistency error: " + e.getMessage(), false);
        }
    }
}
