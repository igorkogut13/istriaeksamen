package db;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

// Forbindelsen til databasen. Klassen er en Singleton: der findes kun ét objekt,
// så hele programmet deler samme forbindelse
public class DBConnection {
    // Selve forbindelsen til SQL Server
    private Connection connection = null;
    // Det ene objekt af klassen
    private static DBConnection instance;
    // Filen med login. Den er i .gitignore, så adgangskoden ikke kommer på GitHub
    private static final String PROPERTIES_PATH = "db.properties";
    private String serverAddress;
    private int serverPort;
    private String dbName;
    private String username;
    private String password;

    // Privat konstruktør, så andre klasser skal bruge getInstance()
    private DBConnection() throws DataAccessException {
        loadProperties();
        connect();
    }

    // Læser server, database og login fra db.properties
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

    // Opretter forbindelsen med JDBC-driveren til SQL Server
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

    // Giver det ene objekt. synchronized gør, at to tråde ikke kan lave hver sin forbindelse på samme tid
    public static synchronized DBConnection getInstance() throws DataAccessException {
        if (instance == null) {
            // Første gang laves objektet
            instance = new DBConnection();
        } else {
            try {
                // Er forbindelsen lukket, åbnes den igen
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

    // Starter en transaktion: sætningerne gemmes først, når der kaldes commit
    public void startTransaction() throws SQLException {
        connection.setAutoCommit(false);
    }

    // Gemmer alt i transaktionen og slår autocommit til igen
    public void commitTransaction() throws SQLException {
        connection.commit();
        connection.setAutoCommit(true);
    }

    // Fortryder alt i transaktionen og slår autocommit til igen
    public void rollbackTransaction() throws SQLException {
        connection.rollback();
        connection.setAutoCommit(true);
    }

    // Rollback efter en fejl. Fejler selve rollback, pakkes det ind i vores egen exception
    public void rollbackAfterError() throws DataAccessException {
        try {
            rollbackTransaction();
        } catch (SQLException e) {
            throw new DataAccessException("Could not roll back the transaction.", e);
        }
    }

    // SQL Server bruger fejlkode 2627 og 2601, når en unik nøgle eller et unikt indeks bliver brudt
    public static boolean isUniqueKeyViolation(SQLException e) {
        return e.getErrorCode() == 2627 || e.getErrorCode() == 2601;
    }

    // Udfører en INSERT og returnerer det id, databasen har lavet til den nye række
    public int executeInsertWithIdentity(PreparedStatement ps) throws SQLException {
        // Antal rækker der blev indsat
        int result = ps.executeUpdate();
        if (result > 0) {
            // Hent det nye id
            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            result = rs.getInt(1);
        }
        return result;
    }
}