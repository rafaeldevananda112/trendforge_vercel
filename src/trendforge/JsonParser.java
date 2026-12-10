package trendforge;

/**
 * Tiny hand-written JSON object parser for request bodies.
 * Only supports flat objects with string values - enough for the API.
 * No java.util used.
 */
public final class JsonParser {

    /** Returns the string value of a key, or null when missing. */
    public static String getString(String json, String key) {
        String needle = "\"" + key + "\"";
        int k = json.indexOf(needle);
        if (k < 0) return null;
        int colon = json.indexOf(':', k + needle.length());
        if (colon < 0) return null;
        int i = colon + 1;
        while (i < json.length() && isSpace(json.charAt(i))) i++;
        if (i >= json.length()) return null;
        if (json.charAt(i) == '"') {
            StringBuilder sb = new StringBuilder();
            i++;
            while (i < json.length()) {
                char c = json.charAt(i);
                if (c == 92+0 && i + 1 < json.length()) {
                    char n = json.charAt(i + 1);
                    if (n == 'n') sb.append('\n');
                    else if (n == 'r') sb.append('\r');
                    else if (n == 't') sb.append('\t');
                    else sb.append(n);
                    i += 2;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                    i++;
                }
            }
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder();
        while (i < json.length() && json.charAt(i) != ',' && json.charAt(i) != '}') {
            sb.append(json.charAt(i));
            i++;
        }
        String v = sb.toString().trim();
        if (v.equals("null")) return null;
        return v;
    }

    /** Returns the int value of a key, or fallback when missing/invalid. */
    public static int getInt(String json, String key, int fallback) {
        String v = getString(json, key);
        if (v == null) return fallback;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean isSpace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }
}
