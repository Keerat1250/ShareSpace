package main.concurrency;

/**
 * BookingTask
 * Milestone 3 requirement: Implements Runnable to execute concurrent reservation requests.
 * Demonstrates:
 * - Runnable contract.
 * - Thread.currentThread().getName().
 * - Proper interruption handling.
 */
public class BookingTask implements Runnable {
    private final SlotManager slotManager;
    private final String studentName;
    private final boolean synchronizedExecution;
    private boolean reservationOutcome;

    public BookingTask(SlotManager slotManager, String studentName, boolean synchronizedExecution) {
        this.slotManager = slotManager;
        this.studentName = studentName;
        this.synchronizedExecution = synchronizedExecution;
        this.reservationOutcome = false;
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        try {
            if (synchronizedExecution) {
                this.reservationOutcome = slotManager.reserveSlotSynchronized(studentName);
            } else {
                this.reservationOutcome = slotManager.reserveSlotUnsynchronized(studentName);
            }
        } catch (Exception e) {
            System.err.printf("[%s] Exception during booking task: %s%n", threadName, e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    public boolean isReservationOutcome() {
        return reservationOutcome;
    }

    public String getStudentName() {
        return studentName;
    }
}
