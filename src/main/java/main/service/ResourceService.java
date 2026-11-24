package main.service;

import main.collections.ResourceManager;
import main.dao.ResourceDAO;
import main.database.DBConnection;
import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidResourceException;
import main.model.Condition;
import main.model.Resource;
import main.model.ResourceCategory;

import java.sql.SQLException;
import java.util.List;

/**
 * ResourceService
 * High-level business service orchestrating campus equipment operations.
 * Milestone 2 & Milestone 5 Integration:
 * - Delegates collection storage and algorithmic operations to ResourceManager.
 * - Integrates with ResourceDAO for MySQL database persistence.
 * - Exposes natural ordering (Comparable) and custom Comparators (Name, Price, Category, Availability).
 * - Exposes Iterator and ListIterator bidirectional inspection and modification.
 * - Exposes Top 5 records analysis.
 */
public class ResourceService {
    private final ResourceManager resourceManager;
    private final ResourceDAO resourceDAO;

    public ResourceService() {
        this.resourceManager = new ResourceManager();
        this.resourceDAO = new ResourceDAO();
        syncFromDatabase();
    }

    public ResourceService(ResourceManager resourceManager) {
        this.resourceManager = resourceManager != null ? resourceManager : new ResourceManager();
        this.resourceDAO = new ResourceDAO();
        syncFromDatabase();
    }

    private void syncFromDatabase() {
        if (DBConnection.isAvailable()) {
            try {
                List<Resource> dbResources = resourceDAO.findAll();
                for (Resource r : dbResources) {
                    if (!resourceManager.containsResourceCode(r.getResourceId())) {
                        resourceManager.addResource(r);
                    }
                    resourceManager.updateSequenceIfHigher(r.getResourceId());
                }
            } catch (Exception ignored) {
            }
        }
    }

    public ResourceManager getResourceManager() {
        return resourceManager;
    }

    /**
     * Backward-compatible addResource (default price = 0.0).
     */
    public Resource addResource(String name, ResourceCategory category, String description,
                                String ownerId, String ownerName, int totalQuantity,
                                String location, Condition condition, boolean requiresApproval)
            throws DuplicateRecordException, InvalidResourceException {
        return addResource(name, category, description, ownerId, ownerName, totalQuantity, location, condition, requiresApproval, 0.0);
    }

    /**
     * Milestone 2 addResource with daily rental/borrowing fee and Milestone 5 DB sync.
     */
    public Resource addResource(String name, ResourceCategory category, String description,
                                String ownerId, String ownerName, int totalQuantity,
                                String location, Condition condition, boolean requiresApproval,
                                double pricePerDay)
            throws DuplicateRecordException, InvalidResourceException {
        Resource res = resourceManager.createAndAddResource(
                name, category, description, ownerId, ownerName,
                totalQuantity, location, condition, requiresApproval, pricePerDay
        );

        if (DBConnection.isAvailable()) {
            try {
                resourceDAO.save(res);
            } catch (SQLException e) {
                // Remove from in-memory collection if DB save fails
                resourceManager.deleteResource(res.getResourceId());
                throw new InvalidResourceException("Database error saving resource: " + e.getMessage(), e);
            }
        }

        return res;
    }

    public Resource getResourceById(String resourceId) {
        Resource r = resourceManager.findById(resourceId);
        if (r == null && DBConnection.isAvailable()) {
            try {
                r = resourceDAO.findById(resourceId);
                if (r != null) {
                    resourceManager.addResource(r);
                }
            } catch (Exception ignored) {
            }
        }
        return r;
    }

    public List<Resource> getAllResources() {
        return resourceManager.getAllResources();
    }

    public List<Resource> getAvailableResources() {
        return resourceManager.filterAvailable();
    }

    public List<Resource> getResourcesByOwner(String ownerId) {
        return resourceManager.filterByOwner(ownerId);
    }

    public List<Resource> searchByName(String keyword) {
        return resourceManager.searchByName(keyword);
    }

    public List<Resource> filterByCategory(ResourceCategory category) {
        return resourceManager.filterByCategory(category);
    }

    public List<Resource> filterByLocation(String location) {
        return resourceManager.filterByLocation(location);
    }

    public void updateResourceDetails(String resourceId, String description, Condition condition)
            throws InvalidResourceException {
        updateResourceDetails(resourceId, description, condition, null, null);
    }

    public void updateResourceDetails(String resourceId, String description, Condition condition,
                                      String location, Double pricePerDay)
            throws InvalidResourceException {
        resourceManager.updateResourceDetails(resourceId, description, condition, location, pricePerDay);
        if (DBConnection.isAvailable()) {
            Resource r = resourceManager.findById(resourceId);
            if (r != null) {
                try {
                    resourceDAO.updateDetails(r);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public void updateQuantity(String resourceId, int newTotal) throws InvalidResourceException {
        resourceManager.updateQuantity(resourceId, newTotal);
        if (DBConnection.isAvailable()) {
            Resource r = resourceManager.findById(resourceId);
            if (r != null) {
                try {
                    resourceDAO.updateQuantity(resourceId, r.getTotalQuantity(), r.getAvailableQuantity());
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public void updateLocation(String resourceId, String newLocation) throws InvalidResourceException {
        updateResourceDetails(resourceId, null, null, newLocation, null);
    }

    public boolean deleteResource(String resourceId) throws InvalidResourceException {
        boolean ok = resourceManager.deleteResource(resourceId);
        if (ok && DBConnection.isAvailable()) {
            try {
                resourceDAO.delete(resourceId);
            } catch (SQLException ignored) {
            }
        }
        return ok;
    }

    // =========================================================================
    // Milestone 2 Sorting & Comparators
    // =========================================================================

    /**
     * Milestone 2 Comparable: Natural order alphabetical sorting.
     */
    public List<Resource> getResourcesSortedByName() {
        return resourceManager.sortNaturalByName();
    }

    /**
     * Milestone 2 Comparator: Sort by Name ascending or descending.
     */
    public List<Resource> getResourcesSortedByName(boolean ascending) {
        return resourceManager.sortByNameComparator(ascending);
    }

    /**
     * Milestone 2 Comparator: Sort by Price/Daily Rate.
     */
    public List<Resource> getResourcesSortedByPrice(boolean ascending) {
        return resourceManager.sortByPriceComparator(ascending);
    }

    /**
     * Milestone 2 Comparator: Sort by Category.
     */
    public List<Resource> getResourcesSortedByCategory() {
        return resourceManager.sortByCategoryComparator();
    }

    /**
     * Milestone 2 Comparator: Sort by Inventory Availability descending.
     */
    public List<Resource> getResourcesSortedByAvailability() {
        return resourceManager.sortByAvailabilityComparator(true);
    }

    // =========================================================================
    // Milestone 2 Top Five Records
    // =========================================================================

    public List<Resource> getTop5AvailableResources() {
        return resourceManager.getTop5ByAvailability();
    }

    public List<Resource> getTop5AffordableResources() {
        return resourceManager.getTop5MostAffordable();
    }

    // =========================================================================
    // Milestone 2 Iterator & ListIterator Demonstrations
    // =========================================================================

    public List<String> demonstrateListIterator() {
        return resourceManager.demonstrateBidirectionalTraversal();
    }

    public boolean updateConditionWithListIterator(String resourceId, Condition newCondition) {
        return resourceManager.updateConditionWithListIterator(resourceId, newCondition);
    }

    public int getTotalResourceCount() {
        return resourceManager.getArrayListSize();
    }
}
