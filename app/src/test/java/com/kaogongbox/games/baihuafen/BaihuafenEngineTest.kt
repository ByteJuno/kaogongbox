package com.kaogongbox.games.baihuafen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BaihuafenEngineTest {

    @Test
    fun sameKindSwitchAndSelfTapDeselectDoNotCountAsMistake() {
        val engine = BaihuafenEngine(Random(1))
        val state = engine.startNewRound(PracticeMode.INTEGER, emptyMap())

        val percentTiles = state.tiles.filter { it.kind == TileKind.PERCENT }
        val first = percentTiles[0]
        val second = percentTiles[1]

        assertEquals(TapOutcome.Selected, engine.onTileTap(first.tileId, 500L))
        assertEquals(first.tileId, engine.state.selectedTileId)

        // Tap another percent tile -> switch cleanly
        assertEquals(TapOutcome.Selected, engine.onTileTap(second.tileId, 700L))
        assertEquals(second.tileId, engine.state.selectedTileId)
        assertEquals(0, engine.state.mistakesCount)

        // Tap same tile -> deselect
        assertEquals(TapOutcome.Deselected, engine.onTileTap(second.tileId, 900L))
        assertNull(engine.state.selectedTileId)
        assertEquals(0, engine.state.mistakesCount)
    }

    @Test
    fun mismatchRecordsErrorAndWeakPairsThenClears() {
        val engine = BaihuafenEngine(Random(2))
        val state = engine.startNewRound(PracticeMode.ALL, emptyMap())

        val pctTile = state.tiles.first { it.kind == TileKind.PERCENT }
        val wrongFracTile = state.tiles.first {
            it.kind == TileKind.FRACTION && it.pair.id != pctTile.pair.id
        }

        engine.onTileTap(pctTile.tileId, 400L)
        val outcome = engine.onTileTap(wrongFracTile.tileId, 1100L)
        assertTrue(outcome is TapOutcome.Mismatched)
        val mismatched = outcome as TapOutcome.Mismatched
        assertEquals(pctTile.pair.id, mismatched.firstPair.id)
        assertEquals(wrongFracTile.pair.id, mismatched.secondPair.id)
        assertEquals(1, engine.state.mistakesCount)
        assertEquals(0, engine.state.combo)
        assertTrue(pctTile.pair.id in engine.state.roundWeakPairIds)
        assertTrue(wrongFracTile.pair.id in engine.state.roundWeakPairIds)
        assertEquals(2, engine.state.errorTileIds.size)

        // Tapping during active error shake is ignored until cleared
        assertEquals(TapOutcome.Ignored, engine.onTileTap(pctTile.tileId, 1200L))

        engine.clearTransientError()
        assertTrue(engine.state.errorTileIds.isEmpty())

        // Matching a pair that was previously missed in this round reports wasCleanInRound = false
        val pctPartner = engine.state.tiles.first { it.kind == TileKind.PERCENT && it.pair.id == pctTile.pair.id }
        val fracPartner = engine.state.tiles.first { it.kind == TileKind.FRACTION && it.pair.id == pctTile.pair.id }
        engine.onTileTap(pctPartner.tileId, 1400L)
        val dirtyMatch = engine.onTileTap(fracPartner.tileId, 1800L) as TapOutcome.Matched
        assertFalse(dirtyMatch.wasCleanInRound)
    }

    @Test
    fun hintDoesNotDoubleChargeWhileActive() {
        val engine = BaihuafenEngine(Random(3))
        engine.startNewRound(PracticeMode.DECIMAL, emptyMap())

        val firstHint = engine.requestHint(emptyMap())
        assertTrue(firstHint.newlyConsumed)
        assertEquals(1, engine.state.hintsUsed)

        val secondHint = engine.requestHint(emptyMap())
        assertFalse(secondHint.newlyConsumed)
        assertEquals(firstHint.pairId, secondHint.pairId)
        assertEquals(1, engine.state.hintsUsed)
    }

    @Test
    fun matchingAll12PairsCompletesRoundAndKeeps24Slots() {
        val engine = BaihuafenEngine(Random(4))
        val initial = engine.startNewRound(PracticeMode.ALL, emptyMap())
        assertEquals(24, initial.tiles.size)

        val pairIds = initial.tiles.map { it.pair.id }.distinct()
        assertEquals(12, pairIds.size)

        var elapsed = 1000L
        for ((index, pairId) in pairIds.withIndex()) {
            val pct = engine.state.tiles.first { it.pair.id == pairId && it.kind == TileKind.PERCENT }
            val frac = engine.state.tiles.first { it.pair.id == pairId && it.kind == TileKind.FRACTION }

            assertEquals(TapOutcome.Selected, engine.onTileTap(pct.tileId, elapsed))
            elapsed += 400L
            val outcome = engine.onTileTap(frac.tileId, elapsed)
            assertTrue(outcome is TapOutcome.Matched)
            val matched = outcome as TapOutcome.Matched
            assertEquals(index + 1, matched.combo)
            assertTrue(matched.wasCleanInRound)
            assertEquals(index == pairIds.lastIndex, matched.completed)
            engine.clearTransientMatchFlash()
            elapsed += 500L
        }

        assertTrue(engine.state.isCompleted)
        assertEquals(12, engine.state.matchedCount)
        assertEquals(12, engine.state.maxCombo)
        assertEquals(24, engine.state.tiles.size)
        assertTrue(engine.state.tiles.all { it.cleared })
    }
}
