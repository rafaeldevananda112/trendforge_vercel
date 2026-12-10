package trendforge;

/**
 * Abstract parent of generated content ideas (second inheritance hierarchy).
 * VideoIdea and ReelIdea override structure() and estimatedDuration().
 */
public abstract class ContentIdea {
    protected String title;
    protected String hook;
    protected String twist;
    protected String difficulty;   // "Easy", "Medium", "Hard"
    protected Trend trend;

    protected ContentIdea(Trend trend, String title, String hook, String twist, String difficulty) {
        this.trend = trend;
        this.title = title;
        this.hook = hook;
        this.twist = twist;
        this.difficulty = difficulty;
    }

    /** Structural summary specific to the content type. */
    public abstract String structure();

    public abstract String estimatedDuration();

    public String getTitle() { return title; }
    public String getHook() { return hook; }
    public String getTwist() { return twist; }
    public String getDifficulty() { return difficulty; }
    public Trend getTrend() { return trend; }
}
