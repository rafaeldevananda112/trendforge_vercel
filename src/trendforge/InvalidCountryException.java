package trendforge;

/** Thrown when adding/removing a country fails validation (reserved name, duplicate, empty). */
public class InvalidCountryException extends Exception {
    public InvalidCountryException(String message) {
        super(message);
    }
}
