package com.example.holiday.service

import com.example.holiday.config.GoogleCalendarConfig
import com.example.holiday.credentials.CredentialLoader
import com.example.holiday.cache.HolidayCache
import com.example.holiday.cache.HolidayCacheFactory
import com.example.holiday.cache.toCacheKey
import com.example.holiday.http.GoogleCalendarApi
import com.example.holiday.http.resolveHoliday
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Primary façade for consumers to query whether a given date is a holiday in a
 * specific Google Calendar. Provides both blocking and coroutine-friendly
 * variants sharing a common implementation.
 */
class HolidayService(
    private val config: GoogleCalendarConfig,
    private val api: GoogleCalendarApi = GoogleCalendarApi(
        resolvedCredentials = CredentialLoader.resolve(config.credentials)
    ),
    private val cache: HolidayCache = HolidayCacheFactory.create(config.cache)
) {

    /**
     * Blocking variant of [isHolidaySuspend]. Intended for callers that are not
     * using coroutines (e.g., plain JVM backends).
     */
    fun isHoliday(
        calendarId: String,
        date: LocalDate,
        timeZone: ZoneId = config.defaultTimezone,
        countryCode: String? = null,
        bypassCache: Boolean = false
    ): HolidayResult = runBlocking(Dispatchers.Default) {
        isHolidaySuspend(
            calendarId = calendarId,
            date = date,
            timeZone = timeZone,
            countryCode = countryCode,
            bypassCache = bypassCache
        )
    }

    /**
     * Suspended holiday query leveraging coroutines. Returns metadata and raw
     * source details when a holiday is present.
     */
    suspend fun isHolidaySuspend(
        calendarId: String,
        date: LocalDate,
        timeZone: ZoneId = config.defaultTimezone,
        countryCode: String? = null,
        bypassCache: Boolean = false
    ): HolidayResult {
        val query = HolidayQuery(
            calendarId = calendarId,
            date = date,
            timeZone = timeZone,
            countryCode = countryCode,
            bypassCache = bypassCache
        )

        val cacheKey = query.toCacheKey()
        if (!query.bypassCache) {
            cache.get(cacheKey)?.let { return it }
        }

        val result = executeQuery(query)
        cache.put(cacheKey, result)
        return result
    }

    private suspend fun executeQuery(query: HolidayQuery): HolidayResult = withContext(Dispatchers.IO) {
        val events = api.listEvents(query)
        events.resolveHoliday(query)
    }
}
