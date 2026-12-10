package trendforge;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Fetches live trending searches from Google Trends' public RSS feed
 * (no API key needed). Hand-written string parsing of the XML - no
 * collections, no XML libraries. Falls back to the local feed when the
 * network is unavailable (demo-safe).
 */
public class GoogleTrendsFetcher {

    private static final int MAX_TRENDS = 20;
    private static final int TIMEOUT_MS = 5000;

    /**
     * Fetches up to 20 current Google Trends for the given geo code
     * ("US", "PH", "GB", ...). Returns null when the fetch fails so the
     * caller can fall back to the built-in feed.
     */
    public GoogleTrend[] fetch(String geo) {
        String body = download("https://trends.google.com/trending/rss?geo=" + geo);
        if (body == null) return null;
        return parse(body);
    }

    private String download(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", "TrendForge/1.0");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader((InputStream) conn.getInputStream(), StandardCharsets.UTF_8))) {
                char[] buf = new char[4096];
                int n;
                while ((n = br.read(buf)) >= 0) sb.append(buf, 0, n);
            }
            return sb.toString();
        } catch (Exception e) {
            return null; // offline / timeout - caller falls back
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Splits the RSS into <item> blocks and extracts the fields. */
    private GoogleTrend[] parse(String xml) {
        GoogleTrend[] out = new GoogleTrend[MAX_TRENDS];
        int count = 0;
        int pos = 0;
        while (count < MAX_TRENDS) {
            int start = xml.indexOf("<item>", pos);
            if (start < 0) break;
            int end = xml.indexOf("</item>", start);
            if (end < 0) break;
            String item = xml.substring(start, end);
            pos = end + 7;

            String title = tag(item, "title");
            if (title.length() == 0) continue;
            String traffic = tag(item, "ht:approx_traffic");
            String newsTitle = tag(item, "ht:news_item_title");
            String newsUrl = tag(item, "ht:news_item_url");
            out[count++] = new GoogleTrend(title, traffic, newsTitle, newsUrl);
        }
        if (count == 0) return null;
        // trim to exact size (plain array copy)
        GoogleTrend[] exact = new GoogleTrend[count];
        for (int i = 0; i < count; i++) exact[i] = out[i];
        return exact;
    }

    /** Extracts the text of the FIRST occurrence of <tag>...</tag>. */
    private String tag(String xml, String tagName) {
        String open = "<" + tagName + ">";
        int a = xml.indexOf(open);
        if (a < 0) return "";
        int b = xml.indexOf("</" + tagName + ">", a);
        if (b < 0) return "";
        String raw = xml.substring(a + open.length(), b);
        return decode(raw.trim());
    }

    /** Minimal XML entity decoding. */
    private String decode(String s) {
        return s.replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&apos;", "'")
                .replace("&quot;", "\"");
    }
}
