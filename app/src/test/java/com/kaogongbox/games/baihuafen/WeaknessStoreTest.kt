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

    @Test
    fun pendingReviewsIncrementCapAndOnlyDecrementWhenCleanInRound() {
        var stat = PairStat("dec_2_7")
        stat = WeaknessCalculator.recordMistake(stat, nowMs = 1000L)
        assertEquals(3, stat.pendingReviews)

        stat = WeaknessCalculator.recordHint(stat, nowMs = 2000L)
        assertEquals(5, stat.pendingReviews) // capped at MAX_PENDING_REVIEWS=5

        // Matching within the same dirty round must NOT decrement pendingReviews
        stat = WeaknessCalculator.recordCorrectMatch(
            stat = stat,
            reactionMs = 1200L,
            nowMs = 3000L,
            cleanInRound = false
        )
        assertEquals(5, stat.pendingReviews)

        // Matching cleanly in subsequent rounds decrements by 1 each round
        repeat(5) { idx ->
            stat = WeaknessCalculator.recordCorrectMatch(
                stat = stat,
                reactionMs = 1200L,
                nowMs = 4000L + idx * 1000L,
                cleanInRound = true
            )
        }
        assertEquals(0, stat.pendingReviews)
    }

    @Test
    fun pendingReviewsAreDeterministicallyPushedAcrossAllModes() {
        val stats = mapOf(
            "int_17" to PairStat("int_17", mistakes = 1, pendingReviews = 3),
            "dec_2_7" to PairStat("dec_2_7", mistakes = 1, pendingReviews = 3),
            "dec_8_5" to PairStat("dec_8_5", hints = 1, pendingReviews = 2)
        )

        val allSelection = WeaknessCalculator.selectPairsForRound(
            mode = PracticeMode.ALL,
            allPairs = BaihuafenData.allPairs,
            statsMap = stats,
            count = 12,
            random = Random(9)
        )
        val allIds = allSelection.pairs.map { it.id }.toSet()
        assertEquals(3, allSelection.reviewPushCount)
        assertTrue("int_17" in allIds)
        assertTrue("dec_2_7" in allIds)
        assertTrue("dec_8_5" in allIds)

        val intSelection = WeaknessCalculator.selectPairsForRound(
            mode = PracticeMode.INTEGER,
            allPairs = BaihuafenData.allPairs,
            statsMap = stats,
            count = 12,
            random = Random(10)
        )
        assertEquals(1, intSelection.reviewPushCount)
        assertTrue("int_17" in intSelection.pairs.map { it.id })

        val decSelection = WeaknessCalculator.selectPairsForRound(
            mode = PracticeMode.DECIMAL,
            allPairs = BaihuafenData.allPairs,
            statsMap = stats,
            count = 12,
            random = Random(11)
        )
        assertEquals(2, decSelection.reviewPushCount)
        val decIds = decSelection.pairs.map { it.id }.toSet()
        assertTrue("dec_2_7" in decIds)
        assertTrue("dec_8_5" in decIds)
    }

    @Test
    fun eliminationOrderAndHesitationFlagUnfamiliarPairsUnlessSpeedBlitzed() {
        // Dead-last clear on a normal 28s round flags as unfamiliar & promotes pendingReviews=2
        var stat = PairStat("dec_10_5", pendingReviews = 1)
        stat = WeaknessCalculator.recordCorrectMatch(
            stat = stat,
            reactionMs = 1100L,
            nowMs = 1000L,
            cleanInRound = true,
            matchOrder = 12,
            totalPairs = 12,
            roundElapsedMs = 28000L
        )
        assertEquals(2, stat.lateClearCount)
        assertEquals(2, stat.pendingReviews)
        assertTrue(WeaknessCalculator.isWeak(stat))

        // Early confident match (<4s, slot #2) clears lateClearCount and decrements pendingReviews
        stat = WeaknessCalculator.recordCorrectMatch(
            stat = stat,
            reactionMs = 1500L,
            nowMs = 2000L,
            cleanInRound = true,
            matchOrder = 2,
            totalPairs = 12,
            roundElapsedMs = 22000L
        )
        assertEquals(0, stat.lateClearCount)
        assertEquals(1, stat.pendingReviews)

        // Hesitation >= 4500ms mid-board also promotes pendingReviews to 2
        stat = WeaknessCalculator.recordCorrectMatch(
            stat = stat,
            reactionMs = 5200L,
            nowMs = 3000L,
            cleanInRound = true,
            matchOrder = 5,
            totalPairs = 12,
            roundElapsedMs = 25000L
        )
        assertEquals(2, stat.lateClearCount)
        assertEquals(2, stat.pendingReviews)

        // Speed-blitz (< 18s for 12 pairs) does NOT flag the 12th slot
        var blitzStat = PairStat("int_7", pendingReviews = 1)
        blitzStat = WeaknessCalculator.recordCorrectMatch(
            stat = blitzStat,
            reactionMs = 900L,
            nowMs = 4000L,
            cleanInRound = true,
            matchOrder = 12,
            totalPairs = 12,
            roundElapsedMs = 15000L
        )
        assertEquals(0, blitzStat.lateClearCount)
        assertEquals(0, blitzStat.pendingReviews)
    }
}
