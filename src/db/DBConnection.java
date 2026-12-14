package db;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private Connection connection = null;
    private static DBConnection instance;
    private static final String PROPERTIES_PATH = "db.properties";
    private String serverAddress;
    private int serverPort;
    private String dbName;
    private String username;
    private String password;

    private DBConnection() throws DataAccessException {
        loadProperties();
        connect();
    }

    private void loadProperties() throws DataAccessException {
        Properties properties = new Properties();
        try (FileInputStream file = new FileInputStream(PROPERTIES_PATH)) {
            properties.load(file);
        } catch (IOException e) {
            throw new DataAccessException("Could not read db.properties.", e);
        }
        serverAddress = properties.getProperty("serverAddress");
        serverPort = Integer.parseInt(properties.getProperty("serverPort"));
        dbName = properties.getProperty("dbName");
        username = properties.getProperty("username");
        password = properties.getProperty("password");
    }

    private void connect() throws DataAccessException {
        String url = String.format(
                "jdbc:sqlserver://%s:%d;databaseName=%s;user=%s;password=%s;encrypt=false",
                serverAddress, serverPort, dbName, username, password);
        try {
            connection = DriverManager.getConnection(url);
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to the database.", e);
        }
    }

    public static synchronized DBConnection getInstance() throws DataAccessException {
        if (instance == null) {
            instance = new DBConnection();
        } else {
            try {
                if (instance.connection == null || instance.connection.isClosed()) {
                    instance.connect();
                }
            } catch (SQLException e) {
                throw new DataAccessException("Could not reopen the connection.", e);
            }
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    public void startTransaction() throws SQLException {
        connection.setAutoCommit(false);
    }

    public void commitTransaction() throws SQLException {
        connection.commit();
        connection.setAutoCommit(true);
    }

    public void rollbackTransaction() throws SQLException {
        connection.rollback();
        connection.setAutoCommit(true);
    }

    public void rollbackAfterError() throws DataAccessException {
        try {
            rollbackTransaction();
        } catch (SQLException e) {
            throw new DataAccessException("Could not roll back the transaction.", e);
        }
    }

    public static boolean isUniqueKeyViolation(SQLException e) {
        return e.getErrorCode() == 2627 || e.getErrorCode() == 2601;
    }

    public int executeInsertWithIdentity(PreparedStatement ps) throws SQLException {
        int result = ps.executeUpdate();
        if (result > 0) {
            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            result = rs.getInt(1);
        }
        return result;
    }
}