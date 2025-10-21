package com.example.holiday.http

import com.example.holiday.service.HolidayDetails
import com.example.holiday.service.HolidayQuery
import com.example.holiday.service.HolidayResult
import com.example.holiday.service.HolidaySource
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Minimal representation of a Google Calendar event used by the library.
 */
@Serializable
data class GoogleCalendarEvent(
    val id: String,
    val summary: String? = null,
    val description: String? = null,
    val start: EventDateTime,
    val end: EventDateTime,
    val status: String? = null,
    val transparency: String? = null,
    @SerialName("htmlLink") val htmlLink: String? = null,
    val location: String? = null
)

/**
 * Wrapper around the date/dateTime tuple supplied by Google Calendar.
 */
@Serializable
data class EventDateTime(
    val date: String? = null,
    @SerialName("dateTime") val dateTime: String? = null,
    @SerialName("timeZone") val timeZoneId: String? = null
) {
    fun toZonedDateTime(defaultZone: ZoneId): ZonedDateTime {
        val zone = timeZoneId?.let(ZoneId::of) ?: defaultZone
        return when {
            dateTime != null -> OffsetDateTime.parse(dateTime).atZoneSameInstant(zone)
            date != null -> LocalDate.parse(date).atStartOfDay(zone)
            else -> throw IllegalArgumentException("Event date/time is missing required fields.")
        }
    }

    fun isAllDay(): Boolean = date != null && dateTime == null
}

@Serializable
data class EventsResponse(
    val items: List<GoogleCalendarEvent> = emptyList(),
    val nextPageToken: String? = null
)

/**
 * Convert a collection of [GoogleCalendarEvent] objects into a [HolidayResult]
 * for the provided [query]. The first matching, non-transparent, non-cancelled
 * event covering the specified date is selected.
 */
internal fun Collection<GoogleCalendarEvent>.resolveHoliday(query: HolidayQuery): HolidayResult {
    val match = asSequence()
        .filter { it.isCandidate() }
        .filter { it.coversDate(query.date, query.timeZone) }
        .minByOrNull { it.start.toZonedDateTime(query.timeZone).toInstant() }

    return if (match != null) {
        val (details, source) = match.toHolidayPayload(query)
        HolidayResult(
            query = query,
            isHoliday = true,
            holiday = details,
            source = source
        )
    } else {
        HolidayResult(query = query, isHoliday = false)
    }
}

private fun GoogleCalendarEvent.isCandidate(): Boolean {
    val cancelled = status.equals("cancelled", ignoreCase = true)
    val transparent = transparency.equals("transparent", ignoreCase = true)
    return !cancelled && !transparent
}

private fun GoogleCalendarEvent.coversDate(date: LocalDate, zone: ZoneId): Boolean {
    val eventStart = start.toZonedDateTime(zone)
    val eventEndExclusive = end.toZonedDateTime(zone)

    val dayStart = date.atStartOfDay(zone)
    val dayEndExclusive = dayStart.plusDays(1)

    return eventStart < dayEndExclusive && eventEndExclusive > dayStart
}

private fun GoogleCalendarEvent.toHolidayPayload(query: HolidayQuery): Pair<HolidayDetails, HolidaySource> {
    val zone = query.timeZone
    val startZdt = start.toZonedDateTime(zone)
    val endZdt = computeInclusiveEnd(zone)

    val details = HolidayDetails(
        name = summary?.takeIf { it.isNotBlank() } ?: "Unnamed holiday",
        description = description?.takeIf { it.isNotBlank() },
        countryCode = query.countryCode,
        start = startZdt,
        end = endZdt
    )
    val source = HolidaySource(
        eventId = id,
        htmlLink = htmlLink,
        location = location
    )
    return details to source
}

private fun GoogleCalendarEvent.computeInclusiveEnd(zone: ZoneId): ZonedDateTime {
    val endZdt = end.toZonedDateTime(zone)
    return if (end.isAllDay()) {
        endZdt.minusNanos(1)
    } else {
        endZdt
    }
}
