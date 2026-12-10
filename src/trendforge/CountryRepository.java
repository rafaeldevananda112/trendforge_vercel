package trendforge;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * User-defined countries for the trend feed filter bar.
 * Plain String array + int counter (no collections). "Global" is always
 * present, cannot be removed, and is always listed first.
 * Persisted to data/countries.txt and reloaded at startup.
 */
public class CountryRepository {
    public static final String GLOBAL = "Global";
    private static final int MAX_COUNTRIES = 100;
    private String[] countries = new String[MAX_COUNTRIES];
    private int count = 0;
    private final File file;

    public CountryRepository(File file) throws PersistenceException {
        this.file = file;
        // Global is always available and always first; addInternal cannot
        // fail for it (empty list), so the check is safe.
        try {
            addInternal(GLOBAL);
        } catch (InvalidCountryException impossible) { }
        load();
    }

    public int getCount() { return count; }

    public String get(int index) { return countries[index]; }

    public boolean contains(String country) {
        for (int i = 0; i < count; i++) {
            if (countries[i].equalsIgnoreCase(country)) return true;
        }
        return false;
    }

    /**
     * Adds a country. Validates: non-empty, not "Global", not a duplicate,
     * at most 40 characters. Throws InvalidCountryException on failure.
     */
    public void add(String country) throws InvalidCountryException, PersistenceException {
        String cleaned = country == null ? "" : country.trim();
        if (cleaned.length() == 0) {
            throw new InvalidCountryException("Country name cannot be empty.");
        }
        if (cleaned.length() > 40) {
            throw new InvalidCountryException("Country name is too long (max 40 characters).");
        }
        if (cleaned.equalsIgnoreCase(GLOBAL)) {
            throw new InvalidCountryException("\"Global\" is always available - no need to add it.");
        }
        if (contains(cleaned)) {
            throw new InvalidCountryException("\"" + cleaned + "\" is already in the filter bar.");
        }
        if (count >= MAX_COUNTRIES) {
            throw new InvalidCountryException("Country list is full (max " + MAX_COUNTRIES + ").");
        }
        // insert alphabetically after Global (index >= 1)
        int pos = count;
        for (int i = 1; i < count; i++) {
            if (cleaned.compareToIgnoreCase(countries[i]) < 0) { pos = i; break; }
        }
        for (int i = count; i > pos; i--) countries[i] = countries[i - 1];
        countries[pos] = cleaned;
        count++;
        save();
    }

    /**
     * Removes a country. "Global" can never be removed. Returns without
     * error when the name does not exist (idempotent delete).
     */
    public void remove(String country) throws InvalidCountryException, PersistenceException {
        String cleaned = country == null ? "" : country.trim();
        if (cleaned.equalsIgnoreCase(GLOBAL)) {
            throw new InvalidCountryException("\"Global\" is the default filter and cannot be removed.");
        }
        int found = -1;
        for (int i = 0; i < count; i++) {
            if (countries[i].equalsIgnoreCase(cleaned)) { found = i; break; }
        }
        if (found < 0) return; // not in the list - nothing to do
        for (int i = found; i < count - 1; i++) countries[i] = countries[i + 1];
        count--;
        save();
    }

    /** Distinct list as a plain array copy, Global first, rest alphabetical. */
    public String[] all() {
        String[] out = new String[count];
        for (int i = 0; i < count; i++) out[i] = countries[i];
        return out;
    }

    private void load() throws PersistenceException {
        if (!file.exists()) return; // only Global - fine
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(file));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                try {
                    // reuse the add validation but without saving each time
                    addInternal(line);
                } catch (InvalidCountryException ignored) {
                    // duplicate/corrupt line - skip it
                }
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not read countries file: " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
    }

    private void addInternal(String country) throws InvalidCountryException {
        if (contains(country)) {
            throw new InvalidCountryException("duplicate");
        }
        if (count >= MAX_COUNTRIES) {
            throw new InvalidCountryException("full");
        }
        int pos = count;
        for (int i = 1; i < count; i++) {
            if (country.compareToIgnoreCase(countries[i]) < 0) { pos = i; break; }
        }
        for (int i = count; i > pos; i--) countries[i] = countries[i - 1];
        countries[pos] = country;
        count++;
    }

    public void save() throws PersistenceException {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(file));
            bw.write("# TrendForge country list. One country name per line. \"Global\" is implicit and always first.");
            bw.newLine();
            for (int i = 0; i < count; i++) {
                if (countries[i].equals(GLOBAL)) continue; // Global is implicit
                bw.write(countries[i]);
                bw.newLine();
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not write countries file: " + e.getMessage());
        } finally {
            closeQuietly(bw);
        }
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
