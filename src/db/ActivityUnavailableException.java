package db;

public class ActivityUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public ActivityUnavailableException(String message) {
        super(message);
    }
}
