package com.example.holiday.cache

import com.example.holiday.service.HolidayQuery
import com.example.holiday.service.HolidayResult
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Key for cache entries based on calendar, date, and timezone context.
 */
data class HolidayCacheKey(
    val calendarId: String,
    val date: LocalDate,
    val timeZone: ZoneId,
    val countryCode: String?
)

/**
 * Cache entry containing the evaluated [HolidayResult] and its expiration time.
 */
data class HolidayCacheEntry(
    val result: HolidayResult,
    val expiresAt: Instant
)

/**
 * Abstraction for caching holiday lookups. Implementations must be coroutine-safe.
 */
interface HolidayCache {
    suspend fun get(key: HolidayCacheKey): HolidayResult?
    suspend fun put(key: HolidayCacheKey, value: HolidayResult)
    suspend fun invalidate(key: HolidayCacheKey)
    suspend fun clear()
}

/**
 * Convert a [HolidayQuery] into a [HolidayCacheKey].
 */
fun HolidayQuery.toCacheKey(): HolidayCacheKey =
    HolidayCacheKey(
        calendarId = calendarId,
        date = date,
        timeZone = timeZone,
        countryCode = countryCode
    )

internal fun HolidayCacheEntry.isExpired(clock: Clock): Boolean = expiresAt.isBefore(clock.instant())
