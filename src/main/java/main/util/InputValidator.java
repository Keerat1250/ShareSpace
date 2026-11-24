package main.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * InputValidator Utility
 * Handles terminal inputs, input validation, regex checks, and number parsing.
 * Uses plain console text prompts and standard error messages.
 */
public class InputValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^[+]?[0-9]{10,13}$"
    );

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        return EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String clean = phone.trim().replaceAll("[\\s-]", "");
        return PHONE_PATTERN.matcher(clean).matches();
    }

    /**
     * Capitalizes each word in a name and trims whitespace.
     */
    public static String normalizeName(String name) {
        if (name == null || name.trim().isEmpty()) return "";
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0)))
                  .append(part.substring(1).toLowerCase())
                  .append(" ");
            }
        }
        return sb.toString().trim();
    }

    public static String readString(Scanner sc, String prompt, boolean allowEmpty) {
        while (true) {
            System.out.print(prompt + ": ");
            String input = sc.nextLine();
            if (input == null) input = "";
            input = input.trim();
            if (input.isEmpty() && !allowEmpty) {
                System.out.println("  [ERROR] Input cannot be empty. Please try again.");
                continue;
            }
            return input;
        }
    }

    public static String readEmail(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            String input = sc.nextLine();
            if (input == null) input = "";
            input = input.trim().toLowerCase();
            if (isValidEmail(input)) {
                return input;
            }
            System.out.println("  [ERROR] Invalid email format (e.g., student@college.edu). Please try again.");
        }
    }

    public static String readPassword(Scanner sc, String prompt, int minLength) {
        while (true) {
            System.out.print(prompt + ": ");
            String input = sc.nextLine();
            if (input == null) input = "";
            input = input.trim();
            if (input.length() >= minLength) {
                return input;
            }
            System.out.println("  [ERROR] Password must be at least " + minLength + " characters long. Try again.");
        }
    }

    public static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " [" + min + "-" + max + "]: ");
            String line = sc.nextLine();
            if (line == null) line = "";
            line = line.trim();
            try {
                int val = Integer.parseInt(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("  [ERROR] Please enter a number between %d and %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [ERROR] Invalid numerical input. Please enter a valid whole number.");
            }
        }
    }

    public static double readDouble(Scanner sc, String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt + " [" + min + "-" + max + "]: ");
            String line = sc.nextLine();
            if (line == null) line = "";
            line = line.trim();
            try {
                double val = Double.parseDouble(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("  [ERROR] Please enter a decimal number between %.2f and %.2f.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [ERROR] Invalid input. Please enter a valid decimal number.");
            }
        }
    }

    public static boolean readConfirmation(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String line = sc.nextLine();
            if (line == null) line = "";
            line = line.trim().toLowerCase();
            if ("y".equalsIgnoreCase(line) || "yes".equalsIgnoreCase(line)) {
                return true;
            } else if ("n".equalsIgnoreCase(line) || "no".equalsIgnoreCase(line)) {
                return false;
            }
            System.out.println("  [ERROR] Please enter 'y' for yes or 'n' for no.");
        }
    }

    public static LocalDate readDate(Scanner sc, String prompt, boolean defaultToday) {
        while (true) {
            String defText = defaultToday ? " [Leave empty for Today]" : "";
            System.out.print(prompt + " (YYYY-MM-DD)" + defText + ": ");
            String line = sc.nextLine();
            if (line == null) line = "";
            line = line.trim();
            if (line.isEmpty() && defaultToday) {
                return LocalDate.now();
            }
            try {
                LocalDate date = LocalDate.parse(line, DATE_FORMATTER);
                if (date.isBefore(LocalDate.now())) {
                    System.out.println("  [WARNING] Selected date is in the past.");
                }
                return date;
            } catch (DateTimeParseException e) {
                System.out.println("  [ERROR] Invalid date format. Expected format is YYYY-MM-DD (e.g. 2026-11-20).");
            }
        }
    }
}
