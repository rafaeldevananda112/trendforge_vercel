package trendforge;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Stores saved projects in a plain array + int counter (no collections).
 * Persists every save() call to data/projects.txt and reloads on startup.
 */
public class ProjectRepository {
    private static final int MAX_PROJECTS = 500;
    private SavedProject[] projects = new SavedProject[MAX_PROJECTS];
    private int count = 0;
    private final File file;

    public ProjectRepository(File file) throws PersistenceException {
        this.file = file;
        load();
    }

    public int getCount() { return count; }

    public SavedProject get(int index) { return projects[index]; }

    public SavedProject findById(int id) {
        for (int i = 0; i < count; i++) {
            if (projects[i].getId() == id) return projects[i];
        }
        return null;
    }

    public SavedProject add(int trendId, String trendName, String ideaTitle, String scriptText) {
        int nextId = 1;
        for (int i = 0; i < count; i++) {
            if (projects[i].getId() >= nextId) nextId = projects[i].getId() + 1;
        }
        SavedProject p = new SavedProject(nextId, trendId, trendName, ideaTitle, scriptText,
                System.currentTimeMillis());
        if (count < MAX_PROJECTS) projects[count++] = p;
        return p;
    }

    /** @return true when deleted, false when the id did not exist. */
    public boolean delete(int id) {
        int found = -1;
        for (int i = 0; i < count; i++) {
            if (projects[i].getId() == id) { found = i; break; }
        }
        if (found < 0) return false;
        for (int i = found; i < count - 1; i++) projects[i] = projects[i + 1];
        count--;
        return true;
    }

    private void load() throws PersistenceException {
        if (!file.exists()) return; // no saved projects yet - fine
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(file));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                try {
                    SavedProject p = SavedProject.fromFileLine(line);
                    if (count < MAX_PROJECTS) projects[count++] = p;
                } catch (RuntimeException e) {
                    // skip corrupt line, keep loading the rest
                }
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not read projects file: " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
    }

    public void save() throws PersistenceException {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(file));
            bw.write("# TrendForge saved projects. One project per line, pipe-delimited.");
            bw.newLine();
            for (int i = 0; i < count; i++) {
                bw.write(projects[i].toFileLine());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not write projects file: " + e.getMessage());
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
