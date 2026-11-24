package main.util;

import java.util.List;

/**
 * ConsoleFormatter Utility
 * Provides plain, standard console formatting for the ShareSpace terminal interface.
 * Uses only standard terminal text, simple lines, and basic character tables.
 * No ANSI escape codes, terminal colors, emojis, or ASCII banners.
 */
public class ConsoleFormatter {

    // Retained for compatibility without ANSI escape codes
    public static final String RESET = "";
    public static final String BOLD = "";
    public static final String UNDERLINE = "";
    public static final String RED = "";
    public static final String GREEN = "";
    public static final String YELLOW = "";
    public static final String BLUE = "";
    public static final String PURPLE = "";
    public static final String CYAN = "";
    public static final String WHITE = "";
    public static final String BOLD_CYAN = "";
    public static final String BOLD_PURPLE = "";
    public static final String BOLD_GREEN = "";
    public static final String BOLD_YELLOW = "";
    public static final String BOLD_RED = "";
    public static final String BOLD_WHITE = "";
    public static final String BG_BLUE = "";
    public static final String BG_GREEN = "";

    public static void setAnsiSupported(boolean supported) {
        // No-op: plain console only
    }

    public static boolean isAnsiSupported() {
        return false;
    }

    // Color Helpers - return plain text
    public static String cyan(String text) { return text; }
    public static String boldCyan(String text) { return text; }
    public static String purple(String text) { return text; }
    public static String boldPurple(String text) { return text; }
    public static String green(String text) { return text; }
    public static String boldGreen(String text) { return text; }
    public static String yellow(String text) { return text; }
    public static String boldYellow(String text) { return text; }
    public static String red(String text) { return text; }
    public static String boldRed(String text) { return text; }
    public static String white(String text) { return text; }
    public static String boldWhite(String text) { return text; }

    // Separators
    public static void printLine(char ch, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ch);
        }
        System.out.println(sb.toString());
    }

    public static void printDoubleLine() {
        printLine('=', 64);
    }

    public static void printSingleLine() {
        printLine('-', 64);
    }

    // Plain App Banner
    public static void printAppBanner() {
        System.out.println();
        System.out.println("SHARESPACE");
        System.out.println("College Resource Sharing Management System");
        System.out.println();
    }

    // Section Headers
    public static void printHeader(String title) {
        System.out.println();
        printDoubleLine();
        System.out.println("  " + title.toUpperCase());
        printDoubleLine();
    }

    public static void printSubHeader(String title) {
        System.out.println();
        System.out.println("--- " + title.toUpperCase() + " ---");
    }

    // Callout messages
    public static void printSuccess(String message) {
        System.out.println("  [SUCCESS] " + message);
    }

    public static void printWarning(String message) {
        System.out.println("  [WARNING] " + message);
    }

    public static void printError(String message) {
        System.out.println("  [ERROR] " + message);
    }

    public static void printInfo(String message) {
        System.out.println("  [INFO] " + message);
    }

    // Pause Prompt
    public static void pause() {
        System.out.print("\nPress Enter to continue...");
        try {
            int read;
            while ((read = System.in.read()) != '\n' && read != -1) {
                // consume remaining characters in buffer
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Prints a plain ASCII table with standard characters (+, -, |).
     */
    public static void printTable(String[] headers, List<String[]> rows, int[] widths) {
        if (headers == null || headers.length == 0) return;

        // Border string
        StringBuilder border = new StringBuilder("+");
        for (int width : widths) {
            border.append("-".repeat(width + 2));
            border.append("+");
        }
        String borderLine = border.toString();

        // Top border
        System.out.println(borderLine);

        // Header row
        StringBuilder headerRow = new StringBuilder("|");
        for (int i = 0; i < headers.length; i++) {
            String val = truncateOrPad(headers[i], widths[i]);
            headerRow.append(" ").append(val).append(" |");
        }
        System.out.println(headerRow.toString());

        // Header separator
        System.out.println(borderLine);

        // Data rows
        if (rows == null || rows.isEmpty()) {
            int totalInsideWidth = 0;
            for (int w : widths) totalInsideWidth += (w + 2);
            totalInsideWidth += (widths.length - 1);
            String emptyMsg = "No records found";
            int pad = Math.max(0, (totalInsideWidth - emptyMsg.length()) / 2);
            System.out.printf("|%" + (pad + emptyMsg.length()) + "s%" + Math.max(1, totalInsideWidth - pad - emptyMsg.length()) + "s|%n", emptyMsg, "");
        } else {
            for (String[] row : rows) {
                StringBuilder rowStr = new StringBuilder("|");
                for (int i = 0; i < widths.length; i++) {
                    String val = (i < row.length && row[i] != null) ? row[i] : "";
                    rowStr.append(" ").append(truncateOrPad(val, widths[i])).append(" |");
                }
                System.out.println(rowStr.toString());
            }
        }

        // Bottom border
        System.out.println(borderLine);
    }

    private static String truncateOrPad(String text, int width) {
        if (text == null) text = "";
        if (text.length() > width) {
            if (width > 3) {
                return text.substring(0, width - 3) + "...";
            } else {
                return text.substring(0, width);
            }
        }
        return String.format("%-" + width + "s", text);
    }
}
