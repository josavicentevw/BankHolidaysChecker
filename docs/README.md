# Google Calendar Holidays Library (WIP)

This library targets JVM-based Kotlin projects and will expose:

- A primary API to check if a specific date is a holiday for a given Google public calendar.
- English-only holiday metadata (name, description, associated country) when a match is found.
- Both blocking and `suspend` entry points to integrate with existing codebases.
- Configurable credential loading (environment variables or service account files), caching, and transient error handling.

## Roadmap (from PRD)

1. Build configuration and credential loaders.
2. Implement the Google Calendar API client plus service façade.
3. Add caching layers, retries, and error categorisation.
4. Deliver documentation (including Spain and Germany calendar examples) and publishing setup.

Implementation is tracked in `tasks/tasks-0001-prd-google-calendar-holidays.md`.

## Configuration & Credentials

The library accepts configuration via the Kotlin DSL `googleCalendarConfig { ... }` or by supplying a property map to `GoogleCalendarConfigFactory.fromProperties(...)`. Key areas to define:

### Credential Strategies

- **API key** (simple server-side use cases). Supply the key inline or via the `GOOGLE_API_KEY` environment variable.
- **Service account** (server-to-server with delegated scopes). Provide an absolute or relative path to the JSON credentials file, or reference it via the `GOOGLE_APPLICATION_CREDENTIALS` environment variable.

Example DSL:

```kotlin
val config = googleCalendarConfig {
    credentials(CredentialConfig.Strategy.API_KEY) {
        apiKey(environmentVariable = "GOOGLE_API_KEY")
    }
    defaultTimezone = ZoneId.of("Europe/Madrid")
    cache {
        backend = CacheConfig.Backend.FILE
        persistencePath = Path.of("holiday-cache.db")
        ttl = Duration.ofMinutes(30)
    }
    retry {
        maxAttempts = 4
        initialBackoff = Duration.ofSeconds(2)
    }
}
```

Equivalent map-based configuration (e.g., loaded from HOCON, JSON, YAML):

```kotlin
val config = GoogleCalendarConfigFactory.fromProperties(
    mapOf(
        "credentials.strategy" to "SERVICE_ACCOUNT",
        "credentials.serviceAccount.credentialsFile" to "/secure/service-account.json",
        "cache.enabled" to true,
        "cache.backend" to "IN_MEMORY",
        "retry.maxAttempts" to 5
    )
)
```

### Additional Settings

- `defaultTimezone`: Defaults to UTC; override if most calls target a specific region.
- `requestTimeout`: Controls HTTP client timeout (default 10s).
- `cache.ttl`, `cache.maxEntries`, `cache.backend`: Tune cache freshness and footprint. File caches must specify `cache.persistencePath`.
- `retry` options: Configure backoff window and jitter to balance resilience and quota usage.

All configuration values are validated on creation, ensuring missing or incompatible fields are detected early at startup.

## Usage Examples

### Querying a Date with the Kotlin DSL

```kotlin
import com.example.holiday.config.CredentialConfig
import com.example.holiday.config.ApiKeyCredentials
import com.example.holiday.config.googleCalendarConfig
import com.example.holiday.service.HolidayService
import java.time.LocalDate

val config = googleCalendarConfig {
    credentials(CredentialConfig.Strategy.API_KEY) {
        apiKey(environmentVariable = "GOOGLE_API_KEY")
    }
}

val service = HolidayService(config)
val result = service.isHoliday(
    calendarId = "en.usa#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 7, 4)
)

if (result.isHoliday) {
    println("Holiday: ${result.holiday?.name}")
}
```

### Loading Configuration from Properties Map

```kotlin
import com.example.holiday.config.GoogleCalendarConfigFactory
import com.example.holiday.service.HolidayService
import java.time.LocalDate

val properties = mapOf(
    "credentials.strategy" to "SERVICE_ACCOUNT",
    "credentials.serviceAccount.credentialsFile" to "/secure/sa.json",
    "cache.enabled" to true,
    "cache.backend" to "FILE",
    "cache.persistencePath" to "./data/holiday-cache.json"
)

val config = GoogleCalendarConfigFactory.fromProperties(properties)
val service = HolidayService(config)

val result = service.isHolidaySuspend(
    calendarId = "en.spain#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 12, 25)
)
```

## Troubleshooting

- Ensure the Google Calendar API is enabled and credentials have the required scope (`calendar.readonly`).
- Service account calendars must be shared with the service account if they are private; public holiday calendars are globally accessible.
- If you hit rate limits or transient errors, adjust the retry policy in `GoogleCalendarConfig.retry` (max attempts, delays).
- For logging, wrap `HolidayService` calls with your preferred logging framework; the library surfaces exceptions with clear messages for API failures.

## Release Preparation

Refer to [`release-checklist.md`](release-checklist.md) for the full list of tasks required before publishing the library, including license verification, build checks, metadata configuration, and consumer validation steps.
