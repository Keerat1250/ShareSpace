package main.concurrency;

import main.model.Booking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BookingConsumer
 * Milestone 4 requirement: Consumer thread removing requests from queue and processing them.
 */
public class BookingConsumer implements Runnable {
    private final BookingQueue queue;
    private final int expectedCount;
    private final int processingTimeMs;
    private final List<Booking> processedBookings;
    private final List<String> consumptionLog;

    public BookingConsumer(BookingQueue queue, int expectedCount, int processingTimeMs) {
        this.queue = queue;
        this.expectedCount = expectedCount;
        this.processingTimeMs = processingTimeMs > 0 ? processingTimeMs : 70;
        this.processedBookings = Collections.synchronizedList(new ArrayList<>());
        this.consumptionLog = Collections.synchronizedList(new ArrayList<>());
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        int count = 0;
        while (count < expectedCount) {
            try {
                Booking item = queue.dequeue();
                if (item == null) {
                    consumptionLog.add(String.format("[%s] Queue empty and closed. Consumer shutting down.", threadName));
                    break;
                }

                // Simulate processing time
                Thread.sleep(processingTimeMs);

                processedBookings.add(item);
                count++;
                consumptionLog.add(String.format("[%s] DEQUEUED & PROCESSED %s for student '%s' (Total processed: %d/%d)",
                        threadName, item.getBookingId(), item.getStudentName(), count, expectedCount));

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                consumptionLog.add(String.format("[%s] Consumer interrupted.", threadName));
                break;
            }
        }
    }

    public List<Booking> getProcessedBookings() {
        return new ArrayList<>(processedBookings);
    }

    public List<String> getConsumptionLog() {
        return new ArrayList<>(consumptionLog);
    }
}
