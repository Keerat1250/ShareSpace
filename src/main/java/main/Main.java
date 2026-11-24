package main;

import main.model.*;
import main.service.*;
import main.ui.AdminMenu;
import main.ui.MainMenu;
import main.ui.OwnerMenu;
import main.ui.StudentMenu;
import main.util.ConsoleFormatter;
import main.util.InputValidator;

import java.util.Scanner;

/**
 * Main
 * Entry point for the ShareSpace College Resource Sharing Management System.
 * Coordinates user input, authentication, role routing, and application lifecycle.
 */
public class Main {
    private static UserService userService;
    private static ResourceService resourceService;
    private static BookingService bookingService;
    private static AuthService authService;
    private static ReportService reportService;
    private static Scanner scanner;
    private static MainMenu mainMenu;

    public static void main(String[] args) {
        // Initialize services and scanner
        userService = new UserService();
        resourceService = new ResourceService();
        bookingService = new BookingService();
        authService = new AuthService(userService);
        reportService = new ReportService(userService, resourceService, bookingService);
        scanner = new Scanner(System.in);
        mainMenu = new MainMenu(userService, resourceService, bookingService, authService, reportService, scanner);

        try {
            boolean running = true;
            while (running) {
                displayMainMenu();
                int choice = InputValidator.readInt(scanner, "Enter your choice", 0, 5);
                System.out.println();

                switch (choice) {
                    case 1 -> mainMenu.register();
                    case 2 -> handleLoginAndRoute();
                    case 3 -> mainMenu.browseResources();
                    case 4 -> mainMenu.searchResources();
                    case 5 -> mainMenu.showAbout();
                    case 0 -> {
                        boolean confirm = InputValidator.readConfirmation(scanner, "Are you sure you want to exit ShareSpace?");
                        if (confirm) {
                            System.out.println("\nThank you for using ShareSpace.");
                            running = false;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("  [ERROR] An unexpected error occurred: " + e.getMessage());
        } finally {
            if (scanner != null) {
                scanner.close();
            }
            System.out.println("  [INFO] ShareSpace system exit completed cleanly.");
        }
    }

    private static void displayMainMenu() {
        System.out.println();
        System.out.println("SHARESPACE");
        System.out.println("College Resource Sharing Management System");
        System.out.println();
        System.out.println("MAIN MENU");
        System.out.println();
        System.out.println("1. Register New Account");
        System.out.println("2. Login");
        System.out.println("3. Browse Available Resources");
        System.out.println("4. Search Resources");
        System.out.println("5. About ShareSpace");
        System.out.println("0. Exit");
        System.out.println();
    }

    private static void handleLoginAndRoute() {
        System.out.println("USER LOGIN - SHARESPACE");
        System.out.println("----------------------------------------------------------------");
        String email = InputValidator.readEmail(scanner, "University Email");
        String password = InputValidator.readPassword(scanner, "Password", 1);

        try {
            User user = authService.login(email, password);
            System.out.println("  [SUCCESS] Login successful! Welcome, " + user.getName() + " [" + user.getRole() + "]");

            // Route to role-specific dashboard
            switch (user.getRole()) {
                case STUDENT -> {
                    StudentMenu sMenu = new StudentMenu((Student) user, userService, resourceService, bookingService, scanner);
                    sMenu.display();
                }
                case OWNER -> {
                    OwnerMenu oMenu = new OwnerMenu((Owner) user, userService, resourceService, bookingService, scanner);
                    oMenu.display();
                }
                case ADMIN -> {
                    AdminMenu aMenu = new AdminMenu((Admin) user, userService, resourceService, bookingService, reportService, scanner);
                    aMenu.display();
                }
            }

            // Return to main menu after logout
            authService.logout();

        } catch (Exception e) {
            System.out.println("  [ERROR] Authentication failed: " + e.getMessage());
            ConsoleFormatter.pause();
        }
    }
}