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

    var defaultTimezone: ZoneId = ZoneId.of("UTC")
    var requestTimeout: Duration = Duration.ofSeconds(10)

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
    var ttl: Duration = Duration.ofHours(1)
    var maxEntries: Int = 5_000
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
    var maxAttempts: Int = 3
    var initialBackoff: Duration = Duration.ofSeconds(1)
    var maxBackoff: Duration = Duration.ofSeconds(30)
    var jitterFactor: Double = 0.2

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
            defaultTimezone = properties.parseZoneId("defaultTimezone") ?: ZoneId.of("UTC"),
            requestTimeout = properties.parseDuration("requestTimeout") ?: Duration.ofSeconds(10),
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
            ttl = parseDuration("cache.ttl") ?: Duration.ofHours(1),
            maxEntries = getInt("cache.maxEntries") ?: 5_000,
            persistencePath = getPath("cache.persistencePath")
        )

    private fun Map<String, *>.toRetryConfig(): RetryConfig =
        RetryConfig(
            maxAttempts = getInt("retry.maxAttempts") ?: 3,
            initialBackoff = parseDuration("retry.initialBackoff") ?: Duration.ofSeconds(1),
            maxBackoff = parseDuration("retry.maxBackoff") ?: Duration.ofSeconds(30),
            jitterFactor = getDouble("retry.jitterFactor") ?: 0.2
        )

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
                        "Configuration property '$key' must be an ISO-8601 duration (e.g. PT30S) or a number of seconds."
                    )
                }
            }

            else -> throw IllegalArgumentException(
                "Configuration property '$key' must be a duration or number of seconds."
            )
        }
    }
}
