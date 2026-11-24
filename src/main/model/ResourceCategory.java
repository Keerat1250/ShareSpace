package main.model;

/**
 * ResourceCategory
 * Categories of resources available for sharing in ShareSpace.
 */
public enum ResourceCategory {
    LAPTOPS("Laptops & Computers"),
    CAMERAS("Cameras & AV Equipment"),
    PROJECTORS("Projectors & Displays"),
    BOOKS("Books & Academic Literature"),
    LAB_EQUIPMENT("Laboratory & Scientific Equipment"),
    SPORTS("Sports & Recreation Equipment"),
    STUDY_SPACES("Study Spaces & Discussion Rooms"),
    OTHER("Other Campus Resources");

    private final String displayName;

    ResourceCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}