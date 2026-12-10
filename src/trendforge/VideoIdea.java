package trendforge;

/** TikTok-style video idea (up to ~60s, looser structure). */
public class VideoIdea extends ContentIdea {

    public VideoIdea(Trend trend, String title, String hook, String twist, String difficulty) {
        super(trend, title, hook, twist, difficulty);
    }

    @Override
    public String structure() {
        return "TikTok structure: 2s hook -> setup beat -> action on the drop -> 1s payoff loop. "
                + "Fast cuts, original sound, text overlay for the hook.";
    }

    @Override
    public String estimatedDuration() {
        return "20-35 seconds";
    }
}
