package main.model;

import main.interfaces.Eligible;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Resource Class
 * Represents equipment or physical space available on campus for sharing.
 * Demonstrates:
 * - Interface Implementation: Implements Eligible for student reservation eligibility checks.
 * - Natural Ordering: Implements Comparable<Resource> for sorting by name.
 * - Encapsulation: Protected attributes with thorough validation in getters/setters.
 * - Wrapper Classes: Uses Integer for quantities and Boolean for flags.
 */
public class Resource implements Eligible, Comparable<Resource> {
    private String resourceId;
    private String name;
    private ResourceCategory category;
    private String description;
    private String ownerId;
    private String ownerName;
    private Integer totalQuantity;
    private Integer availableQuantity;
    private String location;
    private Condition condition;
    private Boolean requiresApproval;
    private Double pricePerDay;
    private LocalDateTime createdAt;

    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Resource() {
        this.totalQuantity = 1;
        this.availableQuantity = 1;
        this.condition = Condition.GOOD;
        this.requiresApproval = Boolean.TRUE;
        this.pricePerDay = 0.0;
        this.createdAt = LocalDateTime.now();
    }

    public Resource(String resourceId, String name, ResourceCategory category, String description,
                    String ownerId, String ownerName, Integer totalQuantity, Integer availableQuantity,
                    String location, Condition condition, Boolean requiresApproval) {
        this.resourceId = (resourceId != null) ? resourceId.trim() : "";
        this.name = (name != null) ? name.trim() : "";
        this.category = (category != null) ? category : ResourceCategory.OTHER;
        this.description = (description != null) ? description.trim() : "";
        this.ownerId = (ownerId != null) ? ownerId.trim() : "";
        this.ownerName = (ownerName != null) ? ownerName.trim() : "";
        this.totalQuantity = (totalQuantity != null && totalQuantity >= 0) ? totalQuantity : 1;
        this.availableQuantity = (availableQuantity != null && availableQuantity >= 0) ? availableQuantity : this.totalQuantity;
        this.location = (location != null) ? location.trim() : "Main Campus";
        this.condition = (condition != null) ? condition : Condition.GOOD;
        this.requiresApproval = (requiresApproval != null) ? requiresApproval : Boolean.TRUE;
        this.pricePerDay = 0.0;
        this.createdAt = LocalDateTime.now();
    }

    // Overloaded Constructor with Price per Day
    public Resource(String resourceId, String name, ResourceCategory category, String description,
                    String ownerId, String ownerName, Integer totalQuantity, Integer availableQuantity,
                    String location, Condition condition, Boolean requiresApproval, Double pricePerDay) {
        this(resourceId, name, category, description, ownerId, ownerName, totalQuantity, availableQuantity, location, condition, requiresApproval);
        this.pricePerDay = (pricePerDay != null && pricePerDay >= 0.0) ? pricePerDay : 0.0;
    }

    /**
     * Milestone 1 requirement: Contract method from Eligible interface.
     * Evaluates whether a student is eligible to request this resource.
     */
    @Override
    public boolean isEligible(Student student) {
        if (student == null) {
            return false;
        }
        // Rule 1: Account must be active
        if (!student.isActive()) {
            return false;
        }
        // Rule 2: Cannot exceed max borrow limit
        if (student.getActiveBookingsCount() >= student.getBorrowLimit()) {
            return false;
        }
        // Rule 3: High-value lab equipment or cameras require a positive reputation score >= 3.0
        if ((category == ResourceCategory.LAB_EQUIPMENT || category == ResourceCategory.CAMERAS) 
                && student.getReputationScore() < 3.0) {
            return false;
        }
        return true;
    }

    /**
     * Comparable implementation for natural alphabetical ordering by resource name.
     */
    @Override
    public int compareTo(Resource other) {
        if (other == null || other.getName() == null) return 1;
        if (this.name == null) return -1;
        return this.name.compareToIgnoreCase(other.name);
    }

    public boolean isAvailable() {
        return availableQuantity != null && availableQuantity > 0;
    }

    public synchronized boolean decrementQuantity() {
        if (availableQuantity != null && availableQuantity > 0) {
            availableQuantity--;
            return true;
        }
        return false;
    }

    public synchronized void incrementQuantity() {
        if (availableQuantity != null && availableQuantity < totalQuantity) {
            availableQuantity++;
        }
    }

    // Getters and Setters
    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = (resourceId != null) ? resourceId.trim() : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = (name != null) ? name.trim() : "";
    }

    public ResourceCategory getCategory() {
        return category;
    }

    public void setCategory(ResourceCategory category) {
        this.category = (category != null) ? category : ResourceCategory.OTHER;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = (description != null) ? description.trim() : "";
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = (ownerId != null) ? ownerId.trim() : "";
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = (ownerName != null) ? ownerName.trim() : "";
    }

    public Integer getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(Integer totalQuantity) {
        this.totalQuantity = (totalQuantity != null && totalQuantity >= 0) ? totalQuantity : 0;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(Integer availableQuantity) {
        this.availableQuantity = (availableQuantity != null && availableQuantity >= 0) ? availableQuantity : 0;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = (location != null) ? location.trim() : "";
    }

    public Condition getCondition() {
        return condition;
    }

    public void setCondition(Condition condition) {
        this.condition = (condition != null) ? condition : Condition.GOOD;
    }

    public Boolean getRequiresApproval() {
        return requiresApproval;
    }

    public void setRequiresApproval(Boolean requiresApproval) {
        this.requiresApproval = (requiresApproval != null) ? requiresApproval : Boolean.TRUE;
    }

    public Double getPricePerDay() {
        return pricePerDay != null ? pricePerDay : 0.0;
    }

    public void setPricePerDay(Double pricePerDay) {
        this.pricePerDay = (pricePerDay != null && pricePerDay >= 0.0) ? pricePerDay : 0.0;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void displayDetails() {
        System.out.println("+--------------------------------------------------------+");
        System.out.println("|                   RESOURCE DETAILS                     |");
        System.out.println("+--------------------------------------------------------+");
        System.out.printf("| ID              : %-36s |%n", resourceId);
        System.out.printf("| Name            : %-36s |%n", name);
        System.out.printf("| Category        : %-36s |%n", category.getDisplayName());
        System.out.printf("| Owner           : %-36s |%n", ownerName + " (" + ownerId + ")");
        System.out.printf("| Location        : %-36s |%n", location);
        System.out.printf("| Condition       : %-36s |%n", condition.getLabel());
        System.out.printf("| Available / Total: %-35s |%n", availableQuantity + " / " + totalQuantity);
        System.out.printf("| Daily Rate      : %-36s |%n", pricePerDay > 0.0 ? String.format("$%.2f / day", pricePerDay) : "Free (Academic)");
        System.out.printf("| Approval Needed : %-36s |%n", (requiresApproval ? "Yes" : "Auto-Approved"));
        System.out.printf("| Listed Date     : %-36s |%n", (createdAt != null ? createdAt.format(FORMATTER) : "N/A"));
        System.out.println("+--------------------------------------------------------+");
        System.out.println("| Description:                                           |");
        System.out.printf("| %-54s |%n", description.length() > 54 ? description.substring(0, 51) + "..." : description);
        System.out.println("+--------------------------------------------------------+");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Resource resource = (Resource) o;
        return Objects.equals(resourceId, resource.resourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(resourceId);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | Cat: %s | Qty: %d/%d | Rate: $%.2f/d | Loc: %s",
                resourceId, name, category.name(), availableQuantity, totalQuantity, getPricePerDay(), location);
    }
}