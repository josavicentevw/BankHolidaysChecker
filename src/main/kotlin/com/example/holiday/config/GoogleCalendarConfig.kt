package com.example.holiday.config

import java.nio.file.Path
import java.time.Duration
import java.time.ZoneId

/**
 * Root configuration structure for the Google Calendar holiday library.
 * Combines credential options, caching policies, retry behaviour, and defaults
 * such as timeouts and timezone.
 */
data class GoogleCalendarConfig(
    val credentials: CredentialConfig,
    val defaultTimezone: ZoneId = DEFAULT_TIMEZONE,
    val requestTimeout: Duration = DEFAULT_REQUEST_TIMEOUT,
    val cache: CacheConfig = CacheConfig(),
    val retry: RetryConfig = RetryConfig()
) {
    companion object {
        val DEFAULT_TIMEZONE: ZoneId = ZoneId.of("UTC")
        val DEFAULT_REQUEST_TIMEOUT: Duration = Duration.ofSeconds(10)
    }
}

/**
 * Supported credential strategies for authenticating against Google Calendar.
 */
data class CredentialConfig(
    val strategy: Strategy,
    val apiKey: ApiKeyCredentials? = null,
    val serviceAccount: ServiceAccountCredentials? = null
) {
    init {
        when (strategy) {
            Strategy.API_KEY -> requireNotNull(
                apiKey
            ) { "API key credentials must be provided when using API_KEY strategy." }
            Strategy.SERVICE_ACCOUNT -> requireNotNull(
                serviceAccount
            ) { "Service account credentials must be provided when using SERVICE_ACCOUNT strategy." }
        }
    }

    enum class Strategy {
        API_KEY,
        SERVICE_ACCOUNT
    }
}

/**
 * Configuration for API key based authentication. The key can be obtained
 * directly or pulled from an environment variable.
 */
data class ApiKeyCredentials(
    val value: String? = null,
    val environmentVariable: String = "GOOGLE_API_KEY"
)

/**
 * Configuration for service account authentication. The credentials file can be
 * specified directly or loaded from an environment variable pointing to the file path.
 */
data class ServiceAccountCredentials(
    val credentialsFile: Path? = null,
    val environmentVariable: String = "GOOGLE_APPLICATION_CREDENTIALS"
)

/**
 * Caching preferences, including backend selection, time-to-live, and limits.
 */
data class CacheConfig(
    val enabled: Boolean = true,
    val backend: Backend = Backend.IN_MEMORY,
    val ttl: Duration = DEFAULT_TTL,
    val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    val persistencePath: Path? = null
) {
    init {
        require(ttl > Duration.ZERO) { "Cache TTL must be positive." }
        require(maxEntries > 0) { "Cache maxEntries must be greater than zero." }
        if (backend == Backend.FILE) {
            requireNotNull(persistencePath) { "File-based cache requires a persistence path." }
        }
    }

    enum class Backend {
        IN_MEMORY,
        FILE
    }

    companion object {
        val DEFAULT_TTL: Duration = Duration.ofHours(1)
        const val DEFAULT_MAX_ENTRIES: Int = 5_000
    }
}

/**
 * Retry policy describing how the library handles transient API failures.
 */
data class RetryConfig(
    val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    val initialBackoff: Duration = DEFAULT_INITIAL_BACKOFF,
    val maxBackoff: Duration = DEFAULT_MAX_BACKOFF,
    val jitterFactor: Double = DEFAULT_JITTER_FACTOR
) {
    init {
        require(maxAttempts >= 1) { "Retry maxAttempts must be at least 1." }
        require(initialBackoff > Duration.ZERO) { "Initial backoff must be positive." }
        require(maxBackoff >= initialBackoff) { "Max backoff must be greater than or equal to the initial backoff." }
        require(jitterFactor in VALID_JITTER_RANGE) { "Jitter factor must be between 0.0 and 1.0." }
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS: Int = 3
        val DEFAULT_INITIAL_BACKOFF: Duration = Duration.ofSeconds(1)
        val DEFAULT_MAX_BACKOFF: Duration = Duration.ofSeconds(30)
        const val DEFAULT_JITTER_FACTOR: Double = 0.2
        private const val MIN_JITTER_FACTOR: Double = 0.0
        private const val MAX_JITTER_FACTOR: Double = 1.0
        val VALID_JITTER_RANGE: ClosedFloatingPointRange<Double> = MIN_JITTER_FACTOR..MAX_JITTER_FACTOR
    }
}
