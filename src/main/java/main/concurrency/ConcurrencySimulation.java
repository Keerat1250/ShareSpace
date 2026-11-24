package main.concurrency;

import main.util.ConsoleFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * ConcurrencySimulation
 * Milestone 3 requirement: Orchestrates the concurrent booking simulation.
 * SCENARIO:
 * Resource has only 2 available units. 5 student threads contend simultaneously.
 * Demonstrates start(), join(), sleep(), interrupt(), Thread.currentThread().getName(),
 * critical section synchronization, and race condition prevention.
 */
public class ConcurrencySimulation {

    public static class SimulationResult {
        public int initialQuantity;
        public int finalQuantity;
        public int successfulCount;
        public int failedCount;
        public List<String> successfulReservations;
        public List<String> failedReservations;
        public List<String> threadLogs;
        public boolean raceConditionOccurred;
    }

    /**
     * Executes the synchronized reservation simulation.
     * Guaranteed result: 2 successful, 3 unsuccessful, final quantity 0.
     */
    public static SimulationResult runSynchronizedSimulation(String resourceId, String resourceName, int initialSlots) {
        SlotManager manager = new SlotManager(resourceId, resourceName, initialSlots);
        String[] students = {
                "Rahul Verma (CSE)",
                "Sneha Patel (Mech)",
                "Aarav Gupta (ECE)",
                "Kavya Nair (Biotech)",
                "Rohan Sharma (Civil)"
        };

        List<Thread> threads = new ArrayList<>();
        List<BookingTask> tasks = new ArrayList<>();

        for (int i = 0; i < students.length; i++) {
            BookingTask task = new BookingTask(manager, students[i], true);
            tasks.add(task);
            Thread t = new Thread(task, "StudentThread-" + (i + 1));
            threads.add(t);
        }

        // Start all threads simultaneously
        for (Thread t : threads) {
            t.start();
        }

        // Demonstrate thread.join() waiting for completion
        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        SimulationResult result = new SimulationResult();
        result.initialQuantity = initialSlots;
        result.finalQuantity = manager.getAvailableSlots();
        result.successfulReservations = manager.getSuccessfulReservations();
        result.failedReservations = manager.getFailedReservations();
        result.successfulCount = result.successfulReservations.size();
        result.failedCount = result.failedReservations.size();
        result.threadLogs = manager.getAuditLog();
        result.raceConditionOccurred = (result.finalQuantity < 0 || result.successfulCount > initialSlots);

        return result;
    }

    /**
     * Executes unsynchronized simulation demonstrating the race condition.
     */
    public static SimulationResult runUnsynchronizedSimulation(String resourceId, String resourceName, int initialSlots) {
        SlotManager manager = new SlotManager(resourceId, resourceName, initialSlots);
        String[] students = {
                "Rahul Verma",
                "Sneha Patel",
                "Aarav Gupta",
                "Kavya Nair",
                "Rohan Sharma"
        };

        List<Thread> threads = new ArrayList<>();
        List<BookingTask> tasks = new ArrayList<>();

        for (int i = 0; i < students.length; i++) {
            BookingTask task = new BookingTask(manager, students[i], false);
            tasks.add(task);
            Thread t = new Thread(task, "UnsyncThread-" + (i + 1));
            threads.add(t);
        }

        for (Thread t : threads) {
            t.start();
        }

        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        SimulationResult result = new SimulationResult();
        result.initialQuantity = initialSlots;
        result.finalQuantity = manager.getAvailableSlots();
        result.successfulReservations = manager.getSuccessfulReservations();
        result.failedReservations = manager.getFailedReservations();
        result.successfulCount = result.successfulReservations.size();
        result.failedCount = result.failedReservations.size();
        result.threadLogs = manager.getAuditLog();
        result.raceConditionOccurred = (result.finalQuantity < 0 || result.successfulCount > initialSlots);

        return result;
    }

    /**
     * Demonstrates Thread.interrupt() and handling.
     */
    public static boolean demonstrateThreadInterruption() {
        SlotManager manager = new SlotManager("RES-TEST", "Oscilloscope", 1);
        Thread worker = new Thread(() -> {
            manager.reserveSlotSynchronized("Interrupted Student");
        }, "WorkerToInterrupt");

        worker.start();
        // Send interrupt signal while thread is sleeping in critical section
        worker.interrupt();

        try {
            worker.join(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return worker.isInterrupted() || !worker.isAlive();
    }

    /**
     * Formats and prints interactive simulation to terminal.
     */
    public static void displayTerminalSimulation() {
        ConsoleFormatter.printHeader("CONCURRENCY SIMULATION: 5 STUDENTS CONTENDING FOR 2 SLOTS");
        System.out.println("  Scenario: High-demand equipment has only 2 units available.");
        System.out.println("  5 separate student threads attempt reservation at the exact same instant.");
        System.out.println();

        System.out.println("--- PART 1: SYNCHRONIZED EXECUTION (ATOMIC CRITICAL SECTION) ---");
        SimulationResult syncRes = runSynchronizedSimulation("RES-201", "Dell XPS 15 High-Performance Laptop", 2);

        System.out.printf("  Initial Quantity: %d units%n", syncRes.initialQuantity);
        System.out.printf("  Active Threads  : 5 concurrent student request threads%n");
        System.out.println("  Thread Audit Log:");
        for (String log : syncRes.threadLogs) {
            System.out.println("    " + log);
        }

        System.out.println();
        ConsoleFormatter.printSuccess("Synchronized Results:");
        System.out.printf("  - Successful Reservations: %d (Expected: 2)%n", syncRes.successfulCount);
        for (String s : syncRes.successfulReservations) {
            System.out.println("      * " + s);
        }
        System.out.printf("  - Unsuccessful Rejections: %d (Expected: 3)%n", syncRes.failedCount);
        for (String f : syncRes.failedReservations) {
            System.out.println("      * " + f);
        }
        System.out.printf("  - Final Available Quantity: %d (Quantity never became negative!)%n", syncRes.finalQuantity);

        System.out.println();
        System.out.println("--- PART 2: RACE CONDITION EXPLANATION (WITHOUT SYNCHRONIZATION) ---");
        System.out.println("  In an unsynchronized system, a 'Check-Then-Act' race condition occurs:");
        System.out.println("  1. Thread A and Thread B both check 'if (availableSlots > 0)' simultaneously.");
        System.out.println("  2. Since both read availableSlots = 1, both proceed to decrement.");
        System.out.println("  3. Final availableSlots becomes 0 or -1, causing catastrophic campus overbooking!");
        System.out.println("  4. With 'synchronized(this)', mutual exclusion is strictly enforced,");
        System.out.println("     ensuring only one thread can inspect and decrement slots at any given moment.");
        ConsoleFormatter.printSingleLine();
    }
}
