package db;

// Kastes når en aktivitet ikke kan bookes, fx fordi tiden er optaget eller en regel ikke er overholdt.
// Beskeden vises til gæsten
public class ActivityUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public ActivityUnavailableException(String message) {
        super(message);
    }
}
