# Google Calendar Holidays Library

Reusable Kotlin/JVM library that queries Google Calendar public holiday calendars and returns enriched metadata for specific dates. It targets backend services and JVM applications that need to validate business days, show holiday information, or build scheduling logic without reimplementing Google Calendar integrations.

## Features
- Query public Google Calendar holiday calendars to determine whether a date is a holiday.
- Supports synchronous and coroutine (`suspend`) APIs for easy integration in blocking and non-blocking code.
- Configurable credential loading via API key or Google service account files.
- Built-in caching (in-memory or file-backed) with TTL and bypass options.
- Resilient HTTP client with retry/backoff handling for transient failures.
- English-only holiday metadata including name, description, country, and source event details.

## Project Layout
- `src/main/kotlin` – Library source code.
- `src/test/kotlin` – Unit and integration-style tests.
- `docs/` – Additional documentation, including roadmap and release checklist.
- `examples/` – Placeholder for sample consumer projects (to be populated in later tasks).

## Build & Test

All commands use the Gradle wrapper—no local Gradle install required. Make sure you are running on JDK 17 or newer.

```bash
# Compile the library and produce artifacts
./gradlew build

# Run the full automated test suite
./gradlew test

# Build the example consumer project
./gradlew :examples:jvm:build

# Run the example application (API key and optional ISO date)
./gradlew :examples:jvm:run --args="YOUR_API_KEY 2024-12-25 en.spain#holiday@group.v.calendar.google.com"

By default, the example enables Ktor's logging plugin at `BODY` level, so you'll see the outbound request (URL + query parameters) and the raw JSON response from Google in the console output.
```

Gradle caches can be removed with `./gradlew clean` if you need a fresh build.

## Consuming the Library

Add the dependency to your Gradle project (replace the version when a release is published):

```kotlin
dependencies {
    implementation("com.example.holiday:google-calendar-holidays:0.1.0-SNAPSHOT")
}
```

For Maven:

```xml
<dependency>
  <groupId>com.example.holiday</groupId>
  <artifactId>google-calendar-holidays</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### Java Interop
- Public APIs use standard classes (`LocalDate`, `ZoneId`, POJOs) making it straightforward to call from Java.
- Use `new HolidayService(config)` and call `isHoliday(...)`; `isHolidaySuspend` can be used via Kotlin coroutines adapters if needed.
- Ensure the application runs on JDK 17 or newer.

## Configuration Reference

### Credentials
- **API key** (server-to-server without OAuth):
- Environment variable: `GOOGLE_API_KEY`
  ```bash
  export GOOGLE_API_KEY=your-key
  ```
- DSL/Properties: provide `ApiKeyCredentials(value = "your-key")` or leave `value` null and set `environmentVariable = "CUSTOM_ENV"`.
- Example app: you can pass the key, date, and calendar ID as command-line arguments (`--args="YOUR_KEY 2024-12-25 en.spain#holiday@group.v.calendar.google.com"`).
- **Service account** (OAuth 2.0):
  - Environment variable: `GOOGLE_APPLICATION_CREDENTIALS` pointing to the JSON file.
  - DSL/Properties: set `ServiceAccountCredentials(credentialsFile = Path.of("/secure/sa.json"))` or rely on the environment variable.
- If neither is provided, the library throws `IllegalArgumentException` explaining which variable is missing.

### Cache Options (`CacheConfig`)
- `enabled`: toggle caching (default `true`).
- `backend`: `IN_MEMORY` (LRU) or `FILE` (requires `persistencePath`).
- `ttl`: `Duration` for cache entries (default 1 hour).
- `maxEntries`: maximum number of cached results.
- `persistencePath`: location for file-backed cache (must be writable when backend is `FILE`).

### Retry Policy (`RetryConfig`)
- `maxAttempts`: number of tries for transient failures (default 3).
- `initialBackoff`, `maxBackoff`: tune exponential backoff window.
- `jitterFactor`: randomize delay to avoid thundering herd.
- Retryable status codes include 429, 500, 502, 503, 504 by default.

### Service Invocation (`HolidayService`)
- `timeZone`: defaults to configuration but can be overridden per call.
- `countryCode`: optional metadata for the response.
- `bypassCache`: set to `true` to force fresh data.

## Handling Common Errors
- **Missing credentials**: ensure `GOOGLE_API_KEY` or the service account path is set before running; the example app now checks and prints guidance instead of crashing.
- **Permission errors**: verify that the Google Calendar API is enabled and the service account has access to the target calendar.
- **Rate limits**: adjust retry/backoff settings or implement additional throttling.

## Publication Readiness
Before releasing the library, review the publishing checklist in [`docs/release-checklist.md`](docs/release-checklist.md). It outlines the steps for configuring Maven publication, signing artifacts, and documenting release procedures.

## License
This project is distributed under the [MIT License](LICENSE).
