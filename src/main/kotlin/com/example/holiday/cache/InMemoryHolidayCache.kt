package com.example.holiday.cache

import com.example.holiday.service.HolidayResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration

internal class InMemoryHolidayCache(
    private val ttl: Duration,
    private val maxEntries: Int,
    private val clock: Clock = Clock.systemUTC()
) : HolidayCache {

    private val mutex = Mutex()
    private val store = LinkedHashMap<HolidayCacheKey, HolidayCacheEntry>(
        DEFAULT_INITIAL_CAPACITY,
        DEFAULT_LOAD_FACTOR,
        true
    )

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

    companion object {
        private const val DEFAULT_INITIAL_CAPACITY: Int = 16
        private const val DEFAULT_LOAD_FACTOR: Float = 0.75f
    }
}
