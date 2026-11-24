package main.service;

import main.dao.BookingDAO;
import main.database.DBConnection;
import main.exceptions.BookingException;
import main.exceptions.ResourceUnavailableException;
import main.model.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * BookingService
 * Orchestrates the complete end-to-end booking lifecycle:
 * Request -> Pending -> Approval/Rejection -> Active -> Returned.
 * Milestone 2 & Milestone 5 Integration:
 * - In-memory collection storage for quick dashboard queries.
 * - BookingDAO integration with ACID database transactions (commit/rollback).
 * - Enforces business rules & concurrency safety.
 */
public class BookingService {
    private final Map<String, Booking> bookingMap;
    private final List<Booking> bookingList;
    private final BookingDAO bookingDAO;
    private int bookingSequence = 1002;

    public BookingService() {
        this.bookingMap = new HashMap<>();
        this.bookingList = new ArrayList<>();
        this.bookingDAO = new BookingDAO();
        seedInitialBookings();
        syncFromDatabase();
    }

    private void syncFromDatabase() {
        if (DBConnection.isAvailable()) {
            try {
                List<Booking> dbBookings = bookingDAO.findAll();
                for (Booking b : dbBookings) {
                    bookingMap.put(b.getBookingId(), b);
                    if (!bookingList.contains(b)) {
                        bookingList.add(b);
                    }
                    try {
                        String numPart = b.getBookingId().replaceAll("\\D", "");
                        if (!numPart.isEmpty()) {
                            int val = Integer.parseInt(numPart);
                            if (val >= bookingSequence) {
                                bookingSequence = val;
                            }
                        }
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {
            }
        }
    }

    private synchronized String generateBookingId() {
        bookingSequence++;
        return "BKG-" + bookingSequence;
    }

    private void seedInitialBookings() {
        // Sample Booking 1: Sneha requested an Algorithms Book (Approved)
        Booking b1 = new Booking(
                "BKG-1001",
                "STU-104",
                "Sneha Patel",
                "RES-205",
                "Introduction to Algorithms (CLRS 4th Edition)",
                "OWN-102",
                "Amit Kumar",
                LocalDate.now().minusDays(2),
                5,
                "Preparing for algorithmic competitive coding finals."
        );
        b1.setStatus(BookingStatus.APPROVED);
        b1.setRemarks("Approved for 5-day academic circulation.");
        bookingMap.put(b1.getBookingId(), b1);
        bookingList.add(b1);

        // Sample Booking 2: Rahul requested Dell XPS 15 (Pending Priya's approval)
        Booking b2 = new Booking(
                "BKG-1002",
                "STU-103",
                "Rahul Verma",
                "RES-201",
                "Dell XPS 15 High-Performance Laptop",
                "OWN-101",
                "Prof. Priya Nair",
                LocalDate.now().plusDays(1),
                3,
                "Need GPU acceleration for deep learning computer vision model training."
        );
        b2.setStatus(BookingStatus.PENDING);
        b2.setRemarks("Awaiting faculty review");
        bookingMap.put(b2.getBookingId(), b2);
        bookingList.add(b2);
    }

    /**
     * Submits a new booking request.
     */
    public synchronized Booking createBookingRequest(Student student, Resource resource,
                                                     LocalDate startDate, int durationDays, String purpose)
            throws BookingException, ResourceUnavailableException {

        if (student == null) {
            throw new BookingException("Student profile cannot be null.");
        }
        if (resource == null) {
            throw new BookingException("Selected resource is invalid.");
        }
        if (durationDays <= 0 || durationDays > 30) {
            throw new BookingException("Borrowing duration must be between 1 and 30 days.");
        }

        // Milestone 1: Interface polymorphism - Eligible contract verification
        if (!resource.isEligible(student)) {
            throw new BookingException("Student is not eligible to borrow this resource. Check borrow limits or reputation.");
        }

        // Check availability
        if (!resource.isAvailable()) {
            throw new ResourceUnavailableException("Resource '" + resource.getName() + "' is currently out of stock.");
        }

        // Prevent duplicate pending bookings for the exact same resource by the same student
        boolean hasDuplicatePending = bookingList.stream().anyMatch(b ->
                b.getStudentId().equals(student.getUserId()) &&
                b.getResourceId().equals(resource.getResourceId()) &&
                b.getStatus() == BookingStatus.PENDING);

        if (hasDuplicatePending) {
            throw new BookingException("You already have an active pending booking request for this resource.");
        }

        String bookingId = generateBookingId();
        Booking booking = new Booking(
                bookingId,
                student.getUserId(),
                student.getName(),
                resource.getResourceId(),
                resource.getName(),
                resource.getOwnerId(),
                resource.getOwnerName(),
                startDate,
                durationDays,
                purpose
        );

        bookingMap.put(booking.getBookingId(), booking);
        bookingList.add(booking);

        if (DBConnection.isAvailable()) {
            try {
                bookingDAO.save(booking);
            } catch (SQLException e) {
                bookingMap.remove(booking.getBookingId());
                bookingList.remove(booking);
                throw new BookingException("Database error saving booking request: " + e.getMessage(), e);
            }
        }

        return booking;
    }

    /**
     * Owner approves a pending booking request.
     * Milestone 5: Uses ACID database transaction if connected.
     */
    public synchronized boolean approveBooking(String bookingId, String ownerId, Resource resource, Student student, String remarks)
            throws BookingException, ResourceUnavailableException {

        Booking b = bookingMap.get(bookingId);
        if (b == null) {
            throw new BookingException("Booking request '" + bookingId + "' not found.");
        }
        if (!b.getOwnerId().equalsIgnoreCase(ownerId)) {
            throw new BookingException("Unauthorized: You do not own the resource associated with this booking.");
        }
        if (b.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Cannot approve booking in '" + b.getStatus() + "' state. Only PENDING requests can be approved.");
        }
        if (resource == null || !resource.isAvailable()) {
            throw new ResourceUnavailableException("Cannot approve: Resource is currently out of stock.");
        }

        // Milestone 5: Execute database transaction with commit/rollback
        if (DBConnection.isAvailable()) {
            try {
                bookingDAO.approveBookingTransactional(bookingId, ownerId, remarks);
            } catch (SQLException e) {
                throw new BookingException("Database transaction failed during approval: " + e.getMessage(), e);
            }
        }

        // Atomically decrement resource quantity in-memory
        if (!resource.decrementQuantity()) {
            throw new ResourceUnavailableException("Failed to reserve unit: Resource unavailable.");
        }

        b.setStatus(BookingStatus.APPROVED);
        b.setRemarks(remarks != null && !remarks.trim().isEmpty() ? remarks.trim() : "Approved by resource owner.");
        b.setUpdatedAt(LocalDateTime.now());

        if (student != null) {
            student.incrementActiveBookings();
        }

        return true;
    }

    /**
     * Owner rejects a pending booking request.
     */
    public synchronized boolean rejectBooking(String bookingId, String ownerId, String reason)
            throws BookingException {

        Booking b = bookingMap.get(bookingId);
        if (b == null) {
            throw new BookingException("Booking request '" + bookingId + "' not found.");
        }
        if (!b.getOwnerId().equalsIgnoreCase(ownerId)) {
            throw new BookingException("Unauthorized: You do not own the resource associated with this booking.");
        }
        if (b.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Cannot reject booking in '" + b.getStatus() + "' state.");
        }

        if (DBConnection.isAvailable()) {
            try {
                bookingDAO.updateStatus(bookingId, BookingStatus.REJECTED, reason);
            } catch (SQLException e) {
                throw new BookingException("Database error updating rejection: " + e.getMessage(), e);
            }
        }

        b.setStatus(BookingStatus.REJECTED);
        b.setRemarks(reason != null && !reason.trim().isEmpty() ? reason.trim() : "Request declined by owner.");
        b.setUpdatedAt(LocalDateTime.now());
        return true;
    }

    /**
     * Student cancels their own pending booking.
     */
    public synchronized boolean cancelBooking(String bookingId, String studentId)
            throws BookingException {

        Booking b = bookingMap.get(bookingId);
        if (b == null) {
            throw new BookingException("Booking with ID '" + bookingId + "' not found.");
        }
        if (!b.getStudentId().equalsIgnoreCase(studentId)) {
            throw new BookingException("Unauthorized: You can only cancel your own booking requests.");
        }
        if (b.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Only PENDING requests can be cancelled. Current status: " + b.getStatus());
        }

        if (DBConnection.isAvailable()) {
            try {
                bookingDAO.updateStatus(bookingId, BookingStatus.CANCELLED, "Cancelled by student.");
            } catch (SQLException e) {
                throw new BookingException("Database error cancelling booking: " + e.getMessage(), e);
            }
        }

        b.setStatus(BookingStatus.CANCELLED);
        b.setRemarks("Cancelled by student.");
        b.setUpdatedAt(LocalDateTime.now());
        return true;
    }

    /**
     * Student returns a borrowed resource.
     * Milestone 5: Uses ACID database transaction if connected.
     */
    public synchronized boolean returnResource(String bookingId, String studentId, Resource resource, Student student)
            throws BookingException {

        Booking b = bookingMap.get(bookingId);
        if (b == null) {
            throw new BookingException("Booking with ID '" + bookingId + "' not found.");
        }
        if (!b.getStudentId().equalsIgnoreCase(studentId)) {
            throw new BookingException("Unauthorized: You can only process returns for your own bookings.");
        }
        if (b.getStatus() != BookingStatus.APPROVED && b.getStatus() != BookingStatus.ACTIVE) {
            throw new BookingException("Cannot return item. Current booking status is: " + b.getStatus());
        }

        if (DBConnection.isAvailable()) {
            try {
                bookingDAO.returnBookingTransactional(bookingId, studentId);
            } catch (SQLException e) {
                throw new BookingException("Database error during return transaction: " + e.getMessage(), e);
            }
        }

        // Restore resource quantity in-memory
        if (resource != null) {
            resource.incrementQuantity();
        }

        b.setStatus(BookingStatus.RETURNED);
        b.setRemarks("Returned in good order and verified.");
        b.setUpdatedAt(LocalDateTime.now());

        if (student != null) {
            student.decrementActiveBookings();
        }

        return true;
    }

    public Booking getBookingById(String bookingId) {
        if (bookingId == null) return null;
        return bookingMap.get(bookingId.trim());
    }

    public List<Booking> getBookingsByStudent(String studentId) {
        if (studentId == null) return Collections.emptyList();
        return bookingList.stream()
                .filter(b -> studentId.equalsIgnoreCase(b.getStudentId()))
                .sorted()
                .collect(Collectors.toList());
    }

    public List<Booking> getBookingsByOwner(String ownerId) {
        if (ownerId == null) return Collections.emptyList();
        return bookingList.stream()
                .filter(b -> ownerId.equalsIgnoreCase(b.getOwnerId()))
                .sorted()
                .collect(Collectors.toList());
    }

    public List<Booking> getPendingRequestsByOwner(String ownerId) {
        if (ownerId == null) return Collections.emptyList();
        return bookingList.stream()
                .filter(b -> ownerId.equalsIgnoreCase(b.getOwnerId()) && b.getStatus() == BookingStatus.PENDING)
                .sorted()
                .collect(Collectors.toList());
    }

    public List<Booking> getAllBookings() {
        return new ArrayList<>(bookingList);
    }

    public boolean hasActiveBookingsForResource(String resourceId) {
        if (resourceId == null) return false;
        return bookingList.stream().anyMatch(b ->
                b.getResourceId().equalsIgnoreCase(resourceId) &&
                (b.getStatus() == BookingStatus.PENDING || b.getStatus() == BookingStatus.APPROVED || b.getStatus() == BookingStatus.ACTIVE)
        );
    }

    /**
     * Milestone 2 requirement: Iterator traversal across booking records.
     */
    public void traverseBookingsWithIterator(java.util.function.Consumer<Booking> consumer) {
        Iterator<Booking> iterator = bookingList.iterator();
        while (iterator.hasNext()) {
            consumer.accept(iterator.next());
        }
    }

    /**
     * Milestone 2 requirement: ListIterator traversal across booking records.
     */
    public List<String> traverseBookingsBidirectional() {
        List<String> log = new ArrayList<>();
        ListIterator<Booking> listIterator = bookingList.listIterator();
        while (listIterator.hasNext()) {
            Booking b = listIterator.next();
            log.add("Forward: " + b.getBookingId() + " -> " + b.getStatus());
        }
        while (listIterator.hasPrevious()) {
            Booking b = listIterator.previous();
            log.add("Backward: " + b.getBookingId() + " -> " + b.getStatus());
        }
        return log;
    }

    public int getTotalBookingsCount() {
        return bookingList.size();
    }
}
