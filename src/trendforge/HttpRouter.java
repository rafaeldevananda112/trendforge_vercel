package trendforge;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Routes HTTP requests to the JSON API and serves the static frontend.
 * All business logic lives in the Java backend; the frontend only renders.
 */
public class HttpRouter {
    private final TrendRepository trends;
    private final ProjectRepository projects;
    private final AIEngine engine = new AIEngine();
    private Trend[] googleCache = new Trend[0]; // last Google Trends fetch (clickable)
    private final CountryRepository countries;
    private final File webRoot;
    public HttpRouter(TrendRepository trends, CountryRepository countries, ProjectRepository projects, File webRoot) {
        this.trends = trends;
        this.countries = countries;
        this.projects = projects;
        this.webRoot = webRoot;
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/").setHandler(ex -> { try { handle(ex); } catch (Exception e) { e.printStackTrace(); } });
        server.setExecutor(null);
        server.start();
        System.out.println("TrendForge running at http://localhost:" + port);
    }
    private void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            if (path.startsWith("/api/")) {
                handleApi(ex, method, path);
            } else {
                serveStatic(ex, path);
            }
        } catch (TrendNotFoundException | InvalidUserIdeaException | InvalidCountryException e) {
            sendJson(ex, 400, new JsonWriter().put("error", e.getMessage()).toJson());
        } catch (PersistenceException e) {
            sendJson(ex, 500, new JsonWriter().put("error", "Save failed: " + e.getMessage()).toJson());
        } catch (Exception e) {
            sendJson(ex, 500, new JsonWriter().put("error", "Server error: " + e.getMessage()).toJson());
        }
    }

    private void handleApi(HttpExchange ex, String method, String path) throws Exception {
        // GET /api/trends?country=X - ranked feed, "Global"/absent = all trends
        if (path.equals("/api/trends") && method.equals("GET")) {
            String query = ex.getRequestURI().getRawQuery();
            String country = queryParam(query, "country");
            String source = queryParam(query, "source");

            // GOOGLE TRENDS source: live fetch, falls back to the
            // built-in feed when offline so the demo never breaks
            if (source != null && source.equals("google")) {
                // fetch the selected geo (or a set of regions when
                // Global) to fill a big feed, then shuffle it
                Trend[] gt = fetchGoogleTrends(country);
                googleCache = gt; // cache so detail/ideas endpoints can resolve ids
                if (gt != null && gt.length > 0) {
                    shuffle(gt);
                    JsonWriter w = new JsonWriter();
                    w.beginArray("trends");
                    for (int i = 0; i < gt.length; i++) {
                        Trend t = gt[i];
                        w.beginRawObject()
                         .putInt("id", t.getId())
                         .put("name", t.getName())
                         .put("platform", t.getPlatform())
                         .put("category", t.getCategory())
                         .put("country", t.getCountry())
                         .putInt("popularity", t.getPopularity())
                         .putInt("daysSinceViral", t.getDaysSinceViral())
                         .putDouble("heat", Math.round(t.heatScore() * 10.0) / 10.0)
                         .put("traffic", trafficFor(t))
                         .put("newsTitle", newsFor(t))
                         .put("newsUrl", newsUrlFor(t))
                         .endObject();
                    }
                    w.endArray().putInt("count", gt.length)
                     .put("source", "google")
                     .putInt("purged", 0);
                    sendJson(ex, 200, w.toJson());
                    return;
                }
                // fetch failed: fall through to the built-in feed,
                // but tell the frontend which source actually answered
                // but tell the frontend which source actually answered
            }
            int purged = trends.purgeAndRefresh();
            Trend[] ranked = trends.feedOrderFiltered(country);
            JsonWriter w = new JsonWriter();
            w.beginArray("trends");
            for (int i = 0; i < ranked.length; i++) {
                Trend t = ranked[i];
                w.beginRawObject()
                 .putInt("id", t.getId())
                 .put("name", t.getName())
                 .put("platform", t.getPlatform())
                 .put("category", t.getCategory())
                 .put("country", t.getCountry())
                 .putInt("popularity", t.getPopularity())
                 .putInt("daysSinceViral", t.getDaysSinceViral())
                 .putDouble("heat", Math.round(t.heatScore() * 10.0) / 10.0)
                 .endObject();
            }
            w.endArray().putInt("count", ranked.length)
             .putInt("purged", purged)
             .put("source", "local")
             .put("country", country == null ? "Global" : country);
            sendJson(ex, 200, w.toJson());
            return;
        }
        // GET /api/countries - managed country list for the filter bar.
        // "Global" is always first; each entry also reports whether any
        // trend currently uses it (used to confirm deletions).
        if (path.equals("/api/countries") && method.equals("GET")) {
            String[] list = countries.all();
            JsonWriter w = new JsonWriter();
            w.beginArray("countries");
            for (int i = 0; i < list.length; i++) {
                int used = trends.countByCountry(list[i]);
                w.beginRawObject()
                 .put("name", list[i])
                 .putBool("isGlobal", list[i].equals(CountryRepository.GLOBAL))
                 .putInt("trendCount", used)
                 .endObject();
            }
            w.endArray();
            sendJson(ex, 200, w.toJson());
            return;
        }

        // POST /api/countries - add a country to the filter bar
        if (path.equals("/api/countries") && method.equals("POST")) {
            String body = readBody(ex);
            String name = JsonParser.getString(body, "name");
            countries.add(name); // validates, throws InvalidCountryException
            sendJson(ex, 200, new JsonWriter()
                .put("message", "Country \"" + (name == null ? "" : name.trim()) + "\" added.").toJson());
            return;
        }

        // POST /api/countries/delete - remove a country (Global is locked)
        if (path.equals("/api/countries/delete") && method.equals("POST")) {
            String body = readBody(ex);
            String name = JsonParser.getString(body, "name");
            int moved = trends.reassignCountry(name, CountryRepository.GLOBAL);
            countries.remove(name); // validates, throws for "Global"
            sendJson(ex, 200, new JsonWriter()
                .put("message", "Country removed. " + moved
                    + (moved == 1 ? " trend was" : " trends were") + " moved back to Global.")
                .toJson());
            return;
        }

        // /api/trends/{id}...
        if (path.startsWith("/api/trends/") && method.equals("GET")) {
            String rest = path.substring("/api/trends/".length());
            int slash = rest.indexOf('/');
            int id = parseId(slash < 0 ? rest : rest.substring(0, slash));
            Trend t = findTrendAny(id); // local or Google cache

            if (slash < 0) {
                // GET /api/trends/{id} - "what is X"
                JsonWriter w = new JsonWriter();
                w.putInt("id", t.getId())
                 .put("name", t.getName())
                 .put("platform", t.getPlatform())
                 .put("category", t.getCategory())
                 .putInt("popularity", t.getPopularity())
                 .put("description", t.describe());
                sendJson(ex, 200, w.toJson());
                return;
            }
            String sub = rest.substring(slash + 1);
            if (sub.equals("guide")) {
                // GET /api/trends/{id}/guide - "how to copy X"
                JsonWriter w = new JsonWriter();
                w.put("name", t.getName());
                w.beginArray("steps");
                String[] steps = t.copySteps();
                for (int i = 0; i < steps.length; i++) w.add(steps[i]);
                w.endArray();
                sendJson(ex, 200, w.toJson());
                return;
            }
            if (sub.equals("ideas")) {
                // GET /api/trends/{id}/ideas - AI idea concepts (fresh seed each call)
                long seed = System.currentTimeMillis();
                ContentIdea[] ideas = engine.generateIdeas(t, seed);
                sendJson(ex, 200, ideasJson(t, ideas));
                return;
            }
        }

        // POST /api/ideas - AI ideas for the trend, or refined user idea
        if (path.equals("/api/ideas") && method.equals("POST")) {
            String body = readBody(ex);
            int trendId = JsonParser.getInt(body, "trendId", -1);
            Trend t = findTrendAny(trendId);
            String userIdea = JsonParser.getString(body, "userIdea");
            long seed = System.currentTimeMillis();
            ContentIdea[] ideas;
            if (userIdea != null && userIdea.trim().length() > 0) {
                ContentIdea refined = engine.refineUserIdea(t, userIdea, seed);
                ideas = new ContentIdea[3];
                ideas[0] = refined;
                ContentIdea[] auto = engine.generateIdeas(t, seed + 1);
                ideas[1] = auto[0];
                ideas[2] = auto[1];
            } else {
                ideas = engine.generateIdeas(t, seed);
            }
            sendJson(ex, 200, ideasJson(t, ideas));
            return;
        }

        // POST /api/script - full auto-edit script or quick rundown
        if (path.equals("/api/script") && method.equals("POST")) {
            String body = readBody(ex);
            int trendId = JsonParser.getInt(body, "trendId", -1);
            Trend t = findTrendAny(trendId);
            String userIdea = JsonParser.getString(body, "userIdea");
            String mode = JsonParser.getString(body, "mode");
            long seed = System.currentTimeMillis();
            ContentIdea idea;
            if (userIdea != null && userIdea.trim().length() > 0) {
                idea = engine.refineUserIdea(t, userIdea, seed);
            } else {
                idea = engine.generateIdeas(t, seed)[0];
            }
            String text;
            if (mode != null && mode.equals("rundown")) {
                text = engine.generateRundown(t, idea, seed + 2);
            } else {
                text = engine.generateScript(t, idea, seed + 2);
            }
            JsonWriter w = new JsonWriter();
            w.putInt("trendId", t.getId())
             .put("trendName", t.getName())
             .put("ideaTitle", idea.getTitle())
             .put("mode", mode == null ? "auto" : mode)
             .put("script", text);
            sendJson(ex, 200, w.toJson());
            return;
        }

        // GET /api/projects - list saved projects
        if (path.equals("/api/projects") && method.equals("GET")) {
            JsonWriter w = new JsonWriter();
            w.beginArray("projects");
            for (int i = 0; i < projects.getCount(); i++) {
                SavedProject p = projects.get(i);
                w.beginRawObject()
                 .putInt("id", p.getId())
                 .putInt("trendId", p.getTrendId())
                 .put("trendName", p.getTrendName())
                 .put("ideaTitle", p.getIdeaTitle())
                 .putLong("createdAt", p.getCreatedAt())
                 .endObject();
            }
            w.endArray().putInt("count", projects.getCount());
            sendJson(ex, 200, w.toJson());
            return;
        }

        // POST /api/projects - save a project
        if (path.equals("/api/projects") && method.equals("POST")) {
            String body = readBody(ex);
            int trendId = JsonParser.getInt(body, "trendId", -1);
            Trend t = findTrendAny(trendId);
            String ideaTitle = JsonParser.getString(body, "ideaTitle");
            String scriptText = JsonParser.getString(body, "scriptText");
            if (scriptText == null || scriptText.trim().length() == 0) {
                throw new InvalidUserIdeaException("Nothing to save - generate a script first.");
            }
            SavedProject p = projects.add(t.getId(), t.getName(),
                    ideaTitle == null ? "Untitled" : ideaTitle, scriptText);
            projects.save();
            JsonWriter w = new JsonWriter();
            w.putInt("id", p.getId())
             .put("message", "Project saved.");
            sendJson(ex, 200, w.toJson());
            return;
        }

        // GET /api/projects/{id} - load one project's full script
        if (path.startsWith("/api/projects/") && method.equals("GET")) {
            int id = parseId(path.substring("/api/projects/".length()));
            SavedProject p = projects.findById(id);
            if (p == null) {
                throw new TrendNotFoundException("Project " + id + " was not found.");
            }
            JsonWriter w = new JsonWriter();
            w.putInt("id", p.getId())
             .putInt("trendId", p.getTrendId())
             .put("trendName", p.getTrendName())
             .put("ideaTitle", p.getIdeaTitle())
             .put("script", p.getScriptText())
             .putLong("createdAt", p.getCreatedAt());
            sendJson(ex, 200, w.toJson());
            return;
        }

        // POST /api/projects/delete - delete by id
        if (path.equals("/api/projects/delete") && method.equals("POST")) {
            String body = readBody(ex);
            int id = JsonParser.getInt(body, "id", -1);
            if (!projects.delete(id)) {
                throw new TrendNotFoundException("Project " + id + " was not found.");
            }
            projects.save();
            sendJson(ex, 200, new JsonWriter().put("message", "Project deleted.").toJson());
            return;
        }

        sendJson(ex, 404, new JsonWriter().put("error", "Unknown API endpoint: " + path).toJson());
    }

    private String ideasJson(Trend t, ContentIdea[] ideas) {
        JsonWriter w = new JsonWriter();
        w.putInt("trendId", t.getId())
         .put("trendName", t.getName());
        w.beginArray("ideas");
        for (int i = 0; i < ideas.length; i++) {
            ContentIdea c = ideas[i];
            w.beginRawObject()
             .put("title", c.getTitle())
             .put("hook", c.getHook())
             .put("twist", c.getTwist())
             .put("difficulty", c.getDifficulty())
             .put("type", c.getClass().getSimpleName())
             .put("structure", c.structure())
             .put("duration", c.estimatedDuration())
             .endObject();
        }
        w.endArray();
        return w.toJson();
    }

    private void serveStatic(HttpExchange ex, String path) throws IOException {
        if (path.equals("/")) path = "/index.html";
        File f = new File(webRoot, path);
        if (!f.exists() || f.isDirectory()) {
            f = new File(webRoot, "index.html");
        }
        if (!f.exists()) {
            sendText(ex, 404, "Frontend not found in " + webRoot.getAbsolutePath());
            return;
        }
        String type = contentType(f.getName());
        byte[] data = readFile(f);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    private String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }
    private byte[] readFile(File f) throws IOException {
        byte[] data = new byte[(int) f.length()];
        try (FileInputStream in = new FileInputStream(f)) {
            int off = 0;
            while (off < data.length) {
                int n = in.read(data, off, data.length - off);
                if (n < 0) break;
                off += n;
            }
        }
        return data;
    }


    /** Extracts a query parameter value; returns null when absent. */
    private String queryParam(String rawQuery, String name) {
        if (rawQuery == null) return null;
        String prefix = name + "=";
        int start = 0;
        while (start <= rawQuery.length()) {
            int amp = rawQuery.indexOf('&', start);
            int end = amp < 0 ? rawQuery.length() : amp;
            String pair = rawQuery.substring(start, end);
            if (pair.startsWith(prefix)) {
                return urlDecode(pair.substring(prefix.length()));
            }
            if (amp < 0) break;
            start = amp + 1;
        }
        return null;
    }

    /** Minimal URL decoder for %XX and '+'. */
    private String urlDecode(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '+') sb.append(' ');
            else if (c == '%' && i + 2 < s.length()) {
                int hi = hexVal(s.charAt(i + 1));
                int lo = hexVal(s.charAt(i + 2));
                if (hi >= 0 && lo >= 0) {
                    sb.append((char) ((hi << 4) | lo));
                    i += 2;
                } else {
                    sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private int hexVal(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return -1;
    }

    /**
     * Builds a Google-Trends-based Trend feed for the selected country.
     * Global fetches multiple regions to fill a bigger feed; every item
     * becomes a clickable GoogleSearchTrend. Returns null when the
     * network fetch fails entirely (caller falls back to local).
     */
    private Trend[] fetchGoogleTrends(String country) {
        String[] geos;
        String label = country == null || country.equals("Global") ? null : country;
        if (label == null) {
            geos = new String[]{"US", "GB", "PH", "ID", "IN", "BR"};
        } else {
            geos = new String[]{geoFor(label)};
        }
        GoogleTrendsFetcher fetcher = new GoogleTrendsFetcher();
        Trend[] out = new Trend[120];
        int count = 0;
        Randomizer rand = new Randomizer(System.currentTimeMillis());
        for (int g = 0; g < geos.length; g++) {
            GoogleTrend[] fetched = fetcher.fetch(geos[g]);
            if (fetched == null) continue;
            for (int i = 0; i < fetched.length && count < 120; i++) {
                GoogleTrend gt = fetched[i];
                out[count++] = new GoogleSearchTrend(
                    900000 + count,
                    gt.getTitle(),
                    label == null ? geoCountry(geos[g]) : label,
                    70 + rand.nextInt(30),
                    rand.nextInt(3),
                    gt.getTraffic(),
                    gt.getNewsTitle(),
                    gt.getNewsUrl());
            }
        }
        if (count == 0) return null;
        Trend[] exact = new Trend[count];
        for (int i = 0; i < count; i++) exact[i] = out[i];
        return exact;
    }

    /** Country display name for a geo code (inverse of geoFor). */
    private String geoCountry(String geo) {
        if (geo.equals("US")) return "United States";
        if (geo.equals("GB")) return "United Kingdom";
        if (geo.equals("PH")) return "Philippines";
        if (geo.equals("ID")) return "Indonesia";
        if (geo.equals("IN")) return "India";
        if (geo.equals("BR")) return "Brazil";
        return "Global";
    }

    /** Fisher-Yates shuffle so every refresh re-orders the cards. */
    private void shuffle(Trend[] arr) {
        Randomizer rand = new Randomizer(System.currentTimeMillis() * 31L);
        for (int i = arr.length - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            Trend tmp = arr[i];
            arr[i] = arr[j];
            arr[j] = tmp;
        }
    }

    private String trafficFor(Trend t) {
        return t instanceof GoogleSearchTrend ? ((GoogleSearchTrend) t).getTraffic() : "";
    }

    private String newsFor(Trend t) {
        return t instanceof GoogleSearchTrend ? ((GoogleSearchTrend) t).getNewsTitle() : "";
    }

    private String newsUrlFor(Trend t) {
        return t instanceof GoogleSearchTrend ? ((GoogleSearchTrend) t).getNewsUrl() : "";
    }

    /**
     * Finds a trend by id in the local repository OR the Google cache,
     * so Google Trends cards are clickable through the same pipeline
     * (detail screen, AI ideas, scripts) as built-in trends.
     */
    private Trend findTrendAny(int id) throws TrendNotFoundException {
        try {
            return trends.findById(id);
        } catch (TrendNotFoundException e) {
            for (int i = 0; i < googleCache.length; i++) {
                if (googleCache[i].getId() == id) return googleCache[i];
            }
            throw e;
        }
    }

    private int parseId(String s) throws TrendNotFoundException {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new TrendNotFoundException("Invalid id in URL: " + s);
        }
    }

    /** Maps a country name to Google Trends' two-letter geo code. */
    private String geoFor(String country) {
        String[][] map = {
            {"United States", "US"}, {"Philippines", "PH"}, {"Indonesia", "ID"},
            {"Japan", "JP"}, {"South Korea", "KR"}, {"United Kingdom", "GB"},
            {"Brazil", "BR"}, {"Mexico", "MX"}, {"India", "IN"}, {"Vietnam", "VN"},
            {"Thailand", "TH"}, {"Australia", "AU"}, {"Canada", "CA"},
            {"France", "FR"}, {"Germany", "DE"}, {"Malaysia", "MY"},
            {"Singapore", "SG"}, {"Taiwan", "TW"}, {"Italy", "IT"}, {"Spain", "ES"},
            {"China", "CN"}, {"Netherlands", "NL"}, {"Russia", "RU"},
            {"Turkey", "TR"}, {"Saudi Arabia", "SA"}, {"Nigeria", "NG"},
            {"Egypt", "EG"}, {"South Africa", "ZA"}, {"Argentina", "AR"}
        };
        for (int i = 0; i < map.length; i++) {
            if (map[i][0].equalsIgnoreCase(country)) return map[i][1];
        }
        return "US"; // unmapped countries default to the US feed
    }
    private String readBody(HttpExchange ex) throws IOException {
        InputStream in = ex.getRequestBody();
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) >= 0) {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendBytes(ex, status, json.getBytes(StandardCharsets.UTF_8), "application/json; charset=utf-8");
    }

    private void sendText(HttpExchange ex, int status, String text) throws IOException {
        sendBytes(ex, status, text.getBytes(StandardCharsets.UTF_8), "text/plain; charset=utf-8");
    }

    private void sendBytes(HttpExchange ex, int status, byte[] data, String type) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }
}
