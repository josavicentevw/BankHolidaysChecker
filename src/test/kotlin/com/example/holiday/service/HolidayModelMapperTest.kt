package com.example.holiday.service

import com.example.holiday.http.EventDateTime
import com.example.holiday.http.GoogleCalendarEvent
import com.example.holiday.http.resolveHoliday
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HolidayModelMapperTest {

    private val zone = ZoneId.of("Europe/Madrid")

    @Test
    fun `all-day event is recognised as holiday`() {
        val events = listOf(
            GoogleCalendarEvent(
                id = "evt-1",
                summary = "Christmas Day",
                description = "National holiday",
                start = EventDateTime(date = "2024-12-25"),
                end = EventDateTime(date = "2024-12-26"),
                status = "confirmed"
            )
        )

        val query = HolidayQuery(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 12, 25),
            timeZone = zone,
            countryCode = "ES"
        )

        val result = events.resolveHoliday(query)

        assertTrue(result.isHoliday)
        val details = result.holiday
        assertNotNull(details)
        assertEquals("Christmas Day", details.name)
        assertEquals("ES", details.countryCode)
        assertEquals(LocalDate.of(2024, 12, 25), details.start.toLocalDate())
        assertEquals(LocalDate.of(2024, 12, 25), details.end.toLocalDate())
        assertEquals("evt-1", result.source?.eventId)
    }

    @Test
    fun `transparent event is still considered a holiday`() {
        val events = listOf(
            GoogleCalendarEvent(
                id = "evt-2",
                summary = "Company reminder",
                start = EventDateTime(date = "2024-05-01"),
                end = EventDateTime(date = "2024-05-02"),
                transparency = "transparent"
            )
        )

        val query = HolidayQuery(
            calendarId = "calendar",
            date = LocalDate.of(2024, 5, 1),
            timeZone = zone,
            countryCode = "ES"
        )

        val result = events.resolveHoliday(query)
        assertTrue(result.isHoliday)
        assertEquals("Company reminder", result.holiday?.name)
        assertEquals("evt-2", result.source?.eventId)
    }

    @Test
    fun `spanning event covers multiple days`() {
        val events = listOf(
            GoogleCalendarEvent(
                id = "evt-3",
                summary = "Long festivity",
                start = EventDateTime(
                    dateTime = OffsetDateTime.of(2024, 3, 15, 18, 0, 0, 0, ZoneOffset.UTC).toString()
                ),
                end = EventDateTime(
                    dateTime = OffsetDateTime.of(2024, 3, 16, 6, 0, 0, 0, ZoneOffset.UTC).toString()
                )
            )
        )

        val query = HolidayQuery(
            calendarId = "calendar",
            date = LocalDate.of(2024, 3, 16),
            timeZone = zone
        )

        val result = events.resolveHoliday(query)
        assertTrue(result.isHoliday)
        assertNotNull(result.holiday)
        assertEquals(LocalDate.of(2024, 3, 16), result.holiday?.end?.toLocalDate())
    }

    @Test
    fun `cancelled event is ignored`() {
        val events = listOf(
            GoogleCalendarEvent(
                id = "evt-cancelled",
                summary = "Cancelled holiday",
                start = EventDateTime(date = "2024-01-01"),
                end = EventDateTime(date = "2024-01-02"),
                status = "cancelled"
            )
        )

        val query = HolidayQuery(
            calendarId = "calendar",
            date = LocalDate.of(2024, 1, 1),
            timeZone = zone
        )

        val result = events.resolveHoliday(query)
        assertFalse(result.isHoliday)
        assertEquals(null, result.holiday)
    }
}
