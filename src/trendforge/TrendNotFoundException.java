package trendforge;

/** Thrown when a requested trend id does not exist in the repository. */
public class TrendNotFoundException extends Exception {
    public TrendNotFoundException(String message) {
        super(message);
    }
}
