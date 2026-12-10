package trendforge;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Stores trends in a plain array + int counter (no collections).
 * Loads from data/trends.txt on startup; seeds the file on first run;
 * ranks trends by heatScore() using a hand-written insertion sort.
 */
public class TrendRepository {
    private static final int MAX_TRENDS = 200;
    private static final int MAX_AGE_DAYS = 14; // trends older than this are purged
    private static final int MIN_FEED_SIZE = 60; // feed always tops up to at least this many
    private int count = 0;
    private Trend[] trends = new Trend[MAX_TRENDS];
    private final File file;

    public TrendRepository(File file) throws PersistenceException {
        this.file = file;
        load();
    }
    public int getCount() { return count; }

    public Trend get(int index) { return trends[index]; }

    /** Linear search by id; throws custom exception when missing. */
    public Trend findById(int id) throws TrendNotFoundException {
        for (int i = 0; i < count; i++) {
            if (trends[i].getId() == id) return trends[i];
        }
        throw new TrendNotFoundException("Trend with id " + id + " was not found.");
    }

    /** Returns trends sorted by heat score (hottest first). New array, originals untouched. */
    public Trend[] ranked() {
        Trend[] out = new Trend[count];
        for (int i = 0; i < count; i++) out[i] = trends[i];
        for (int i = 1; i < count; i++) {
            Trend key = out[i];
            int j = i - 1;
            while (j >= 0 && out[j].heatScore() < key.heatScore()) {
                out[j + 1] = out[j];
                j--;
            }
            out[j + 1] = key;
        }
        return out;
    }


    /**
     * Feed order for the front page: heat-ranked then shuffled so every
     * page refresh re-orders the cards and the feed looks live-updating.
     */
    public Trend[] feedOrder() {
        Trend[] out = ranked();
        Randomizer rand = new Randomizer(System.currentTimeMillis());
        for (int i = out.length - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            Trend tmp = out[i];
            out[i] = out[j];
            out[j] = tmp;
        }
        return out;
    }

    private void load() throws PersistenceException {
        if (!file.exists()) {
            seedDefaults();
            save();
            return;
        }
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(file));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                Trend t = parseLine(line);
                // safe-for-work filter: skip any trend whose name contains
                // adult slang (case-insensitive)
                if (t != null && !isSafeName(t.getName())) {
                    System.out.println("SFW filter: skipped trend \"" + t.getName() + "\"");
                    t = null;
                }
                if (t != null && count < MAX_TRENDS) trends[count++] = t;
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not read trends file: " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
    }

    /**
     * Removes every trend older than MAX_AGE_DAYS (14) and refills the
     * feed with freshly generated ones so the front page always has
     * current trends. Persists the result. Called on every feed refresh.
     */
    public int purgeAndRefresh() throws PersistenceException {
        int removed = 0;
        for (int i = 0; i < count; i++) {
            if (trends[i].getDaysSinceViral() > MAX_AGE_DAYS) {
                // shift everything after it down one slot
                for (int j = i; j < count - 1; j++) trends[j] = trends[j + 1];
                count--;
                i--; // re-check this slot (it now holds the next trend)
                removed++;
            }
        }
        // big scrolling feed: always at least 60 trends, top up with
        // fresh generated ones whenever the count drops below that
        int before = count;
        while (count < MIN_FEED_SIZE) {
            addTrend(new TrendGenerator(System.currentTimeMillis() + count * 31L).randomTrend(nextId()));
        }
        if (removed > 0 || count != before) save();
        return removed;
    }
    private int nextId() {
        int max = 0;
        for (int i = 0; i < count; i++) {
            if (trends[i].getId() > max) max = trends[i].getId();
            if (trends[i].getId() > max) max = trends[i].getId();
        }
        return max + 1;
    }
    private Trend parseLine(String line) {
        String[] p = split(line);
        if (p.length < 6) return null;
        try {
            int id = Integer.parseInt(p[0].trim());
            String type = p[1].trim();
            String name = p[2].trim();
            String platform = p[3].trim();
            int popularity = Integer.parseInt(p[4].trim());
            int days = Integer.parseInt(p[5].trim());
            String country = p.length >= 7 ? p[6].trim() : "Global";
            long createdAt = p.length >= 8 ? Long.parseLong(p[7].trim()) : 0L;
            Trend t = null;
            if (type.equals("Dance")) t = new DanceTrend(id, name, platform, popularity, days, country);
            if (type.equals("Meme")) t = new MemeTrend(id, name, platform, popularity, days, country);
            if (type.equals("Place")) t = new PlaceTrend(id, name, platform, popularity, days, country);
            if (type.equals("Audio")) t = new AudioTrend(id, name, platform, popularity, days, country);
            if (t != null && createdAt > 0) t.setCreatedAt(createdAt);
            return t;
        } catch (NumberFormatException e) {
            return null; // skip corrupt line
        }
    }
    public void save() throws PersistenceException {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(file));
            bw.write("# TrendForge trend database. Format: id|Type|name|platform|popularity|daysSinceViral|country");
            bw.newLine();
            for (int i = 0; i < count; i++) {
                bw.write(trends[i].toFileLine());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not write trends file: " + e.getMessage());
        } finally {
            closeQuietly(bw);
        }
    }


    /**
     * Safe-for-work name check: case-insensitive scan for adult slang.
     * Returns true when the name is clean. Plain array - no collections.
     */
    public static boolean isSafeName(String name) {
        if (name == null) return true;
        String n = " " + name.toLowerCase() + " ";
        String[] banned = {
            "gyatt", "gooning", "horny", "nsfw", "18+", "xxx", "sexy",
            "sex", "nude", "naked", "thirst trap", "onlyfans", "erotic",
            "strip", "fetish", "kink"
        };
        for (int i = 0; i < banned.length; i++) {
            if (n.contains(banned[i])) return false;
        }
        return true;
    }

    private void seedDefaults() {
        addTrend(new DanceTrend(1, "Runaway Shuffle", "TikTok", 96, 1, "Global"));
        addTrend(new DanceTrend(2, "Cold Snap Two-Step", "TikTok", 88, 3, "South Korea"));
        addTrend(new DanceTrend(3, "Lantern Slide", "Instagram", 74, 8, "Vietnam"));
        addTrend(new DanceTrend(4, "Static Drop Challenge", "YouTube Shorts", 61, 11, "United States"));
        addTrend(new MemeTrend(5, "Grimace Shake Revival", "Instagram", 93, 2, "United States"));
        addTrend(new MemeTrend(6, "NPC Streamer Brainrot", "TikTok", 90, 2, "Global"));
        addTrend(new MemeTrend(7, "Midwest Emo Meme Format", "Instagram", 79, 5, "United States"));
        addTrend(new MemeTrend(8, "Expectation vs Reality Cat", "TikTok", 67, 9, "Indonesia"));
        addTrend(new MemeTrend(9, "POV: Skibidi Tax Office", "TikTok", 85, 4, "Philippines"));
        addTrend(new PlaceTrend(10, "Hidden Rooftop Cafe Kyoto", "Instagram", 91, 1, "Japan"));
        addTrend(new PlaceTrend(11, "Neon Alley Night Market", "TikTok", 82, 4, "Taiwan"));
        addTrend(new PlaceTrend(12, "Glass Floor Skywalk Bali", "YouTube Shorts", 76, 7, "Indonesia"));
        addTrend(new PlaceTrend(13, "Dawn Turquoise Lagoon", "Instagram", 70, 10, "Philippines"));
        addTrend(new AudioTrend(14, "Sped-up Lofi Girl Summer", "TikTok", 94, 1, "Global"));
        addTrend(new AudioTrend(15, "Corn Kid Remix Sound", "Instagram", 86, 3, "United States"));
        addTrend(new AudioTrend(16, "Ominous Choir Drop", "TikTok", 80, 6, "Global"));
        addTrend(new AudioTrend(17, "Song of the Wind Aesthetic", "Instagram", 65, 12, "South Korea"));
        addTrend(new MemeTrend(18, "Sunday Reset Checklist Meme", "Instagram", 72, 6, "United Kingdom"));
        addTrend(new MemeTrend(18, "Sunday Reset Checklist Meme", "Instagram", 72, 6, "United Kingdom"));
        addTrend(new MemeTrend(19, "Ratio Screenshot Challenge", "Twitter/X", 84, 2, "Global"));
        addTrend(new AudioTrend(20, "Voice Note Reveal Sound", "Twitter/X", 77, 5, "United States"));
        addTrend(new PlaceTrend(21, "Sunset Pier Photo Dump Spot", "Twitter/X", 69, 8, "Philippines"));
        addTrend(new MemeTrend(22, "Quote Tweet Glow-Up Meme", "Twitter/X", 88, 1, "Global"));
    }

    /** Distinct countries in the database, "Global" first. Plain array + counter. */
    public String[] countries() {
        String[] found = new String[MAX_TRENDS];
        int n = 0;
        for (int i = 0; i < count; i++) {
            String c = trends[i].getCountry();
            boolean seen = false;
            for (int j = 0; j < n; j++) {
                if (found[j].equals(c)) { seen = true; break; }
            }
            if (!seen) found[n++] = c;
        }
        // alphabetical, but "Global" always first
        for (int i = 1; i < n; i++) {
            String key = found[i];
            int j = i - 1;
            while (j >= 0 && j >= 0 && found[j].compareTo(key) > 0 && !found[j].equals("Global")) {
                found[j + 1] = found[j];
                j--;
            }
            found[j + 1] = key;
        }
        return trimArray(found, n);
    }

    /**
     * Ranked trends filtered by country. "Global" or null returns everything
     * (the default front page). A named country also includes Global trends,
     * because worldwide trends are viral there too.
     */
    /** Filtered feed order: country filter + shuffled card order. */
    public Trend[] feedOrderFiltered(String country) {
        if (country == null || country.equals("Global") || country.trim().length() == 0) {
            return feedOrder();
        }
        Trend[] all = feedOrder();
        Trend[] out = new Trend[all.length];
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            String c = all[i].getCountry();
            if (c.equals(country) || c.equals("Global")) out[n++] = all[i];
        }
        return trimArray(out, n);
    }

    /**
     * Country-filtered ranking (stable, used by non-feed callers).
     * Global trends are included because worldwide trends are viral there too.
     */
    public Trend[] ranked(String country) {
        if (country == null || country.equals("Global") || country.trim().length() == 0) {
            return ranked();
        }
        Trend[] all = ranked();
        Trend[] out = new Trend[all.length];
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            String c = all[i].getCountry();
            if (c.equals(country) || c.equals("Global")) out[n++] = all[i];
        }
        return trimArray(out, n);
    }

    /** How many trends are tagged with the given country. */
    public int countByCountry(String country) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (trends[i].getCountry().equalsIgnoreCase(country == null ? "" : country.trim())) n++;
        }
        return n;
    }

    /**
     * Moves every trend of the given country back to Global (used when a
     * country is removed so no trend points at a missing filter).
     */
    public int reassignCountry(String country, String fallback) throws PersistenceException {
        int moved = 0;
        String from = country == null ? "" : country.trim();
        for (int i = 0; i < count; i++) {
            if (trends[i].getCountry().equalsIgnoreCase(from)) {
                setCountry(trends[i], fallback);
                moved++;
            }
        }
        if (moved > 0) save();
        return moved;
    }

    private void setCountry(Trend t, String newCountry) {
        if (newCountry == null || newCountry.trim().length() == 0) newCountry = "Global";
        t.setCountry(newCountry.trim());
    }
    private static Trend[] trimArray(Trend[] arr, int n) {
        Trend[] out = new Trend[n];
        for (int i = 0; i < n; i++) out[i] = arr[i];
        return out;
    }

    private static String[] trimArray(String[] arr, int n) {
        String[] out = new String[n];
        for (int i = 0; i < n; i++) out[i] = arr[i];
        return out;
    }

    private void addTrend(Trend t) {
        if (count < MAX_TRENDS) trends[count++] = t;
    }

    private static String[] split(String line) {
        int n = 1;
        for (int i = 0; i < line.length(); i++) if (line.charAt(i) == '|') n++;
        String[] out = new String[n];
        int idx = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '|') { out[idx++] = cur.toString(); cur.setLength(0); }
            else cur.append(c);
        }
        out[idx] = cur.toString();
        return out;
    }

    private void closeQuietly(BufferedReader br) {
        if (br != null) {
            try { br.close(); } catch (IOException ignored) { }
        }
    }

    private void closeQuietly(BufferedWriter bw) {
        if (bw != null) {
            try { bw.close(); } catch (IOException ignored) { }
        }
    }
}
