package main.concurrency;

import main.model.Booking;
import main.model.BookingStatus;
import main.util.ConsoleFormatter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ProducerConsumerDemo
 * Milestone 4 requirement: Live interactive demonstration of asynchronous
 * booking request processing queue.
 */
public class ProducerConsumerDemo {

    public static class DemoResult {
        public List<String> producerLogs;
        public List<String> consumerLogs;
        public int producedCount;
        public int consumedCount;
    }

    public static DemoResult runDemo() {
        // Bounded queue with capacity = 2 to clearly trigger wait() and notifyAll()
        BookingQueue queue = new BookingQueue(2);

        List<Booking> testBatch = new ArrayList<>();
        testBatch.add(new Booking("BKG-Q1", "STU-103", "Rahul Verma", "RES-201", "Dell XPS 15", "OWN-101", "Priya", LocalDate.now(), 2, "AI Project"));
        testBatch.add(new Booking("BKG-Q2", "STU-104", "Sneha Patel", "RES-202", "Sony 4K Camera", "OWN-101", "Priya", LocalDate.now(), 3, "Robotics Docu"));
        testBatch.add(new Booking("BKG-Q3", "STU-105", "Aarav Gupta", "RES-203", "Epson Projector", "OWN-102", "Amit", LocalDate.now(), 1, "Hackathon Demo"));
        testBatch.add(new Booking("BKG-Q4", "STU-106", "Kavya Nair", "RES-204", "Digital Oscilloscope", "OWN-101", "Priya", LocalDate.now(), 4, "Circuit Design"));

        BookingProducer producer = new BookingProducer(queue, testBatch, 60);
        BookingConsumer consumer = new BookingConsumer(queue, testBatch.size(), 90);

        Thread prodThread = new Thread(producer, "BookingProducer-1");
        Thread consThread = new Thread(consumer, "BookingConsumer-1");

        prodThread.start();
        consThread.start();

        try {
            prodThread.join();
            consThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        DemoResult result = new DemoResult();
        result.producerLogs = producer.getProductionLog();
        result.consumerLogs = consumer.getConsumptionLog();
        result.producedCount = testBatch.size();
        result.consumedCount = consumer.getProcessedBookings().size();
        return result;
    }

    public static void displayTerminalDemo() {
        ConsoleFormatter.printHeader("PRODUCER-CONSUMER BOOKING QUEUE (MILESTONE 4)");
        System.out.println("  Demonstrating thread coordination with synchronized, wait(), notifyAll(),");
        System.out.println("  and a bounded request queue (capacity = 2) to demonstrate backpressure.");
        System.out.println();

        DemoResult result = runDemo();

        System.out.println("--- PRODUCER THREAD LOG (ENQUEUE) ---");
        for (String log : result.producerLogs) {
            System.out.println("  " + log);
        }

        System.out.println();
        System.out.println("--- CONSUMER THREAD LOG (DEQUEUE & PROCESS) ---");
        for (String log : result.consumerLogs) {
            System.out.println("  " + log);
        }

        System.out.println();
        ConsoleFormatter.printSuccess(String.format("Producer-Consumer completed successfully: %d requests produced, %d processed.",
                result.producedCount, result.consumedCount));
        ConsoleFormatter.printSingleLine();
    }
}
