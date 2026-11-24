package main.concurrency;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SlotManager
 * Milestone 3 requirement: Shared manager handling inventory slot allocations under concurrent access.
 * Demonstrates:
 * - Critical section protection via synchronized methods/blocks.
 * - Atomic check-and-decrement preventing race conditions and overbooking.
 * - Race condition demonstration when synchronization is omitted.
 */
public class SlotManager {
    private final String resourceId;
    private final String resourceName;
    private final int initialSlots;
    private int availableSlots;
    private final List<String> successfulReservations;
    private final List<String> failedReservations;
    private final List<String> auditLog;

    public SlotManager(String resourceId, String resourceName, int slots) {
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.initialSlots = slots;
        this.availableSlots = slots;
        this.successfulReservations = Collections.synchronizedList(new ArrayList<>());
        this.failedReservations = Collections.synchronizedList(new ArrayList<>());
        this.auditLog = Collections.synchronizedList(new ArrayList<>());
    }

    /**
     * Milestone 3 Synchronized Critical Section.
     * Guarantees atomic check-and-decrement.
     * Prevents overbooking across concurrent student threads.
     */
    public synchronized boolean reserveSlotSynchronized(String studentName) {
        String threadName = Thread.currentThread().getName();
        auditLog.add(String.format("[%s] entered synchronized critical section for student '%s'. Available: %d",
                threadName, studentName, availableSlots));

        // Atomic Check-then-Act Critical Section
        if (availableSlots > 0) {
            try {
                // Simulate processing delay (verification of eligibility/ID)
                Thread.sleep(60);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                auditLog.add(String.format("[%s] was interrupted during processing.", threadName));
                return false;
            }

            availableSlots--;
            successfulReservations.add(String.format("Student '%s' reserved by %s (Remaining: %d)",
                    studentName, threadName, availableSlots));
            auditLog.add(String.format("[%s] successfully reserved slot. Remaining slots: %d",
                    threadName, availableSlots));
            return true;
        } else {
            failedReservations.add(String.format("Student '%s' rejected by %s (Out of stock)",
                    studentName, threadName));
            auditLog.add(String.format("[%s] reservation failed: 0 slots available.", threadName));
            return false;
        }
    }

    /**
     * Unsynchronized Version: Demonstrates Race Condition.
     * When multiple threads read availableSlots simultaneously before any decrements,
     * overbooking occurs and inventory becomes negative!
     */
    public boolean reserveSlotUnsynchronized(String studentName) {
        String threadName = Thread.currentThread().getName();

        // NON-ATOMIC: Thread reads available slots
        if (availableSlots > 0) {
            try {
                // Without synchronization, all threads sleep here while availableSlots is still > 0!
                Thread.sleep(60);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }

            // All threads wake up and decrement, pushing quantity into NEGATIVE numbers!
            availableSlots--;
            successfulReservations.add(String.format("Student '%s' (Unsynchronized, remaining: %d)",
                    studentName, availableSlots));
            return true;
        } else {
            failedReservations.add(studentName);
            return false;
        }
    }

    public synchronized void reset() {
        this.availableSlots = initialSlots;
        this.successfulReservations.clear();
        this.failedReservations.clear();
        this.auditLog.clear();
    }

    public synchronized int getAvailableSlots() {
        return availableSlots;
    }

    public int getInitialSlots() {
        return initialSlots;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public List<String> getSuccessfulReservations() {
        return new ArrayList<>(successfulReservations);
    }

    public List<String> getFailedReservations() {
        return new ArrayList<>(failedReservations);
    }

    public List<String> getAuditLog() {
        return new ArrayList<>(auditLog);
    }
}
