package com.kaogongbox.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class HeatmapCell(
    val date: LocalDate,
    val rounds: Int,
    val level: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class HeatmapWeekColumn(
    val weekIndex: Int,
    val monthLabel: String?,
    val days: List<HeatmapCell>
)

data class HeatmapGrid(
    val columns: List<HeatmapWeekColumn>,
    val activeDays: Int,
    val totalRoundsInWindow: Int
)

/**
 * Pure Kotlin 13-week Mon-Sun check-in heatmap builder.
 */
object HeatmapCalculator {

    fun intensityLevel(rounds: Int): Int = when {
        rounds <= 0 -> 0
        rounds == 1 -> 1
        rounds <= 3 -> 2
        rounds <= 6 -> 3
        else -> 4
    }

    fun buildGrid(
        history: Map<String, Int>,
        today: LocalDate = LocalDate.now(),
        weeks: Int = 13
    ): HeatmapGrid {
        val safeWeeks = weeks.coerceAtLeast(1)
        val currentWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val startMonday = currentWeekMonday.minusWeeks((safeWeeks - 1).toLong())

        val weekMondays = (0 until safeWeeks).map { idx ->
            startMonday.plusWeeks(idx.toLong())
        }

        var activeDays = 0
        var totalRounds = 0

        val columns = weekMondays.mapIndexed { weekIdx, monday ->
            val prevMonth = if (weekIdx > 0) weekMondays[weekIdx - 1].monthValue else null
            val nextMonth = if (weekIdx + 1 < weekMondays.size) weekMondays[weekIdx + 1].monthValue else null
            val monthLabel = when {
                weekIdx == 0 && (nextMonth == null || nextMonth == monday.monthValue) -> "${monday.monthValue}月"
                prevMonth != null && monday.monthValue != prevMonth -> "${monday.monthValue}月"
                else -> null
            }

            val days = (0 until 7).map { dayOffset ->
                val date = monday.plusDays(dayOffset.toLong())
                val isFuture = date.isAfter(today)
                val rounds = if (isFuture) 0 else (history[date.toString()] ?: 0).coerceAtLeast(0)
                if (!isFuture && rounds > 0) {
                    activeDays++
                    totalRounds += rounds
                }
                HeatmapCell(
                    date = date,
                    rounds = rounds,
                    level = if (isFuture) 0 else intensityLevel(rounds),
                    isToday = date == today,
                    isFuture = isFuture
                )
            }
            HeatmapWeekColumn(
                weekIndex = weekIdx,
                monthLabel = monthLabel,
                days = days
            )
        }

        return HeatmapGrid(
            columns = columns,
            activeDays = activeDays,
            totalRoundsInWindow = totalRounds
        )
    }
}
