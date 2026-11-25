package main.concurrency;

import main.model.Booking;
import main.model.Resource;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;


public class ExecutorAnalyticsService {
    private final ExecutorService executor;

    public ExecutorAnalyticsService() {
        // Fixed thread pool with 3 worker threads
        this.executor = Executors.newFixedThreadPool(3);
    }

    public ExecutorAnalyticsService(int poolSize) {
        this.executor = Executors.newFixedThreadPool(poolSize > 0 ? poolSize : 3);
    }

    
    public Future<Map<String, Object>> submitAnalyticsTask(List<Resource> resources, List<Booking> bookings) {
        InventoryAnalyticsTask task = new InventoryAnalyticsTask(resources, bookings);
        return executor.submit(task);
    }

    
    public Map<String, Object> executeAndRetrieveMetrics(List<Resource> resources, List<Booking> bookings)
            throws InterruptedException, ExecutionException, TimeoutException {

        Future<Map<String, Object>> future = submitAnalyticsTask(resources, bookings);

        // Await result using Future.get() with 5-second timeout
        return future.get(5, TimeUnit.SECONDS);
    }

    
    public boolean shutdown(long timeoutSeconds) {
        executor.shutdown(); // Stop accepting new tasks
        try {
            if (!executor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS)) {
                executor.shutdownNow(); // Force cancel if timeout exceeded
                return false;
            }
            return true;
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public boolean isShutdown() {
        return executor.isShutdown();
    }

    public boolean isTerminated() {
        return executor.isTerminated();
    }
}
