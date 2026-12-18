package db;

// Kastes når der ikke er en ledig lejlighed af den ønskede type i hele opholdet.
// Beskeden vises i receptionen
public class ApartmentUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public ApartmentUnavailableException(String message) {
        super(message);
    }
}
