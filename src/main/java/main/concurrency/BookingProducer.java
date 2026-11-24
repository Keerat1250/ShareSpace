package main.concurrency;

import main.model.Booking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BookingProducer
 * Milestone 4 requirement: Producer thread receiving and queuing booking requests.
 */
public class BookingProducer implements Runnable {
    private final BookingQueue queue;
    private final List<Booking> requestsToSubmit;
    private final int delayMs;
    private final List<String> productionLog;

    public BookingProducer(BookingQueue queue, List<Booking> requestsToSubmit, int delayMs) {
        this.queue = queue;
        this.requestsToSubmit = requestsToSubmit != null ? requestsToSubmit : Collections.emptyList();
        this.delayMs = delayMs > 0 ? delayMs : 50;
        this.productionLog = Collections.synchronizedList(new ArrayList<>());
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        for (Booking booking : requestsToSubmit) {
            try {
                boolean accepted = queue.enqueue(booking);
                if (accepted) {
                    productionLog.add(String.format("[%s] ENQUEUED request %s for '%s' (Queue size: %d)",
                            threadName, booking.getBookingId(), booking.getResourceName(), queue.size()));
                } else {
                    productionLog.add(String.format("[%s] Queue stopped. Could not enqueue %s",
                            threadName, booking.getBookingId()));
                    break;
                }
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                productionLog.add(String.format("[%s] Producer interrupted.", threadName));
                break;
            }
        }
    }

    public List<String> getProductionLog() {
        return new ArrayList<>(productionLog);
    }
}
