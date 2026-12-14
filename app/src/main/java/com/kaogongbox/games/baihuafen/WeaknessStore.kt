package com.kaogongbox.games.baihuafen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.GameRegistry
import org.json.JSONObject
import kotlin.random.Random

data class PairStat(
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

data class RoundSelection(
    val pairs: List<BaihuafenPair>,
    val weakCount: Int,
    val reviewFillCount: Int,
    val reviewPushCount: Int = 0
)

/**
 * Pure Kotlin weakness scoring, EMA reaction tracking, and deterministic review-push selection.
 * Kept Android-free so it can be thoroughly unit tested on JVM.
 */
object WeaknessCalculator {
    const val WEAK_THRESHOLD = 3.0
    const val MISTAKE_REVIEW_PUSH = 3
    const val HINT_REVIEW_PUSH = 2
    const val MAX_PENDING_REVIEWS = 5
    const val MAX_GUARANTEED_IN_STANDARD_MODE = 6
    const val HESITATION_MS = 4500L
    const val SPEED_BLITZ_PER_PAIR_MS = 1500L

    fun weaknessScore(stat: PairStat): Double {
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

    fun isWeak(stat: PairStat): Boolean =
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
        stat: PairStat,
        reactionMs: Long,
        nowMs: Long,
        cleanInRound: Boolean = true,
        matchOrder: Int = 1,
        totalPairs: Int = 12,
        roundElapsedMs: Long = 30000L
    ): PairStat {
        val clampedReaction = reactionMs.coerceIn(300L, 15000L)
        val isSpeedBlitz = roundElapsedMs < totalPairs * SPEED_BLITZ_PER_PAIR_MS
        val isDeadLast = !isSpeedBlitz && matchOrder >= totalPairs
        val isNearLast = !isSpeedBlitz && matchOrder == totalPairs - 1
        val isHesitated = matchOrder < totalPairs && reactionMs >= HESITATION_MS

        val nextAvg = if (isDeadLast) {
            // Last slot is trivial by elimination; do not let an easy last click lower average reaction time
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

    fun recordMistake(stat: PairStat, nowMs: Long): PairStat {
        return stat.copy(
            mistakes = stat.mistakes + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs,
            pendingReviews = (stat.pendingReviews + MISTAKE_REVIEW_PUSH).coerceAtMost(MAX_PENDING_REVIEWS)
        )
    }

    fun recordHint(stat: PairStat, nowMs: Long): PairStat {
        return stat.copy(
            hints = stat.hints + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs,
            pendingReviews = (stat.pendingReviews + HINT_REVIEW_PUSH).coerceAtMost(MAX_PENDING_REVIEWS)
        )
    }

    fun selectPairsForRound(
        mode: PracticeMode,
        allPairs: List<BaihuafenPair>,
        statsMap: Map<String, PairStat>,
        count: Int = 12,
        random: Random = Random
    ): RoundSelection {
        return when (mode) {
            PracticeMode.INTEGER -> {
                val pool = allPairs.filter { it.group == PairGroup.INTEGER }
                val pushed = pickPendingReviews(pool, statsMap, minOf(count, MAX_GUARANTEED_IN_STANDARD_MODE), random)
                val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }
                val remainingPool = pool.filter { it.id !in pushedIds }
                val filled = weightedSample(remainingPool, statsMap, (count - pushed.size).coerceAtLeast(0), random)
                val picked = (pushed + filled).shuffled(random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0, pushed.size)
            }

            PracticeMode.DECIMAL -> {
                val pool = allPairs.filter { it.group == PairGroup.DECIMAL }
                val pushed = pickPendingReviews(pool, statsMap, minOf(count, MAX_GUARANTEED_IN_STANDARD_MODE), random)
                val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }
                val remainingPool = pool.filter { it.id !in pushedIds }
                val filled = weightedSample(remainingPool, statsMap, (count - pushed.size).coerceAtLeast(0), random)
                val picked = (pushed + filled).shuffled(random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0, pushed.size)
            }

            PracticeMode.ALL -> {
                // Deterministically push up to 6 pending review pairs across BOTH groups first
                val pushed = pickPendingReviews(allPairs, statsMap, minOf(count, MAX_GUARANTEED_IN_STANDARD_MODE), random)
                val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }
                val pushedInt = pushed.count { it.group == PairGroup.INTEGER }
                val pushedDec = pushed.size - pushedInt

                val targetIntTotal = (count + 1) / 2
                val targetDecTotal = count - targetIntTotal
                val needInt = (targetIntTotal - pushedInt).coerceAtLeast(0)
                val needDec = (targetDecTotal - pushedDec).coerceAtLeast(0)

                val intPool = allPairs.filter { it.group == PairGroup.INTEGER && it.id !in pushedIds }
                val decPool = allPairs.filter { it.group == PairGroup.DECIMAL && it.id !in pushedIds }

                val sampledInt = weightedSample(intPool, statsMap, needInt, random)
                val sampledDec = weightedSample(decPool, statsMap, needDec, random)
                val combined = (pushed + sampledInt + sampledDec).toMutableList()

                if (combined.size < count) {
                    val usedIds = combined.mapTo(mutableSetOf()) { it.id }
                    val leftovers = allPairs.filter { it.id !in usedIds }
                    combined.addAll(weightedSample(leftovers, statsMap, count - combined.size, random))
                }

                val picked = combined.take(count).shuffled(random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0, pushed.size)
            }

            PracticeMode.WEAKNESS -> {
                val pushed = pickPendingReviews(allPairs, statsMap, count, random)
                val pushedIds = pushed.mapTo(mutableSetOf()) { it.id }

                val scoredRemaining = allPairs
                    .filter { it.id !in pushedIds }
                    .map { pair ->
                        val stat = statsMap[pair.id] ?: PairStat(pair.id)
                        Triple(pair, stat, weaknessScore(stat))
                    }

                val extraWeak = scoredRemaining
                    .filter { isWeak(it.second) }
                    .sortedWith(
                        compareByDescending<Triple<BaihuafenPair, PairStat, Double>> {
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
                            compareBy<Triple<BaihuafenPair, PairStat, Double>> { it.second.attempts }
                                .thenByDescending { it.third }
                                .thenBy { random.nextDouble() }
                        )
                        .map { it.first }
                        .take(count - picked.size)
                    fillCount = fillCandidates.size
                    picked.addAll(fillCandidates)
                }
                RoundSelection(picked.shuffled(random), weakCount, fillCount, pushed.size)
            }
        }
    }

    private fun pickPendingReviews(
        pool: List<BaihuafenPair>,
        statsMap: Map<String, PairStat>,
        limit: Int,
        random: Random
    ): List<BaihuafenPair> {
        if (limit <= 0) return emptyList()
        return pool
            .map { pair -> pair to (statsMap[pair.id] ?: PairStat(pair.id)) }
            .filter { it.second.pendingReviews > 0 }
            .sortedWith(
                compareByDescending<Pair<BaihuafenPair, PairStat>> { it.second.pendingReviews }
                    .thenByDescending { weaknessScore(it.second) }
                    .thenBy { random.nextDouble() }
            )
            .map { it.first }
            .take(limit)
    }

    private fun weightedSample(
        pool: List<BaihuafenPair>,
        statsMap: Map<String, PairStat>,
        count: Int,
        random: Random
    ): List<BaihuafenPair> {
        if (count <= 0 || pool.isEmpty()) return emptyList()
        if (pool.size <= count) return pool.shuffled(random)
        val remaining = pool.toMutableList()
        val picked = ArrayList<BaihuafenPair>(count)
        repeat(count) {
            val weights = remaining.map { pair ->
                val stat = statsMap[pair.id] ?: PairStat(pair.id)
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
 * Persistence wrapper for Baihuafen per-pair weakness stats and per-mode best records.
 */
object BaihuafenStatsStore {
    private const val GAME_ID = GameRegistry.GAME_ID_BAIHUAFEN
    private const val KEY_PAIR_STATS = "pair_stats"
    private const val KEY_BEST_TIMES = "best_times"
    private const val KEY_TOTAL_ROUNDS = "total_rounds"

    private val statsMap = mutableMapOf<String, PairStat>()
    private val bestTimesMs = mutableMapOf<String, Long>()
    private var roundsCompleted = 0

    var statsRevision by mutableIntStateOf(0)
        private set

    fun init() {
        statsMap.clear()
        bestTimesMs.clear()
        roundsCompleted = 0

        BoxStorage.getGameString(GAME_ID, KEY_PAIR_STATS)?.let { raw ->
            runCatching {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val pairId = keys.next()
                    val obj = root.optJSONObject(pairId) ?: continue
                    statsMap[pairId] = PairStat(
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

        BoxStorage.getGameString(GAME_ID, KEY_BEST_TIMES)?.let { raw ->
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

        BoxStorage.getGameString(GAME_ID, KEY_TOTAL_ROUNDS)?.toIntOrNull()?.let {
            roundsCompleted = it.coerceAtLeast(0)
        }
        statsRevision++
    }

    fun snapshot(): Map<String, PairStat> = statsMap.toMap()

    fun statFor(pairId: String): PairStat = statsMap[pairId] ?: PairStat(pairId)

    fun weakPairCount(): Int = BaihuafenData.allPairs.count { pair ->
        WeaknessCalculator.isWeak(statFor(pair.id))
    }

    fun pendingReviewPairCount(): Int = BaihuafenData.allPairs.count { pair ->
        statFor(pair.id).pendingReviews > 0
    }

    fun getBestTimeMs(mode: PracticeMode): Long? = bestTimesMs[mode.id]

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
        val updated = WeaknessCalculator.recordCorrectMatch(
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
        val updated = WeaknessCalculator.recordMistake(statFor(pairId), nowMs)
        statsMap[pairId] = updated
        persistPairStats()
        statsRevision++
    }

    fun recordHint(pairId: String, nowMs: Long = System.currentTimeMillis()) {
        val updated = WeaknessCalculator.recordHint(statFor(pairId), nowMs)
        statsMap[pairId] = updated
        persistPairStats()
        statsRevision++
    }

    /**
     * Records a completed round and returns true if this beat the previous best time for [mode].
     */
    fun recordRoundResult(mode: PracticeMode, elapsedMs: Long): Boolean {
        roundsCompleted += 1
        BoxStorage.putGameString(GAME_ID, KEY_TOTAL_ROUNDS, roundsCompleted.toString())
        BoxStorage.recordRoundCompleted()

        val prevBest = bestTimesMs[mode.id]
        val isNewBest = elapsedMs > 0L && (prevBest == null || elapsedMs < prevBest)
        if (isNewBest) {
            bestTimesMs[mode.id] = elapsedMs
            val json = JSONObject()
            bestTimesMs.forEach { (k, v) -> json.put(k, v) }
            BoxStorage.putGameString(GAME_ID, KEY_BEST_TIMES, json.toString())
        }
        statsRevision++
        return isNewBest
    }

    fun clearAllStats() {
        statsMap.clear()
        bestTimesMs.clear()
        roundsCompleted = 0
        BoxStorage.removeGameKey(GAME_ID, KEY_PAIR_STATS)
        BoxStorage.removeGameKey(GAME_ID, KEY_BEST_TIMES)
        BoxStorage.removeGameKey(GAME_ID, KEY_TOTAL_ROUNDS)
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
        BoxStorage.putGameString(GAME_ID, KEY_PAIR_STATS, root.toString())
    }
}
