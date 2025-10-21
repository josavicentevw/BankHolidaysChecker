# Examples: Spain & Germany Public Holiday Calendars

Google provides public holiday calendars per locale. Below are the calendar IDs commonly used for Spain and Germany in English (`en`) locale:

| Country | Calendar ID |
|---------|-------------|
| Spain   | `en.spain#holiday@group.v.calendar.google.com` |
| Germany | `en.germany#holiday@group.v.calendar.google.com` |

## Kotlin Usage Example

```kotlin
val config = googleCalendarConfig {
    credentials(CredentialConfig.Strategy.API_KEY) {
        apiKey(environmentVariable = "GOOGLE_API_KEY")
    }
}

val service = HolidayService(config)

val madridHoliday = service.isHoliday(
    calendarId = "en.spain#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 5, 1)
)

val berlinHoliday = service.isHolidaySuspend(
    calendarId = "en.germany#holiday@group.v.calendar.google.com",
    date = LocalDate.of(2024, 10, 3)
)
```

These calendars return metadata in English. To use other languages, adjust the locale prefix (e.g., `es.spain#...`).
