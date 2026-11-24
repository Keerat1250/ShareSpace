package main.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * DBConnection
 * Milestone 5 requirement: JDBC Connection Management using DriverManager.
 * Supports environment variables, configuration properties, and database initialization.
 * Passwords and connection parameters are externalized without hardcoding.
 */
public class DBConnection {
    private static String dbUrl;
    private static String dbUser;
    private static String dbPassword;
    private static String dbDriver;
    private static boolean driverLoaded = false;
    private static Boolean connectionHealthy = null;

    static {
        loadConfiguration();
    }

    private static synchronized void loadConfiguration() {
        Properties props = new Properties();

        // 1. Try to load from database.properties in root or classpath
        File propFile = new File("database.properties");
        if (propFile.exists()) {
            try (InputStream in = new FileInputStream(propFile)) {
                props.load(in);
            } catch (Exception ignored) {
            }
        }

        // 2. Fallbacks / Environment Variable Overrides
        dbUrl = System.getenv("DB_URL");
        if (dbUrl == null || dbUrl.trim().isEmpty()) {
            dbUrl = props.getProperty("db.url", "jdbc:mysql://localhost:3306/sharespace?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        }

        dbUser = System.getenv("DB_USER");
        if (dbUser == null || dbUser.trim().isEmpty()) {
            dbUser = props.getProperty("db.user", "root");
        }

        dbPassword = System.getenv("DB_PASSWORD");
        if (dbPassword == null) {
            dbPassword = props.getProperty("db.password", "root");
        }

        dbDriver = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");

        try {
            Class.forName(dbDriver);
            driverLoaded = true;
        } catch (ClassNotFoundException e) {
            driverLoaded = false;
        }
    }

    /**
     * Establishes and returns a live java.sql.Connection.
     *
     * @return Connection instance.
     * @throws SQLException if a database access error occurs.
     */
    public static Connection getConnection() throws SQLException {
        if (!driverLoaded) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL JDBC Driver not found in classpath. Ensure mysql-connector-j.jar is in classpath.", e);
            }
        }
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }

    /**
     * Probes if MySQL server is reachable with the current credentials.
     */
    public static synchronized boolean isAvailable() {
        try (Connection conn = getConnection()) {
            connectionHealthy = (conn != null && !conn.isClosed());
            return connectionHealthy;
        } catch (Exception e) {
            connectionHealthy = false;
            return false;
        }
    }

    /**
     * Executes the initial SQL schema script on the database.
     */
    public static boolean initializeSchema(String schemaFilePath) {
        if (!isAvailable()) return false;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            String content = Files.readString(Paths.get(schemaFilePath));
            // Remove multi-line comments
            content = content.replaceAll("/\\*.*?\\*/", "");

            // Split by semicolon for batch statement execution
            String[] statements = content.split(";");
            for (String rawSql : statements) {
                StringBuilder cleanSql = new StringBuilder();
                for (String line : rawSql.split("\\r?\\n")) {
                    String lineTrim = line.trim();
                    if (!lineTrim.startsWith("--") && !lineTrim.startsWith("#")) {
                        cleanSql.append(line).append("\n");
                    }
                }
                String executableSql = cleanSql.toString().trim();
                if (!executableSql.isEmpty()) {
                    stmt.execute(executableSql);
                }
            }
            return true;
        } catch (Exception e) {
            System.err.println("Schema init error: " + e.getMessage());
            return false;
        }
    }

    public static void setCredentials(String url, String user, String password) {
        if (url != null) dbUrl = url;
        if (user != null) dbUser = user;
        if (password != null) dbPassword = password;
        connectionHealthy = null;
    }

    public static String getDbUrl() {
        return dbUrl;
    }

    public static String getDbUser() {
        return dbUser;
    }

    public static void closeQuietly(AutoCloseable... closeables) {
        if (closeables != null) {
            for (AutoCloseable c : closeables) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }
}