package com.kaogongbox.core

import androidx.compose.runtime.Composable
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.baihuafen.PracticeMode
import com.kaogongbox.games.baihuafen.ui.BaihuafenScreen
import java.util.Locale

enum class GameCategory(val label: String) {
    DATA_ANALYSIS("资料分析"),
    QUANT("数量关系"),
    VERBAL("言语理解"),
    COMMON_SENSE("常识判断")
}

data class MiniGameSummary(
    val primaryStat: String,
    val secondaryStat: String? = null,
    val badgeText: String? = null
)

data class MiniGameSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: GameCategory,
    val tags: List<String>,
    val isAvailable: Boolean = true,
    val summaryProvider: () -> MiniGameSummary,
    val screen: @Composable (onBack: () -> Unit) -> Unit
)

data class FutureGameIdea(
    val title: String,
    val category: GameCategory,
    val note: String
)

object GameRegistry {
    const val GAME_ID_BAIHUAFEN = "baihuafen"

    val games: List<MiniGameSpec> = listOf(
        MiniGameSpec(
            id = GAME_ID_BAIHUAFEN,
            title = "百化分消消乐",
            subtitle = "4×6 配对速记 · 整数 & 高频小数分母",
            category = GameCategory.DATA_ANALYSIS,
            tags = listOf("38组词条", "错题多推", "记忆口诀"),
            isAvailable = true,
            summaryProvider = {
                val bestMs = BaihuafenStatsStore.getBestTimeMs(PracticeMode.ALL)
                val pendingCount = BaihuafenStatsStore.pendingReviewPairCount()
                val weakCount = BaihuafenStatsStore.weakPairCount()
                val rounds = BaihuafenStatsStore.totalRounds()
                MiniGameSummary(
                    primaryStat = if (bestMs != null) "最佳 ${formatMillisTenths(bestMs)}" else "尚未通关",
                    secondaryStat = if (rounds > 0) "已练 $rounds 局" else "每局 12 对",
                    badgeText = when {
                        pendingCount > 0 -> "待巩固 $pendingCount 张"
                        weakCount > 0 -> "弱项 $weakCount 张"
                        else -> "状态良好"
                    }
                )
            },
            screen = { onBack ->
                BaihuafenScreen(onBack = onBack)
            }
        )
    )

    val futureGameIdeas: List<FutureGameIdea> = listOf(
        FutureGameIdea("平方立方速记", GameCategory.QUANT, "11²-29² 与常用立方"),
        FutureGameIdea("倍数特征辨析", GameCategory.QUANT, "3/7/9/11/13 整除秒杀"),
        FutureGameIdea("高频资料公式", GameCategory.DATA_ANALYSIS, "基期/增长率/比重差")
    )

    fun findById(id: String): MiniGameSpec? = games.firstOrNull { it.id == id }
}

fun formatMillisTenths(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalTenths = safeMs / 100L
    val tenths = totalTenths % 10L
    val totalSeconds = totalTenths / 10L
    val seconds = totalSeconds % 60L
    val minutes = totalSeconds / 60L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}
