package com.example.holiday.http

import com.example.holiday.credentials.CredentialLoader
import com.example.holiday.service.HolidayQuery
import io.ktor.client.HttpClient
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GoogleCalendarApiTest {

    private lateinit var server: MockWebServer
    private lateinit var httpClient: HttpClient
    private lateinit var api: GoogleCalendarApi

    @BeforeTest
    fun setup() {
        server = MockWebServer()
        server.start()

        val jsonConfig = Json {
            ignoreUnknownKeys = true
        }

        httpClient = HttpClient(Java) {
            install(ContentNegotiation) {
                json(jsonConfig)
            }
        }

        val credentials = CredentialLoader.ResolvedCredentials.ApiKey("test-key")
        val baseUrl = server.url("/calendar/v3").toString().removeSuffix("/")
        api = GoogleCalendarApi(
            resolvedCredentials = credentials,
            httpClient = httpClient,
            baseUrl = baseUrl,
            retryConfig = RetryPolicy(maxAttempts = 3, initialDelayMillis = 10, maxDelayMillis = 50)
        )
    }

    @AfterTest
    fun tearDown() {
        httpClient.close()
        server.shutdown()
    }

    @Test
    fun `listEvents attaches api key and parses results`() = runTest {
        val firstPage = """
            {
              "items": [
                {
                  "id": "evt-1",
                  "summary": "Holiday A",
                  "start": { "date": "2024-05-01" },
                  "end": { "date": "2024-05-02" },
                  "status": "confirmed"
                }
              ],
              "nextPageToken": "token-123"
            }
        """.trimIndent()

        val secondPage = """
            {
              "items": [
                {
                  "id": "evt-2",
                  "summary": "Holiday B",
                  "start": { "dateTime": "2024-05-02T08:00:00Z" },
                  "end": { "dateTime": "2024-05-02T10:00:00Z" }
                }
              ]
            }
        """.trimIndent()

        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(firstPage)
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(secondPage)
        )

        val query = HolidayQuery(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 5, 1),
            timeZone = ZoneId.of("Europe/Madrid")
        )

        val events = api.listEvents(query, maxResults = 25)
        assertEquals(2, events.size)
        assertEquals("evt-1", events[0].id)
        assertEquals("evt-2", events[1].id)

        val firstRequest = server.takeRequest()
        val firstUrl = firstRequest.requestUrl!!
        assertEquals(
            "/calendar/v3/calendars/en.spain%23holiday%40group.v.calendar.google.com/events",
            firstUrl.encodedPath
        )
        assertEquals("test-key", firstUrl.queryParameter("key"))
        assertEquals("true", firstUrl.queryParameter("singleEvents"))
        assertEquals("false", firstUrl.queryParameter("showDeleted"))
        assertEquals("startTime", firstUrl.queryParameter("orderBy"))
        assertEquals("25", firstUrl.queryParameter("maxResults"))
        assertEquals("Europe/Madrid", firstUrl.queryParameter("timeZone"))

        val expectedTimeMin = "2024-05-01T00:00:00+02:00"
        val expectedTimeMax = "2024-05-02T00:00:00+02:00"
        assertEquals(expectedTimeMin, firstUrl.queryParameter("timeMin"))
        assertEquals(expectedTimeMax, firstUrl.queryParameter("timeMax"))

        val secondRequest = server.takeRequest()
        val secondUrl = secondRequest.requestUrl!!
        assertEquals("token-123", secondUrl.queryParameter("pageToken"))
    }

    @Test
    fun `listEvents retries on transient errors`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "evt-1",
                          "summary": "Recovered",
                          "start": { "date": "2024-09-01" },
                          "end": { "date": "2024-09-02" }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val query = HolidayQuery(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 9, 1),
            timeZone = ZoneId.of("Europe/Madrid")
        )

        val events = api.listEvents(query)
        assertEquals(1, events.size)
        assertEquals("evt-1", events.first().id)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `listEvents gives up after max attempts`() = runTest {
        repeat(3) {
            server.enqueue(MockResponse().setResponseCode(502))
        }

        val query = HolidayQuery(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 9, 1),
            timeZone = ZoneId.of("Europe/Madrid")
        )

        assertFailsWith<ClientRequestException> {
            api.listEvents(query)
        }
        assertEquals(3, server.requestCount)
    }
}
