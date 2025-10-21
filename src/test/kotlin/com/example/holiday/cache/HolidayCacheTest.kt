package com.example.holiday.cache

import com.example.holiday.service.HolidayDetails
import com.example.holiday.service.HolidayQuery
import com.example.holiday.service.HolidayResult
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteIfExists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HolidayCacheTest {

    private val zone = ZoneId.of("Europe/Madrid")

    @Test
    fun `in-memory cache returns stored result within ttl`() = runTest {
        val clock = MutableClock()
        val cache = InMemoryHolidayCache(Duration.ofMinutes(30), maxEntries = 10, clock = clock)
        val key = sampleQuery().toCacheKey()
        val result = sampleResult()

        cache.put(key, result)
        val cached = cache.get(key)
        assertEquals(result, cached)

        clock.advance(Duration.ofMinutes(31))
        assertNull(cache.get(key))
    }

    @Test
    fun `in-memory cache evicts eldest entry when exceeding max size`() = runTest {
        val clock = MutableClock()
        val cache = InMemoryHolidayCache(Duration.ofHours(1), maxEntries = 2, clock = clock)
        val key1 = sampleQuery(calendarId = "cal1").toCacheKey()
        val key2 = sampleQuery(calendarId = "cal2").toCacheKey()
        val key3 = sampleQuery(calendarId = "cal3").toCacheKey()

        cache.put(key1, sampleResult(id = "evt1"))
        cache.put(key2, sampleResult(id = "evt2"))
        cache.put(key3, sampleResult(id = "evt3"))

        assertNull(cache.get(key1))
        assertNotNull(cache.get(key2))
        assertNotNull(cache.get(key3))
    }

    @Test
    fun `file cache persists entries between instances`() = runTest {
        val clock = MutableClock()
        val tempDir = createTempDirectory()
        val filePath = tempDir.resolve("cache.json")

        val cache = FileHolidayCache(
            filePath = filePath,
            ttl = Duration.ofHours(1),
            maxEntries = 10,
            clock = clock
        )

        val key = sampleQuery(calendarId = "en.spain#holiday@group.v.calendar.google.com").toCacheKey()
        val result = sampleResult(id = "evt42")
        cache.put(key, result)

        val reloaded = FileHolidayCache(
            filePath = filePath,
            ttl = Duration.ofHours(1),
            maxEntries = 10,
            clock = clock
        )
        val cached = reloaded.get(key)
        assertEquals(result, cached)

        clock.advance(Duration.ofHours(2))
        assertNull(reloaded.get(key))

        Files.deleteIfExists(filePath)
        tempDir.deleteIfExists()
    }

    private fun sampleQuery(calendarId: String = "en.usa#holiday@group.v.calendar.google.com") =
        HolidayQuery(
            calendarId = calendarId,
            date = LocalDate.of(2024, 1, 1),
            timeZone = zone,
            countryCode = "US"
        )

    private fun sampleResult(id: String = "evt-1"): HolidayResult {
        val query = sampleQuery()
        val details = HolidayDetails(
            name = "Sample-$id",
            description = "Desc",
            countryCode = query.countryCode,
            start = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, zone),
            end = ZonedDateTime.of(2024, 1, 1, 23, 59, 59, 0, zone)
        )
        return HolidayResult(
            query = query,
            isHoliday = true,
            holiday = details,
            source = null
        )
    }

    private class MutableClock(
        initialInstant: Instant = Instant.parse("2024-01-01T00:00:00Z"),
        private val zone: ZoneId = ZoneId.of("UTC")
    ) : Clock() {
        private var currentInstant: Instant = initialInstant

        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)

        override fun instant(): Instant = currentInstant

        fun advance(duration: Duration) {
            currentInstant = currentInstant.plus(duration)
        }
    }
}
