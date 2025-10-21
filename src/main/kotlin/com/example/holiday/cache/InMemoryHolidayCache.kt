package com.example.holiday.cache

import com.example.holiday.service.HolidayResult
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class InMemoryHolidayCache(
    private val ttl: Duration,
    private val maxEntries: Int,
    private val clock: Clock = Clock.systemUTC()
) : HolidayCache {

    private val mutex = Mutex()
    private val store = LinkedHashMap<HolidayCacheKey, HolidayCacheEntry>(16, 0.75f, true)

    override suspend fun get(key: HolidayCacheKey): HolidayResult? = mutex.withLock {
        val entry = store[key]
        if (entry == null || entry.isExpired(clock)) {
            store.remove(key)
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
        }
    }

    override suspend fun invalidate(key: HolidayCacheKey) {
        mutex.withLock {
            store.remove(key)
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            store.clear()
        }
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
}
