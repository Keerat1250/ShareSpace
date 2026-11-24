package main.ui;

import main.exceptions.BookingException;
import main.exceptions.ResourceUnavailableException;
import main.model.*;
import main.service.BookingService;
import main.service.ResourceService;
import main.service.UserService;
import main.util.ConsoleFormatter;
import main.util.InputValidator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * StudentMenu
 * Handles all student actions in a plain console interface:
 * Viewing profile, browsing/searching resources, checking eligibility,
 * booking resources, viewing status, cancelling, and returning resources.
 */
public class StudentMenu {
    private final Student student;
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final Scanner scanner;

    public StudentMenu(Student student, UserService userService,
                       ResourceService resourceService, BookingService bookingService,
                       Scanner scanner) {
        this.student = student;
        this.userService = userService;
        this.resourceService = resourceService;
        this.bookingService = bookingService;
        this.scanner = scanner;
    }

    public void display() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("SHARESPACE - STUDENT DASHBOARD");
            System.out.println("----------------------------------------------------------------");
            System.out.printf("Logged in as: %s | Roll No: %s | Dept: %s%n",
                    student.getName(), student.getRollNumber(), student.getDepartment());
            System.out.printf("Active Bookings: %d/%d | Reputation Score: %.1f/5.0%n",
                    student.getActiveBookingsCount(), student.getBorrowLimit(), student.getReputationScore());
            System.out.println("----------------------------------------------------------------");
            System.out.println("1.  View My Profile");
            System.out.println("2.  Update Profile Details");
            System.out.println("3.  Browse All Available Resources");
            System.out.println("4.  Search Resources by Keyword");
            System.out.println("5.  Filter Resources by Category");
            System.out.println("6.  Filter Resources by Location");
            System.out.println("7.  View Resource Details & Check Eligibility");
            System.out.println("8.  Request Resource Booking");
            System.out.println("9.  View My Booking History & Status");
            System.out.println("10. View Booking Notifications / Updates");
            System.out.println("11. Cancel Pending Booking Request");
            System.out.println("12. Return Borrowed Resource");
            System.out.println("13. Sort Resources (Name, Price, Category, Availability)");
            System.out.println("14. View Top 5 Resources (Most Available / Best Rate)");
            System.out.println("0.  Logout");
            System.out.println("----------------------------------------------------------------");

            int choice = InputValidator.readInt(scanner, "Enter your choice", 0, 14);
            System.out.println();

            switch (choice) {
                case 1 -> viewProfile();
                case 2 -> updateProfile();
                case 3 -> browseResources();
                case 4 -> searchResources();
                case 5 -> filterByCategory();
                case 6 -> filterByLocation();
                case 7 -> viewResourceDetailsAndEligibility();
                case 8 -> requestBooking();
                case 9 -> viewBookingHistory();
                case 10 -> viewNotifications();
                case 11 -> cancelBooking();
                case 12 -> returnResource();
                case 13 -> sortResources();
                case 14 -> viewTop5Resources();
                case 0 -> {
                    System.out.println("  [INFO] Logging out student session...");
                    running = false;
                }
            }
        }
    }

    public void viewProfile() {
        System.out.println("STUDENT PROFILE");
        System.out.println("----------------------------------------------------------------");
        student.displayProfile();
        ConsoleFormatter.pause();
    }

    public void updateProfile() {
        System.out.println("UPDATE PROFILE");
        System.out.println("----------------------------------------------------------------");
        System.out.println("Leave field blank to keep current value.");

        String newPhone = InputValidator.readString(scanner, "New Phone (" + student.getPhone() + ")", true);
        if (!newPhone.isEmpty() && InputValidator.isValidPhone(newPhone)) {
            student.setPhone(newPhone);
        }

        String newDept = InputValidator.readString(scanner, "New Department (" + student.getDepartment() + ")", true);
        if (!newDept.isEmpty()) {
            student.setDepartment(newDept);
        }

        String newYear = InputValidator.readString(scanner, "New Academic Year (" + student.getAcademicYear() + ")", true);
        if (!newYear.isEmpty()) {
            student.setAcademicYear(newYear);
        }

        System.out.println("  [SUCCESS] Profile details updated successfully.");
        ConsoleFormatter.pause();
    }

    public void browseResources() {
        System.out.println("ALL AVAILABLE CAMPUS RESOURCES");
        System.out.println("----------------------------------------------------------------");
        List<Resource> list = resourceService.getAvailableResources();
        displayResourceTable(list);
        ConsoleFormatter.pause();
    }

    public void searchResources() {
        System.out.println("SEARCH RESOURCES");
        System.out.println("----------------------------------------------------------------");
        String keyword = InputValidator.readString(scanner, "Enter keyword to search", false);
        List<Resource> results = resourceService.searchByName(keyword);
        displayResourceTable(results);
        ConsoleFormatter.pause();
    }

    public void filterByCategory() {
        System.out.println("FILTER RESOURCES BY CATEGORY");
        System.out.println("----------------------------------------------------------------");
        ResourceCategory[] categories = ResourceCategory.values();
        for (int i = 0; i < categories.length; i++) {
            System.out.printf("  %d. %s%n", (i + 1), categories[i].getDisplayName());
        }
        int catChoice = InputValidator.readInt(scanner, "Select category number", 1, categories.length);
        ResourceCategory selected = categories[catChoice - 1];
        List<Resource> filtered = resourceService.filterByCategory(selected);
        displayResourceTable(filtered);
        ConsoleFormatter.pause();
    }

    public void filterByLocation() {
        System.out.println("FILTER RESOURCES BY LOCATION");
        System.out.println("----------------------------------------------------------------");
        String location = InputValidator.readString(scanner, "Enter location keyword (e.g. Lab, Block, Library)", false);
        List<Resource> filtered = resourceService.filterByLocation(location);
        displayResourceTable(filtered);
        ConsoleFormatter.pause();
    }

    public void viewResourceDetailsAndEligibility() {
        System.out.println("RESOURCE DETAILS & ELIGIBILITY CHECK");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID (e.g. RES-201)", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null) {
            System.out.println("  [ERROR] Resource not found with ID: " + resId);
            ConsoleFormatter.pause();
            return;
        }

        res.displayDetails();
        System.out.println();

        boolean eligible = res.isEligible(student);
        if (eligible) {
            System.out.println("  [SUCCESS] Eligibility Check: PASSED. You are eligible to borrow this resource.");
        } else {
            System.out.println("  [WARNING] Eligibility Check: FAILED. You cannot borrow this resource right now.");
            if (student.getActiveBookingsCount() >= student.getBorrowLimit()) {
                System.out.printf("  - Active booking limit reached (%d/%d)%n",
                        student.getActiveBookingsCount(), student.getBorrowLimit());
            }
            if (student.getReputationScore() < 3.0) {
                System.out.printf("  - High-value equipment requires minimum reputation of 3.0 (Yours: %.1f)%n",
                        student.getReputationScore());
            }
        }
        ConsoleFormatter.pause();
    }

    public void requestBooking() {
        System.out.println("REQUEST RESOURCE BOOKING");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID to Reserve", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null) {
            System.out.println("  [ERROR] Resource not found with ID: " + resId);
            ConsoleFormatter.pause();
            return;
        }

        System.out.println("Selected Resource: " + res.getName() + " (" + res.getCategory() + ")");
        System.out.printf("Location: %s | Available Units: %d | Owner: %s%n",
                res.getLocation(), res.getAvailableQuantity(), res.getOwnerName());

        if (res.getAvailableQuantity() <= 0) {
            System.out.println("  [ERROR] Resource is currently out of stock.");
            ConsoleFormatter.pause();
            return;
        }

        if (!res.isEligible(student)) {
            System.out.println("  [ERROR] You do not meet the eligibility requirements for this resource.");
            ConsoleFormatter.pause();
            return;
        }

        int duration = InputValidator.readInt(scanner, "Borrow Duration in Days (1 to 14 days)", 1, 14);
        LocalDate startDate = InputValidator.readDate(scanner, "Start Date (YYYY-MM-DD)", true);
        String purpose = InputValidator.readString(scanner, "State Academic Purpose for Request", false);

        try {
            Booking booking = bookingService.createBookingRequest(student, res, startDate, duration, purpose);
            System.out.println("  [SUCCESS] Booking request submitted! Assigned Booking ID: " + booking.getBookingId());
            System.out.println("  [INFO] Status: " + booking.getStatus());
            System.out.println();
            System.out.println(booking.generateReceipt());
        } catch (BookingException | ResourceUnavailableException e) {
            System.out.println("  [ERROR] Booking request failed: " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void viewBookingHistory() {
        System.out.println("MY BOOKING HISTORY & STATUS");
        System.out.println("----------------------------------------------------------------");
        List<Booking> bookings = bookingService.getBookingsByStudent(student.getUserId());
        displayBookingTable(bookings);
        ConsoleFormatter.pause();
    }

    public void viewNotifications() {
        System.out.println("BOOKING NOTIFICATIONS & UPDATES");
        System.out.println("----------------------------------------------------------------");
        List<Booking> list = bookingService.getBookingsByStudent(student.getUserId());
        boolean hasUpdates = false;
        for (Booking b : list) {
            if (b.getStatus() == BookingStatus.APPROVED) {
                System.out.printf("  [APPROVED] Booking %s for '%s' was approved! Please collect from %s.%n",
                        b.getBookingId(), b.getResourceName(), b.getOwnerName());
                hasUpdates = true;
            } else if (b.getStatus() == BookingStatus.REJECTED) {
                System.out.printf("  [REJECTED] Booking %s for '%s' was rejected. Reason: %s%n",
                        b.getBookingId(), b.getResourceName(), b.getRemarks());
                hasUpdates = true;
            }
        }
        if (!hasUpdates) {
            System.out.println("  [INFO] No new notifications.");
        }
        ConsoleFormatter.pause();
    }

    public void cancelBooking() {
        System.out.println("CANCEL PENDING BOOKING");
        System.out.println("----------------------------------------------------------------");
        String bkgId = InputValidator.readString(scanner, "Enter Booking ID to Cancel (e.g. BKG-1002)", false);
        Booking bkg = bookingService.getBookingById(bkgId);
        if (bkg == null) {
            System.out.println("  [ERROR] Booking record not found with ID: " + bkgId);
            ConsoleFormatter.pause();
            return;
        }

        if (!bkg.getStudentId().equals(student.getUserId())) {
            System.out.println("  [ERROR] You are not authorized to cancel this booking.");
            ConsoleFormatter.pause();
            return;
        }

        if (bkg.getStatus() != BookingStatus.PENDING) {
            System.out.printf("  [ERROR] Only PENDING bookings can be cancelled. Current status is: %s%n", bkg.getStatus());
            ConsoleFormatter.pause();
            return;
        }

        boolean confirm = InputValidator.readConfirmation(scanner, "Confirm cancellation of " + bkgId + "?");
        if (confirm) {
            try {
                boolean cancelled = bookingService.cancelBooking(bkgId, student.getUserId());
                if (cancelled) {
                    System.out.println("  [SUCCESS] Booking request cancelled successfully.");
                } else {
                    System.out.println("  [ERROR] Cancellation failed.");
                }
            } catch (BookingException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            }
        }
        ConsoleFormatter.pause();
    }

    public void returnResource() {
        System.out.println("RETURN BORROWED RESOURCE");
        System.out.println("----------------------------------------------------------------");
        String bkgId = InputValidator.readString(scanner, "Enter Booking ID to Return", false);
        Booking bkg = bookingService.getBookingById(bkgId);
        if (bkg == null) {
            System.out.println("  [ERROR] Booking record not found with ID: " + bkgId);
            ConsoleFormatter.pause();
            return;
        }

        Resource res = resourceService.getResourceById(bkg.getResourceId());
        try {
            boolean success = bookingService.returnResource(bkgId, student.getUserId(), res, student);
            if (success) {
                System.out.println("  [SUCCESS] Resource successfully returned and marked as RETURNED in system.");
                System.out.println("  [INFO] Inventory quantity restored and active booking slot released.");
            } else {
                System.out.println("  [ERROR] Return could not be completed.");
            }
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void sortResources() {
        System.out.println("SORT RESOURCES");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Natural Order: Name (A-Z) [Comparable]");
        System.out.println("2. Reverse Order: Name (Z-A) [Comparator]");
        System.out.println("3. Price: Lowest First (Ascending)");
        System.out.println("4. Price: Highest First (Descending)");
        System.out.println("5. Category: Alphabetical Order");
        System.out.println("6. Stock Availability: Highest Stock First");
        System.out.println();

        int sortChoice = InputValidator.readInt(scanner, "Select sorting criteria", 1, 6);
        List<Resource> sorted = switch (sortChoice) {
            case 1 -> resourceService.getResourcesSortedByName();
            case 2 -> resourceService.getResourcesSortedByName(false);
            case 3 -> resourceService.getResourcesSortedByPrice(true);
            case 4 -> resourceService.getResourcesSortedByPrice(false);
            case 5 -> resourceService.getResourcesSortedByCategory();
            case 6 -> resourceService.getResourcesSortedByAvailability();
            default -> resourceService.getAllResources();
        };

        displayResourceTable(sorted);
        ConsoleFormatter.pause();
    }

    public void viewTop5Resources() {
        System.out.println("TOP 5 RESOURCES ANALYSIS");
        System.out.println("----------------------------------------------------------------");
        System.out.println("1. Top 5 Most Available Resources (Highest Quantity)");
        System.out.println("2. Top 5 Most Affordable Resources (Lowest Rental Fee)");
        System.out.println();

        int choice = InputValidator.readInt(scanner, "Choice", 1, 2);
        List<Resource> list = (choice == 1)
                ? resourceService.getTop5AvailableResources()
                : resourceService.getTop5AffordableResources();

        displayResourceTable(list);
        ConsoleFormatter.pause();
    }

    public void displayResourceTable(List<Resource> list) {
        String[] headers = {"ID", "Resource Name", "Category", "Available", "Rate/Day", "Location", "Owner"};
        int[] widths = {9, 26, 14, 11, 10, 18, 16};
        List<String[]> rows = new ArrayList<>();
        for (Resource r : list) {
            rows.add(new String[]{
                    r.getResourceId(),
                    r.getName(),
                    r.getCategory().name(),
                    r.getAvailableQuantity() + " / " + r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("$%.2f", r.getPricePerDay()) : "Free",
                    r.getLocation(),
                    r.getOwnerName()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }

    private void displayBookingTable(List<Booking> bookings) {
        String[] headers = {"Booking ID", "Resource Name", "Start Date", "Days", "Status", "Remarks"};
        int[] widths = {12, 28, 12, 6, 11, 24};
        List<String[]> rows = new ArrayList<>();
        for (Booking b : bookings) {
            rows.add(new String[]{
                    b.getBookingId(),
                    b.getResourceName(),
                    b.getStartDate().toString(),
                    String.valueOf(b.getDurationDays()),
                    b.getStatus().name(),
                    b.getRemarks() != null ? b.getRemarks() : ""
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }
}