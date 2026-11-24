package main.collections;

import main.model.Resource;
import java.util.Comparator;

/**
 * ResourceNameComparator
 * Milestone 2 requirement: Custom Comparator sorting resources alphabetically by name.
 */
public class ResourceNameComparator implements Comparator<Resource> {
    private final boolean ascending;

    public ResourceNameComparator() {
        this(true);
    }

    public ResourceNameComparator(boolean ascending) {
        this.ascending = ascending;
    }

    @Override
    public int compare(Resource r1, Resource r2) {
        if (r1 == null && r2 == null) return 0;
        if (r1 == null) return ascending ? -1 : 1;
        if (r2 == null) return ascending ? 1 : -1;

        int res = r1.getName().compareToIgnoreCase(r2.getName());
        return ascending ? res : -res;
    }
}