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
    val defaultTimezone: ZoneId = ZoneId.of("UTC"),
    val requestTimeout: Duration = Duration.ofSeconds(10),
    val cache: CacheConfig = CacheConfig(),
    val retry: RetryConfig = RetryConfig()
)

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
    val ttl: Duration = Duration.ofHours(1),
    val maxEntries: Int = 5_000,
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
}

/**
 * Retry policy describing how the library handles transient API failures.
 */
data class RetryConfig(
    val maxAttempts: Int = 3,
    val initialBackoff: Duration = Duration.ofSeconds(1),
    val maxBackoff: Duration = Duration.ofSeconds(30),
    val jitterFactor: Double = 0.2
) {
    init {
        require(maxAttempts >= 1) { "Retry maxAttempts must be at least 1." }
        require(initialBackoff > Duration.ZERO) { "Initial backoff must be positive." }
        require(maxBackoff >= initialBackoff) { "Max backoff must be greater than or equal to the initial backoff." }
        require(jitterFactor in 0.0..1.0) { "Jitter factor must be between 0.0 and 1.0." }
    }
}
