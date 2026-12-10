package trendforge;

/**
 * A Google Trends search term as a full Trend, so it flows through the
 * SAME pipeline as built-in trends: detail screen, AI ideas, scripts.
 * Carries the extra Google info (traffic, news headline) as fields.
 */
public class GoogleSearchTrend extends Trend {
    private final String traffic;
    private final String newsTitle;
    private final String newsUrl;

    public GoogleSearchTrend(int id, String name, String country,
            int popularity, int days, String traffic, String newsTitle, String newsUrl) {
        super(id, name, "Google", popularity, days, country);
        this.traffic = traffic;
        this.newsTitle = newsTitle;
        this.newsUrl = newsUrl;
    }

    @Override
    public String describe() {
        return name + " is one of the fastest-growing searches on Google right now"
                + (traffic.length() > 0 ? " (" + traffic + " searches today)" : "")
                + ". It is spiking because of breaking news: \""
                + (newsTitle.length() > 0 ? newsTitle : "multiple developing stories")
                + "\". Riding a Google trend means being among the first creators to post "
                + "reaction, explainer or comedy content about it while search interest is "
                + "still climbing - the algorithm rewards early, relevant takes.";
    }

    @Override
    public String[] copySteps() {
        return new String[] {
            "Search " + name + " yourself and read the top 3 articles so your take is informed.",
            "Pick your angle fast: reaction, 30-second explainer, or comedy sketch on the topic.",
            "Lead with the trending term in your first sentence and on-screen text so searchers instantly relate.",
            "Post within hours while interest is still rising - speed beats polish on breaking trends.",
            "Use the exact search phrase as your title/hashtag so you appear in search results for it.",
            "Pin a comment with a question to farm engagement while the topic is hot."
        };
    }

    @Override
    public WordBank getVocabulary() {
        return new WordBank(
            new String[]{"talking-head reaction shot", "screen-recording of the search results",
                         "split-screen: article vs your face", "news-anchor desk setup",
                         "text-on-screen breaking news style"},
            new String[]{"zoom on the punchline", "cut to your reaction after each fact",
                         "smash-cut to the hot take", "freeze-frame with the headline on screen"},
            new String[]{"speed beats perfection", "use the exact search phrase in your title",
                         "react, don't just report", "post while interest is climbing"},
            new String[]{"#googletrends", "#trending", "#news", "#reaction", "#fyp"}
        );
    }

    public String getTraffic() { return traffic; }
    public String getNewsTitle() { return newsTitle; }
    public String getNewsUrl() { return newsUrl; }
}
