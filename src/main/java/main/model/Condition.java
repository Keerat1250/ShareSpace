package main.model;

/**
 * Condition
 * Represents physical and functional condition of listed equipment.
 */
public enum Condition {
    NEW("Brand New / Mint"),
    EXCELLENT("Excellent Condition"),
    GOOD("Good Functional Condition"),
    FAIR("Fair / Usable with Minor Wear");

    private final String label;

    Condition(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}