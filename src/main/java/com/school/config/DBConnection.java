package com.school.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Centralized JDBC connection and transaction manager for MySQL.
 * Supports ThreadLocal transactions so multi-step Service operations can
 * share a single Connection across multiple DAO calls atomically.
 */
public final class DBConnection {

    private static final ThreadLocal<Connection> TRANSACTION_CONNECTION = new ThreadLocal<>();
    private static final ThreadLocal<Integer> TRANSACTION_DEPTH = ThreadLocal.withInitial(() -> 0);

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found on classpath: " + e.getMessage());
        }
    }

    private DBConnection() {
    }

    @FunctionalInterface
    public interface TransactionWork<T> {
        T execute() throws SQLException;
    }

    /**
     * Returns the current transaction connection if inside an active transaction,
     * otherwise opens a new auto-commit Connection.
     */
    public static Connection getConnection() throws SQLException {
        Connection txConn = TRANSACTION_CONNECTION.get();
        if (txConn != null && !txConn.isClosed()) {
            return txConn;
        }
        return openNewConnection();
    }

    /**
     * Releases a connection only if it is not managed by an active ThreadLocal transaction.
     */
    public static void releaseConnection(Connection conn) {
        if (conn == null) {
            return;
        }
        Connection txConn = TRANSACTION_CONNECTION.get();
        if (conn != txConn) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                }
            } catch (SQLException e) {
                System.err.println("Error closing JDBC connection: " + e.getMessage());
            }
        }
    }

    private static Connection openNewConnection() throws SQLException {
        AppConfig.load();
        String url = AppConfig.getDbUrl();
        String user = AppConfig.getDbUsername();
        String password = AppConfig.getDbPassword();

        DriverManager.setLoginTimeout(AppConfig.getConnectionTimeoutSeconds());
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        return DriverManager.getConnection(url, props);
    }

    /**
     * Executes work within a database transaction, supporting nested transaction calls.
     */
    public static <T> T executeInTransaction(TransactionWork<T> work) {
        int depth = TRANSACTION_DEPTH.get();
        boolean isOutermost = (depth == 0);
        Connection conn = null;

        try {
            if (isOutermost) {
                conn = openNewConnection();
                conn.setAutoCommit(false);
                TRANSACTION_CONNECTION.set(conn);
            } else {
                conn = TRANSACTION_CONNECTION.get();
            }
            TRANSACTION_DEPTH.set(depth + 1);

            T result = work.execute();

            if (isOutermost) {
                conn.commit();
            }
            return result;
        } catch (Exception ex) {
            if (isOutermost && conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            if (ex instanceof RuntimeException re) {
                throw re;
            }
            throw new DataAccessException("Transaction failed: " + ex.getMessage(), ex);
        } finally {
            TRANSACTION_DEPTH.set(depth);
            if (isOutermost) {
                TRANSACTION_CONNECTION.remove();
                TRANSACTION_DEPTH.remove();
                if (conn != null) {
                    try {
                        conn.setAutoCommit(true);
                        conn.close();
                    } catch (SQLException closeEx) {
                        System.err.println("Error closing transaction connection: " + closeEx.getMessage());
                    }
                }
            }
        }
    }

    /**
     * Verifies live MySQL database connectivity.
     */
    public static boolean testConnection() {
        try (Connection conn = openNewConnection()) {
            return conn != null && conn.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Verifies connectivity and returns a human-readable status message.
     */
    public static String testConnectionWithDetails() {
        try (Connection conn = openNewConnection()) {
            if (conn != null && conn.isValid(3)) {
                return "Connected to " + conn.getMetaData().getDatabaseProductName()
                        + " " + conn.getMetaData().getDatabaseProductVersion();
            }
            return "Connection invalid.";
        } catch (SQLException e) {
            return "Database connection failed: " + e.getMessage();
        }
    }
}
