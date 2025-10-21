package com.example.holiday.cache

import com.example.holiday.config.CacheConfig
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock

/**
 * Factory to create a [HolidayCache] instance according to [CacheConfig].
 */
object HolidayCacheFactory {

    fun create(config: CacheConfig, clock: Clock = Clock.systemUTC()): HolidayCache {
        if (!config.enabled) {
            return NoopHolidayCache
        }

        return when (config.backend) {
            CacheConfig.Backend.IN_MEMORY -> InMemoryHolidayCache(
                ttl = config.ttl,
                maxEntries = config.maxEntries,
                clock = clock
            )

            CacheConfig.Backend.FILE -> {
                val path = requireNotNull(config.persistencePath) {
                    "File cache requires a persistence path."
                }
                ensureParentExists(path)
                FileHolidayCache(
                    filePath = path,
                    ttl = config.ttl,
                    maxEntries = config.maxEntries,
                    clock = clock
                )
            }
        }
    }

    private fun ensureParentExists(path: Path) {
        val parent = path.parent ?: return
        if (!Files.exists(parent)) {
            try {
                Files.createDirectories(parent)
            } catch (ex: IOException) {
                throw IllegalStateException("Unable to create cache directory $parent", ex)
            }
        }
    }
}
