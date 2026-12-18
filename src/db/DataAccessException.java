package db;

// Vores egen exception for fejl i databasen. Den skjuler SQLException for controller- og UI-laget
public class DataAccessException extends Exception {
    private static final long serialVersionUID = 1L;

    // e er den oprindelige fejl, så den stadig kan ses, når der fejlsøges
    public DataAccessException(String message, Exception e) {
        super(message, e);
    }
}
