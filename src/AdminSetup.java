import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * One-time setup of the admin account. Run it yourself from the project folder:
 *     javac -encoding UTF-8 -cp "lib/*" -d out src/*.java
 *     java -cp "out;lib/*" AdminSetup
 * The password is typed hidden and only its hash is stored.
 */
public class AdminSetup {
    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 100;

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.out.println("Run this in a terminal window, so the password can be typed hidden.");
            return;
        }
        try {
            Admin admin = Admin.findOnlyAccount();
            console.printf("Admin account: %s (%s)%n", admin.getUserId(), admin.getEmail());

            String typed = console.readLine("New admin email (blank to keep the current one): ");
            if (typed == null) {
                console.printf("Cancelled. Nothing was changed.%n");
                return;
            }
            String email = typed.trim().isEmpty() ? admin.getEmail() : typed.trim().toLowerCase();
            if (!User.isValidEmail(email)) {
                console.printf("That is not a valid email. Nothing was changed.%n");
                return;
            }

            char[] first = console.readPassword("New password (at least %d characters): ", MIN_LENGTH);
            char[] second = first == null ? null : console.readPassword("Type it again: ");
            if (second == null) {
                console.printf("Cancelled. Nothing was changed.%n");
                return;
            }
            String password = new String(first);
            if (!Arrays.equals(first, second)) {
                console.printf("The passwords do not match. Nothing was changed.%n");
                return;
            }
            // The login form trims spaces at the ends, so they are not allowed.
            if (password.length() < MIN_LENGTH || password.length() > MAX_LENGTH || !password.equals(password.trim())) {
                console.printf("Use %d to %d characters with no space at either end. Nothing was changed.%n",
                        MIN_LENGTH, MAX_LENGTH);
                return;
            }

            Admin.updateCredentials(admin.getUserId(), email, password);
            console.printf("Done. Log in at /login with %s.%n", email);
        } catch (SQLException e) {
            console.printf("Setup failed: %s%n", e.getMessage());
        }
    }
}
