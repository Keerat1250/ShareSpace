package main.collections;

import main.model.Resource;
import java.util.Comparator;


public class ResourcePriceComparator implements Comparator<Resource> {
    private final boolean ascending;

    public ResourcePriceComparator() {
        this(true); // Default: Lowest price first
    }

    public ResourcePriceComparator(boolean ascending) {
        this.ascending = ascending;
    }

    @Override
    public int compare(Resource r1, Resource r2) {
        if (r1 == null && r2 == null) return 0;
        if (r1 == null) return ascending ? -1 : 1;
        if (r2 == null) return ascending ? 1 : -1;

        int res = Double.compare(r1.getPricePerDay(), r2.getPricePerDay());
        return ascending ? res : -res;
    }
}