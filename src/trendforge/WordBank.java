package trendforge;

/**
 * Container for trend-specific word banks the AI engine mixes into output.
 * Fixed-size plain arrays - no collections.
 */
public final class WordBank {
    private final String[] shots;
    private final String[] transitions;
    private final String[] tips;
    private final String[] hashtags;

    public WordBank(String[] shots, String[] transitions, String[] tips, String[] hashtags) {
        this.shots = shots;
        this.transitions = transitions;
        this.tips = tips;
        this.hashtags = hashtags;
    }

    public String[] getShots() { return shots; }
    public String[] getTransitions() { return transitions; }
    public String[] getTips() { return tips; }
    public String[] getHashtags() { return hashtags; }
}
