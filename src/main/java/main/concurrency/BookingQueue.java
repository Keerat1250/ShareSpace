package main.concurrency;

import main.model.Booking;

import java.util.LinkedList;
import java.util.Queue;

/**
 * BookingQueue
 * Milestone 4 requirement: Thread-safe bounded request queue implementing
 * the Producer-Consumer pattern using synchronized, wait(), notifyAll(),
 * and while(condition) guards.
 */
public class BookingQueue {
    private final Queue<Booking> queue;
    private final int capacity;
    private boolean stopRequested;

    public BookingQueue(int capacity) {
        this.capacity = capacity > 0 ? capacity : 5;
        this.queue = new LinkedList<>();
        this.stopRequested = false;
    }

    /**
     * Producer method: Inserts booking request into queue.
     * Blocks if queue is at capacity until space becomes available.
     */
    public synchronized boolean enqueue(Booking booking) throws InterruptedException {
        while (queue.size() >= capacity && !stopRequested) {
            wait();
        }

        if (stopRequested) {
            return false;
        }

        queue.add(booking);
        // Wake up waiting consumers
        notifyAll();
        return true;
    }

    /**
     * Consumer method: Retrieves and removes booking request from queue.
     * Blocks if queue is empty until an item is enqueued or queue is stopped.
     */
    public synchronized Booking dequeue() throws InterruptedException {
        while (queue.isEmpty() && !stopRequested) {
            wait();
        }

        if (queue.isEmpty()) {
            return null; // Queue stopped and drained
        }

        Booking item = queue.poll();
        // Wake up waiting producers
        notifyAll();
        return item;
    }

    /**
     * Signals workers to stop waiting and cleanly drain remaining items.
     */
    public synchronized void stop() {
        this.stopRequested = true;
        notifyAll();
    }

    public synchronized int size() {
        return queue.size();
    }

    public synchronized boolean isEmpty() {
        return queue.isEmpty();
    }

    public int getCapacity() {
        return capacity;
    }
}
