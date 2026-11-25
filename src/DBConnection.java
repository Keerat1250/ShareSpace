import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Loads MySQL JDBC configuration from database.properties and provides
 * DriverManager connections without hardcoded credentials.
 */
public class DBConnection {
    private static final String CONFIG_FILE = "database.properties";

    private static String dbUrl = "";
    private static String dbUser = "";
    private static String dbPassword = "";
    private static String dbDriver = "";
    private static String lastError = null;
    private static boolean propertiesConfigured = false;

    static {
        loadConfiguration();
    }

    public static void loadConfiguration() {
    Properties props = new Properties();

    dbUrl = "";
    dbUser = "";
    dbPassword = "";
    dbDriver = "";
    lastError = null;
    propertiesConfigured = false;

    File file = new File(CONFIG_FILE);

    // First check the current folder
    if (!file.exists()) {

        // If not found, check the parent folder
        File parent = new File("..", CONFIG_FILE);

        if (parent.exists()) {
            file = parent;
        } else {
            lastError = "Configuration file 'database.properties' not found. "
                    + "Checked current and parent folders.";
            return;
        }
    }

    try (InputStream in = new FileInputStream(file)) {
        props.load(in);
    } catch (IOException e) {
        lastError = "Failed to read database.properties: " + e.getMessage();
        return;
    }

    dbUrl = props.getProperty("db.url", "").trim();
    dbUser = props.getProperty("db.user", "").trim();
    dbPassword = props.getProperty("db.password", "").trim();
    dbDriver = props.getProperty("db.driver", "").trim();

    if (dbUrl.isEmpty() || dbUser.isEmpty()
            || dbPassword.isEmpty() || dbDriver.isEmpty()) {

        lastError = "Missing database settings in database.properties.";
        return;
    }

    propertiesConfigured = true;
}
    public static Connection getConnection() throws SQLException {
        loadConfiguration();
        if (!propertiesConfigured) {
            throw new SQLException(lastError);
        }

        try {
            Class.forName(dbDriver);
        } catch (ClassNotFoundException e) {
            lastError = "MySQL JDBC Driver not found (" + dbDriver + "). Ensure the MySQL JAR is in lib/.";
            throw new SQLException(lastError, e);
        }

        try {
            Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            lastError = null;
            return conn;
        } catch (SQLException e) {
            lastError = e.getMessage();
            throw e;
        }
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed() && conn.isValid(3);
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    public static String getDbUrl() {
        return dbUrl;
    }

    public static String getDbUser() {
        return dbUser;
    }

    public static String getLastError() {
        return lastError;
    }

    public static boolean isPropertiesConfigured() {
        return propertiesConfigured;
    }
}
