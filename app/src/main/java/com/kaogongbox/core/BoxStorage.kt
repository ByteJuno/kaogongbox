package com.kaogongbox.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.time.LocalDate

data class FeedbackSettings(
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val comboEffectsEnabled: Boolean = true,
    val coachOnMistake: Boolean = true
)

data class DailyStudyStats(
    val todayDate: String = "",
    val todayRounds: Int = 0,
    val totalRounds: Int = 0,
    val streakDays: Int = 0,
    val lastPlayedDate: String = ""
)

/**
 * Shared key-value persistence for the game box shell and all registered mini-games.
 * Each mini-game stores its own payloads under a `game_<gameId>_` namespace to avoid collisions.
 */
object BoxStorage {
    private const val PREFS_NAME = "kaogongbox_prefs"
    private const val KEY_FEEDBACK_SETTINGS = "box_feedback_settings"
    private const val KEY_DAILY_STATS = "box_daily_stats"
    private const val KEY_DAILY_HISTORY = "box_daily_history"
    private const val KEY_DISMISSED_UPDATE_VERSION = "box_dismissed_update_version"

    private lateinit var prefs: SharedPreferences

    var feedbackSettings by mutableStateOf(FeedbackSettings())
        private set

    var dailyStats by mutableStateOf(DailyStudyStats())
        private set

    var dailyHistory by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        feedbackSettings = loadFeedbackSettings()
        dailyStats = refreshDailyStatsForToday(loadDailyStats())
        val loadedHistory = loadDailyHistory().toMutableMap()
        if (loadedHistory.isEmpty() && dailyStats.todayRounds > 0 && dailyStats.todayDate.isNotBlank()) {
            loadedHistory[dailyStats.todayDate] = dailyStats.todayRounds
            saveDailyHistory(loadedHistory)
        }
        dailyHistory = loadedHistory
    }

    fun updateFeedbackSettings(updated: FeedbackSettings) {
        feedbackSettings = updated
        val json = JSONObject().apply {
            put("soundEnabled", updated.soundEnabled)
            put("hapticEnabled", updated.hapticEnabled)
            put("comboEffectsEnabled", updated.comboEffectsEnabled)
            put("coachOnMistake", updated.coachOnMistake)
        }
        prefs.edit().putString(KEY_FEEDBACK_SETTINGS, json.toString()).apply()
    }

    fun recordRoundCompleted(today: LocalDate = LocalDate.now()) {
        val todayStr = today.toString()
        val current = refreshDailyStatsForToday(loadDailyStats(), today)
        val newTodayRounds = if (current.todayDate == todayStr) current.todayRounds + 1 else 1
        val newStreak = when {
            current.lastPlayedDate == todayStr -> current.streakDays.coerceAtLeast(1)
            current.lastPlayedDate == today.minusDays(1).toString() -> current.streakDays + 1
            else -> 1
        }
        val next = DailyStudyStats(
            todayDate = todayStr,
            todayRounds = newTodayRounds,
            totalRounds = current.totalRounds + 1,
            streakDays = newStreak,
            lastPlayedDate = todayStr
        )
        dailyStats = next
        saveDailyStats(next)

        val cutoff = today.minusDays(365)
        val updatedHistory = loadDailyHistory()
            .filterKeys { dateStr ->
                runCatching { !LocalDate.parse(dateStr).isBefore(cutoff) }.getOrDefault(false)
            }
            .toMutableMap()
        updatedHistory[todayStr] = (updatedHistory[todayStr] ?: 0) + 1
        dailyHistory = updatedHistory
        saveDailyHistory(updatedHistory)
    }

    fun getGameString(gameId: String, key: String): String? {
        return prefs.getString(namespacedKey(gameId, key), null)
    }

    fun putGameString(gameId: String, key: String, value: String) {
        prefs.edit().putString(namespacedKey(gameId, key), value).apply()
    }

    fun removeGameKey(gameId: String, key: String) {
        prefs.edit().remove(namespacedKey(gameId, key)).apply()
    }

    fun getDismissedUpdateVersion(): String {
        return prefs.getString(KEY_DISMISSED_UPDATE_VERSION, "") ?: ""
    }

    fun setDismissedUpdateVersion(version: String) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE_VERSION, version).apply()
    }

    private fun namespacedKey(gameId: String, key: String): String = "game_${gameId}_$key"

    private fun loadFeedbackSettings(): FeedbackSettings {
        val raw = prefs.getString(KEY_FEEDBACK_SETTINGS, null) ?: return FeedbackSettings()
        return runCatching {
            val json = JSONObject(raw)
            FeedbackSettings(
                soundEnabled = json.optBoolean("soundEnabled", true),
                hapticEnabled = json.optBoolean("hapticEnabled", true),
                comboEffectsEnabled = json.optBoolean("comboEffectsEnabled", true),
                coachOnMistake = json.optBoolean("coachOnMistake", true)
            )
        }.getOrDefault(FeedbackSettings())
    }

    private fun loadDailyStats(): DailyStudyStats {
        val raw = prefs.getString(KEY_DAILY_STATS, null) ?: return DailyStudyStats()
        return runCatching {
            val json = JSONObject(raw)
            DailyStudyStats(
                todayDate = json.optString("todayDate", ""),
                todayRounds = json.optInt("todayRounds", 0),
                totalRounds = json.optInt("totalRounds", 0),
                streakDays = json.optInt("streakDays", 0),
                lastPlayedDate = json.optString("lastPlayedDate", "")
            )
        }.getOrDefault(DailyStudyStats())
    }

    private fun refreshDailyStatsForToday(
        stats: DailyStudyStats,
        today: LocalDate = LocalDate.now()
    ): DailyStudyStats {
        val todayStr = today.toString()
        val yesterdayStr = today.minusDays(1).toString()
        val adjustedTodayRounds = if (stats.todayDate == todayStr) stats.todayRounds else 0
        val adjustedStreak = when (stats.lastPlayedDate) {
            todayStr, yesterdayStr -> stats.streakDays
            else -> 0
        }
        return stats.copy(
            todayDate = todayStr,
            todayRounds = adjustedTodayRounds,
            streakDays = adjustedStreak
        )
    }

    private fun saveDailyStats(stats: DailyStudyStats) {
        val json = JSONObject().apply {
            put("todayDate", stats.todayDate)
            put("todayRounds", stats.todayRounds)
            put("totalRounds", stats.totalRounds)
            put("streakDays", stats.streakDays)
            put("lastPlayedDate", stats.lastPlayedDate)
        }
        prefs.edit().putString(KEY_DAILY_STATS, json.toString()).apply()
    }

    private fun loadDailyHistory(): Map<String, Int> {
        val raw = prefs.getString(KEY_DAILY_HISTORY, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val count = json.optInt(dateKey, 0)
                if (count > 0) result[dateKey] = count
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveDailyHistory(history: Map<String, Int>) {
        val json = JSONObject()
        history.forEach { (date, count) ->
            if (count > 0) json.put(date, count)
        }
        prefs.edit().putString(KEY_DAILY_HISTORY, json.toString()).apply()
    }
}
