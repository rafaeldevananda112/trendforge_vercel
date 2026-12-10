package trendforge;

/**
 * A user-saved project: the trend, the chosen idea text and the generated script.
 * Stored as one pipe-delimited line in data/projects.txt.
 */
public class SavedProject {
    private int id;
    private int trendId;
    private String trendName;
    private String ideaTitle;
    private String scriptText;
    private long createdAt;

    public SavedProject(int id, int trendId, String trendName, String ideaTitle, String scriptText, long createdAt) {
        this.id = id;
        this.trendId = trendId;
        this.trendName = trendName;
        this.ideaTitle = ideaTitle;
        this.scriptText = scriptText;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public int getTrendId() { return trendId; }
    public String getTrendName() { return trendName; }
    public String getIdeaTitle() { return ideaTitle; }
    public String getScriptText() { return scriptText; }
    public long getCreatedAt() { return createdAt; }

    /** Pipes are escaped as ~P~ so multi-line scripts stay on one file line. */
    public String toFileLine() {
        return id + "|" + trendId + "|" + escape(trendName) + "|" + escape(ideaTitle)
                + "|" + escape(scriptText) + "|" + createdAt;
    }

    public static SavedProject fromFileLine(String line) {
        String[] parts = split(line);
        return new SavedProject(
            Integer.parseInt(parts[0].trim()),
            Integer.parseInt(parts[1].trim()),
            unescape(parts[2]),
            unescape(parts[3]),
            unescape(parts[4]),
            Long.parseLong(parts[5].trim())
        );
    }

    private static String escape(String s) {
        return s.replace("|", "~P~").replace("\n", "~N~").replace("\r", "");
    }

    private static String unescape(String s) {
        return s.replace("~P~", "|").replace("~N~", "\n");
    }

    private static String[] split(String line) {
        // manual split to avoid String.split regex quirks
        int count = 1;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '|') count++;
        }
        String[] out = new String[count];
        int idx = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '|') {
                out[idx++] = cur.toString();
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out[idx] = cur.toString();
        return out;
    }
}
