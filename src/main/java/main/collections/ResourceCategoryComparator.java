package main.collections;

import main.model.Resource;
import java.util.Comparator;


public class ResourceCategoryComparator implements Comparator<Resource> {
    @Override
    public int compare(Resource r1, Resource r2) {
        if (r1 == null && r2 == null) return 0;
        if (r1 == null) return -1;
        if (r2 == null) return 1;

        return r1.getCategory().getDisplayName().compareToIgnoreCase(r2.getCategory().getDisplayName());
    }
}