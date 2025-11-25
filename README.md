# 📅 Google Calendar Holidays Library

Reusable Kotlin/JVM library that queries Google Calendar public holiday calendars and returns enriched metadata for specific dates. It targets backend services and JVM applications that need to validate business days, show holiday information, or build scheduling logic without reimplementing Google Calendar integrations.

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9+-blue.svg)](https://kotlinlang.org)
[![JDK](https://img.shields.io/badge/JDK-17+-orange.svg)](https://openjdk.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## ✨ Features
- 🔍 **Query public Google Calendar holiday calendars** to determine whether a date is a holiday.
- ⚡ **Supports synchronous and coroutine (`suspend`) APIs** for easy integration in blocking and non-blocking code.
- 🔐 **Configurable credential loading** via API key or Google service account files.
- 💾 **Built-in caching** (in-memory or file-backed) with TTL and bypass options.
- 🔄 **Resilient HTTP client** with retry/backoff handling for transient failures.
- 🌍 **English-only holiday metadata** including name, description, country, and source event details.

## 📁 Project Layout
- `src/main/kotlin` – 📝 Library source code.
- `src/test/kotlin` – 🧪 Unit and integration-style tests.
- `docs/` – 📚 Additional documentation, including roadmap and release checklist.
- `examples/` – 💡 Placeholder for sample consumer projects (to be populated in later tasks).

## 🔨 Build & Test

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

## 📦 Consuming the Library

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

### ☕ Java Interop
- Public APIs use standard classes (`LocalDate`, `ZoneId`, POJOs) making it straightforward to call from Java.
- Use `new HolidayService(config)` and call `isHoliday(...)`; `isHolidaySuspend` can be used via Kotlin coroutines adapters if needed.
- Ensure the application runs on JDK 17 or newer.

## 💡 Usage Examples

### Basic Holiday Check

Check if a specific date is a holiday in Spain:

```kotlin
import com.example.holiday.config.googleCalendarConfig
import com.example.holiday.config.CredentialConfig
import com.example.holiday.service.HolidayService
import java.time.LocalDate

// Configure the service with API key
val config = googleCalendarConfig {
    credentials(CredentialConfig.Strategy.API_KEY) {
        apiKey(environmentVariable = "GOOGLE_API_KEY")
    }
}

val service = HolidayService(config)

// Check if Christmas Day 2024 is a holiday in Spain
val result = service.isHoliday(
    calendarId = "en.spain#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 12, 25)
)

if (result.isHoliday) {
    println("🎉 ${result.details?.name} - ${result.details?.description}")
} else {
    println("Not a holiday")
}
```

### Checking Multiple Countries

Compare holidays across different countries:

```kotlin
suspend fun checkHolidayAcrossCountries(date: LocalDate) {
    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(environmentVariable = "GOOGLE_API_KEY")
        }
    }
    
    val service = HolidayService(config)
    
    val countries = mapOf(
        "Spain" to "en.spain#holiday@group.v.calendar.google.com",
        "Germany" to "en.germany#holiday@group.v.calendar.google.com",
        "United States" to "en.usa#holiday@group.v.calendar.google.com",
        "United Kingdom" to "en.uk#holiday@group.v.calendar.google.com"
    )
    
    println("🌍 Checking if $date is a holiday:")
    countries.forEach { (country, calendarId) ->
        val result = service.isHolidaySuspend(
            calendarId = calendarId,
            date = date
        )
        
        val status = if (result.isHoliday) {
            "✅ ${result.details?.name}"
        } else {
            "❌ Not a holiday"
        }
        println("  $country: $status")
    }
}

// Usage
checkHolidayAcrossCountries(LocalDate.of(2024, 12, 25))
```

### Checking a Date Range

Find all holidays in a specific month:

```kotlin
import java.time.YearMonth

fun findHolidaysInMonth(yearMonth: YearMonth, calendarId: String) {
    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(environmentVariable = "GOOGLE_API_KEY")
        }
    }
    
    val service = HolidayService(config)
    val holidays = mutableListOf<String>()
    
    // Check each day in the month
    for (day in 1..yearMonth.lengthOfMonth()) {
        val date = yearMonth.atDay(day)
        val result = service.isHoliday(calendarId = calendarId, date = date)
        
        if (result.isHoliday) {
            holidays.add("${date}: ${result.details?.name}")
        }
    }
    
    println("📅 Holidays in $yearMonth:")
    holidays.forEach { println("  🎉 $it") }
}

// Find all holidays in December 2024 in Spain
findHolidaysInMonth(YearMonth.of(2024, 12), "en.spain#holiday@group.v.calendar.google.com")
```

### Business Day Validation

Check if a date is a working day (not a weekend or holiday):

```kotlin
import java.time.DayOfWeek

fun isBusinessDay(date: LocalDate, calendarId: String): Boolean {
    // Check if it's a weekend
    if (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
        return false
    }
    
    // Check if it's a holiday
    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(environmentVariable = "GOOGLE_API_KEY")
        }
    }
    
    val service = HolidayService(config)
    val result = service.isHoliday(calendarId = calendarId, date = date)
    
    return !result.isHoliday
}

// Usage
val testDate = LocalDate.of(2024, 12, 25)
if (isBusinessDay(testDate, "en.spain#holiday@group.v.calendar.google.com")) {
    println("✅ $testDate is a business day")
} else {
    println("❌ $testDate is NOT a business day")
}
```

### Error Handling Example

Proper error handling when checking holidays:

```kotlin
import kotlinx.coroutines.runBlocking

fun safeHolidayCheck(date: LocalDate, calendarId: String) {
    try {
        val config = googleCalendarConfig {
            credentials(CredentialConfig.Strategy.API_KEY) {
                apiKey(environmentVariable = "GOOGLE_API_KEY")
            }
            retry {
                maxAttempts = 3
                initialBackoff = Duration.ofSeconds(1)
            }
        }
        
        val service = HolidayService(config)
        val result = runBlocking {
            service.isHolidaySuspend(calendarId = calendarId, date = date)
        }
        
        when {
            result.isHoliday -> {
                println("🎉 Holiday: ${result.details?.name}")
                println("   Description: ${result.details?.description}")
            }
            else -> {
                println("📅 Regular day")
            }
        }
    } catch (e: IllegalArgumentException) {
        println("⚠️ Configuration error: ${e.message}")
    } catch (e: Exception) {
        println("❌ Error checking holiday: ${e.message}")
    }
}

// Usage
safeHolidayCheck(LocalDate.of(2024, 12, 25), "en.spain#holiday@group.v.calendar.google.com")
```

### Using with Custom Cache Configuration

Configure caching for better performance:

```kotlin
import com.example.holiday.config.CacheBackend
import java.time.Duration

val config = googleCalendarConfig {
    credentials(CredentialConfig.Strategy.API_KEY) {
        apiKey(environmentVariable = "GOOGLE_API_KEY")
    }
    cache {
        enabled = true
        backend = CacheBackend.IN_MEMORY
        ttl = Duration.ofHours(24)  // Cache for 24 hours
        maxEntries = 1000
    }
}

val service = HolidayService(config)

// First call - fetches from Google Calendar
val result1 = service.isHoliday(
    calendarId = "en.spain#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 12, 25)
)

// Second call - returns from cache (faster!)
val result2 = service.isHoliday(
    calendarId = "en.spain#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 12, 25)
)
```

### Java Integration Example

Using the library from Java code:

```java
import com.example.holiday.config.GoogleCalendarConfig;
import com.example.holiday.config.GoogleCalendarConfigFactory;
import com.example.holiday.service.HolidayService;
import com.example.holiday.service.HolidayResult;
import java.time.LocalDate;

public class HolidayChecker {
    public static void main(String[] args) {
        // Configure the service
        GoogleCalendarConfig config = GoogleCalendarConfigFactory.create(builder -> {
            builder.credentials(CredentialConfig.Strategy.API_KEY, credBuilder -> {
                credBuilder.apiKey("GOOGLE_API_KEY", null);
                return null;
            });
            return null;
        });
        
        HolidayService service = new HolidayService(config);
        
        // Check if Christmas is a holiday
        HolidayResult result = service.isHoliday(
            "en.spain#holiday@group.v.calendar.google.com",
            LocalDate.of(2024, 12, 25),
            null,
            null,
            false
        );
        
        if (result.isHoliday()) {
            System.out.println("🎉 Holiday: " + result.getDetails().getName());
        } else {
            System.out.println("Not a holiday");
        }
    }
}
```

## ⚙️ Configuration Reference

### 🔐 Credentials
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

### 💾 Cache Options (`CacheConfig`)
- `enabled`: toggle caching (default `true`).
- `backend`: `IN_MEMORY` (LRU) or `FILE` (requires `persistencePath`).
- `ttl`: `Duration` for cache entries (default 1 hour).
- `maxEntries`: maximum number of cached results.
- `persistencePath`: location for file-backed cache (must be writable when backend is `FILE`).

### 🔄 Retry Policy (`RetryConfig`)
- `maxAttempts`: number of tries for transient failures (default 3).
- `initialBackoff`, `maxBackoff`: tune exponential backoff window.
- `jitterFactor`: randomize delay to avoid thundering herd.
- Retryable status codes include 429, 500, 502, 503, 504 by default.

### 📞 Service Invocation (`HolidayService`)
- `timeZone`: defaults to configuration but can be overridden per call.
- `countryCode`: optional metadata for the response.
- `bypassCache`: set to `true` to force fresh data.

## ⚠️ Handling Common Errors
- **Missing credentials**: ensure `GOOGLE_API_KEY` or the service account path is set before running; the example app now checks and prints guidance instead of crashing.
- **Permission errors**: verify that the Google Calendar API is enabled and the service account has access to the target calendar.
- **Rate limits**: adjust retry/backoff settings or implement additional throttling.

## 🚀 Publication Readiness
Before releasing the library, review the publishing checklist in [`docs/release-checklist.md`](docs/release-checklist.md). It outlines the steps for configuring Maven publication, signing artifacts, and documenting release procedures.

## 📄 License
This project is distributed under the [MIT License](LICENSE).
