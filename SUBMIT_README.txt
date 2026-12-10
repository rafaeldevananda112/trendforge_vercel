TrendForge - AI Trend Copier
============================

HOW TO RUN
----------
1. Install a JDK (Java 16 or newer) - java and javac must be on PATH.
2. Extract this zip anywhere.
3. Double-click run.bat
   (or run it in a terminal from the extracted folder).
   It compiles the Java backend, starts the server at
   http://localhost:8080 and opens your browser automatically.
4. Press Ctrl+C in the console window to stop the app.

WHAT'S INSIDE
-------------
src/   - Java backend (all program logic, plain arrays, no Collections)
web/   - HTML/CSS/JavaScript frontend (GUI)
data/  - trends.txt (trend database) and projects.txt (saved projects);
         both are plain text files, reloaded every time the app starts
run.bat - compile + start script
README.md / FEATURES.txt - documentation

NOTE
----
The data/.txt files included here were generated during testing.
You can delete both files and the app will recreate trends.txt
automatically with its built-in seed data on the next start.
