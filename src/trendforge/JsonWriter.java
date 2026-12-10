package trendforge;

/**
 * Minimal hand-written JSON writer.
 * Plain StringBuilder only - no java.util classes anywhere (hackathon rule).
 */
public final class JsonWriter {
    private final StringBuilder sb = new StringBuilder();

    public JsonWriter() {
        sb.append('{');
    }

    public JsonWriter put(String key, String value) {
        comma();
        key(key);
        string(value);
        return this;
    }

    /** Writes a key whose value is an already-built raw JSON string. */
    public JsonWriter putRaw(String key, String rawJson) {
        comma();
        key(key);
        sb.append(rawJson);
        return this;
    }

    public JsonWriter putInt(String key, int value) {
        comma();
        key(key);
        sb.append(value);
        return this;
    }

    public JsonWriter putLong(String key, long value) {
        comma();
        key(key);
        sb.append(value);
        return this;
    }

    public JsonWriter putDouble(String key, double value) {
        comma();
        key(key);
        sb.append(value);
        return this;
    }
    public JsonWriter putBool(String key, boolean value) {
        comma();
        key(key);
        sb.append(value ? "true" : "false");
        return this;
    }

    /** Starts an array value: beginArray("shots") ... add("x") ... endArray() */
    public JsonWriter beginArray(String key) {
        comma();
        key(key);
        sb.append('[');
        return this;
    }

    public JsonWriter add(String value) {
        arrayComma();
        string(value);
        return this;
    }

    public JsonWriter endArray() {
        sb.append(']');
        return this;
    }

    /** Starts a nested object under a key. */
    public JsonWriter beginObject(String key) {
        comma();
        key(key);
        sb.append('{');
        return this;
    }

    /** Starts a raw object inside an array (element of the current array). */
    public JsonWriter beginRawObject() {
        arrayComma();
        sb.append('{');
        return this;
    }

    public JsonWriter endObject() {
        sb.append('}');
        return this;
    }

    public String toJson() {
        return sb.toString() + "}";
    }

    private void key(String k) {
        string(k);
        sb.append(':');
    }

    private void comma() {
        if (sb.length() > 1 && sb.charAt(sb.length() - 1) != '{') {
            sb.append(',');
        }
    }

    private void arrayComma() {
        if (sb.length() > 1 && sb.charAt(sb.length() - 1) != '[') {
            sb.append(',');
        }
    }

    private void string(String s) {
        if (s == null) s = "";
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') sb.append("\\\"");
            else if (c == '\\') sb.append("\\\\");
            else if (c == '\n') sb.append("\\n");
            else if (c == '\r') sb.append("\\r");
            else if (c == '\t') sb.append("\\t");
            else if (c < 32) sb.append(' ');
            else sb.append(c);
        }
        sb.append('"');
    }
}
