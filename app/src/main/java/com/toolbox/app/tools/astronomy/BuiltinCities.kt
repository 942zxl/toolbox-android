package com.toolbox.app.tools.astronomy

import androidx.annotation.StringRes
import com.toolbox.app.R
import java.time.ZoneId

data class BuiltinCity(
    val id: String,
    @StringRes val nameRes: Int,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
) {
    val zone: ZoneId get() = ZoneId.of(zoneId)
}

object BuiltinCities {
    val all: List<BuiltinCity> = listOf(
        BuiltinCity("beijing", R.string.city_beijing, 39.9042, 116.4074, "Asia/Shanghai"),
        BuiltinCity("shanghai", R.string.city_shanghai, 31.2304, 121.4737, "Asia/Shanghai"),
        BuiltinCity("guangzhou", R.string.city_guangzhou, 23.1291, 113.2644, "Asia/Shanghai"),
        BuiltinCity("shenzhen", R.string.city_shenzhen, 22.5431, 114.0579, "Asia/Shanghai"),
        BuiltinCity("chengdu", R.string.city_chengdu, 30.5728, 104.0668, "Asia/Shanghai"),
        BuiltinCity("xian", R.string.city_xian, 34.3416, 108.9398, "Asia/Shanghai"),
        BuiltinCity("hangzhou", R.string.city_hangzhou, 30.2741, 120.1551, "Asia/Shanghai"),
        BuiltinCity("wuhan", R.string.city_wuhan, 30.5928, 114.3055, "Asia/Shanghai"),
        BuiltinCity("chongqing", R.string.city_chongqing, 29.4316, 106.9123, "Asia/Shanghai"),
        BuiltinCity("hongkong", R.string.city_hongkong, 22.3193, 114.1694, "Asia/Hong_Kong"),
        BuiltinCity("taipei", R.string.city_taipei, 25.0330, 121.5654, "Asia/Taipei"),
        BuiltinCity("tokyo", R.string.city_tokyo, 35.6762, 139.6503, "Asia/Tokyo"),
        BuiltinCity("seoul", R.string.city_seoul, 37.5665, 126.9780, "Asia/Seoul"),
        BuiltinCity("singapore", R.string.city_singapore, 1.3521, 103.8198, "Asia/Singapore"),
        BuiltinCity("bangkok", R.string.city_bangkok, 13.7563, 100.5018, "Asia/Bangkok"),
        BuiltinCity("newdelhi", R.string.city_newdelhi, 28.6139, 77.2090, "Asia/Kolkata"),
        BuiltinCity("dubai", R.string.city_dubai, 25.2048, 55.2708, "Asia/Dubai"),
        BuiltinCity("moscow", R.string.city_moscow, 55.7558, 37.6173, "Europe/Moscow"),
        BuiltinCity("london", R.string.city_london, 51.5074, -0.1278, "Europe/London"),
        BuiltinCity("paris", R.string.city_paris, 48.8566, 2.3522, "Europe/Paris"),
        BuiltinCity("berlin", R.string.city_berlin, 52.5200, 13.4050, "Europe/Berlin"),
        BuiltinCity("cairo", R.string.city_cairo, 30.0444, 31.2357, "Africa/Cairo"),
        BuiltinCity("newyork", R.string.city_newyork, 40.7128, -74.0060, "America/New_York"),
        BuiltinCity("losangeles", R.string.city_losangeles, 34.0522, -118.2437, "America/Los_Angeles"),
        BuiltinCity("saopaulo", R.string.city_saopaulo, -23.5505, -46.6333, "America/Sao_Paulo"),
        BuiltinCity("sydney", R.string.city_sydney, -33.8688, 151.2093, "Australia/Sydney"),
    )

    fun find(id: String?): BuiltinCity? = all.firstOrNull { it.id == id }
}
