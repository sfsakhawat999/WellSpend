package com.h2.wellspend.utils

import com.h2.wellspend.data.TimeRange
import com.h2.wellspend.data.Transaction
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields

object DateUtils {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun normalizeDate(raw: String?, fallback: LocalDate = LocalDate.now()): String {
        if (raw.isNullOrBlank()) return fallback.format(isoDateFormatter)
        return try {
            LocalDate.parse(raw.trim().take(10)).format(isoDateFormatter)
        } catch (e: Exception) {
            fallback.format(isoDateFormatter)
        }
    }

    fun normalizeTime(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return try {
            val parsed = LocalTime.parse(trimmed.take(5))
            String.format(java.util.Locale.US, "%02d:%02d", parsed.hour, parsed.minute)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Splits legacy ISO date/datetime strings into canonical (YYYY-MM-DD, HH:mm?).
     * Legacy auto-generated dates used `LocalDate.atStartOfDay().toString()` -> "YYYY-MM-DDT00:00" (length 16, no seconds),
     * whereas user-picked times in TransactionForm wrote "YYYY-MM-DDTHH:mm:00" (length 19).
     */
    fun splitLegacyDateTime(raw: String?, fallback: LocalDate = LocalDate.now()): Pair<String, String?> {
        if (raw.isNullOrBlank()) return fallback.format(isoDateFormatter) to null
        val trimmed = raw.trim()
        val normalizedDate = normalizeDate(trimmed, fallback)
        if (trimmed.length <= 10) return normalizedDate to null

        val timePart = trimmed.substring(11)
        // Legacy atStartOfDay() produced exactly "00:00" with no seconds component
        if (timePart == "00:00") return normalizedDate to null
        return normalizedDate to normalizeTime(timePart)
    }

    fun epochMillisToIsoDate(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate().format(isoDateFormatter)
    }

    fun getDateBounds(
        date: LocalDate,
        range: TimeRange,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): Pair<LocalDate, LocalDate> {
        val start = getStartOfRange(date, range, firstDayOfWeek, customDateRange)
        val end = getEndOfRange(date, range, firstDayOfWeek, customDateRange)
        return start to end
    }

    fun getPreviousCustomRange(customDateRange: Pair<LocalDate, LocalDate>): Pair<LocalDate, LocalDate> {
        val days = ChronoUnit.DAYS.between(customDateRange.first, customDateRange.second) + 1
        val prevEnd = customDateRange.first.minusDays(1)
        val prevStart = prevEnd.minusDays((days - 1).coerceAtLeast(0))
        return prevStart to prevEnd
    }

    fun filterByTimeRange(
        transactions: List<Transaction>,
        date: LocalDate,
        range: TimeRange,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): List<Transaction> {
        val (start, end) = getDateBounds(date, range, firstDayOfWeek, customDateRange)
        val startStr = start.format(isoDateFormatter)
        val endStr = end.format(isoDateFormatter)
        return transactions.filter { txn ->
            val d = txn.date.take(10)
            d >= startStr && d <= endStr
        }
    }

    fun getStartOfRange(
        date: LocalDate,
        range: TimeRange,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): LocalDate {
        return when (range) {
            TimeRange.DAILY -> date
            TimeRange.WEEKLY -> date.with(WeekFields.of(firstDayOfWeek, 1).dayOfWeek(), 1)
            TimeRange.MONTHLY -> date.withDayOfMonth(1)
            TimeRange.YEARLY -> date.withDayOfYear(1)
            TimeRange.CUSTOM -> customDateRange?.first ?: date.withDayOfMonth(1)
        }
    }

    fun getEndOfRange(
        date: LocalDate,
        range: TimeRange,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): LocalDate {
        return when (range) {
            TimeRange.DAILY -> date
            TimeRange.WEEKLY -> date.with(WeekFields.of(firstDayOfWeek, 1).dayOfWeek(), 7)
            TimeRange.MONTHLY -> date.withDayOfMonth(date.lengthOfMonth())
            TimeRange.YEARLY -> date.withDayOfYear(date.lengthOfYear())
            TimeRange.CUSTOM -> customDateRange?.second ?: date.withDayOfMonth(date.lengthOfMonth())
        }
    }

    fun formatDateForRange(
        date: LocalDate,
        range: TimeRange,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): String {
        return when (range) {
            TimeRange.DAILY -> date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
            TimeRange.WEEKLY -> {
                val startOfWeek = date.with(WeekFields.of(firstDayOfWeek, 1).dayOfWeek(), 1)
                val endOfWeek = date.with(WeekFields.of(firstDayOfWeek, 1).dayOfWeek(), 7)
                if (startOfWeek.month == endOfWeek.month) {
                    "${startOfWeek.format(DateTimeFormatter.ofPattern("MMM dd"))} - ${endOfWeek.format(DateTimeFormatter.ofPattern("dd, yyyy"))}"
                } else {
                    "${startOfWeek.format(DateTimeFormatter.ofPattern("MMM dd"))} - ${endOfWeek.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))}"
                }
            }
            TimeRange.MONTHLY -> date.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
            TimeRange.YEARLY -> date.format(DateTimeFormatter.ofPattern("yyyy"))
            TimeRange.CUSTOM -> {
                if (customDateRange != null) {
                    val start = customDateRange.first
                    val end = customDateRange.second
                    if (start.year == end.year) {
                        "${start.format(DateTimeFormatter.ofPattern("MMM dd"))} - ${end.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))}"
                    } else {
                        "${start.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))} - ${end.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))}"
                    }
                } else {
                    date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                }
            }
        }
    }

    fun adjustDate(
        date: LocalDate,
        range: TimeRange,
        increment: Boolean,
        customDateRange: Pair<LocalDate, LocalDate>? = null
    ): LocalDate {
        val amount = if (increment) 1L else -1L
        return when (range) {
            TimeRange.DAILY -> date.plusDays(amount)
            TimeRange.WEEKLY -> date.plusWeeks(amount)
            TimeRange.MONTHLY -> date.plusMonths(amount)
            TimeRange.YEARLY -> date.plusYears(amount)
            TimeRange.CUSTOM -> {
                if (customDateRange != null) {
                    val days = ChronoUnit.DAYS.between(customDateRange.first, customDateRange.second) + 1
                    date.plusDays(amount * days)
                } else {
                    date.plusMonths(amount)
                }
            }
        }
    }
}
