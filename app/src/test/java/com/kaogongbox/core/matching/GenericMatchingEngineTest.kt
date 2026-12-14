package com.kaogongbox.core.matching

import com.kaogongbox.games.formulas.FormulaData
import com.kaogongbox.games.powers.PowersData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GenericMatchingEngineTest {

    @Test
    fun pendingReviewsPushDeterministicallyAcrossModesAndOnlyDecrementWhenClean() {
        var stat = MatchPairStat("sq_17")
        stat = GenericWeaknessCalculator.recordMistake(stat, 1000L)
        assertEquals(3, stat.pendingReviews)

        stat = GenericWeaknessCalculator.recordHint(stat, 2000L)
        assertEquals(5, stat.pendingReviews)

        stat = GenericWeaknessCalculator.recordCorrectMatch(stat, 1000L, 3000L, cleanInRound = false)
        assertEquals(5, stat.pendingReviews)

        repeat(5) { idx ->
            stat = GenericWeaknessCalculator.recordCorrectMatch(stat, 1000L, 4000L + idx * 1000L, cleanInRound = true)
        }
        assertEquals(0, stat.pendingReviews)

        val selection = GenericWeaknessCalculator.selectPairsForRound(
            mode = PowersData.modes.first(),
            allPairs = PowersData.allPairs,
            statsMap = mapOf("sq_17" to MatchPairStat("sq_17", mistakes = 1, pendingReviews = 3)),
            count = 12,
            random = Random(5)
        )
        assertEquals(1, selection.reviewPushCount)
        assertTrue("sq_17" in selection.pairs.map { it.id })
    }

    @Test
    fun engineCompletesBoth12PairAnd9PairBoardsCleanly() {
        val powersEngine = GenericMatchingEngine(PowersData.allPairs, pairsPerRound = 12, random = Random(10))
        val powersState = powersEngine.startNewRound(PowersData.modes.first(), emptyMap())
        assertEquals(24, powersState.tiles.size)
        assertEquals(12, powersState.totalPairs)

        val formulaEngine = GenericMatchingEngine(FormulaData.allPairs, pairsPerRound = 9, random = Random(11))
        val formulaState = formulaEngine.startNewRound(FormulaData.modes.first(), emptyMap())
        assertEquals(18, formulaState.tiles.size)
        assertEquals(9, formulaState.totalPairs)

        val pairIds = formulaState.tiles.map { it.item.id }.distinct()
        var elapsed = 1000L
        for ((idx, id) in pairIds.withIndex()) {
            val left = formulaEngine.state.tiles.first { it.item.id == id && it.side == GenericTileSide.LEFT }
            val right = formulaEngine.state.tiles.first { it.item.id == id && it.side == GenericTileSide.RIGHT }
            assertEquals(GenericTapOutcome.Selected, formulaEngine.onTileTap(left.tileId, elapsed))
            elapsed += 400L
            val out = formulaEngine.onTileTap(right.tileId, elapsed) as GenericTapOutcome.Matched
            assertTrue(out.wasCleanInRound)
            assertEquals(idx == pairIds.lastIndex, out.completed)
            formulaEngine.clearTransientMatchFlash()
            elapsed += 400L
        }
        assertTrue(formulaEngine.state.isCompleted)
        assertFalse(formulaEngine.state.tiles.any { !it.cleared })
    }
}
