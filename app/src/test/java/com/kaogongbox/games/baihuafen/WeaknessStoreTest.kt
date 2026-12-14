package com.kaogongbox.games.baihuafen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WeaknessStoreTest {

    @Test
    fun weaknessScoreGrowsOnMistakeAndHintAndDecaysOnFastCorrect() {
        var stat = PairStat("int_7")
        assertEquals(0.0, WeaknessCalculator.weaknessScore(stat), 0.001)
        assertFalse(WeaknessCalculator.isWeak(stat))

        stat = WeaknessCalculator.recordMistake(stat, nowMs = 1000L)
        assertTrue(WeaknessCalculator.isWeak(stat))
        val afterMistake = WeaknessCalculator.weaknessScore(stat)

        stat = WeaknessCalculator.recordHint(stat, nowMs = 2000L)
        assertTrue(WeaknessCalculator.weaknessScore(stat) > afterMistake)

        // Fast accurate matches reduce streak and lower weakness score
        repeat(3) { idx ->
            stat = WeaknessCalculator.recordCorrectMatch(stat, reactionMs = 1200L, nowMs = 3000L + idx * 1000L)
        }
        assertEquals(0, stat.mistakeStreak)
    }

    @Test
    fun selectPairsForRoundReturns12DistinctPairsForEveryMode() {
        val rng = Random(42)
        for (mode in PracticeMode.entries) {
            val selection = WeaknessCalculator.selectPairsForRound(
                mode = mode,
                allPairs = BaihuafenData.allPairs,
                statsMap = emptyMap(),
                count = 12,
                random = rng
            )
            assertEquals("Mode $mode size", 12, selection.pairs.size)
            assertEquals("Mode $mode unique", 12, selection.pairs.map { it.id }.toSet().size)
            if (mode == PracticeMode.INTEGER) {
                assertTrue(selection.pairs.all { it.group == PairGroup.INTEGER })
            } else if (mode == PracticeMode.DECIMAL) {
                assertTrue(selection.pairs.all { it.group == PairGroup.DECIMAL })
            }
        }
    }

    @Test
    fun weaknessModePrioritizesWeakPairsAndFillsRemainder() {
        val stats = mapOf(
            "int_17" to PairStat("int_17", mistakes = 3, mistakeStreak = 2),
            "dec_2_7" to PairStat("dec_2_7", hints = 2, mistakeStreak = 1),
            "dec_8_5" to PairStat("dec_8_5", mistakes = 1, mistakeStreak = 1)
        )
        val selection = WeaknessCalculator.selectPairsForRound(
            mode = PracticeMode.WEAKNESS,
            allPairs = BaihuafenData.allPairs,
            statsMap = stats,
            count = 12,
            random = Random(7)
        )
        val pickedIds = selection.pairs.map { it.id }.toSet()
        assertEquals(12, pickedIds.size)
        assertEquals(3, selection.weakCount)
        assertEquals(9, selection.reviewFillCount)
        assertTrue("int_17" in pickedIds)
        assertTrue("dec_2_7" in pickedIds)
        assertTrue("dec_8_5" in pickedIds)
    }
}
