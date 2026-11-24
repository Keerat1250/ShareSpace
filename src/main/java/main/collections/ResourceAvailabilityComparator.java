package main.collections;

import main.model.Resource;
import java.util.Comparator;


public class ResourceAvailabilityComparator implements Comparator<Resource> {
    private final boolean descending;

    public ResourceAvailabilityComparator() {
        this(true); 
    }

    public ResourceAvailabilityComparator(boolean descending) {
        this.descending = descending;
    }

    @Override
    public int compare(Resource r1, Resource r2) {
        if (r1 == null && r2 == null) return 0;
        if (r1 == null) return descending ? 1 : -1;
        if (r2 == null) return descending ? -1 : 1;

        int res = Integer.compare(r1.getAvailableQuantity(), r2.getAvailableQuantity());
        return descending ? -res : res;
    }
}