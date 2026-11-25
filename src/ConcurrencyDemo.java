import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Simple, viva-ready demonstrations of:
 * 1. Multithreading & synchronization (5 student threads competing for 2 slots).
 * 2. Producer-Consumer bounded queue using wait() and notifyAll().
 * 3. ExecutorService with Callable and Future.
 */
public class ConcurrencyDemo {

    // --- 1. Multithreading & Synchronized Critical Section ---
    private static class SlotCounter {
        private int availableSlots = 2;

        public synchronized void tryReserve(String studentName) {
            String threadName = Thread.currentThread().getName();
            if (availableSlots > 0) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                availableSlots--;
                System.out.println("  [" + threadName + "] RESERVED for " + studentName + " (Remaining: " + availableSlots + ")");
            } else {
                System.out.println("  [" + threadName + "] REJECTED for " + studentName + " (No slots left)");
            }
        }

        public int getAvailableSlots() {
            return availableSlots;
        }
    }

    public static void runSynchronizedSlotsDemo() {
        System.out.println("\n--- PART 1: MULTITHREADING & SYNCHRONIZATION (5 Students, 2 Slots) ---");
        final SlotCounter counter = new SlotCounter();
        String[] students = {"Rahul", "Sneha", "Aarav", "Kavya", "Rohan"};
        Thread[] threads = new Thread[students.length];

        for (int i = 0; i < students.length; i++) {
            final String studentName = students[i];
            threads[i] = new Thread(new Runnable() {
                @Override
                public void run() {
                    counter.tryReserve(studentName);
                }
            }, "StudentThread-" + (i + 1));
            threads[i].start();
        }

        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.out.println("  Final available slots: " + counter.getAvailableSlots() + " (No overbooking)");
    }

    // --- 2. Producer-Consumer with wait() and notifyAll() ---
    private static class SharedRequestQueue {
        private final Queue<String> queue = new LinkedList<>();
        private final int capacity = 2;

        public synchronized void produce(String item) throws InterruptedException {
            while (queue.size() >= capacity) {
                wait();
            }
            queue.add(item);
            System.out.println("  [Producer] Added: " + item + " (Queue size: " + queue.size() + ")");
            notifyAll();
        }

        public synchronized String consume() throws InterruptedException {
            while (queue.isEmpty()) {
                wait();
            }
            String item = queue.poll();
            System.out.println("  [Consumer] Processed: " + item + " (Queue size: " + queue.size() + ")");
            notifyAll();
            return item;
        }
    }

    public static void runProducerConsumerDemo() {
        System.out.println("\n--- PART 2: PRODUCER-CONSUMER QUEUE (wait / notifyAll) ---");
        final SharedRequestQueue queue = new SharedRequestQueue();
        final String[] requests = {"BKG-Req-1", "BKG-Req-2", "BKG-Req-3", "BKG-Req-4"};

        Thread producer = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    for (String req : requests) {
                        queue.produce(req);
                        Thread.sleep(40);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "ProducerThread");

        Thread consumer = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    for (int i = 0; i < requests.length; i++) {
                        queue.consume();
                        Thread.sleep(70);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "ConsumerThread");

        producer.start();
        consumer.start();
        try {
            producer.join();
            consumer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // --- 3. ExecutorService with Callable and Future ---
    public static void runExecutorDemo(final List<Resource> resources) {
        System.out.println("\n--- PART 3: EXECUTORSERVICE, CALLABLE & FUTURE ---");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<String> task = new Callable<String>() {
                @Override
                public String call() {
                    int total = 0;
                    int available = 0;
                    for (Resource r : resources) {
                        total += r.getTotalQuantity();
                        available += r.getAvailableQuantity();
                    }
                    return String.format("Computed on %s -> Distinct Items: %d, Total Units: %d, Available: %d",
                            Thread.currentThread().getName(), resources.size(), total, available);
                }
            };

            Future<String> future = executor.submit(task);
            System.out.println("  " + future.get());
        } catch (Exception e) {
            System.out.println("  [ERROR] Executor task failed: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    public static void runAllDemos() {
        runSynchronizedSlotsDemo();
        runProducerConsumerDemo();
        try {
            runExecutorDemo(Resource.findAll());
        } catch (Exception e) {
            System.out.println("\n  [INFO] Running ExecutorService with sample list (DB error: " + e.getMessage() + ")");
            runExecutorDemo(java.util.Collections.<Resource>emptyList());
        }
    }
}
