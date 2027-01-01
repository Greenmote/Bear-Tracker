package com.example.domain

import com.example.data.local.BearEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LocalDay(
    val year: Int,
    val month: Int, // 0-indexed Calendar.JANUARY..Calendar.DECEMBER
    val dayOfMonth: Int
) : Comparable<LocalDay> {

    override fun compareTo(other: LocalDay): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    fun toCalendar(hourOfDay: Int = 12, minute: Int = 0): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun previousDay(): LocalDay {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, -1)
        return LocalDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toMonthKey(): MonthKey = MonthKey(year, month)

    fun toPackedInt(): Int = year * 10000 + (month + 1) * 100 + dayOfMonth

    companion object {
        fun today(): LocalDay = fromTimestamp(System.currentTimeMillis())

        fun fromTimestamp(millis: Long): LocalDay {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return LocalDay(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromPackedInt(packed: Int): LocalDay {
            val year = packed / 10000
            val monthOneBased = (packed % 10000) / 100
            val day = packed % 100
            return LocalDay(year, (monthOneBased - 1).coerceIn(0, 11), day.coerceIn(1, 31))
        }
    }
}

data class MonthKey(
    val year: Int,
    val month: Int // 0-indexed
) {
    fun previousMonth(): MonthKey {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        return MonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun nextMonth(): MonthKey {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        return MonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Number of leading blank cells for a Monday-first (0..6) or Sunday-first (0..6) grid.
     * Uses Sunday-first to match standard US/Android calendars cleanly.
     */
    fun leadingEmptyCellsSundayFirst(): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun formattedTitle(): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    companion object {
        fun current(): MonthKey = LocalDay.today().toMonthKey()
    }
}

object BearDateFormatter {
    private val isoDateFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val time24Fmt = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.US) }
    private val displayDateFmt = ThreadLocal.withInitial { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    private val displayDayFmt = ThreadLocal.withInitial { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }
    private val displayTimeFmt = ThreadLocal.withInitial { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    private val shortDateTimeFmt = ThreadLocal.withInitial { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
    private val fileTimestampFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US) }

    fun formatDateIso(millis: Long): String =
        isoDateFmt.get()!!.format(Date(millis))

    fun formatTime24(millis: Long): String =
        time24Fmt.get()!!.format(Date(millis))

    fun formatDisplayDate(millis: Long): String =
        displayDateFmt.get()!!.format(Date(millis))

    fun formatDisplayDay(day: LocalDay): String =
        displayDayFmt.get()!!.format(day.toCalendar().time)

    fun formatDisplayTime(millis: Long): String =
        displayTimeFmt.get()!!.format(Date(millis))

    fun formatShortDateTime(millis: Long): String =
        shortDateTimeFmt.get()!!.format(Date(millis))

    fun formatFileTimestamp(millis: Long = System.currentTimeMillis()): String =
        fileTimestampFmt.get()!!.format(Date(millis))

    fun hourOfDay(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun minuteOfHour(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.MINUTE)
    }

    fun combineDateAndTime(year: Int, month: Int, dayOfMonth: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

data class CalendarSummaryStats(
    val bearsThisMonth: Int,
    val bearsThisYear: Int,
    val averageBristol: Double?,
    val currentStreakDays: Int
)

object BearStatsCalculator {
    fun computeSummary(bears: List<BearEntity>, referenceDay: LocalDay = LocalDay.today()): CalendarSummaryStats {
        val currentMonth = referenceDay.toMonthKey()
        val thisMonthCount = bears.count {
            LocalDay.fromTimestamp(it.dateTime).toMonthKey() == currentMonth
        }
        val thisYearCount = bears.count {
            LocalDay.fromTimestamp(it.dateTime).year == referenceDay.year
        }
        val avgBristol = if (bears.isEmpty()) {
            null
        } else {
            bears.map { it.bristolType }.average()
        }

        val loggedDays = bears.map { LocalDay.fromTimestamp(it.dateTime) }.toHashSet()
        var streak = 0
        // If today has a bear, start counting from today; otherwise check if yesterday keeps an active streak alive
        var cursor = if (referenceDay in loggedDays) {
            referenceDay
        } else {
            referenceDay.previousDay()
        }
        while (cursor in loggedDays) {
            streak++
            cursor = cursor.previousDay()
        }

        return CalendarSummaryStats(
            bearsThisMonth = thisMonthCount,
            bearsThisYear = thisYearCount,
            averageBristol = avgBristol,
            currentStreakDays = streak
        )
    }

    fun monthlyCountsForYear(bears: List<BearEntity>, year: Int): List<Pair<String, Int>> {
        val labels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        val counts = IntArray(12)
        for (bear in bears) {
            val day = LocalDay.fromTimestamp(bear.dateTime)
            if (day.year == year && day.month in 0..11) {
                counts[day.month]++
            }
        }
        return labels.mapIndexed { idx, label -> label to counts[idx] }
    }

    fun bristolDistribution(bears: List<BearEntity>): List<Pair<Int, Int>> {
        val counts = IntArray(7)
        for (bear in bears) {
            val idx = (bear.bristolType - 1).coerceIn(0, 6)
            counts[idx]++
        }
        return (1..7).map { type -> type to counts[type - 1] }
    }

    fun hourlyDistribution(bears: List<BearEntity>): List<Pair<Int, Int>> {
        val counts = IntArray(24)
        for (bear in bears) {
            val hour = BearDateFormatter.hourOfDay(bear.dateTime).coerceIn(0, 23)
            counts[hour]++
        }
        return (0..23).map { hour -> hour to counts[hour] }
    }

    fun locationInsights(
        bears: List<BearEntity>,
        homePlace: com.example.data.local.SavedPlaceEntity?,
        workPlace: com.example.data.local.SavedPlaceEntity?,
        maxTopAreas: Int = 5
    ): LocationInsights {
        var homeCount = 0
        var workCount = 0

        data class AreaBucket(
            var label: String,
            var count: Int,
            val lat: Double?,
            val lon: Double?
        )

        val namedBuckets = linkedMapOf<String, AreaBucket>()
        val coordOnlyBuckets = mutableListOf<AreaBucket>()

        for (bear in bears) {
            val homeDist = distanceMetersOrNull(bear, homePlace)
            val workDist = distanceMetersOrNull(bear, workPlace)

            val matchesHomeName = matchesPlaceName(bear.placeName, homePlace, defaultKeyword = "home")
            val matchesWorkName = matchesPlaceName(bear.placeName, workPlace, defaultKeyword = "work")

            val isNearHome = homeDist != null && homeDist <= HOME_WORK_RADIUS_METERS
            val isNearWork = workDist != null && workDist <= HOME_WORK_RADIUS_METERS

            val classifiedAsHome = when {
                isNearHome && isNearWork -> homeDist!! <= workDist!!
                isNearHome -> true
                isNearWork -> false
                matchesHomeName && !matchesWorkName -> true
                else -> false
            }

            val classifiedAsWork = when {
                classifiedAsHome -> false
                isNearWork -> true
                matchesWorkName -> true
                else -> false
            }

            if (classifiedAsHome) {
                homeCount++
                continue
            }
            if (classifiedAsWork) {
                workCount++
                continue
            }

            // Outside Home & Work — group into popular areas
            val cleanName = bear.placeName?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanName != null) {
                val key = cleanName.lowercase(Locale.getDefault())
                val existing = namedBuckets[key]
                if (existing != null) {
                    existing.count++
                } else {
                    namedBuckets[key] = AreaBucket(
                        label = cleanName,
                        count = 1,
                        lat = bear.latitude,
                        lon = bear.longitude
                    )
                }
            } else if (bear.latitude != null && bear.longitude != null) {
                // Match nearby named bucket first (within 250m)
                val nearbyNamed = namedBuckets.values.firstOrNull { bucket ->
                    bucket.lat != null && bucket.lon != null &&
                        haversineMeters(bear.latitude, bear.longitude, bucket.lat, bucket.lon) <= AREA_CLUSTER_RADIUS_METERS
                }
                if (nearbyNamed != null) {
                    nearbyNamed.count++
                } else {
                    val nearbyAnon = coordOnlyBuckets.firstOrNull { bucket ->
                        bucket.lat != null && bucket.lon != null &&
                            haversineMeters(bear.latitude, bear.longitude, bucket.lat, bucket.lon) <= AREA_CLUSTER_RADIUS_METERS
                    }
                    if (nearbyAnon != null) {
                        nearbyAnon.count++
                    } else {
                        coordOnlyBuckets.add(
                            AreaBucket(
                                label = String.format(Locale.US, "Pinned (%.3f, %.3f)", bear.latitude, bear.longitude),
                                count = 1,
                                lat = bear.latitude,
                                lon = bear.longitude
                            )
                        )
                    }
                }
            }
        }

        val topAreas = (namedBuckets.values + coordOnlyBuckets)
            .sortedByDescending { it.count }
            .take(maxTopAreas)
            .map { PopularArea(name = it.label, count = it.count) }

        return LocationInsights(
            homeCount = homeCount,
            workCount = workCount,
            totalBears = bears.size,
            topOutsideAreas = topAreas
        )
    }

    private const val HOME_WORK_RADIUS_METERS = 150.0
    private const val AREA_CLUSTER_RADIUS_METERS = 250.0

    private fun distanceMetersOrNull(
        bear: BearEntity,
        place: com.example.data.local.SavedPlaceEntity?
    ): Double? {
        if (place == null || !bear.hasCoordinates || !place.hasCoordinates) return null
        return haversineMeters(bear.latitude!!, bear.longitude!!, place.latitude!!, place.longitude!!)
    }

    private fun matchesPlaceName(
        bearPlaceName: String?,
        place: com.example.data.local.SavedPlaceEntity?,
        defaultKeyword: String
    ): Boolean {
        val cleaned = bearPlaceName?.trim()?.lowercase(Locale.getDefault()) ?: return false
        if (cleaned == defaultKeyword) return true
        if (place != null) {
            if (cleaned == place.name.trim().lowercase(Locale.getDefault())) return true
            val addr = place.address?.trim()?.lowercase(Locale.getDefault())
            if (!addr.isNullOrEmpty() && cleaned == addr) return true
        }
        return false
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }
}

data class PopularArea(
    val name: String,
    val count: Int
)

data class LocationInsights(
    val homeCount: Int,
    val workCount: Int,
    val totalBears: Int,
    val topOutsideAreas: List<PopularArea>
)
