package main.collections;

import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidResourceException;
import main.model.Condition;
import main.model.Resource;
import main.model.ResourceCategory;

import java.util.*;
import java.util.function.Consumer;

/**
 * ResourceManager
 * Central engine demonstrating Milestone 2 Collections Framework requirements:
 * - ArrayList: Order-preserving master storage for campus equipment.
 * - HashMap: Key-indexed O(1) direct lookup by unique Resource ID.
 * - HashSet: Ensures uniqueness and prevents duplicate resource registration.
 * - Iterator: Forward sequential traversal of inventory.
 * - ListIterator: Bidirectional traversal and in-place element replacement.
 * - Comparable: Natural alphabetical ordering.
 * - Comparator: Flexible sorting by Name, Price, Category, and Availability.
 * - Top 5 Records: Extraction of leading resources by inventory volume and price.
 */
public class ResourceManager {
    private final List<Resource> resourceList;         // ArrayList implementation
    private final Map<String, Resource> resourceIdMap;  // HashMap implementation
    private final Set<String> uniqueResourceIds;        // HashSet implementation
    private int sequenceCounter = 206;

    public ResourceManager() {
        this.resourceList = new ArrayList<>();
        this.resourceIdMap = new HashMap<>();
        this.uniqueResourceIds = new HashSet<>();
        seedInitialResources();
    }

    private synchronized String generateResourceId() {
        sequenceCounter++;
        return "RES-" + sequenceCounter;
    }

    public synchronized void updateSequenceIfHigher(String resourceId) {
        if (resourceId == null) return;
        try {
            String numPart = resourceId.replaceAll("\\D", "");
            if (!numPart.isEmpty()) {
                int val = Integer.parseInt(numPart);
                if (val >= sequenceCounter) {
                    sequenceCounter = val;
                }
            }
        } catch (Exception ignored) {}
    }

    /**
     * Seeds initial resources demonstrating diverse categories, quantities, and rental fees.
     */
    private void seedInitialResources() {
        try {
            // 1. Dell XPS 15 (Priya - OWN-101)
            addResource(new Resource(
                    "RES-201",
                    "Dell XPS 15 High-Performance Laptop",
                    ResourceCategory.LAPTOPS,
                    "Intel i9, 32GB RAM, RTX 4070. Ideal for ML/AI and rendering projects.",
                    "OWN-101",
                    "Prof. Priya Nair",
                    2, 2,
                    "ECE Lab Block B - Room 204",
                    Condition.EXCELLENT,
                    true,
                    15.00
            ));

            // 2. Sony Alpha A7 IV 4K Camera (Priya - OWN-101)
            addResource(new Resource(
                    "RES-202",
                    "Sony Alpha A7 IV 4K Mirrorless Camera Kit",
                    ResourceCategory.CAMERAS,
                    "Full frame 33MP camera with 24-70mm f/2.8 GM lens, tripod & 128GB card.",
                    "OWN-101",
                    "Prof. Priya Nair",
                    1, 1,
                    "ECE Media Cabinet #3",
                    Condition.NEW,
                    true,
                    25.00
            ));

            // 3. Epson EB-2250U Projector (Amit - OWN-102)
            addResource(new Resource(
                    "RES-203",
                    "Epson EB-2250U 5000 Lumens Full HD Projector",
                    ResourceCategory.PROJECTORS,
                    "Ultra-bright wireless projector with HDMI & VGA cables for symposiums.",
                    "OWN-102",
                    "Amit Kumar",
                    3, 3,
                    "Central Media Lab Desk",
                    Condition.GOOD,
                    true,
                    10.00
            ));

            // 4. Rigol Digital Oscilloscope (Priya - OWN-101)
            addResource(new Resource(
                    "RES-204",
                    "Rigol DS1054Z 50MHz 4-Channel Digital Oscilloscope",
                    ResourceCategory.LAB_EQUIPMENT,
                    "Essential for VLSI, signal processing, and embedded systems hardware debugging.",
                    "OWN-101",
                    "Prof. Priya Nair",
                    2, 2,
                    "Analog Electronics Lab Shelf A",
                    Condition.GOOD,
                    true,
                    0.00 // Academic Free
            ));

            // 5. Introduction to Algorithms 4th Edition (Amit - OWN-102)
            addResource(new Resource(
                    "RES-205",
                    "Introduction to Algorithms (CLRS 4th Edition)",
                    ResourceCategory.BOOKS,
                    "Hardcover copy of MIT Press algorithms reference text.",
                    "OWN-102",
                    "Amit Kumar",
                    4, 4,
                    "Departmental Reading Library",
                    Condition.EXCELLENT,
                    false,
                    0.00 // Academic Free
            ));

            // 6. Robotics Team Dedicated Workstation (Amit - OWN-102)
            addResource(new Resource(
                    "RES-206",
                    "Robotics Innovation Workstation (Bench #4)",
                    ResourceCategory.STUDY_SPACES,
                    "Dedicated ESD safe bench with soldering station and dual monitors.",
                    "OWN-102",
                    "Amit Kumar",
                    1, 1,
                    "Campus Innovation Hub - 1st Floor",
                    Condition.GOOD,
                    true,
                    5.00
            ));

        } catch (DuplicateRecordException | InvalidResourceException e) {
            System.err.println("Warning seeding resources: " + e.getMessage());
        }
    }

    // =========================================================================
    // 1. CRUD OPERATIONS (Using ArrayList, HashMap, HashSet)
    // =========================================================================

    /**
     * Adds a resource to ArrayList, HashMap, and HashSet.
     * Throws DuplicateRecordException if ID already exists in HashSet.
     */
    public synchronized void addResource(Resource resource) throws DuplicateRecordException, InvalidResourceException {
        if (resource == null) {
            throw new InvalidResourceException("Resource instance cannot be null.");
        }
        if (resource.getResourceId() == null || resource.getResourceId().trim().isEmpty()) {
            resource.setResourceId(generateResourceId());
        }
        String id = resource.getResourceId().trim();

        // Milestone 2 HashSet check for duplicate prevention
        if (uniqueResourceIds.contains(id)) {
            throw new DuplicateRecordException("Duplicate resource code: Resource ID '" + id + "' already registered in catalogue.");
        }

        // Add to HashSet
        uniqueResourceIds.add(id);
        // Add to HashMap (O(1) index)
        resourceIdMap.put(id, resource);
        // Add to ArrayList (ordered sequence)
        resourceList.add(resource);
    }

    /**
     * Creates and registers a new Resource with complete validation.
     */
    public Resource createAndAddResource(String name, ResourceCategory category, String description,
                                         String ownerId, String ownerName, int totalQuantity,
                                         String location, Condition condition, boolean requiresApproval,
                                         double pricePerDay)
            throws DuplicateRecordException, InvalidResourceException {

        if (name == null || name.trim().isEmpty()) {
            throw new InvalidResourceException("Resource name cannot be blank.");
        }
        if (totalQuantity <= 0) {
            throw new InvalidResourceException("Total quantity must be at least 1.");
        }
        if (pricePerDay < 0.0) {
            throw new InvalidResourceException("Price per day cannot be negative.");
        }

        String resId = generateResourceId();
        Resource res = new Resource(
                resId,
                name.trim(),
                category != null ? category : ResourceCategory.OTHER,
                description != null ? description.trim() : "",
                ownerId,
                ownerName,
                totalQuantity,
                totalQuantity,
                location != null ? location.trim() : "Main Campus",
                condition != null ? condition : Condition.GOOD,
                requiresApproval,
                pricePerDay
        );
        addResource(res);
        return res;
    }

    /**
     * Milestone 2 HashMap demonstration: O(1) direct lookup by ID.
     */
    public Resource findById(String resourceId) {
        if (resourceId == null) return null;
        return resourceIdMap.get(resourceId.trim());
    }

    /**
     * Search by name/keyword using ArrayList iteration.
     */
    public List<Resource> searchByName(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllResources();
        }
        String query = keyword.trim().toLowerCase();
        List<Resource> results = new ArrayList<>();
        // ArrayList traversal
        for (Resource r : resourceList) {
            if (r.getName().toLowerCase().contains(query) ||
                r.getDescription().toLowerCase().contains(query) ||
                r.getResourceId().toLowerCase().contains(query)) {
                results.add(r);
            }
        }
        return results;
    }

    /**
     * Returns a copy of the ArrayList containing all resources.
     */
    public List<Resource> getAllResources() {
        return new ArrayList<>(resourceList);
    }

    /**
     * Updates resource details (description, condition, location, price).
     */
    public boolean updateResourceDetails(String resourceId, String newDesc, Condition newCondition,
                                         String newLocation, Double newPrice)
            throws InvalidResourceException {
        Resource r = findById(resourceId);
        if (r == null) {
            throw new InvalidResourceException("Cannot update: Resource '" + resourceId + "' does not exist.");
        }
        if (newDesc != null && !newDesc.trim().isEmpty()) {
            r.setDescription(newDesc.trim());
        }
        if (newCondition != null) {
            r.setCondition(newCondition);
        }
        if (newLocation != null && !newLocation.trim().isEmpty()) {
            r.setLocation(newLocation.trim());
        }
        if (newPrice != null && newPrice >= 0.0) {
            r.setPricePerDay(newPrice);
        }
        return true;
    }

    /**
     * Updates total and available quantities in collection.
     */
    public boolean updateQuantity(String resourceId, int newTotalQuantity) throws InvalidResourceException {
        Resource r = findById(resourceId);
        if (r == null) {
            throw new InvalidResourceException("Cannot update: Resource '" + resourceId + "' does not exist.");
        }
        if (newTotalQuantity < 0) {
            throw new InvalidResourceException("Quantity cannot be negative.");
        }
        int diff = newTotalQuantity - r.getTotalQuantity();
        r.setTotalQuantity(newTotalQuantity);
        int newAvailable = Math.max(0, r.getAvailableQuantity() + diff);
        r.setAvailableQuantity(newAvailable);
        return true;
    }

    /**
     * Deletes a resource from ArrayList, HashMap, and HashSet.
     */
    public synchronized boolean deleteResource(String resourceId) throws InvalidResourceException {
        Resource r = findById(resourceId);
        if (r == null) {
            throw new InvalidResourceException("Cannot delete: Resource '" + resourceId + "' not found.");
        }
        // Remove from HashMap
        resourceIdMap.remove(resourceId);
        // Remove from HashSet
        uniqueResourceIds.remove(resourceId);
        // Remove from ArrayList
        resourceList.remove(r);
        return true;
    }

    // =========================================================================
    // 2. FILTERING
    // =========================================================================

    public List<Resource> filterByCategory(ResourceCategory category) {
        if (category == null) return getAllResources();
        List<Resource> filtered = new ArrayList<>();
        for (Resource r : resourceList) {
            if (r.getCategory() == category) {
                filtered.add(r);
            }
        }
        return filtered;
    }

    public List<Resource> filterAvailable() {
        List<Resource> available = new ArrayList<>();
        for (Resource r : resourceList) {
            if (r.isAvailable()) {
                available.add(r);
            }
        }
        return available;
    }

    public List<Resource> filterByOwner(String ownerId) {
        if (ownerId == null) return Collections.emptyList();
        List<Resource> owned = new ArrayList<>();
        for (Resource r : resourceList) {
            if (ownerId.equalsIgnoreCase(r.getOwnerId())) {
                owned.add(r);
            }
        }
        return owned;
    }

    public List<Resource> filterByLocation(String locationKeyword) {
        if (locationKeyword == null || locationKeyword.trim().isEmpty()) return getAllResources();
        String loc = locationKeyword.trim().toLowerCase();
        List<Resource> matched = new ArrayList<>();
        for (Resource r : resourceList) {
            if (r.getLocation().toLowerCase().contains(loc)) {
                matched.add(r);
            }
        }
        return matched;
    }

    // =========================================================================
    // 3. ITERATOR & LISTITERATOR DEMONSTRATIONS
    // =========================================================================

    /**
     * Milestone 2 requirement: Demonstrates explicit Iterator traversal.
     */
    public void traverseWithIterator(Consumer<Resource> consumer) {
        Iterator<Resource> iterator = resourceList.iterator();
        while (iterator.hasNext()) {
            Resource r = iterator.next();
            consumer.accept(r);
        }
    }

    /**
     * Milestone 2 requirement: Demonstrates ListIterator bidirectional traversal.
     * Moves forward to the end, then traverses backward to the start.
     *
     * @return Formatted log showing forward and backward element sequences.
     */
    public List<String> demonstrateBidirectionalTraversal() {
        List<String> log = new ArrayList<>();
        ListIterator<Resource> listIterator = resourceList.listIterator();

        log.add("--- FORWARD TRAVERSAL (using hasNext() and next()) ---");
        while (listIterator.hasNext()) {
            int nextIndex = listIterator.nextIndex();
            Resource r = listIterator.next();
            log.add(String.format("Index %d -> [%s] %s", nextIndex, r.getResourceId(), r.getName()));
        }

        log.add("--- BACKWARD TRAVERSAL (using hasPrevious() and previous()) ---");
        while (listIterator.hasPrevious()) {
            int prevIndex = listIterator.previousIndex();
            Resource r = listIterator.previous();
            log.add(String.format("Index %d <- [%s] %s", prevIndex, r.getResourceId(), r.getName()));
        }

        return log;
    }

    /**
     * Milestone 2 requirement: Demonstrates in-place modification using ListIterator.set(E).
     */
    public boolean updateConditionWithListIterator(String resourceId, Condition newCondition) {
        if (resourceId == null || newCondition == null) return false;
        ListIterator<Resource> listIterator = resourceList.listIterator();
        while (listIterator.hasNext()) {
            Resource current = listIterator.next();
            if (current.getResourceId().equalsIgnoreCase(resourceId)) {
                current.setCondition(newCondition);
                // ListIterator in-place modification
                listIterator.set(current);
                // Keep HashMap in sync
                resourceIdMap.put(current.getResourceId(), current);
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // 4. COMPARABLE & COMPARATOR SORTING
    // =========================================================================

    /**
     * Milestone 2 Comparable: Natural alphabetical ordering by Resource Name.
     */
    public List<Resource> sortNaturalByName() {
        List<Resource> sorted = new ArrayList<>(resourceList);
        Collections.sort(sorted); // Relies on Resource.compareTo(Resource)
        return sorted;
    }

    /**
     * Milestone 2 Comparator: Sort by Name using dedicated ResourceNameComparator.
     */
    public List<Resource> sortByNameComparator(boolean ascending) {
        List<Resource> sorted = new ArrayList<>(resourceList);
        sorted.sort(new ResourceNameComparator(ascending));
        return sorted;
    }

    /**
     * Milestone 2 Comparator: Sort by Price using dedicated ResourcePriceComparator.
     */
    public List<Resource> sortByPriceComparator(boolean ascending) {
        List<Resource> sorted = new ArrayList<>(resourceList);
        sorted.sort(new ResourcePriceComparator(ascending));
        return sorted;
    }

    /**
     * Milestone 2 Comparator: Sort by Category using dedicated ResourceCategoryComparator.
     */
    public List<Resource> sortByCategoryComparator() {
        List<Resource> sorted = new ArrayList<>(resourceList);
        sorted.sort(new ResourceCategoryComparator());
        return sorted;
    }

    /**
     * Milestone 2 Comparator: Sort by Availability using dedicated ResourceAvailabilityComparator.
     */
    public List<Resource> sortByAvailabilityComparator(boolean descending) {
        List<Resource> sorted = new ArrayList<>(resourceList);
        sorted.sort(new ResourceAvailabilityComparator(descending));
        return sorted;
    }

    // =========================================================================
    // 5. TOP FIVE RECORDS EXTRACTION
    // =========================================================================

    /**
     * Milestone 2: Extracts top five resources by available units descending.
     */
    public List<Resource> getTop5ByAvailability() {
        List<Resource> sorted = sortByAvailabilityComparator(true);
        List<Resource> top5 = new ArrayList<>();
        for (int i = 0; i < Math.min(5, sorted.size()); i++) {
            top5.add(sorted.get(i));
        }
        return top5;
    }

    /**
     * Milestone 2: Extracts top five most affordable resources (lowest daily rental fee).
     */
    public List<Resource> getTop5MostAffordable() {
        List<Resource> sorted = sortByPriceComparator(true);
        List<Resource> top5 = new ArrayList<>();
        for (int i = 0; i < Math.min(5, sorted.size()); i++) {
            top5.add(sorted.get(i));
        }
        return top5;
    }

    // =========================================================================
    // 6. COLLECTION DIAGNOSTICS & METRICS
    // =========================================================================

    public int getArrayListSize() {
        return resourceList.size();
    }

    public int getHashMapSize() {
        return resourceIdMap.size();
    }

    public int getHashSetSize() {
        return uniqueResourceIds.size();
    }

    public boolean containsResourceCode(String resourceId) {
        return resourceId != null && uniqueResourceIds.contains(resourceId.trim());
    }
}