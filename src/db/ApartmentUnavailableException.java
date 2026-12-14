package db;

public class ApartmentUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public ApartmentUnavailableException(String message) {
        super(message);
    }
}
