package trendforge;

/** Instagram Reels-style idea (short, template-driven, save-bait ending). */
public class ReelIdea extends ContentIdea {

    public ReelIdea(Trend trend, String title, String hook, String twist, String difficulty) {
        super(trend, title, hook, twist, difficulty);
    }

    @Override
    public String structure() {
        return "Reels structure: bold on-screen hook -> 3 quick beats -> punchline -> "
                + "save/share prompt card at the end. Loop-friendly final frame.";
    }

    @Override
    public String estimatedDuration() {
        return "12-18 seconds";
    }
}
