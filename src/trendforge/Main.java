package trendforge;

import java.io.File;

/**
 * Entry point. Loads data files, starts the HTTP server.
 */
public class Main {
    public static void main(String[] args) {
        try {
            File dataDir = new File("data");
            if (!dataDir.exists()) dataDir.mkdirs();
            File webDir = new File("web");
            if (!webDir.exists()) {
                System.out.println("WARNING: web/ folder not found next to the app. "
                        + "Run from the project root (run.bat does this).");
            }

            TrendRepository trendRepo = new TrendRepository(new File(dataDir, "trends.txt"));
            CountryRepository countryRepo = new CountryRepository(new File(dataDir, "countries.txt"));
            ProjectRepository projectRepo = new ProjectRepository(new File(dataDir, "projects.txt"));
            System.out.println("Loaded " + trendRepo.getCount() + " trends, "
                    + projectRepo.getCount() + " saved projects.");

            int port = 8080;
            if (args.length > 0) {
            }
            new HttpRouter(trendRepo, countryRepo, projectRepo, webDir).start(port);
        } catch (PersistenceException e) {
            System.out.println("Could not load or create data files: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Failed to start server: " + e.getMessage());
        }
    }
}
