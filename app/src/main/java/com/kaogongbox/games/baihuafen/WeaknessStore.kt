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
    val lastPracticedAt: Long = 0L
)

data class RoundSelection(
    val pairs: List<BaihuafenPair>,
    val weakCount: Int,
    val reviewFillCount: Int
)

/**
 * Pure Kotlin weakness scoring, EMA reaction tracking, and weighted round selection.
 * Kept Android-free so it can be thoroughly unit tested on JVM.
 */
object WeaknessCalculator {
    const val WEAK_THRESHOLD = 3.0

    fun weaknessScore(stat: PairStat): Double {
        if (stat.attempts == 0 && stat.mistakes == 0 && stat.hints == 0) return 0.0
        val slowPenalty = ((stat.avgMatchMs - 3500L).coerceAtLeast(0L) / 1000.0).coerceAtMost(6.0)
        val masteryBonus = if (
            stat.mistakeStreak == 0 &&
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
            slowPenalty -
            masteryBonus
        return raw.coerceAtLeast(0.0)
    }

    fun isWeak(stat: PairStat): Boolean = weaknessScore(stat) >= WEAK_THRESHOLD

    fun recordCorrectMatch(stat: PairStat, reactionMs: Long, nowMs: Long): PairStat {
        val clampedReaction = reactionMs.coerceIn(300L, 15000L)
        val nextAvg = if (stat.avgMatchMs <= 0L) {
            clampedReaction
        } else {
            ((stat.avgMatchMs * 7 + clampedReaction * 3) / 10)
        }
        val streakDecay = if (clampedReaction < 2500L) 2 else 1
        return stat.copy(
            attempts = stat.attempts + 1,
            avgMatchMs = nextAvg,
            mistakeStreak = (stat.mistakeStreak - streakDecay).coerceAtLeast(0),
            lastPracticedAt = nowMs
        )
    }

    fun recordMistake(stat: PairStat, nowMs: Long): PairStat {
        return stat.copy(
            mistakes = stat.mistakes + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs
        )
    }

    fun recordHint(stat: PairStat, nowMs: Long): PairStat {
        return stat.copy(
            hints = stat.hints + 1,
            mistakeStreak = (stat.mistakeStreak + 1).coerceAtMost(5),
            lastPracticedAt = nowMs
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
                val picked = weightedSample(pool, statsMap, count, random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0)
            }

            PracticeMode.DECIMAL -> {
                val pool = allPairs.filter { it.group == PairGroup.DECIMAL }
                val picked = weightedSample(pool, statsMap, count, random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0)
            }

            PracticeMode.ALL -> {
                val intPool = allPairs.filter { it.group == PairGroup.INTEGER }
                val decPool = allPairs.filter { it.group == PairGroup.DECIMAL }
                val intTarget = (count + 1) / 2 // 6 when count=12, balanced with decimal
                val decTarget = count - intTarget
                val picked = (
                    weightedSample(intPool, statsMap, intTarget, random) +
                        weightedSample(decPool, statsMap, decTarget, random)
                    ).shuffled(random)
                val weakCount = picked.count { isWeak(statsMap[it.id] ?: PairStat(it.id)) }
                RoundSelection(picked, weakCount, 0)
            }

            PracticeMode.WEAKNESS -> {
                val scored = allPairs.map { pair ->
                    val stat = statsMap[pair.id] ?: PairStat(pair.id)
                    Triple(pair, stat, weaknessScore(stat))
                }
                val weakCandidates = scored
                    .filter { it.third >= WEAK_THRESHOLD }
                    .sortedWith(
                        compareByDescending<Triple<BaihuafenPair, PairStat, Double>> {
                            (it.third / 2.0).toInt()
                        }.thenBy { random.nextDouble() }
                    )
                    .map { it.first }
                    .take(count)

                val picked = weakCandidates.toMutableList()
                val weakCount = picked.size
                var fillCount = 0
                if (picked.size < count) {
                    val usedIds = picked.mapTo(mutableSetOf()) { it.id }
                    val fillCandidates = scored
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
                RoundSelection(picked.shuffled(random), weakCount, fillCount)
            }
        }
    }

    private fun weightedSample(
        pool: List<BaihuafenPair>,
        statsMap: Map<String, PairStat>,
        count: Int,
        random: Random
    ): List<BaihuafenPair> {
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
                        lastPracticedAt = obj.optLong("lastPracticedAt", 0L)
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

    fun getBestTimeMs(mode: PracticeMode): Long? = bestTimesMs[mode.id]

    fun totalRounds(): Int = roundsCompleted

    fun recordCorrectMatch(pairId: String, reactionMs: Long, nowMs: Long = System.currentTimeMillis()) {
        val updated = WeaknessCalculator.recordCorrectMatch(statFor(pairId), reactionMs, nowMs)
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
            }
            root.put(pairId, obj)
        }
        BoxStorage.putGameString(GAME_ID, KEY_PAIR_STATS, root.toString())
    }
}
