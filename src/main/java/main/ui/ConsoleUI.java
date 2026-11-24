package main.ui;

import main.service.*;

import java.util.Scanner;

/**
 * ConsoleUI
 * Application coordinator retained for structural compatibility.
 */
public class ConsoleUI {
    private final UserService userService;
    private final ResourceService resourceService;
    private final BookingService bookingService;
    private final AuthService authService;
    private final ReportService reportService;
    private final Scanner scanner;

    public ConsoleUI() {
        this.userService = new UserService();
        this.resourceService = new ResourceService();
        this.bookingService = new BookingService();
        this.authService = new AuthService(userService);
        this.reportService = new ReportService(userService, resourceService, bookingService);
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        MainMenu mainMenu = new MainMenu(userService, resourceService, bookingService, authService, reportService, scanner);
        mainMenu.display();
    }
}