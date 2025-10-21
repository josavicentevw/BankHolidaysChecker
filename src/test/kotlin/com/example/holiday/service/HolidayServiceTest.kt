package com.example.holiday.service

import com.example.holiday.cache.HolidayCache
import com.example.holiday.cache.InMemoryHolidayCache
import com.example.holiday.config.ApiKeyCredentials
import com.example.holiday.config.CacheConfig
import com.example.holiday.config.CredentialConfig
import com.example.holiday.config.GoogleCalendarConfig
import com.example.holiday.credentials.CredentialLoader
import com.example.holiday.http.GoogleCalendarApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class HolidayServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var httpClient: HttpClient
    private lateinit var api: GoogleCalendarApi
    private lateinit var service: HolidayService

    private val config = GoogleCalendarConfig(
        credentials = CredentialConfig(
            strategy = CredentialConfig.Strategy.API_KEY,
            apiKey = ApiKeyCredentials(value = "test-key")
        ),
        defaultTimezone = ZoneId.of("Europe/Madrid"),
        cache = CacheConfig(enabled = false)
    )

    @BeforeTest
    fun setUp() {
        server = MockWebServer().apply { start() }

        val jsonConfig = Json { ignoreUnknownKeys = true }
        httpClient = HttpClient(Java) {
            install(ContentNegotiation) {
                json(jsonConfig)
            }
        }

        val baseUrl = server.url("/calendar/v3").toString().removeSuffix("/")
        api = GoogleCalendarApi(
            resolvedCredentials = CredentialLoader.ResolvedCredentials.ApiKey("test-key"),
            httpClient = httpClient,
            baseUrl = baseUrl
        )

        service = HolidayService(config = config, api = api)
    }

    @AfterTest
    fun tearDown() {
        httpClient.close()
        server.shutdown()
    }

    @Test
    fun `isHolidaySuspend returns result with metadata`() = runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-1",
                          "summary": "Holiday",
                          "description": "Bank holiday",
                          "start": { "date": "2024-05-01" },
                          "end": { "date": "2024-05-02" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val result = service.isHolidaySuspend(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 5, 1),
            countryCode = "ES"
        )

        assertTrue(result.isHoliday)
        assertEquals("ES", result.holiday?.countryCode)
        assertEquals("Holiday", result.holiday?.name)
        val request = server.takeRequest()
        assertEquals("test-key", request.requestUrl?.queryParameter("key"))
    }

    @Test
    fun `blocking isHoliday uses default timezone`() {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [ ]
                    }
                    """.trimIndent()
                )
        )

        val result = service.isHoliday(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 5, 1)
        )

        assertFalse(result.isHoliday)
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals(config.defaultTimezone.id, url.queryParameter("timeZone"))
        assertEquals("2024-05-01T00:00:00+02:00", url.queryParameter("timeMin"))
        assertEquals("2024-05-02T00:00:00+02:00", url.queryParameter("timeMax"))
    }

    @Test
    fun `isHolidaySuspend handles pagination and finds event on later page`() = runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [],
                      "nextPageToken": "next-token"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-99",
                          "summary": "Observed holiday",
                          "start": { "date": "2024-06-01" },
                          "end": { "date": "2024-06-02" },
                          "status": "confirmed"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val result = service.isHolidaySuspend(
            calendarId = "en.usa#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 6, 1),
            countryCode = "US"
        )

        assertTrue(result.isHoliday)
        assertEquals("evt-99", result.source?.eventId)

        val firstRequest = server.takeRequest().requestUrl!!
        assertEquals(null, firstRequest.queryParameter("pageToken"))

        val secondRequest = server.takeRequest().requestUrl!!
        assertEquals("next-token", secondRequest.queryParameter("pageToken"))
    }

    @Test
    fun `isHolidaySuspend reuses cached result`() = runTest {
        val cachedService = createServiceWithCache()

        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-cache",
                          "summary": "Cached holiday",
                          "start": { "date": "2024-07-04" },
                          "end": { "date": "2024-07-05" },
                          "status": "confirmed"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val first = cachedService.isHolidaySuspend(
            calendarId = "en.usa#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 7, 4),
            countryCode = "US"
        )
        assertTrue(first.isHoliday)

        val firstRequest = server.takeRequest()
        assertEquals("test-key", firstRequest.requestUrl?.queryParameter("key"))

        val second = cachedService.isHolidaySuspend(
            calendarId = "en.usa#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 7, 4),
            countryCode = "US"
        )

        assertTrue(second.isHoliday)
        val cachedSecondRequest = server.takeRequest(150, TimeUnit.MILLISECONDS)
        assertNull(cachedSecondRequest)
    }

    @Test
    fun `isHolidaySuspend bypasses cache when requested`() = runTest {
        val cachedService = createServiceWithCache()

        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-original",
                          "summary": "Original",
                          "start": { "date": "2024-08-15" },
                          "end": { "date": "2024-08-16" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-refresh",
                          "summary": "Refreshed",
                          "start": { "date": "2024-08-15" },
                          "end": { "date": "2024-08-16" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val first = cachedService.isHolidaySuspend(
            calendarId = "en.usa#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 8, 15),
            countryCode = "US"
        )
        assertEquals("evt-original", first.source?.eventId)
        server.takeRequest()

        val refreshed = cachedService.isHolidaySuspend(
            calendarId = "en.usa#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 8, 15),
            countryCode = "US",
            bypassCache = true
        )

        assertEquals("evt-refresh", refreshed.source?.eventId)
        val secondRequest = server.takeRequest()
        assertEquals("test-key", secondRequest.requestUrl?.queryParameter("key"))
        assertEquals(2, server.requestCount)
    }

    private fun createServiceWithCache(): HolidayService {
        val cachedConfig = config.copy(cache = config.cache.copy(enabled = true))
        val cache: HolidayCache = InMemoryHolidayCache(Duration.ofHours(1), maxEntries = 50)
        return HolidayService(config = cachedConfig, api = api, cache = cache)
    }
}
