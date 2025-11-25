package com.example.holiday.http

import com.example.holiday.credentials.CredentialLoader
import com.example.holiday.service.HolidayQuery
import com.google.auth.oauth2.GoogleCredentials
import com.google.auth.oauth2.ServiceAccountCredentials
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private const val DEFAULT_MAX_RESULTS = 50
private const val DEFAULT_BASE_URL = "https://www.googleapis.com/calendar/v3"
private val READONLY_SCOPE = listOf("https://www.googleapis.com/auth/calendar.readonly")
private val JSON_FORMAT = Json {
    ignoreUnknownKeys = true
}

/**
 * Google Calendar API client responsible for retrieving events from public calendars.
 * Supports both API key and service account authentication.
 */
class GoogleCalendarApi(
    resolvedCredentials: CredentialLoader.ResolvedCredentials,
    private val httpClient: HttpClient = defaultHttpClient(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val retryConfig: RetryPolicy = RetryPolicy()
) {

    private val credentialApplier: CredentialApplier = CredentialApplier.fromResolved(resolvedCredentials)

    /**
     * Retrieve all Google Calendar events overlapping the supplied [query] date.
     */
    suspend fun listEvents(query: HolidayQuery, maxResults: Int = DEFAULT_MAX_RESULTS): List<GoogleCalendarEvent> {
        require(maxResults in 1..2500) { "maxResults must be between 1 and 2500." }

        val startOfDay = query.date.atStartOfDay(query.timeZone)
        val endOfDay = startOfDay.plusDays(1)

        val events = mutableListOf<GoogleCalendarEvent>()
        var nextPageToken: String? = null
        do {
            val response = fetchPageWithRetry(
                calendarId = query.calendarId,
                start = startOfDay,
                end = endOfDay,
                maxResults = maxResults,
                pageToken = nextPageToken
            )
            events += response.items
            nextPageToken = response.nextPageToken
        } while (!nextPageToken.isNullOrBlank())

        return events
    }

    private suspend fun fetchPage(
        calendarId: String,
        start: ZonedDateTime,
        end: ZonedDateTime,
        maxResults: Int,
        pageToken: String?
    ): EventsResponse {
        val url = buildEventsUrl(calendarId)
        val response: HttpResponse = httpClient.get(url) {
            credentialApplier.apply(this)
            parameter("singleEvents", "true")
            parameter("showDeleted", "false")
            parameter("orderBy", "startTime")
            parameter("maxResults", maxResults)
            parameter("timeMin", DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(start))
            parameter("timeMax", DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(end))
            parameter("timeZone", start.zone.id)
            if (!pageToken.isNullOrBlank()) {
                parameter("pageToken", pageToken)
            }
        }

        if (!response.status.isSuccess()) {
            val body = response.bodyAsTextOrEmpty()
            throw ClientRequestException(response, body)
        }

        return response.body()
    }

    private suspend fun fetchPageWithRetry(
        calendarId: String,
        start: ZonedDateTime,
        end: ZonedDateTime,
        maxResults: Int,
        pageToken: String?
    ): EventsResponse {
        var attempt = 0
        var delayMillis = retryConfig.initialDelayMillis

        while (true) {
            try {
                return fetchPage(calendarId, start, end, maxResults, pageToken)
            } catch (ex: IOException) {
                if (++attempt >= retryConfig.maxAttempts) throw ex
            } catch (ex: ClientRequestException) {
                val status = ex.response.status.value
                if (!retryConfig.retryOnStatus(status) || ++attempt >= retryConfig.maxAttempts) throw ex
            }

            delay(delayMillis)
            delayMillis = (delayMillis * retryConfig.backoffFactor)
                .toLong()
                .coerceAtMost(retryConfig.maxDelayMillis)
        }
    }

    private fun buildEventsUrl(calendarId: String): Url {
        val normalizedBase = baseUrl.removeSuffix("/")
        val encodedCalendar = URLEncoder.encode(calendarId, StandardCharsets.UTF_8)
        return Url("$normalizedBase/calendars/$encodedCalendar/events")
    }

    private suspend fun HttpResponse.bodyAsTextOrEmpty(): String =
        runCatching { body<String>() }.getOrElse { "" }

    companion object {
        fun defaultHttpClient(): HttpClient = HttpClient(Java) {
            install(ContentNegotiation) {
                json(JSON_FORMAT)
            }
        }
    }
}

data class RetryPolicy(
    val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    val initialDelayMillis: Long = DEFAULT_INITIAL_DELAY_MILLIS,
    val maxDelayMillis: Long = DEFAULT_MAX_DELAY_MILLIS,
    val backoffFactor: Double = DEFAULT_BACKOFF_FACTOR,
    val retryStatusCodes: Set<Int> = DEFAULT_RETRY_STATUS_CODES
) {
    fun retryOnStatus(status: Int): Boolean = status in retryStatusCodes

    companion object {
        const val DEFAULT_MAX_ATTEMPTS: Int = 3
        const val DEFAULT_INITIAL_DELAY_MILLIS: Long = 200
        const val DEFAULT_MAX_DELAY_MILLIS: Long = 5_000
        const val DEFAULT_BACKOFF_FACTOR: Double = 2.0
        val DEFAULT_RETRY_STATUS_CODES: Set<Int> = setOf(429, 500, 502, 503, 504)
    }
}

private sealed interface CredentialApplier {
    suspend fun apply(builder: HttpRequestBuilder)

    companion object {
        fun fromResolved(resolved: CredentialLoader.ResolvedCredentials): CredentialApplier = when (resolved) {
            is CredentialLoader.ResolvedCredentials.ApiKey -> ApiKeyCredentialApplier(resolved.value)
            is CredentialLoader.ResolvedCredentials.ServiceAccount -> ServiceAccountCredentialApplier(
                resolved.credentialsPath
            )
        }
    }
}

private class ApiKeyCredentialApplier(private val apiKey: String) : CredentialApplier {
    override suspend fun apply(builder: HttpRequestBuilder) {
        builder.url.parameters.append("key", apiKey)
    }
}

private class ServiceAccountCredentialApplier(path: Path) : CredentialApplier {
    private val credentials: GoogleCredentials
    private val mutex = Mutex()

    init {
        credentials = Files.newInputStream(path).use { input ->
            ServiceAccountCredentials.fromStream(input).createScoped(READONLY_SCOPE)
        }
    }

    override suspend fun apply(builder: HttpRequestBuilder) {
        val token = checkNotNull(
            mutex.withLock {
                withContext(Dispatchers.IO) {
                    credentials.refreshIfExpired()
                    credentials.accessToken?.tokenValue
                }
            }
        ) { "Service account credentials did not provide an access token." }

        builder.headers.append(HttpHeaders.Authorization, "Bearer $token")
    }
}
