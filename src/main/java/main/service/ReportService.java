package main.service;

import main.dao.ReportDAO;
import main.database.DBConnection;
import main.model.Booking;
import main.model.BookingStatus;
import main.model.Resource;
import main.model.User;
import main.util.ConsoleFormatter;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * ReportService
 * Responsible for generating analytical summaries, utilization rates, and administrative reports.
 * Milestone 1 & Milestone 5:
 * - Uses StringBuilder for formatted report generation.
 * - Saves audit reports to MySQL database via ReportDAO.
 */
public class ReportService {
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final ReportDAO reportDAO;

    public ReportService(UserService userService, ResourceService resourceService, BookingService bookingService) {
        this.userService = userService;
        this.resourceService = resourceService;
        this.bookingService = bookingService;
        this.reportDAO = new ReportDAO();
    }

    /**
     * Generates a comprehensive text report using StringBuilder.
     */
    public String generatePlatformSummaryReport() {
        StringBuilder sb = new StringBuilder(1024);
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        List<User> users = userService.getAllUsers();
        List<Resource> resources = resourceService.getAllResources();
        List<Booking> bookings = bookingService.getAllBookings();

        long totalStudents = users.stream().filter(u -> u instanceof main.model.Student).count();
        long totalOwners = users.stream().filter(u -> u instanceof main.model.Owner).count();
        int totalUnits = resources.stream().mapToInt(Resource::getTotalQuantity).sum();
        int availableUnits = resources.stream().mapToInt(Resource::getAvailableQuantity).sum();
        int inUseUnits = totalUnits - availableUnits;

        Map<BookingStatus, Long> statusCounts = bookings.stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));

        sb.append("================================================================\n");
        sb.append("                SHARESPACE PLATFORM EXECUTIVE REPORT            \n");
        sb.append("================================================================\n");
        sb.append(String.format(" Generated On : %s\n", LocalDateTime.now().format(dtf)));
        sb.append(" Scope        : University-Wide Campus Resource Sharing Network\n");
        sb.append("----------------------------------------------------------------\n");
        sb.append(" 1. USER DEMOGRAPHICS\n");
        sb.append(String.format("    - Total Registered Accounts : %d\n", users.size()));
        sb.append(String.format("    - Student Borrowers         : %d\n", totalStudents));
        sb.append(String.format("    - Equipment Owners / Faculty : %d\n", totalOwners));
        sb.append(String.format("    - System Administrators     : %d\n", users.size() - totalStudents - totalOwners));
        sb.append("----------------------------------------------------------------\n");
        sb.append(" 2. INVENTORY & ASSET METRICS\n");
        sb.append(String.format("    - Listed Resource Catalogues: %d Distinct Items\n", resources.size()));
        sb.append(String.format("    - Total Physical Units      : %d Units\n", totalUnits));
        sb.append(String.format("    - Available for Borrowing   : %d Units\n", availableUnits));
        sb.append(String.format("    - Currently Checked Out     : %d Units\n", inUseUnits));
        double utilRate = totalUnits > 0 ? ((double) inUseUnits / totalUnits) * 100.0 : 0.0;
        sb.append(String.format("    - Resource Utilization Rate : %.2f%%\n", utilRate));
        sb.append("----------------------------------------------------------------\n");
        sb.append(" 3. BOOKING WORKFLOW SUMMARY\n");
        sb.append(String.format("    - Lifetime Booking Requests : %d\n", bookings.size()));
        sb.append(String.format("    - Pending Verification      : %d\n", statusCounts.getOrDefault(BookingStatus.PENDING, 0L)));
        sb.append(String.format("    - Approved & In Circulation : %d\n", statusCounts.getOrDefault(BookingStatus.APPROVED, 0L)));
        sb.append(String.format("    - Returned & Verified       : %d\n", statusCounts.getOrDefault(BookingStatus.RETURNED, 0L)));
        sb.append(String.format("    - Rejected Requests         : %d\n", statusCounts.getOrDefault(BookingStatus.REJECTED, 0L)));
        sb.append(String.format("    - Cancelled by Students     : %d\n", statusCounts.getOrDefault(BookingStatus.CANCELLED, 0L)));
        sb.append("================================================================\n");
        sb.append("                 END OF SHARESPACE REPORT                       \n");
        sb.append("================================================================\n");

        String reportStr = sb.toString();

        if (DBConnection.isAvailable()) {
            try {
                String reportId = "RPT-" + System.currentTimeMillis();
                reportDAO.save(reportId, "EXECUTIVE_SUMMARY", "SYSTEM_ADMIN",
                        users.size(), resources.size(), bookings.size(), utilRate, reportStr);
            } catch (SQLException ignored) {
            }
        }

        return reportStr;
    }

    public void displayPlatformMetrics() {
        System.out.println(generatePlatformSummaryReport());
    }
}
