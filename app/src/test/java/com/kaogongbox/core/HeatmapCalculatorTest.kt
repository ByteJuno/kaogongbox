package com.kaogongbox.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HeatmapCalculatorTest {

    @Test
    fun intensityLevelsMapExpectedThresholds() {
        assertEquals(0, HeatmapCalculator.intensityLevel(0))
        assertEquals(1, HeatmapCalculator.intensityLevel(1))
        assertEquals(2, HeatmapCalculator.intensityLevel(2))
        assertEquals(2, HeatmapCalculator.intensityLevel(3))
        assertEquals(3, HeatmapCalculator.intensityLevel(4))
        assertEquals(3, HeatmapCalculator.intensityLevel(6))
        assertEquals(4, HeatmapCalculator.intensityLevel(7))
        assertEquals(4, HeatmapCalculator.intensityLevel(15))
    }

    @Test
    fun builds13WeekMonToSunGridWithTodayAndFutureFlags() {
        val today = LocalDate.of(2026, 12, 16) // Wednesday
        val history = mapOf(
            "2026-12-16" to 4,
            "2026-12-15" to 2,
            "2026-12-17" to 9, // future date must be ignored
            "2026-11-01" to 1,
            "2025-01-01" to 5  // outside 13-week window
        )

        val grid = HeatmapCalculator.buildGrid(history = history, today = today, weeks = 13)
        assertEquals(13, grid.columns.size)
        assertTrue(grid.columns.all { it.days.size == 7 })
        assertTrue(grid.columns.all { it.days.first().date.dayOfWeek == DayOfWeek.MONDAY })
        assertTrue(grid.columns.all { it.days.last().date.dayOfWeek == DayOfWeek.SUNDAY })

        val allCells = grid.columns.flatMap { it.days }
        val todayCell = allCells.single { it.isToday }
        assertEquals(today, todayCell.date)
        assertEquals(4, todayCell.rounds)
        assertEquals(3, todayCell.level)

        val futureCells = allCells.filter { it.date.isAfter(today) }
        assertEquals(4, futureCells.size) // Thu, Fri, Sat, Sun of current week
        assertTrue(futureCells.all { it.isFuture && it.rounds == 0 && it.level == 0 })
        assertFalse(todayCell.isFuture)

        assertEquals(3, grid.activeDays) // Dec 16, Dec 15, Nov 1
        assertEquals(7, grid.totalRoundsInWindow) // 4 + 2 + 1
    }
}
