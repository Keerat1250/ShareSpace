package main.concurrency;

import main.model.Booking;

import java.util.LinkedList;
import java.util.Queue;


public class BookingQueue {
    private final Queue<Booking> queue;
    private final int capacity;
    private boolean stopRequested;

    public BookingQueue(int capacity) {
        this.capacity = capacity > 0 ? capacity : 5;
        this.queue = new LinkedList<>();
        this.stopRequested = false;
    }

    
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
