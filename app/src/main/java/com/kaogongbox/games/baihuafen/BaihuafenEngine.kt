package com.kaogongbox.games.baihuafen

import kotlin.random.Random

enum class TileKind {
    PERCENT,
    FRACTION
}

data class BoardTile(
    val tileId: String,
    val pair: BaihuafenPair,
    val kind: TileKind,
    val cleared: Boolean = false
)

data class GameState(
    val mode: PracticeMode,
    val tiles: List<BoardTile>,
    val selectedTileId: String? = null,
    val errorTileIds: Set<String> = emptySet(),
    val justMatchedTileIds: Set<String> = emptySet(),
    val hintPairId: String? = null,
    val matchedCount: Int = 0,
    val totalPairs: Int = 12,
    val hintsUsed: Int = 0,
    val mistakesCount: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val roundWeakPairIds: Set<String> = emptySet(),
    val roundLatePairIds: List<String> = emptyList(),
    val weakIncludedCount: Int = 0,
    val reviewPushCount: Int = 0,
    val isCompleted: Boolean = false
) {
    val accuracyPercent: Int
        get() {
            val totalAttempts = matchedCount + mistakesCount
            return if (totalAttempts == 0) 100 else ((matchedCount * 100f) / totalAttempts).toInt()
        }
}

sealed class TapOutcome {
    data object Ignored : TapOutcome()
    data object Selected : TapOutcome()
    data object Deselected : TapOutcome()
    data class Matched(
        val pairId: String,
        val tileIds: Set<String>,
        val combo: Int,
        val reactionMs: Long,
        val matchOrder: Int,
        val totalPairs: Int,
        val wasCleanInRound: Boolean,
        val suspectedByOrder: Boolean,
        val completed: Boolean
    ) : TapOutcome()

    data class Mismatched(
        val tileIds: Set<String>,
        val pairIds: Set<String>,
        val firstPair: BaihuafenPair,
        val secondPair: BaihuafenPair
    ) : TapOutcome()
}

data class HintResult(
    val pairId: String?,
    val newlyConsumed: Boolean
)

/**
 * Pure Kotlin state machine for the 4x6 Baihuafen matching board.
 * Keeps cleared tile slots in place so spatial coordinates never jump mid-round.
 */
class BaihuafenEngine(
    private val random: Random = Random
) {
    var state: GameState = createInitialState(PracticeMode.ALL, emptyMap())
        private set

    private var lastMatchElapsedMs: Long = 0L

    fun startNewRound(
        mode: PracticeMode,
        statsMap: Map<String, PairStat>,
        allPairs: List<BaihuafenPair> = BaihuafenData.allPairs
    ): GameState {
        lastMatchElapsedMs = 0L
        state = createInitialState(mode, statsMap, allPairs)
        return state
    }

    private fun createInitialState(
        mode: PracticeMode,
        statsMap: Map<String, PairStat>,
        allPairs: List<BaihuafenPair> = BaihuafenData.allPairs
    ): GameState {
        val selection = WeaknessCalculator.selectPairsForRound(
            mode = mode,
            allPairs = allPairs,
            statsMap = statsMap,
            count = 12,
            random = random
        )
        val rawTiles = buildList(selection.pairs.size * 2) {
            for (pair in selection.pairs) {
                add(BoardTile(tileId = "${pair.id}_pct", pair = pair, kind = TileKind.PERCENT))
                add(BoardTile(tileId = "${pair.id}_frac", pair = pair, kind = TileKind.FRACTION))
            }
        }.shuffled(random)

        return GameState(
            mode = mode,
            tiles = rawTiles,
            totalPairs = selection.pairs.size,
            weakIncludedCount = selection.weakCount,
            reviewPushCount = selection.reviewPushCount
        )
    }

    fun onTileTap(tileId: String, currentElapsedMs: Long): TapOutcome {
        if (state.isCompleted || state.errorTileIds.isNotEmpty()) {
            return TapOutcome.Ignored
        }
        val tapped = state.tiles.firstOrNull { it.tileId == tileId } ?: return TapOutcome.Ignored
        if (tapped.cleared || tapped.tileId in state.justMatchedTileIds) {
            return TapOutcome.Ignored
        }

        val currentSelectedId = state.selectedTileId
        if (currentSelectedId == null) {
            state = state.copy(selectedTileId = tileId)
            return TapOutcome.Selected
        }

        if (currentSelectedId == tileId) {
            state = state.copy(selectedTileId = null)
            return TapOutcome.Deselected
        }

        val selected = state.tiles.firstOrNull { it.tileId == currentSelectedId }
        if (selected == null || selected.cleared) {
            state = state.copy(selectedTileId = tileId)
            return TapOutcome.Selected
        }

        // Tapping another tile of the same type cleanly switches selection instead of penalizing
        if (selected.kind == tapped.kind) {
            state = state.copy(selectedTileId = tileId)
            return TapOutcome.Selected
        }

        // Opposite types: evaluate pair match
        if (selected.pair.id == tapped.pair.id) {
            val matchedPairId = tapped.pair.id
            val matchedIds = setOf(selected.tileId, tapped.tileId)
            val newMatchedCount = state.matchedCount + 1
            val newCombo = state.combo + 1
            val newMaxCombo = maxOf(state.maxCombo, newCombo)
            val completed = newMatchedCount >= state.totalPairs
            val reactionMs = (currentElapsedMs - lastMatchElapsedMs).coerceAtLeast(300L)
            lastMatchElapsedMs = currentElapsedMs
            val wasCleanInRound = matchedPairId !in state.roundWeakPairIds
            val suspectedByOrder = WeaknessCalculator.isSuspectedByOrder(
                matchOrder = newMatchedCount,
                totalPairs = state.totalPairs,
                reactionMs = reactionMs,
                roundElapsedMs = currentElapsedMs
            )
            val updatedLateIds = if (
                suspectedByOrder &&
                wasCleanInRound &&
                matchedPairId !in state.roundLatePairIds
            ) {
                state.roundLatePairIds + matchedPairId
            } else {
                state.roundLatePairIds
            }

            val updatedTiles = state.tiles.map { tile ->
                if (tile.tileId in matchedIds) tile.copy(cleared = true) else tile
            }
            state = state.copy(
                tiles = updatedTiles,
                selectedTileId = null,
                justMatchedTileIds = matchedIds,
                hintPairId = if (state.hintPairId == matchedPairId) null else state.hintPairId,
                matchedCount = newMatchedCount,
                combo = newCombo,
                maxCombo = newMaxCombo,
                roundLatePairIds = updatedLateIds,
                isCompleted = completed
            )
            return TapOutcome.Matched(
                pairId = matchedPairId,
                tileIds = matchedIds,
                combo = newCombo,
                reactionMs = reactionMs,
                matchOrder = newMatchedCount,
                totalPairs = state.totalPairs,
                wasCleanInRound = wasCleanInRound,
                suspectedByOrder = suspectedByOrder,
                completed = completed
            )
        } else {
            val errorIds = setOf(selected.tileId, tapped.tileId)
            val weakIds = setOf(selected.pair.id, tapped.pair.id)
            state = state.copy(
                selectedTileId = null,
                errorTileIds = errorIds,
                mistakesCount = state.mistakesCount + 1,
                combo = 0,
                roundWeakPairIds = state.roundWeakPairIds + weakIds
            )
            return TapOutcome.Mismatched(
                tileIds = errorIds,
                pairIds = weakIds,
                firstPair = selected.pair,
                secondPair = tapped.pair
            )
        }
    }

    fun clearTransientError() {
        if (state.errorTileIds.isNotEmpty()) {
            state = state.copy(errorTileIds = emptySet())
        }
    }

    fun clearTransientMatchFlash() {
        if (state.justMatchedTileIds.isNotEmpty()) {
            state = state.copy(justMatchedTileIds = emptySet())
        }
    }

    fun requestHint(statsMap: Map<String, PairStat>): HintResult {
        if (state.isCompleted) return HintResult(null, newlyConsumed = false)

        val activeHintId = state.hintPairId
        if (activeHintId != null && state.tiles.any { it.pair.id == activeHintId && !it.cleared }) {
            return HintResult(activeHintId, newlyConsumed = false)
        }

        val unmatchedPairs = state.tiles
            .filter { !it.cleared }
            .map { it.pair }
            .distinctBy { it.id }

        if (unmatchedPairs.isEmpty()) return HintResult(null, newlyConsumed = false)

        val chosenPair = unmatchedPairs
            .sortedWith(
                compareByDescending<BaihuafenPair> { pair ->
                    WeaknessCalculator.weaknessScore(statsMap[pair.id] ?: PairStat(pair.id))
                }.thenBy { random.nextDouble() }
            )
            .first()

        state = state.copy(
            hintPairId = chosenPair.id,
            hintsUsed = state.hintsUsed + 1,
            roundWeakPairIds = state.roundWeakPairIds + chosenPair.id
        )
        return HintResult(chosenPair.id, newlyConsumed = true)
    }
}
