package trendforge;

/**
 * Abstract parent of all trend types (inheritance + polymorphism requirement).
 * Subclasses override describe(), copySteps() and getVocabulary().
 * Viral age is computed live from createdAt, so trends age in real time
 * and the repository can purge anything older than 14 days.
 */
public abstract class Trend {
    protected int id;
    protected String name;
    protected String platform;      // "TikTok", "Instagram", "YouTube Shorts", "Twitter/X"
    protected String category;      // subclass name, e.g. "Dance"
    protected int popularity;       // 0-100
    protected int daysSinceViral;   // seed value only; real age comes from createdAt
    protected String country;       // "Global" or a country name
    protected long createdAt;       // epoch millis when the trend went viral

    protected Trend(int id, String name, String platform, int popularity, int daysSinceViral, String country) {
        this.id = id;
        this.name = name;
        this.platform = platform;
        this.popularity = popularity;
        this.daysSinceViral = daysSinceViral;
        this.country = (country == null || country.trim().length() == 0) ? "Global" : country.trim();
        this.createdAt = System.currentTimeMillis() - (long) daysSinceViral * 86400000L;
        this.category = this.getClass().getSimpleName().replace("Trend", "");
    }

    /** What this trend is - one-paragraph explanation. */
    public abstract String describe();

    /** Generic step-by-step guide for copying this trend's format. */
    public abstract String[] copySteps();

    /** Trend-specific word banks the AI engine mixes into its output. */
    public abstract WordBank getVocabulary();

    /** Freshness score used to rank the front-page feed. */
    public double heatScore() {
        double agePenalty = getDaysSinceViral() * 1.5;
        double heat = popularity - agePenalty;
        if (heat < 5) heat = 5;
        return heat;
    }

    // --- getters ---
    public int getId() { return id; }
    public String getName() { return name; }
    public String getPlatform() { return platform; }
    public String getCategory() { return category; }
    public int getPopularity() { return popularity; }
    public String getCountry() { return country; }
    public long getCreatedAt() { return createdAt; }

    /** Real-time viral age in whole days, derived from createdAt. */
    public int getDaysSinceViral() {
        long age = System.currentTimeMillis() - createdAt;
        if (age < 0) age = 0;
        return (int) (age / 86400000L);
    }

    /** Overrides the age (used when loading the persisted createdAt field). */
    public void setCreatedAt(long ms) {
        if (ms > 0) this.createdAt = ms;
    }

    /** Re-assigns the country (used when a country is removed from the filter). */
    public void setCountry(String c) {
        this.country = (c == null || c.trim().length() == 0) ? "Global" : c.trim();
    }

    /** Pipe-safe single-line serialization for data/trends.txt. */
    public String toFileLine() {
        return id + "|" + category + "|" + name + "|" + platform + "|"
                + popularity + "|" + getDaysSinceViral() + "|" + country + "|" + createdAt;
    }
}
