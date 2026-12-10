package trendforge;

/**
 * One trend from Google Trends (RSS). Values are plain fields so the
 * fetcher can store them in a plain array - no collections.
 */
public class GoogleTrend {
    private final String title;
    private final String traffic;       // e.g. "50000+"
    private final int trafficValue;     // numeric part for ranking
    private final String newsTitle;     // first news headline
    private final String newsUrl;

    public GoogleTrend(String title, String traffic, String newsTitle, String newsUrl) {
        this.title = title;
        this.traffic = traffic == null ? "" : traffic;
        this.newsTitle = newsTitle == null ? "" : newsTitle;
        this.newsUrl = newsUrl == null ? "" : newsUrl;
        this.trafficValue = parseTraffic(this.traffic);
    }

    private static int parseTraffic(String t) {
        // "50000+" -> 50000; "1M+" -> 1000000
        String s = t.replace("+", "").trim();
        if (s.endsWith("M")) {
            return (int) (Double.parseDouble(s.substring(0, s.length() - 1)) * 1_000_000);
        }
        if (s.endsWith("K")) {
            return (int) (Double.parseDouble(s.substring(0, s.length() - 1)) * 1_000);
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public String getTitle() { return title; }
    public String getTraffic() { return traffic; }
    public int getTrafficValue() { return trafficValue; }
    public String getNewsTitle() { return newsTitle; }
    public String getNewsUrl() { return newsUrl; }
}
