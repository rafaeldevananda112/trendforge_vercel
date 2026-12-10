# TrendForge - AI Trend Copier

A hackathon web app (track: Creative Content & Media) that shows what is viral
on social media right now and helps the user copy the trend: the built-in AI
suggests ideas, full shot-by-shot video scripts, or quick rundowns.

## How to run

1. Double-click `run.bat` (requires a JDK installed and on PATH).
2. Your browser opens `http://localhost:8080` automatically.
3. Stop the app with Ctrl+C in the console window.

## How the frontend and backend are connected

The frontend (HTML/CSS/JavaScript in `web/`) runs in the browser and does
**no processing** of its own. Every click sends an HTTP request to the Java
backend using `fetch()`:

- the Java backend is a HTTP server (JDK built-in `com.sun.net.httpserver`)
  listening on port 8080, started from `src/trendforge/Main.java`
- it also serves the frontend files, so there is one single server
- all business logic - trend ranking, AI idea/script generation, saving and
  loading projects - happens in Java; the backend answers with JSON
- the frontend only renders that JSON into the page

Example: clicking a trend card calls `GET /api/trends/5`; the Java
`HttpRouter` finds the trend object, calls its overridden `describe()`
method (polymorphism), wraps the result in JSON and returns it; the
JavaScript then fills the detail screen.

## Hackathon rule compliance

| Rule | Where it is satisfied |
|---|---|
| Java backend only | all logic in `src/trendforge/`, zero external libraries |
| Frontend HTML/CSS/JS | `web/index.html`, `web/style.css`, `web/app.js` |
| GUI | the browser frontend, 5 screens |
| AI feature | `AIEngine.java` - generates ideas, scripts, rundowns |
| No Java Collections | plain arrays + `int count` counters everywhere; hand-written JSON writer/parser, insertion sort, LCG randomizer |
| Inheritance & polymorphism | `Trend` -> Dance/Meme/Place/AudioTrend and `ContentIdea` -> VideoIdea/ReelIdea |
| Custom exceptions | `TrendNotFoundException`, `InvalidUserIdeaException`, `InvalidCountryException`, `PersistenceException` |
| File I/O | `data/trends.txt` (auto-created seed database) and `data/projects.txt` (saved projects), reloaded at startup |

See `FEATURES.txt` for a feature-by-feature explanation.
