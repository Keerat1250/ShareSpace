package main.ui;

import main.exceptions.BookingException;
import main.exceptions.DuplicateRecordException;
import main.exceptions.InvalidResourceException;
import main.exceptions.ResourceUnavailableException;
import main.model.*;
import main.service.BookingService;
import main.service.ResourceService;
import main.service.UserService;
import main.util.ConsoleFormatter;
import main.util.InputValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * OwnerMenu
 * Handles all equipment owner workflows in a plain console interface:
 * Adding resources, updating stock/details, safe deletion, reviewing
 * incoming requests, approving/rejecting bookings, and monitoring returns.
 */
public class OwnerMenu {
    private final Owner owner;
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final Scanner scanner;

    public OwnerMenu(Owner owner, UserService userService,
                     ResourceService resourceService, BookingService bookingService,
                     Scanner scanner) {
        this.owner = owner;
        this.userService = userService;
        this.resourceService = resourceService;
        this.bookingService = bookingService;
        this.scanner = scanner;
    }

    public void display() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("SHARESPACE - OWNER DASHBOARD");
            System.out.println("----------------------------------------------------------------");
            System.out.printf("Logged in as: %s | Staff/Student ID: %s%n",
                    owner.getName(), owner.getStaffOrStudentId());
            System.out.printf("Dept: %s | Rating: %.1f/5.0 | Listed Items: %d%n",
                    owner.getDepartment(), owner.getReputationRating(),
                    resourceService.getResourcesByOwner(owner.getUserId()).size());
            System.out.println("----------------------------------------------------------------");
            System.out.println("1.  View My Profile");
            System.out.println("2.  Update Profile Details");
            System.out.println("3.  Add New Resource");
            System.out.println("4.  View My Listed Resources");
            System.out.println("5.  Update Resource Details (Description / Condition)");
            System.out.println("6.  Update Resource Quantity");
            System.out.println("7.  Change Resource Location");
            System.out.println("8.  Delete Resource (Protected from Active Bookings)");
            System.out.println("9.  View Incoming Booking Requests");
            System.out.println("10. View Details of a Booking Request");
            System.out.println("11. Approve Booking Request");
            System.out.println("12. Reject Booking Request");
            System.out.println("13. View Resource Booking History & Return Status");
            System.out.println("14. Demonstrate ListIterator Traversal & In-Place Update");
            System.out.println("0.  Logout");
            System.out.println("----------------------------------------------------------------");

            int choice = InputValidator.readInt(scanner, "Enter your choice", 0, 14);
            System.out.println();

            switch (choice) {
                case 1 -> viewProfile();
                case 2 -> updateProfile();
                case 3 -> addNewResource();
                case 4 -> viewMyResources();
                case 5 -> updateResourceDetails();
                case 6 -> updateResourceQuantity();
                case 7 -> changeResourceLocation();
                case 8 -> deleteResource();
                case 9 -> viewIncomingRequests();
                case 10 -> viewRequestDetails();
                case 11 -> approveRequest();
                case 12 -> rejectRequest();
                case 13 -> viewBookingHistoryAndReturns();
                case 14 -> demonstrateListIteratorFeature();
                case 0 -> {
                    System.out.println("  [INFO] Logging out owner session...");
                    running = false;
                }
            }
        }
    }

    public void viewProfile() {
        System.out.println("OWNER PROFILE");
        System.out.println("----------------------------------------------------------------");
        owner.displayProfile();
        ConsoleFormatter.pause();
    }

    public void updateProfile() {
        System.out.println("UPDATE PROFILE");
        System.out.println("----------------------------------------------------------------");
        System.out.println("Leave field blank to keep current value.");

        String newPhone = InputValidator.readString(scanner, "New Phone (" + owner.getPhone() + ")", true);
        if (!newPhone.isEmpty() && InputValidator.isValidPhone(newPhone)) {
            owner.setPhone(newPhone);
        }

        String newDept = InputValidator.readString(scanner, "New Department (" + owner.getDepartment() + ")", true);
        if (!newDept.isEmpty()) {
            owner.setDepartment(newDept);
        }

        String newContact = InputValidator.readString(scanner, "New Contact Channel (EMAIL/PHONE) (" + owner.getContactPreference() + ")", true);
        if (!newContact.isEmpty()) {
            owner.setContactPreference(newContact);
        }

        System.out.println("  [SUCCESS] Profile updated successfully.");
        ConsoleFormatter.pause();
    }

    public void addNewResource() {
        System.out.println("ADD NEW RESOURCE");
        System.out.println("----------------------------------------------------------------");
        String name = InputValidator.readString(scanner, "Resource Name", false);

        System.out.println("Select Resource Category:");
        ResourceCategory[] cats = ResourceCategory.values();
        for (int i = 0; i < cats.length; i++) {
            System.out.printf("  %d. %s%n", (i + 1), cats[i].getDisplayName());
        }
        int catIdx = InputValidator.readInt(scanner, "Choice", 1, cats.length);
        ResourceCategory category = cats[catIdx - 1];

        String description = InputValidator.readString(scanner, "Brief Description", false);
        int quantity = InputValidator.readInt(scanner, "Total Physical Quantity Available", 1, 100);
        String location = InputValidator.readString(scanner, "Physical Location (e.g. Lab 204)", false);

        System.out.println("Select Condition:");
        Condition[] conditions = Condition.values();
        for (int i = 0; i < conditions.length; i++) {
            System.out.printf("  %d. %s%n", (i + 1), conditions[i].name());
        }
        int condIdx = InputValidator.readInt(scanner, "Choice", 1, conditions.length);
        Condition condition = conditions[condIdx - 1];

        boolean reqApproval = InputValidator.readConfirmation(scanner, "Require owner approval before checkout?");
        double price = InputValidator.readDouble(scanner, "Daily Rental/Borrowing Fee ($0.00 for free)", 0.0, 500.0);

        try {
            Resource r = resourceService.addResource(
                    name, category, description,
                    owner.getUserId(), owner.getName(),
                    quantity, location, condition, reqApproval, price
            );
            owner.incrementResourceCount();
            System.out.println("  [SUCCESS] Resource successfully listed! Assigned ID: " + r.getResourceId());
        } catch (DuplicateRecordException | InvalidResourceException e) {
            System.out.println("  [ERROR] Failed to add resource: " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void viewMyResources() {
        System.out.println("MY LISTED RESOURCES");
        System.out.println("----------------------------------------------------------------");
        List<Resource> list = resourceService.getResourcesByOwner(owner.getUserId());
        displayOwnerResourceTable(list);
        ConsoleFormatter.pause();
    }

    public void updateResourceDetails() {
        System.out.println("UPDATE RESOURCE DETAILS");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID to update", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null || !res.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Resource not found or not owned by your account.");
            ConsoleFormatter.pause();
            return;
        }

        String newDesc = InputValidator.readString(scanner, "New Description (Leave blank to keep current)", true);
        System.out.println("Update Condition? 1. Keep Current  2. NEW  3. EXCELLENT  4. GOOD  5. FAIR");
        int cChoice = InputValidator.readInt(scanner, "Choice", 1, 5);
        Condition newCond = switch (cChoice) {
            case 2 -> Condition.NEW;
            case 3 -> Condition.EXCELLENT;
            case 4 -> Condition.GOOD;
            case 5 -> Condition.FAIR;
            default -> res.getCondition();
        };

        double newPrice = InputValidator.readDouble(scanner, "New Daily Price", 0.0, 500.0);

        try {
            resourceService.updateResourceDetails(resId, newDesc.isEmpty() ? res.getDescription() : newDesc, newCond, res.getLocation(), newPrice);
            System.out.println("  [SUCCESS] Resource details updated successfully.");
        } catch (InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void updateResourceQuantity() {
        System.out.println("UPDATE RESOURCE QUANTITY");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null || !res.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Resource not found or not owned by you.");
            ConsoleFormatter.pause();
            return;
        }

        System.out.printf("Current Quantity: Total=%d, Available=%d%n", res.getTotalQuantity(), res.getAvailableQuantity());
        int newTotal = InputValidator.readInt(scanner, "Enter New Total Quantity", 1, 500);

        try {
            resourceService.updateQuantity(resId, newTotal);
            System.out.println("  [SUCCESS] Quantity updated successfully.");
        } catch (InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void changeResourceLocation() {
        System.out.println("CHANGE RESOURCE LOCATION");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null || !res.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Resource not found or not owned by you.");
            ConsoleFormatter.pause();
            return;
        }

        String newLoc = InputValidator.readString(scanner, "New Location", false);
        try {
            resourceService.updateLocation(resId, newLoc);
            System.out.println("  [SUCCESS] Location updated successfully.");
        } catch (InvalidResourceException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void deleteResource() {
        System.out.println("DELETE RESOURCE");
        System.out.println("----------------------------------------------------------------");
        String resId = InputValidator.readString(scanner, "Enter Resource ID to delete", false);
        Resource res = resourceService.getResourceById(resId);
        if (res == null || !res.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Resource not found or not owned by you.");
            ConsoleFormatter.pause();
            return;
        }

        // Integrity Check: Prevent deleting items with active bookings
        if (bookingService.hasActiveBookingsForResource(resId)) {
            System.out.println("  [ERROR] Safe Deletion Prevented: This resource currently has active bookings!");
            System.out.println("  [INFO] Please wait until all items are returned before deleting.");
            ConsoleFormatter.pause();
            return;
        }

        boolean confirm = InputValidator.readConfirmation(scanner, "Are you sure you want to delete '" + res.getName() + "'?");
        if (confirm) {
            try {
                boolean deleted = resourceService.deleteResource(resId);
                if (deleted) {
                    System.out.println("  [SUCCESS] Resource successfully removed from system.");
                } else {
                    System.out.println("  [ERROR] Deletion failed.");
                }
            } catch (InvalidResourceException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            }
        }
        ConsoleFormatter.pause();
    }

    public void viewIncomingRequests() {
        System.out.println("INCOMING BOOKING REQUESTS");
        System.out.println("----------------------------------------------------------------");
        List<Booking> list = bookingService.getBookingsByOwner(owner.getUserId());
        List<Booking> pending = new ArrayList<>();
        for (Booking b : list) {
            if (b.getStatus() == BookingStatus.PENDING) {
                pending.add(b);
            }
        }

        if (pending.isEmpty()) {
            System.out.println("  [INFO] No pending requests at this time.");
        } else {
            displayBookingTable(pending);
        }
        ConsoleFormatter.pause();
    }

    public void viewRequestDetails() {
        System.out.println("BOOKING REQUEST DETAILS");
        System.out.println("----------------------------------------------------------------");
        String bkgId = InputValidator.readString(scanner, "Enter Booking ID", false);
        Booking b = bookingService.getBookingById(bkgId);
        if (b == null || !b.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Booking request not found or not for your resources.");
            ConsoleFormatter.pause();
            return;
        }

        System.out.println(b.generateReceipt());
        ConsoleFormatter.pause();
    }

    public void approveRequest() {
        System.out.println("APPROVE BOOKING REQUEST");
        System.out.println("----------------------------------------------------------------");
        String bkgId = InputValidator.readString(scanner, "Enter Booking ID to Approve", false);
        Booking b = bookingService.getBookingById(bkgId);
        if (b == null || !b.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Booking request not found or not for your resources.");
            ConsoleFormatter.pause();
            return;
        }

        Resource res = resourceService.getResourceById(b.getResourceId());
        User borrower = userService.getUserById(b.getStudentId());
        Student student = (borrower instanceof Student s) ? s : null;

        String remarks = InputValidator.readString(scanner, "Approval Remarks / Pickup Instructions", true);
        if (remarks.isEmpty()) remarks = "Approved by resource owner.";

        try {
            boolean ok = bookingService.approveBooking(bkgId, owner.getUserId(), res, student, remarks);
            if (ok) {
                System.out.println("  [SUCCESS] Booking request APPROVED!");
                System.out.println("  [INFO] Inventory quantity decremented and student active count updated.");
            } else {
                System.out.println("  [ERROR] Approval could not be processed.");
            }
        } catch (BookingException | ResourceUnavailableException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void rejectRequest() {
        System.out.println("REJECT BOOKING REQUEST");
        System.out.println("----------------------------------------------------------------");
        String bkgId = InputValidator.readString(scanner, "Enter Booking ID to Reject", false);
        Booking b = bookingService.getBookingById(bkgId);
        if (b == null || !b.getOwnerId().equals(owner.getUserId())) {
            System.out.println("  [ERROR] Booking request not found or not for your resources.");
            ConsoleFormatter.pause();
            return;
        }

        String reason = InputValidator.readString(scanner, "Reason for Rejection", false);
        try {
            boolean ok = bookingService.rejectBooking(bkgId, owner.getUserId(), reason);
            if (ok) {
                System.out.println("  [SUCCESS] Booking request REJECTED.");
            } else {
                System.out.println("  [ERROR] Rejection could not be completed.");
            }
        } catch (BookingException e) {
            System.out.println("  [ERROR] " + e.getMessage());
        }
        ConsoleFormatter.pause();
    }

    public void viewBookingHistoryAndReturns() {
        System.out.println("OWNER BOOKING HISTORY & RETURNS");
        System.out.println("----------------------------------------------------------------");
        List<Booking> list = bookingService.getBookingsByOwner(owner.getUserId());
        displayBookingTable(list);
        ConsoleFormatter.pause();
    }

    public void demonstrateListIteratorFeature() {
        System.out.println("MILESTONE 2: LISTITERATOR BIDIRECTIONAL TRAVERSAL DEMO");
        System.out.println("----------------------------------------------------------------");
        System.out.println("Demonstrating bidirectional iteration and in-place replacement (.set()):");
        List<String> log = resourceService.demonstrateListIterator();
        for (String line : log) {
            System.out.println("  " + line);
        }
        System.out.println("  [SUCCESS] ListIterator forward, backward, and modification verified.");
        ConsoleFormatter.pause();
    }

    public void displayOwnerResourceTable(List<Resource> list) {
        String[] headers = {"ID", "Resource Name", "Category", "Available", "Rate/Day", "Condition", "Location"};
        int[] widths = {9, 26, 14, 11, 10, 11, 18};
        List<String[]> rows = new ArrayList<>();
        for (Resource r : list) {
            rows.add(new String[]{
                    r.getResourceId(),
                    r.getName(),
                    r.getCategory().name(),
                    r.getAvailableQuantity() + " / " + r.getTotalQuantity(),
                    r.getPricePerDay() > 0 ? String.format("$%.2f", r.getPricePerDay()) : "Free",
                    r.getCondition().name(),
                    r.getLocation()
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }

    private void displayBookingTable(List<Booking> bookings) {
        String[] headers = {"Booking ID", "Student Name", "Resource Name", "Start Date", "Status", "Remarks"};
        int[] widths = {12, 18, 26, 12, 11, 22};
        List<String[]> rows = new ArrayList<>();
        for (Booking b : bookings) {
            rows.add(new String[]{
                    b.getBookingId(),
                    b.getStudentName(),
                    b.getResourceName(),
                    b.getStartDate().toString(),
                    b.getStatus().name(),
                    b.getRemarks() != null ? b.getRemarks() : ""
            });
        }
        ConsoleFormatter.printTable(headers, rows, widths);
    }
}