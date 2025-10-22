package com.example.holiday.cache

import com.example.holiday.service.HolidayDetails
import com.example.holiday.service.HolidayQuery
import com.example.holiday.service.HolidayResult
import com.example.holiday.service.HolidaySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal class FileHolidayCache(
    private val filePath: Path,
    private val ttl: Duration,
    private val maxEntries: Int,
    private val clock: Clock = Clock.systemUTC()
) : HolidayCache {

    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }
    private val store = LinkedHashMap<HolidayCacheKey, HolidayCacheEntry>(
        DEFAULT_INITIAL_CAPACITY,
        DEFAULT_LOAD_FACTOR,
        true
    )

    init {
        loadFromDisk()
    }

    override suspend fun get(key: HolidayCacheKey): HolidayResult? = mutex.withLock {
        val entry = store[key]
        if (entry == null || entry.isExpired(clock)) {
            store.remove(key)
            persistIfChanged()
            null
        } else {
            entry.result
        }
    }

    override suspend fun put(key: HolidayCacheKey, value: HolidayResult) {
        mutex.withLock {
            val expiresAt = clock.instant().plus(ttl)
            store[key] = HolidayCacheEntry(value, expiresAt)
            evictIfNeeded()
            persistIfChanged()
        }
    }

    override suspend fun invalidate(key: HolidayCacheKey) {
        mutex.withLock {
            if (store.remove(key) != null) {
                persistIfChanged()
            }
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            store.clear()
            persistIfChanged()
        }
    }

    private fun loadFromDisk() {
        if (!Files.exists(filePath)) {
            return
        }
        val bytes = try {
            Files.readAllBytes(filePath)
        } catch (ex: IOException) {
            throw IllegalStateException("Failed to read cache file at $filePath", ex)
        }
        if (bytes.isNotEmpty()) {
            runCatching { parsePayload(bytes.decodeToString()) }
        }
    }

    private fun parsePayload(rawContent: String) {
        val payload = json.decodeFromString(CacheFilePayload.serializer(), rawContent)
        store.clear()
        payload.entries
            .mapNotNull { it.toEntry() }
            .forEach { (key, entry) ->
                if (!entry.isExpired(clock)) {
                    store[key] = entry
                }
            }
    }

    private suspend fun persistIfChanged() = withContext(Dispatchers.IO) {
        val payload = CacheFilePayload(
            entries = store.map { (key, entry) -> CacheEntryPayload.from(key, entry) }
        )
        val content = json.encodeToString(CacheFilePayload.serializer(), payload)
        Files.writeString(filePath, content)
    }

    private fun evictIfNeeded() {
        while (store.size > maxEntries) {
            val iterator = store.entries.iterator()
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            } else {
                break
            }
        }
    }

    @Serializable
    private data class CacheFilePayload(
        val entries: List<CacheEntryPayload>
    )

    @Serializable
    private data class CacheEntryPayload(
        val key: CacheKeyPayload,
        val result: ResultPayload,
        @SerialName("expires_at_epoch_millis") val expiresAtEpochMillis: Long
    ) {
        fun toEntry(): Pair<HolidayCacheKey, HolidayCacheEntry>? =
            key.toCacheKey()?.let { cacheKey ->
                result.toResult()?.let { details ->
                    HolidayCacheEntry(details, Instant.ofEpochMilli(expiresAtEpochMillis)).let { entry ->
                        cacheKey to entry
                    }
                }
            }

        companion object {
            fun from(key: HolidayCacheKey, entry: HolidayCacheEntry): CacheEntryPayload = CacheEntryPayload(
                key = CacheKeyPayload.from(key),
                result = ResultPayload.from(entry.result),
                expiresAtEpochMillis = entry.expiresAt.toEpochMilli()
            )
        }
    }

    companion object {
        private const val DEFAULT_INITIAL_CAPACITY: Int = 16
        private const val DEFAULT_LOAD_FACTOR: Float = 0.75f
    }

    @Serializable
    private data class CacheKeyPayload(
        val calendarId: String,
        val date: String,
        val timeZone: String,
        val countryCode: String? = null
    ) {
        fun toCacheKey(): HolidayCacheKey? = runCatching {
            HolidayCacheKey(
                calendarId = calendarId,
                date = LocalDate.parse(date),
                timeZone = ZoneId.of(timeZone),
                countryCode = countryCode
            )
        }.getOrNull()

        companion object {
            fun from(key: HolidayCacheKey): CacheKeyPayload = CacheKeyPayload(
                calendarId = key.calendarId,
                date = key.date.toString(),
                timeZone = key.timeZone.id,
                countryCode = key.countryCode
            )
        }
    }

    @Serializable
    private data class ResultPayload(
        val query: QueryPayload,
        val isHoliday: Boolean,
        val holiday: HolidayDetailsPayload? = null,
        val source: HolidaySourcePayload? = null
    ) {
        fun toResult(): HolidayResult? = runCatching {
            HolidayResult(
                query = query.toQuery(),
                isHoliday = isHoliday,
                holiday = holiday?.toHolidayDetails(),
                source = source?.toSource()
            )
        }.getOrNull()

        companion object {
            fun from(result: HolidayResult): ResultPayload = ResultPayload(
                query = QueryPayload.from(result.query),
                isHoliday = result.isHoliday,
                holiday = result.holiday?.let { HolidayDetailsPayload.from(it) },
                source = result.source?.let { HolidaySourcePayload.from(it) }
            )
        }
    }

    @Serializable
    private data class QueryPayload(
        val calendarId: String,
        val date: String,
        val timeZone: String,
        val countryCode: String? = null,
        val bypassCache: Boolean = false
    ) {
        fun toQuery(): HolidayQuery = HolidayQuery(
            calendarId = calendarId,
            date = LocalDate.parse(date),
            timeZone = ZoneId.of(timeZone),
            countryCode = countryCode,
            bypassCache = bypassCache
        )

        companion object {
            fun from(query: HolidayQuery): QueryPayload = QueryPayload(
                calendarId = query.calendarId,
                date = query.date.toString(),
                timeZone = query.timeZone.id,
                countryCode = query.countryCode,
                bypassCache = query.bypassCache
            )
        }
    }

    @Serializable
    private data class HolidayDetailsPayload(
        val name: String,
        val description: String? = null,
        val countryCode: String? = null,
        val start: String,
        val end: String
    ) {
        fun toHolidayDetails(): HolidayDetails = HolidayDetails(
            name = name,
            description = description,
            countryCode = countryCode,
            start = ZonedDateTime.parse(start),
            end = ZonedDateTime.parse(end)
        )

        companion object {
            fun from(details: HolidayDetails): HolidayDetailsPayload = HolidayDetailsPayload(
                name = details.name,
                description = details.description,
                countryCode = details.countryCode,
                start = details.start.toString(),
                end = details.end.toString()
            )
        }
    }

    @Serializable
    private data class HolidaySourcePayload(
        val eventId: String,
        val htmlLink: String? = null,
        val location: String? = null
    ) {
        fun toSource(): HolidaySource = HolidaySource(
            eventId = eventId,
            htmlLink = htmlLink,
            location = location
        )

        companion object {
            fun from(source: HolidaySource): HolidaySourcePayload = HolidaySourcePayload(
                eventId = source.eventId,
                htmlLink = source.htmlLink,
                location = source.location
            )
        }
    }
}
