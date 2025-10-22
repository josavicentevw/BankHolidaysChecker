package com.example.holiday.config

import java.nio.file.Path
import java.time.Duration
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Entry point for building [GoogleCalendarConfig] instances using a Kotlin DSL.
 */
fun googleCalendarConfig(block: GoogleCalendarConfigBuilder.() -> Unit): GoogleCalendarConfig =
    GoogleCalendarConfigBuilder().apply(block).build()

/**
 * Builder that supports a DSL for constructing [GoogleCalendarConfig].
 */
class GoogleCalendarConfigBuilder {
    private var credentialsConfig: CredentialConfig? = null
    private var cacheConfig: CacheConfig = CacheConfig()
    private var retryConfig: RetryConfig = RetryConfig()

    var defaultTimezone: ZoneId = GoogleCalendarConfig.DEFAULT_TIMEZONE
    var requestTimeout: Duration = GoogleCalendarConfig.DEFAULT_REQUEST_TIMEOUT

    fun credentials(strategy: CredentialConfig.Strategy, block: CredentialBuilder.() -> Unit) {
        val builder = CredentialBuilder(strategy).apply(block)
        credentialsConfig = builder.build()
    }

    fun cache(block: CacheConfigBuilder.() -> Unit) {
        cacheConfig = CacheConfigBuilder().apply(block).build()
    }

    fun retry(block: RetryConfigBuilder.() -> Unit) {
        retryConfig = RetryConfigBuilder().apply(block).build()
    }

    fun build(): GoogleCalendarConfig {
        val resolvedCredentials = requireNotNull(credentialsConfig) {
            "Credentials configuration is required."
        }
        return GoogleCalendarConfig(
            credentials = resolvedCredentials,
            defaultTimezone = defaultTimezone,
            requestTimeout = requestTimeout,
            cache = cacheConfig,
            retry = retryConfig
        )
    }
}

/**
 * Configures credential details for the selected [strategy].
 */
class CredentialBuilder(private val strategy: CredentialConfig.Strategy) {
    private var apiKeyCredentials: ApiKeyCredentials? = null
    private var serviceAccountCredentials: ServiceAccountCredentials? = null

    fun apiKey(value: String? = null, environmentVariable: String = "GOOGLE_API_KEY") {
        require(strategy == CredentialConfig.Strategy.API_KEY) {
            "apiKey() can only be used with API_KEY strategy."
        }
        apiKeyCredentials = ApiKeyCredentials(value, environmentVariable)
    }

    fun serviceAccount(credentialsFile: Path? = null, environmentVariable: String = "GOOGLE_APPLICATION_CREDENTIALS") {
        require(strategy == CredentialConfig.Strategy.SERVICE_ACCOUNT) {
            "serviceAccount() can only be used with SERVICE_ACCOUNT strategy."
        }
        serviceAccountCredentials = ServiceAccountCredentials(credentialsFile, environmentVariable)
    }

    fun build(): CredentialConfig =
        CredentialConfig(
            strategy = strategy,
            apiKey = apiKeyCredentials,
            serviceAccount = serviceAccountCredentials
        )
}

/**
 * Builder for [CacheConfig] DSL configuration.
 */
class CacheConfigBuilder {
    var enabled: Boolean = true
    var backend: CacheConfig.Backend = CacheConfig.Backend.IN_MEMORY
    var ttl: Duration = CacheConfig.DEFAULT_TTL
    var maxEntries: Int = CacheConfig.DEFAULT_MAX_ENTRIES
    var persistencePath: Path? = null

    fun build(): CacheConfig =
        CacheConfig(
            enabled = enabled,
            backend = backend,
            ttl = ttl,
            maxEntries = maxEntries,
            persistencePath = persistencePath
        )
}

/**
 * Builder for [RetryConfig] DSL configuration.
 */
class RetryConfigBuilder {
    var maxAttempts: Int = RetryConfig.DEFAULT_MAX_ATTEMPTS
    var initialBackoff: Duration = RetryConfig.DEFAULT_INITIAL_BACKOFF
    var maxBackoff: Duration = RetryConfig.DEFAULT_MAX_BACKOFF
    var jitterFactor: Double = RetryConfig.DEFAULT_JITTER_FACTOR

    fun build(): RetryConfig =
        RetryConfig(
            maxAttempts = maxAttempts,
            initialBackoff = initialBackoff,
            maxBackoff = maxBackoff,
            jitterFactor = jitterFactor
        )
}

/**
 * Factory that converts flat property maps into [GoogleCalendarConfig] instances.
 *
 * Supported keys mirror the configuration fields, e.g.:
 * - `credentials.strategy` (API_KEY or SERVICE_ACCOUNT)
 * - `credentials.apiKey.value`, `credentials.apiKey.environmentVariable`
 * - `credentials.serviceAccount.credentialsFile`, `credentials.serviceAccount.environmentVariable`
 * - `defaultTimezone`, `requestTimeout`
 * - `cache.enabled`, `cache.backend`, `cache.ttl`, `cache.maxEntries`, `cache.persistencePath`
 * - `retry.maxAttempts`, `retry.initialBackoff`, `retry.maxBackoff`, `retry.jitterFactor`
 */
object GoogleCalendarConfigFactory {

    fun fromProperties(properties: Map<String, *>): GoogleCalendarConfig {
        val strategy = properties.requireStrategy()

        return GoogleCalendarConfig(
            credentials = properties.toCredentialConfig(strategy),
            defaultTimezone = properties.parseZoneId("defaultTimezone")
                ?: GoogleCalendarConfig.DEFAULT_TIMEZONE,
            requestTimeout = properties.parseDuration("requestTimeout")
                ?: GoogleCalendarConfig.DEFAULT_REQUEST_TIMEOUT,
            cache = properties.toCacheConfig(),
            retry = properties.toRetryConfig()
        )
    }

    private fun Map<String, *>.requireStrategy(): CredentialConfig.Strategy =
        requireString("credentials.strategy")
            .uppercase(Locale.ROOT)
            .let(CredentialConfig.Strategy::valueOf)

    private fun Map<String, *>.toCredentialConfig(strategy: CredentialConfig.Strategy): CredentialConfig =
        when (strategy) {
            CredentialConfig.Strategy.API_KEY -> CredentialConfig(
                strategy = strategy,
                apiKey = ApiKeyCredentials(
                    value = getString("credentials.apiKey.value"),
                    environmentVariable = getString("credentials.apiKey.environmentVariable")
                        ?: "GOOGLE_API_KEY"
                )
            )

            CredentialConfig.Strategy.SERVICE_ACCOUNT -> CredentialConfig(
                strategy = strategy,
                serviceAccount = ServiceAccountCredentials(
                    credentialsFile = getPath("credentials.serviceAccount.credentialsFile"),
                    environmentVariable = getString("credentials.serviceAccount.environmentVariable")
                        ?: "GOOGLE_APPLICATION_CREDENTIALS"
                )
            )
        }

    private fun Map<String, *>.parseZoneId(key: String): ZoneId? =
        getString(key)?.let(ZoneId::of)

    private fun Map<String, *>.toCacheConfig(): CacheConfig =
        CacheConfig(
            enabled = getBoolean("cache.enabled") ?: true,
            backend = getString("cache.backend")
                ?.let { CacheConfig.Backend.valueOf(it.uppercase(Locale.ROOT)) }
                ?: CacheConfig.Backend.IN_MEMORY,
            ttl = parseDuration("cache.ttl") ?: CacheConfig.DEFAULT_TTL,
            maxEntries = getInt("cache.maxEntries") ?: CacheConfig.DEFAULT_MAX_ENTRIES,
            persistencePath = getPath("cache.persistencePath")
        )

    private fun Map<String, *>.toRetryConfig(): RetryConfig =
        RetryConfig(
            maxAttempts = getInt("retry.maxAttempts") ?: RetryConfig.DEFAULT_MAX_ATTEMPTS,
            initialBackoff = parseDuration("retry.initialBackoff") ?: RetryConfig.DEFAULT_INITIAL_BACKOFF,
            maxBackoff = parseDuration("retry.maxBackoff") ?: RetryConfig.DEFAULT_MAX_BACKOFF,
            jitterFactor = getDouble("retry.jitterFactor") ?: RetryConfig.DEFAULT_JITTER_FACTOR
        )

}

private fun Map<String, *>.requireString(key: String): String =
    getString(key)
        ?: throw IllegalArgumentException("Configuration property '$key' is required.")

private fun Map<String, *>.getString(key: String): String? =
    when (val value = this[key]) {
        null -> null
        is String -> value.trim().takeIf { it.isNotEmpty() }
        else -> value.toString()
    }

private fun Map<String, *>.getBoolean(key: String): Boolean? =
    when (val value = this[key]) {
        null -> null
        is Boolean -> value
        is String -> value.trim().takeIf { it.isNotEmpty() }?.let {
            when (it.lowercase(Locale.ROOT)) {
                "true" -> true
                "false" -> false
                else -> throw IllegalArgumentException("Configuration property '$key' must be 'true' or 'false'.")
            }
        }

        else -> throw IllegalArgumentException("Configuration property '$key' must be a boolean.")
    }

private fun Map<String, *>.getInt(key: String): Int? =
    when (val value = this[key]) {
        null -> null
        is Int -> value
        is Number -> value.toInt()
        is String -> value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
            ?: throw IllegalArgumentException("Configuration property '$key' must be an integer.")
        else -> throw IllegalArgumentException("Configuration property '$key' must be an integer.")
    }

private fun Map<String, *>.getDouble(key: String): Double? =
    when (val value = this[key]) {
        null -> null
        is Double -> value
        is Number -> value.toDouble()
        is String -> value.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            ?: throw IllegalArgumentException("Configuration property '$key' must be a number.")
        else -> throw IllegalArgumentException("Configuration property '$key' must be a number.")
    }

private fun Map<String, *>.getPath(key: String): Path? =
    getString(key)?.let(Path::of)

private fun Map<String, *>.parseDuration(key: String): Duration? {
    val raw = this[key] ?: return null
    return when (raw) {
        is Duration -> raw
        is Number -> Duration.ofMillis((raw.toDouble() * 1000).roundToLong())
        is String -> raw.trim().takeIf { it.isNotEmpty() }?.let { text ->
                runCatching { Duration.parse(text) }.getOrElse {
                    text.toLongOrNull()?.let(Duration::ofSeconds) ?: throw IllegalArgumentException(
                        "Configuration property '$key' must be an ISO-8601 duration " +
                            "(e.g. PT30S) or a number of seconds."
                    )
                }
        }

        else -> throw IllegalArgumentException(
            "Configuration property '$key' must be a duration or number of seconds."
        )
    }
}
