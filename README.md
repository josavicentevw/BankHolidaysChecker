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

## Building & Testing
```bash
./gradlew test        # Run the full test suite
./gradlew build       # Compile classes and package the library
```

Gradle wrapper is included, so no local Gradle installation is required. The project targets JVM 17 via `jvmToolchain`.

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

## Publication Readiness
Before releasing the library, review the publishing checklist in [`docs/release-checklist.md`](docs/release-checklist.md). It outlines the steps for configuring Maven publication, signing artifacts, and documenting release procedures.

## License
This project is distributed under the [MIT License](LICENSE).
