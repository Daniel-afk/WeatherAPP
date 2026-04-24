# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with this repository.

## Build & Run

This is a Maven project targeting Java 17. The source file sits at the repository root (not under `src/main/java`).

```bash
# Compile (downloads dependencies on first run)
mvn compile

# Build a runnable JAR
mvn package

# Run the app (after compiling)
java -cp target/classes:$(mvn -q dependency:build-classpath -Dmdep.outputFile=/dev/stdout) WeatherApp

# Run directly via Maven exec plugin (add plugin to pom.xml if needed)
mvn exec:java -Dexec.mainClass="WeatherApp"
```

There are no tests in this project. Pre-compiled `.class` files are committed to the repo root alongside the source.

## Architecture

The entire application is a single file: `WeatherApp.java`.

- `WeatherApp extends JFrame` — builds the Swing UI (input panel at top, scrollable text area in center) and wires up the button listener.
- `WeatherApp.SearchButtonListener implements ActionListener` — inner class that fires on button click: encodes the location, calls the OpenWeatherMap `/data/2.5/weather` endpoint synchronously using OkHttp, parses the JSON response with Jackson, and writes formatted results to the `JTextArea`.

**Important architectural constraint**: the HTTP call runs on the Swing Event Dispatch Thread, which blocks the UI during the request. Any significant change to the networking code should move that work to a background thread (e.g., `SwingWorker`).

**API key**: hardcoded as a `static final` field in `WeatherApp`. The key is already public in the repository. If replacing it, consider reading from an environment variable or config file instead.

**Dependencies** (managed by Maven):
- `okhttp3:okhttp:4.9.1` — HTTP client
- `jackson-databind:2.13.0` + `jackson-core:2.12.5` — JSON parsing

## GitHub Integration

A GitHub Actions workflow (`.github/workflows/claude.yml`) runs Claude Code in response to `@claude` mentions in issues, PR review comments, and PR reviews. It has `contents: write` and `pull-requests: write` permissions.
