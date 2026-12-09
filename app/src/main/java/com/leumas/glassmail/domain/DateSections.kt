package com.leumas.glassmail.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class SectionKind { DAY, WEEK, MONTH, YEAR }

/** One collapsible date section in the inbox. [key] is stable, so collapsed state survives refreshes. */
data class DateSection(val key: String, val label: String, val kind: SectionKind)

/**
 * Buckets mail by age: one section per day for the first [dailyDays] days, then per week up to
 * [weeklyWeeks] weeks back, then per month up to [monthlyMonths] months back, then per year.
 */
class DateSectioner(
    private val today: LocalDate,
    dailyDays: Int,
    weeklyWeeks: Int,
    monthlyMonths: Int
) {
    private val dailyDays = dailyDays.coerceAtLeast(1)
    private val weeklyLimit = today.minusWeeks(weeklyWeeks.coerceAtLeast(0).toLong())
    private val monthlyLimit = today.minusMonths(monthlyMonths.coerceAtLeast(0).toLong()).withDayOfMonth(1)

    fun sectionFor(date: LocalDate): DateSection {
        val ageDays = ChronoUnit.DAYS.between(date, today)
        return when {
            ageDays < dailyDays -> DateSection(
                key = "d:$date",
                label = when (ageDays) {
                    0L -> "Today"
                    1L -> "Yesterday"
                    else -> date.format(
                        if (date.year == today.year) DateTimeFormatter.ofPattern("EEEE d MMM") else DateTimeFormatter.ofPattern("EEE d MMM yyyy")
                    )
                },
                kind = SectionKind.DAY
            )
            !date.isBefore(weeklyLimit) -> {
                val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weeksAgo = ChronoUnit.WEEKS.between(monday, today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
                DateSection(
                    key = "w:$monday",
                    label = when (weeksAgo) {
                        0L -> "Earlier this week"
                        1L -> "Last week"
                        else -> "Week of ${monday.format(DateTimeFormatter.ofPattern("d MMM"))}"
                    },
                    kind = SectionKind.WEEK
                )
            }
            !date.isBefore(monthlyLimit) -> DateSection(
                key = "m:${date.year}-${date.monthValue}",
                label = date.format(
                    if (date.year == today.year) DateTimeFormatter.ofPattern("MMMM") else DateTimeFormatter.ofPattern("MMMM yyyy")
                ),
                kind = SectionKind.MONTH
            )
            else -> DateSection(key = "y:${date.year}", label = date.year.toString(), kind = SectionKind.YEAR)
        }
    }
}
