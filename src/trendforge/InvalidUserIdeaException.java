package trendforge;

/** Thrown when the user's own idea text is empty, too short, or contains only spaces. */
public class InvalidUserIdeaException extends Exception {
    public InvalidUserIdeaException(String message) {
        super(message);
    }
}
