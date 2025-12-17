
package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

public class Database {

    private static final Logger LOG = LoggerUtil.getLogger(Database.class);

    private static final String DB_NAME = "project.db";

    private static final String DB_PATH = "C:\\Users\\user\\OneDrive\\Documents\\Summer 2025\\APD\\Project\\application\\src\\main\\java\\ca\\senecacollege\\application\\database\\";
    private static final String JDBC_URL = "jdbc:sqlite:" + DB_PATH + DB_NAME;

    public static Connection getConnection() throws SQLException {
        try {
            Connection conn = DriverManager.getConnection(JDBC_URL);
            LOG.info("Database connection established: " + JDBC_URL);
            return conn;
        } catch (SQLException e) {
            LoggerUtil.logException("Database.getConnection()", e);
            throw e;
        }
    }
}
