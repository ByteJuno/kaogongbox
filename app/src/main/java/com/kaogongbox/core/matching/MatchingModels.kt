package com.kaogongbox.core.matching

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.kaogongbox.core.BoxStorage
import org.json.JSONObject
import kotlin.random.Random

data class MatchPairItem(
    val id: String,
    val leftText: String,
    val rightText: String,
    val groupId: String,
    val groupLabel: String,
    val mnemonicTag: String,
    val memoryGuide: String
)

data class MatchModeOption(
    val id: String,
    val label: String,
    val groupIdFilter: String? = null,
    val isWeaknessMode: Boolean = false
)

data class MatchPairStat(
    val pairId: String,
    val attempts: Int = 0,
    val mistakes: Int = 0,
    val hints: Int = 0,
    val avgMatchMs: Long = 0L,
    val mistakeStreak: Int = 0,
    val lastPracticedAt: Long = 0L,
    val pendingReviews: Int = 0,
    val lateClearCount: Int = 0
)

data class GenericRoundSelection(
    val pairs: List<MatchPairItem>,
    val weakCount: Int,
    val reviewFillCount: Int,
    val reviewPushCount: Int
)

/**
 * Shared weakness scoring, EMA reaction tracking, and deterministic multi-round push selection
 * usable by any pair-matching or 2-choice/quiz mini-game.
 */
object GenericWeaknessCalculator {
    const val WEAK_THRESHOLD = 3.0
    const val MISTAKE_REVIEW_PUSH = 3
    const val HINT_REVIEW_PUSH = 2
    const val MAX_PENDING_REVIEWS = 5
    const val HESITATION_MS = 4500L
    const val SPEED_BLITZ_PER_PAIR_MS = 1500L

    fun weaknessScore(stat: MatchPairStat): Double {
        if (
            stat.attempts == 0 &&
            stat.mistakes == 0 &&
            stat.hints == 0 &&
            stat.pendingReviews == 0 &&
            stat.lateClearCount == 0
        ) {
            return 0.0
        }
        val slowPenalty = ((stat.avgMatchMs - 3500L).coerceAtLeast(0L) / 1000.0).coerceAtMost(6.0)
        val masteryBonus = if (
            stat.mistakeStreak == 0 &&
            stat.pendingReviews == 0 &&
            stat.lateClearCount == 0 &&
            stat.attempts >= 3 &&
            stat.avgMatchMs in 1L..2500L
        ) {
            2.5
        } else {
            0.0
        }
        val raw = stat.mistakes * 3.0 +
            stat.hints * 2.5 +
            stat.mistakeStreak * 4.0 +
            stat.pendingReviews * 2.5 +
            stat.lateClearCount * 1.8 +
            slowPenalty -
            masteryBonus
        return raw.coerceAtLeast(0.0)
    }

    fun isWeak(stat: MatchPairStat): Boolean =
        stat.pendingReviews > 0 || stat.lateClearCount >= 2 || weaknessScore(stat) >= WEAK_THRESHOLD

    fun isSuspectedByOrder(
        matchOrder: Int,
        totalPairs: Int,
        reactionMs: Long,
        roundElapsedMs: Long
    ): Boolean {
        val isSpeedBlitz = roundElapsedMs < totalPairs * SPEED_BLITZ_PER_PAIR_MS
        val isTail = !isSpeedBlitz && matchOrder >= totalPairs - 1
        val isHesitated = matchOrder < totalPairs && reactionMs >= HESITATION_MS
        return isTail || isHesitated
    }

    fun recordCorrectMatch(
        stat: MatchPairStat,
        reactionMs: Long,
        nowMs: Long,
        cleanInRound: Boolean = true,
        matchOrder: Int = 1,
        totalPairs: Int = 12,
        roundElapsedMs: Long = 30000L
    ): MatchPairStat {
        val clampedReaction = reactionMs.coerceIn(300L, 15000L)
        val isSpeedBlitz = roundElapsedMs < totalPairs * SPEED_BLITZ_PER_PAIR_MS
        val isDeadLast = !isSpeedBlitz && matchOrder >= totalPairs
        val isNearLast = !isSpeedBlitz && matchOrder == totalPairs - 1
        val isHesitated = matchOrder < totalPairs && reactionMs >= HESITATION_MS

        val nextAvg = if (isDeadLast) {
            if (stat.avgMatchMs <= 0L) 3500L else stat.avgMatchMs
        } else if (stat.avgMatchMs <= 0L) {
            clampedReaction
        } else {
            ((stat.avgMatchMs * 7 + clampedReaction * 3) / 10)
        }

        val nextLate = when {
            !cleanInRound -> stat.lateClearCount
            isDeadLast || isHesitated -> (stat.lateClearCount + 2).coerceAtMost(6)
            isNearLast -> (stat.lateClearCount + 1).coerceAtMost(6)
            clampedReaction < 4000L -> (stat.lateClearCount - 2).coerceAtLeast(0)
            else -> stat.lateClearCount
        }

        val nextPending = when {
            !cleanInRound -> stat.pendingReviews
            isDeadLast || isNearLast || isHesitated -> {
                if (nextLate >= 2) maxOf(stat.pendingReviews, 2) else stat.pendingReviews
            }
            else -> (stat.pendingReviews - 1).coerceAtLeast(0)
        }

        val streakDecay = if (clampedReaction < 2500L && !isDeadLast && !isNearLast) 2 else 1
        return stat.copy(
            attempts = stat.attempts + 1,
            avgMatchMs = nextAvg,
            mistakeStreak = (stat.mistakeStreak - streakDecay).coerceAtLeast(0),
            lastPracticedAt = nowMs,
            pendingReviews = nextPending,
            lateClearCount = nextLate
        )
    }

    fun recordMistake(stat: MatchPairStat, nowMs: Long): MatchPairStat {
        return stat.copy(
            mistakes = stat.mistakes + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs,
            pendingReviews = (stat.pendingReviews + MISTAKE_REVIEW_PUSH).coerceAtMost(MAX_PENDING_REVIEWS)
        )
    }

    fun recordHint(stat: MatchPairStat, nowMs: Long): MatchPairStat {
        return stat.copy(
            hints = stat.hints + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs,
            pendingReviews = (stat.pendingReviews + HINT_REVIEW_PUSH).coerceAtMost(MAX_PENDING_REVIEWS)
        )
    }

    fun selectPairsForRound(
        mode: MatchModeOption,
        allPairs: List<MatchPairItem>,
        statsMap: Map<String, MatchPairStat>,
        count: Int,
        random: Random = Random
    ): GenericRoundSelection {
        val standardPushCap = minOf(count / 2, 6).coerceAtLeast(1)

        if (mode.isWeaknessMode) {
            val pushed = pickPendingReviews(allPairs, statsMap, count, random)
            val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }

            val scoredRemaining = allPairs
                .filter { it.id !in pushedIds }
                .map { item ->
                    val stat = statsMap[item.id] ?: MatchPairStat(item.id)
                    Triple(item, stat, weaknessScore(stat))
                }

            val extraWeak = scoredRemaining
                .filter { isWeak(it.second) }
                .sortedWith(
                    compareByDescending<Triple<MatchPairItem, MatchPairStat, Double>> {
                        (it.third / 2.0).toInt()
                    }.thenBy { random.nextDouble() }
                )
                .map { it.first }
                .take((count - pushed.size).coerceAtLeast(0))

            val picked = (pushed + extraWeak).toMutableList()
            val weakCount = picked.size
            var fillCount = 0
            if (picked.size < count) {
                val usedIds = picked.mapTo(mutableSetOf()) { it.id }
                val fillCandidates = scoredRemaining
                    .filter { it.first.id !in usedIds }
                    .sortedWith(
                        compareBy<Triple<MatchPairItem, MatchPairStat, Double>> { it.second.attempts }
                            .thenByDescending { it.third }
                            .thenBy { random.nextDouble() }
                    )
                    .map { it.first }
                    .take(count - picked.size)
                fillCount = fillCandidates.size
                picked.addAll(fillCandidates)
            }
            return GenericRoundSelection(picked.shuffled(random), weakCount, fillCount, pushed.size)
        }

        val pool = if (mode.groupIdFilter != null) {
            allPairs.filter { it.groupId == mode.groupIdFilter }
        } else {
            allPairs
        }

        val pushed = pickPendingReviews(pool, statsMap, minOf(count, standardPushCap), random)
        val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }
        val remainingPool = pool.filter { it.id !in pushedIds }

        val filled = if (mode.groupIdFilter == null) {
            // Balance groups when sampling in ALL mode while keeping all pushed reviews
            val groups = remainingPool.groupBy { it.groupId }
            if (groups.size >= 2) {
                val needed = (count - pushed.size).coerceAtLeast(0)
                val perGroupQuota = needed / groups.size
                var remainder = needed % groups.size
                val combined = mutableListOf<MatchPairItem>()
                for ((_, groupItems) in groups) {
                    val take = perGroupQuota + if (remainder > 0) 1 else 0
                    if (remainder > 0) remainder--
                    combined.addAll(weightedSample(groupItems, statsMap, take, random))
                }
                if (combined.size < needed) {
                    val used = combined.mapTo(mutableSetOf()) { it.id }
                    combined.addAll(
                        weightedSample(
                            remainingPool.filter { it.id !in used },
                            statsMap,
                            needed - combined.size,
                            random
                        )
                    )
                }
                combined
            } else {
                weightedSample(remainingPool, statsMap, (count - pushed.size).coerceAtLeast(0), random)
            }
        } else {
            weightedSample(remainingPool, statsMap, (count - pushed.size).coerceAtLeast(0), random)
        }

        val picked = (pushed + filled).take(count).shuffled(random)
        val weakCount = picked.count { isWeak(statsMap[it.id] ?: MatchPairStat(it.id)) }
        return GenericRoundSelection(picked, weakCount, 0, pushed.size)
    }

    private fun pickPendingReviews(
        pool: List<MatchPairItem>,
        statsMap: Map<String, MatchPairStat>,
        limit: Int,
        random: Random
    ): List<MatchPairItem> {
        if (limit <= 0) return emptyList()
        return pool
            .map { item -> item to (statsMap[item.id] ?: MatchPairStat(item.id)) }
            .filter { it.second.pendingReviews > 0 }
            .sortedWith(
                compareByDescending<Pair<MatchPairItem, MatchPairStat>> { it.second.pendingReviews }
                    .thenByDescending { weaknessScore(it.second) }
                    .thenBy { random.nextDouble() }
            )
            .map { it.first }
            .take(limit)
    }

    private fun weightedSample(
        pool: List<MatchPairItem>,
        statsMap: Map<String, MatchPairStat>,
        count: Int,
        random: Random
    ): List<MatchPairItem> {
        if (count <= 0 || pool.isEmpty()) return emptyList()
        if (pool.size <= count) return pool.shuffled(random)
        val remaining = pool.toMutableList()
        val picked = ArrayList<MatchPairItem>(count)
        repeat(count) {
            val weights = remaining.map { item ->
                val stat = statsMap[item.id] ?: MatchPairStat(item.id)
                val score = weaknessScore(stat)
                val unseenBoost = if (stat.attempts == 0) 1.2 else 0.0
                (1.0 + score * 0.6 + unseenBoost).coerceAtLeast(0.2)
            }
            val totalWeight = weights.sum()
            var r = random.nextDouble() * totalWeight
            var chosenIndex = remaining.lastIndex
            for (i in weights.indices) {
                r -= weights[i]
                if (r <= 0.0) {
                    chosenIndex = i
                    break
                }
            }
            picked.add(remaining.removeAt(chosenIndex))
        }
        return picked
    }
}

/**
 * Reusable namespaced persistence store for any mini-game backed by MatchPairItem.
 */
class GenericPairStatsStore(
    private val gameId: String,
    private val allPairs: List<MatchPairItem>
) {
    private val keyPairStats = "pair_stats"
    private val keyBestTimes = "best_times"
    private val keyTotalRounds = "total_rounds"

    private val statsMap = mutableMapOf<String, MatchPairStat>()
    private val bestTimesMs = mutableMapOf<String, Long>()
    private var roundsCompleted = 0

    var statsRevision by mutableIntStateOf(0)
        private set

    fun init() {
        statsMap.clear()
        bestTimesMs.clear()
        roundsCompleted = 0

        BoxStorage.getGameString(gameId, keyPairStats)?.let { raw ->
            runCatching {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val pairId = keys.next()
                    val obj = root.optJSONObject(pairId) ?: continue
                    statsMap[pairId] = MatchPairStat(
                        pairId = pairId,
                        attempts = obj.optInt("attempts", 0),
                        mistakes = obj.optInt("mistakes", 0),
                        hints = obj.optInt("hints", 0),
                        avgMatchMs = obj.optLong("avgMatchMs", 0L),
                        mistakeStreak = obj.optInt("mistakeStreak", 0),
                        lastPracticedAt = obj.optLong("lastPracticedAt", 0L),
                        pendingReviews = obj.optInt("pendingReviews", 0),
                        lateClearCount = obj.optInt("lateClearCount", 0)
                    )
                }
            }
        }

        BoxStorage.getGameString(gameId, keyBestTimes)?.let { raw ->
            runCatching {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val modeId = keys.next()
                    val value = root.optLong(modeId, 0L)
                    if (value > 0L) bestTimesMs[modeId] = value
                }
            }
        }

        BoxStorage.getGameString(gameId, keyTotalRounds)?.toIntOrNull()?.let {
            roundsCompleted = it.coerceAtLeast(0)
        }
        statsRevision++
    }

    fun snapshot(): Map<String, MatchPairStat> = statsMap.toMap()

    fun statFor(pairId: String): MatchPairStat = statsMap[pairId] ?: MatchPairStat(pairId)

    fun weakPairCount(): Int = allPairs.count { item ->
        GenericWeaknessCalculator.isWeak(statFor(item.id))
    }

    fun pendingReviewPairCount(): Int = allPairs.count { item ->
        statFor(item.id).pendingReviews > 0
    }

    fun getBestTimeMs(modeId: String): Long? = bestTimesMs[modeId]

    fun totalRounds(): Int = roundsCompleted

    fun recordCorrectMatch(
        pairId: String,
        reactionMs: Long,
        cleanInRound: Boolean = true,
        matchOrder: Int = 1,
        totalPairs: Int = 12,
        roundElapsedMs: Long = 30000L,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val updated = GenericWeaknessCalculator.recordCorrectMatch(
            stat = statFor(pairId),
            reactionMs = reactionMs,
            nowMs = nowMs,
            cleanInRound = cleanInRound,
            matchOrder = matchOrder,
            totalPairs = totalPairs,
            roundElapsedMs = roundElapsedMs
        )
        statsMap[pairId] = updated
        persistPairStats()
        statsRevision++
    }

    fun recordMistake(pairId: String, nowMs: Long = System.currentTimeMillis()) {
        val updated = GenericWeaknessCalculator.recordMistake(statFor(pairId), nowMs)
        statsMap[pairId] = updated
        persistPairStats()
        statsRevision++
    }

    fun recordHint(pairId: String, nowMs: Long = System.currentTimeMillis()) {
        val updated = GenericWeaknessCalculator.recordHint(statFor(pairId), nowMs)
        statsMap[pairId] = updated
        persistPairStats()
        statsRevision++
    }

    fun recordRoundResult(modeId: String, elapsedMs: Long): Boolean {
        roundsCompleted += 1
        BoxStorage.putGameString(gameId, keyTotalRounds, roundsCompleted.toString())
        BoxStorage.recordRoundCompleted()

        val prevBest = bestTimesMs[modeId]
        val isNewBest = elapsedMs > 0L && (prevBest == null || elapsedMs < prevBest)
        if (isNewBest) {
            bestTimesMs[modeId] = elapsedMs
            val json = JSONObject()
            bestTimesMs.forEach { (k, v) -> json.put(k, v) }
            BoxStorage.putGameString(gameId, keyBestTimes, json.toString())
        }
        statsRevision++
        return isNewBest
    }

    fun clearAllStats() {
        statsMap.clear()
        bestTimesMs.clear()
        roundsCompleted = 0
        BoxStorage.removeGameKey(gameId, keyPairStats)
        BoxStorage.removeGameKey(gameId, keyBestTimes)
        BoxStorage.removeGameKey(gameId, keyTotalRounds)
        statsRevision++
    }

    private fun persistPairStats() {
        val root = JSONObject()
        statsMap.forEach { (pairId, stat) ->
            val obj = JSONObject().apply {
                put("attempts", stat.attempts)
                put("mistakes", stat.mistakes)
                put("hints", stat.hints)
                put("avgMatchMs", stat.avgMatchMs)
                put("mistakeStreak", stat.mistakeStreak)
                put("lastPracticedAt", stat.lastPracticedAt)
                put("pendingReviews", stat.pendingReviews)
                put("lateClearCount", stat.lateClearCount)
            }
            root.put(pairId, obj)
        }
        BoxStorage.putGameString(gameId, keyPairStats, root.toString())
    }
}

enum class GenericTileSide {
    LEFT,
    RIGHT
}

data class GenericBoardTile(
    val tileId: String,
    val item: MatchPairItem,
    val side: GenericTileSide,
    val cleared: Boolean = false
) {
    val displayText: String
        get() = if (side == GenericTileSide.LEFT) item.leftText else item.rightText
}

data class GenericGameState(
    val mode: MatchModeOption,
    val tiles: List<GenericBoardTile>,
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

sealed class GenericTapOutcome {
    data object Ignored : GenericTapOutcome()
    data object Selected : GenericTapOutcome()
    data object Deselected : GenericTapOutcome()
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
    ) : GenericTapOutcome()

    data class Mismatched(
        val tileIds: Set<String>,
        val pairIds: Set<String>,
        val firstItem: MatchPairItem,
        val secondItem: MatchPairItem
    ) : GenericTapOutcome()
}

data class GenericHintResult(
    val pairId: String?,
    val newlyConsumed: Boolean
)

class GenericMatchingEngine(
    private val allPairs: List<MatchPairItem>,
    private val pairsPerRound: Int,
    private val random: Random = Random
) {
    var state: GenericGameState = GenericGameState(
        mode = MatchModeOption("all", "全部混合"),
        tiles = emptyList(),
        totalPairs = pairsPerRound
    )
        private set

    private var lastMatchElapsedMs: Long = 0L

    fun startNewRound(
        mode: MatchModeOption,
        statsMap: Map<String, MatchPairStat>
    ): GenericGameState {
        lastMatchElapsedMs = 0L
        val selection = GenericWeaknessCalculator.selectPairsForRound(
            mode = mode,
            allPairs = allPairs,
            statsMap = statsMap,
            count = pairsPerRound,
            random = random
        )
        val rawTiles = buildList(selection.pairs.size * 2) {
            for (item in selection.pairs) {
                add(GenericBoardTile("${item.id}_L", item, GenericTileSide.LEFT))
                add(GenericBoardTile("${item.id}_R", item, GenericTileSide.RIGHT))
            }
        }.shuffled(random)

        state = GenericGameState(
            mode = mode,
            tiles = rawTiles,
            totalPairs = selection.pairs.size,
            weakIncludedCount = selection.weakCount,
            reviewPushCount = selection.reviewPushCount
        )
        return state
    }

    fun onTileTap(tileId: String, currentElapsedMs: Long): GenericTapOutcome {
        if (state.isCompleted || state.errorTileIds.isNotEmpty()) {
            return GenericTapOutcome.Ignored
        }
        val tapped = state.tiles.firstOrNull { it.tileId == tileId } ?: return GenericTapOutcome.Ignored
        if (tapped.cleared || tapped.tileId in state.justMatchedTileIds) {
            return GenericTapOutcome.Ignored
        }

        val currentSelectedId = state.selectedTileId
        if (currentSelectedId == null) {
            state = state.copy(selectedTileId = tileId)
            return GenericTapOutcome.Selected
        }

        if (currentSelectedId == tileId) {
            state = state.copy(selectedTileId = null)
            return GenericTapOutcome.Deselected
        }

        val selected = state.tiles.firstOrNull { it.tileId == currentSelectedId }
        if (selected == null || selected.cleared) {
            state = state.copy(selectedTileId = tileId)
            return GenericTapOutcome.Selected
        }

        if (selected.side == tapped.side) {
            state = state.copy(selectedTileId = tileId)
            return GenericTapOutcome.Selected
        }

        if (selected.item.id == tapped.item.id) {
            val matchedPairId = tapped.item.id
            val matchedIds = setOf(selected.tileId, tapped.tileId)
            val newMatchedCount = state.matchedCount + 1
            val newCombo = state.combo + 1
            val newMaxCombo = maxOf(state.maxCombo, newCombo)
            val completed = newMatchedCount >= state.totalPairs
            val reactionMs = (currentElapsedMs - lastMatchElapsedMs).coerceAtLeast(300L)
            lastMatchElapsedMs = currentElapsedMs
            val wasCleanInRound = matchedPairId !in state.roundWeakPairIds
            val suspectedByOrder = GenericWeaknessCalculator.isSuspectedByOrder(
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
            return GenericTapOutcome.Matched(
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
            val weakIds = setOf(selected.item.id, tapped.item.id)
            state = state.copy(
                selectedTileId = null,
                errorTileIds = errorIds,
                mistakesCount = state.mistakesCount + 1,
                combo = 0,
                roundWeakPairIds = state.roundWeakPairIds + weakIds
            )
            return GenericTapOutcome.Mismatched(
                tileIds = errorIds,
                pairIds = weakIds,
                firstItem = selected.item,
                secondItem = tapped.item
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

    fun requestHint(statsMap: Map<String, MatchPairStat>): GenericHintResult {
        if (state.isCompleted) return GenericHintResult(null, newlyConsumed = false)

        val activeHintId = state.hintPairId
        if (activeHintId != null && state.tiles.any { it.item.id == activeHintId && !it.cleared }) {
            return GenericHintResult(activeHintId, newlyConsumed = false)
        }

        val unmatchedPairs = state.tiles
            .filter { !it.cleared }
            .map { it.item }
            .distinctBy { it.id }

        if (unmatchedPairs.isEmpty()) return GenericHintResult(null, newlyConsumed = false)

        val chosenItem = unmatchedPairs
            .sortedWith(
                compareByDescending<MatchPairItem> { item ->
                    GenericWeaknessCalculator.weaknessScore(statsMap[item.id] ?: MatchPairStat(item.id))
                }.thenBy { random.nextDouble() }
            )
            .first()

        state = state.copy(
            hintPairId = chosenItem.id,
            hintsUsed = state.hintsUsed + 1,
            roundWeakPairIds = state.roundWeakPairIds + chosenItem.id
        )
        return GenericHintResult(chosenItem.id, newlyConsumed = true)
    }
}
