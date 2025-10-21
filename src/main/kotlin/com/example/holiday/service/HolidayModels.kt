package com.example.holiday.service

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Represents the input required to query whether a specific date is a holiday
 * for a given Google Calendar. The `countryCode` reflects the country the
 * calendar is associated with (ISO 3166-1 alpha-2 recommended).
 */
data class HolidayQuery(
    val calendarId: String,
    val date: LocalDate,
    val timeZone: ZoneId,
    val countryCode: String? = null,
    val bypassCache: Boolean = false
)

/**
 * Result of evaluating a [HolidayQuery]. If the date is a holiday, [holiday]
 * contains enriched metadata and [source] captures the originating calendar
 * event.
 */
data class HolidayResult(
    val query: HolidayQuery,
    val isHoliday: Boolean,
    val holiday: HolidayDetails? = null,
    val source: HolidaySource? = null
)

/**
 * Enriched holiday metadata presented to consumers of the library.
 */
data class HolidayDetails(
    val name: String,
    val description: String?,
    val countryCode: String?,
    val start: ZonedDateTime,
    val end: ZonedDateTime
)

/**
 * Raw event information useful for auditing or linking back to Google Calendar.
 */
data class HolidaySource(
    val eventId: String,
    val htmlLink: String?,
    val location: String?
)
