package trendforge;

/** Viral dance / choreography trends (TikTok style). */
public class DanceTrend extends Trend {

    public DanceTrend(int id, String name, String platform, int popularity, int daysSinceViral, String country) {
        super(id, name, platform, popularity, daysSinceViral, country);
    }
    @Override
    public String describe() {
        return name + " is a viral choreography taking over " + platform
                + ". It runs on a short repeating loop (usually 15-20 seconds) where each beat drop "
                + "triggers a signature move. The camera stays mostly static or follows one smooth path, "
                + "and the whole point is that the moves are simple enough for anyone to learn in a few "
                + "tries, but catchy enough that viewers rewatch to check the timing.";
    }

    @Override
    public String[] copySteps() {
        return new String[] {
            "Find the official audio for " + name + " and listen to it 3-5 times to lock in the beat map.",
            "Learn the signature move for the drop first, then fill in the transitions between moves.",
            "Practice the full loop twice as slow, then at full speed until you can do it without counting.",
            "Set up a static camera at chest height with space behind you, or plan one slow push-in.",
            "Film at least 5 takes; the one where you hit the drop cleanly is the keeper.",
            "Post with the original sound so your video joins the trend's sound page, not a separate island."
        };
    }

    @Override
    public WordBank getVocabulary() {
        return new WordBank(
            new String[]{"mirror-front angle", "static chest-height camera", "one-take corner shot",
                         "push-in follow shot", "wide living-room frame"},
            new String[]{"hit the drop on beat one", "freeze-frame on the last beat",
                         "snap-transition synced to the lyric", "half-speed move into double-time"},
            new String[]{"learn the drop first", "practice slow, then full speed",
                         "film 5 takes minimum", "mirror the tutorial video"},
            new String[]{"#dancechallenge", "#learnthedance", "#fyp", "#dancetrend", "#choreography"}
        );
    }
}
