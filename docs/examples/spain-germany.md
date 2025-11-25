# 🌍 Examples: Spain & Germany Public Holiday Calendars

Google provides public holiday calendars per locale. Below are the calendar IDs commonly used for Spain and Germany in English (`en`) locale:

| Country | Calendar ID | Emoji |
|---------|-------------|-------|
| Spain   | `en.spain#holiday@group.v.calendar.google.com` | 🇪🇸 |
| Germany | `en.germany#holiday@group.v.calendar.google.com` | 🇩🇪 |

## 💡 Kotlin Usage Example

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

## 🌐 More Calendar IDs

Here are additional public holiday calendar IDs for other countries:

| Country | Calendar ID | Emoji |
|---------|-------------|-------|
| United States | `en.usa#holiday@group.v.calendar.google.com` | 🇺🇸 |
| United Kingdom | `en.uk#holiday@group.v.calendar.google.com` | 🇬🇧 |
| France | `en.french#holiday@group.v.calendar.google.com` | 🇫🇷 |
| Italy | `en.italian#holiday@group.v.calendar.google.com` | 🇮🇹 |
| Japan | `en.japanese#holiday@group.v.calendar.google.com` | 🇯🇵 |
| Canada | `en.canadian#holiday@group.v.calendar.google.com` | 🇨🇦 |
| Australia | `en.australian#holiday@group.v.calendar.google.com` | 🇦🇺 |
| Brazil | `en.brazilian#holiday@group.v.calendar.google.com` | 🇧🇷 |
| Mexico | `en.mexican#holiday@group.v.calendar.google.com` | 🇲🇽 |
| India | `en.indian#holiday@group.v.calendar.google.com` | 🇮🇳 |

## 🔍 Advanced Example: Compare Multiple Countries

```kotlin
suspend fun compareHolidayStatus() {
    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(environmentVariable = "GOOGLE_API_KEY")
        }
    }
    
    val service = HolidayService(config)
    val testDate = LocalDate.of(2024, 12, 25)
    
    val calendars = listOf(
        "🇪🇸 Spain" to "en.spain#holiday@group.v.calendar.google.com",
        "🇩🇪 Germany" to "en.germany#holiday@group.v.calendar.google.com",
        "🇺🇸 USA" to "en.usa#holiday@group.v.calendar.google.com"
    )
    
    println("Checking $testDate across countries:")
    calendars.forEach { (name, calendarId) ->
        val result = service.isHolidaySuspend(calendarId = calendarId, date = testDate)
        if (result.isHoliday) {
            println("$name: ✅ ${result.details?.name}")
        } else {
            println("$name: ❌ Not a holiday")
        }
    }
}
```
