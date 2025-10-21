package com.example.holiday.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import java.nio.file.Path
import java.time.Duration
import java.time.ZoneId

class GoogleCalendarConfigFactoryTest {

    @Test
    fun `dsl builder constructs api key configuration`() {
        val config = googleCalendarConfig {
            credentials(CredentialConfig.Strategy.API_KEY) {
                apiKey(value = "abc123", environmentVariable = "CUSTOM_KEY")
            }
            defaultTimezone = ZoneId.of("Europe/Madrid")
            requestTimeout = Duration.ofSeconds(20)
            cache {
                enabled = true
                backend = CacheConfig.Backend.FILE
                ttl = Duration.ofMinutes(30)
                maxEntries = 250
                persistencePath = Path.of("cache.bin")
            }
            retry {
                maxAttempts = 5
                initialBackoff = Duration.ofSeconds(2)
                maxBackoff = Duration.ofSeconds(45)
                jitterFactor = 0.4
            }
        }

        assertEquals(CredentialConfig.Strategy.API_KEY, config.credentials.strategy)
        assertEquals("abc123", config.credentials.apiKey?.value)
        assertEquals("CUSTOM_KEY", config.credentials.apiKey?.environmentVariable)
        assertEquals(ZoneId.of("Europe/Madrid"), config.defaultTimezone)
        assertEquals(Duration.ofSeconds(20), config.requestTimeout)
        assertEquals(CacheConfig.Backend.FILE, config.cache.backend)
        assertEquals(Path.of("cache.bin"), config.cache.persistencePath)
        assertEquals(250, config.cache.maxEntries)
        assertEquals(5, config.retry.maxAttempts)
        assertEquals(Duration.ofSeconds(2), config.retry.initialBackoff)
        assertEquals(0.4, config.retry.jitterFactor)
    }

    @Test
    fun `factory maps properties to service account configuration`() {
        val config = GoogleCalendarConfigFactory.fromProperties(
            mapOf(
                "credentials.strategy" to "SERVICE_ACCOUNT",
                "credentials.serviceAccount.credentialsFile" to "config/service-account.json",
                "defaultTimezone" to "Europe/Berlin",
                "requestTimeout" to "PT15S",
                "cache.enabled" to "false",
                "cache.backend" to "IN_MEMORY",
                "retry.maxAttempts" to "4",
                "retry.jitterFactor" to "0.35"
            )
        )

        assertEquals(CredentialConfig.Strategy.SERVICE_ACCOUNT, config.credentials.strategy)
        val serviceAccount = config.credentials.serviceAccount
        assertNotNull(serviceAccount)
        assertEquals(Path.of("config/service-account.json"), serviceAccount.credentialsFile)
        assertEquals(ZoneId.of("Europe/Berlin"), config.defaultTimezone)
        assertEquals(Duration.ofSeconds(15), config.requestTimeout)
        assertFalse(config.cache.enabled)
        assertEquals(4, config.retry.maxAttempts)
        assertEquals(0.35, config.retry.jitterFactor, 1e-6)
    }

    @Test
    fun `factory throws when file cache missing path`() {
        val error = assertFailsWith<IllegalArgumentException> {
            GoogleCalendarConfigFactory.fromProperties(
                mapOf(
                    "credentials.strategy" to "API_KEY",
                    "credentials.apiKey.value" to "key-123",
                    "cache.backend" to "FILE"
                )
            )
        }

        assertTrue(error.message!!.contains("persistence path", ignoreCase = true))
    }
}
