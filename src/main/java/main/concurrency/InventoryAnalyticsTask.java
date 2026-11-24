package main.concurrency;

import main.model.Booking;
import main.model.BookingStatus;
import main.model.Resource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * InventoryAnalyticsTask
 * Milestone 4 requirement: Implements Callable to execute asynchronous analytics computations.
 * Calculates inventory volumes, availability ratios, and pending queue metrics.
 */
public class InventoryAnalyticsTask implements Callable<Map<String, Object>> {
    private final List<Resource> resourceSnapshot;
    private final List<Booking> bookingSnapshot;

    public InventoryAnalyticsTask(List<Resource> resourceSnapshot, List<Booking> bookingSnapshot) {
        this.resourceSnapshot = resourceSnapshot;
        this.bookingSnapshot = bookingSnapshot;
    }

    @Override
    public Map<String, Object> call() throws Exception {
        // Simulate complex analytical aggregation
        Thread.sleep(80);

        int totalUnits = 0;
        int availableUnits = 0;
        double maxPrice = 0.0;
        String mostExpensiveItem = "None";

        for (Resource r : resourceSnapshot) {
            totalUnits += r.getTotalQuantity();
            availableUnits += r.getAvailableQuantity();
            if (r.getPricePerDay() > maxPrice) {
                maxPrice = r.getPricePerDay();
                mostExpensiveItem = r.getName();
            }
        }

        int pendingBookings = 0;
        int activeBookings = 0;
        for (Booking b : bookingSnapshot) {
            if (b.getStatus() == BookingStatus.PENDING) pendingBookings++;
            if (b.getStatus() == BookingStatus.APPROVED || b.getStatus() == BookingStatus.ACTIVE) activeBookings++;
        }

        int checkedOutUnits = totalUnits - availableUnits;
        double utilization = totalUnits > 0 ? ((double) checkedOutUnits / totalUnits) * 100.0 : 0.0;

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalDistinctResources", resourceSnapshot.size());
        metrics.put("totalPhysicalUnits", totalUnits);
        metrics.put("availableUnits", availableUnits);
        metrics.put("checkedOutUnits", checkedOutUnits);
        metrics.put("utilizationPercentage", utilization);
        metrics.put("pendingBookingsCount", pendingBookings);
        metrics.put("activeCirculationCount", activeBookings);
        metrics.put("premiumItemName", mostExpensiveItem);
        metrics.put("premiumItemRate", maxPrice);
        metrics.put("computedByThread", Thread.currentThread().getName());

        return metrics;
    }
}
