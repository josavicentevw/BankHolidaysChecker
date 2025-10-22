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
import okhttp3.HttpUrl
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
        server.enqueueJsonResponse(firstPageResponse)
        server.enqueueJsonResponse(secondPageResponse)

        val query = HolidayQuery(
            calendarId = "en.spain#holiday@group.v.calendar.google.com",
            date = LocalDate.of(2024, 5, 1),
            timeZone = ZoneId.of("Europe/Madrid")
        )

        val events = api.listEvents(query, maxResults = 25)
        assertEquals(2, events.size)
        assertEquals("evt-1", events[0].id)
        assertEquals("evt-2", events[1].id)

        val firstUrl = server.takeRequest().requestUrl!!
        assertInitialRequest(firstUrl, query, 25)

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

    private fun assertInitialRequest(url: HttpUrl, query: HolidayQuery, maxResults: Int) {
        assertEquals(
            "/calendar/v3/calendars/en.spain%23holiday%40group.v.calendar.google.com/events",
            url.encodedPath
        )
        assertEquals("test-key", url.queryParameter("key"))
        assertEquals("true", url.queryParameter("singleEvents"))
        assertEquals("false", url.queryParameter("showDeleted"))
        assertEquals("startTime", url.queryParameter("orderBy"))
        assertEquals(maxResults.toString(), url.queryParameter("maxResults"))
        assertEquals(query.timeZone.id, url.queryParameter("timeZone"))

        val expectedTimeMin = query.date.atStartOfDay(query.timeZone).toOffsetDateTime().toString()
        val expectedTimeMax = query.date.plusDays(1).atStartOfDay(query.timeZone).toOffsetDateTime().toString()
        assertEquals(expectedTimeMin, url.queryParameter("timeMin"))
        assertEquals(expectedTimeMax, url.queryParameter("timeMax"))
    }

    private fun MockWebServer.enqueueJsonResponse(body: String) {
        enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(body)
        )
    }

    private companion object {
        val firstPageResponse = """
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

        val secondPageResponse = """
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
    }
}
