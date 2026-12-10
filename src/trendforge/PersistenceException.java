package trendforge;

/** Thrown when reading or writing the data text files fails. */
public class PersistenceException extends Exception {
    public PersistenceException(String message) {
        super(message);
    }
}
