package com.example.holiday.cache

import com.example.holiday.service.HolidayResult

internal object NoopHolidayCache : HolidayCache {
    override suspend fun get(key: HolidayCacheKey): HolidayResult? = null
    override suspend fun put(key: HolidayCacheKey, value: HolidayResult) = Unit
    override suspend fun invalidate(key: HolidayCacheKey) = Unit
    override suspend fun clear() = Unit
}
