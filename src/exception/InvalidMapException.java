/** Thrown when a map file cannot be read or breaks the map rules (F00.3, F07.1). */
public class InvalidMapException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidMapException(String msg) {
        super(msg);
    }

    public InvalidMapException(String msg, Throwable cause) {
        super(msg, cause);
    }
}
