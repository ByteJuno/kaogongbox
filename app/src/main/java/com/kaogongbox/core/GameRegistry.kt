package com.kaogongbox.core

import androidx.compose.runtime.Composable
import com.kaogongbox.core.matching.GenericPairStatsStore
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.baihuafen.PracticeMode
import com.kaogongbox.games.baihuafen.ui.BaihuafenScreen
import com.kaogongbox.games.formulas.FormulaData
import com.kaogongbox.games.formulas.FormulaScreen
import com.kaogongbox.games.formulas.FormulaStatsStore
import com.kaogongbox.games.idioms.IdiomData
import com.kaogongbox.games.idioms.IdiomScreen
import com.kaogongbox.games.idioms.IdiomStatsStore
import com.kaogongbox.games.powers.PowersData
import com.kaogongbox.games.powers.PowersScreen
import com.kaogongbox.games.powers.PowersStatsStore
import com.kaogongbox.games.speedcalc.SpeedCalcMode
import com.kaogongbox.games.speedcalc.SpeedCalcScreen
import com.kaogongbox.games.speedcalc.SpeedCalcStatsStore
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
            screen = { onBack -> BaihuafenScreen(onBack = onBack) }
        ),
        MiniGameSpec(
            id = PowersData.GAME_ID,
            title = "平方立方消消乐",
            subtitle = "4×6 配对速记 · 11²-29² 与常用立方次幂",
            category = GameCategory.QUANT,
            tags = listOf("35组词条", "错题多推", "口诀速记"),
            isAvailable = true,
            summaryProvider = {
                genericSummary(PowersStatsStore, defaultModeId = "all", defaultDesc = "每局 12 对")
            },
            screen = { onBack -> PowersScreen(onBack = onBack) }
        ),
        MiniGameSpec(
            id = FormulaData.GAME_ID,
            title = "高频资料公式",
            subtitle = "3×6 公式配对 · 增长/比重/平均/倍数公式",
            category = GameCategory.DATA_ANALYSIS,
            tags = listOf("24组公式", "错题多推", "易混对比"),
            isAvailable = true,
            summaryProvider = {
                genericSummary(FormulaStatsStore, defaultModeId = "all", defaultDesc = "每局 9 对")
            },
            screen = { onBack -> FormulaScreen(onBack = onBack) }
        ),
        MiniGameSpec(
            id = IdiomData.GAME_ID,
            title = "高频易混成语",
            subtitle = "语境二选一快答 · 感情色彩 & 语义对象",
            category = GameCategory.VERBAL,
            tags = listOf("32组辨析", "错题多推", "语境速判"),
            isAvailable = true,
            summaryProvider = {
                genericSummary(IdiomStatsStore, defaultModeId = "all", defaultDesc = "每局 10 题", unit = "题")
            },
            screen = { onBack -> IdiomScreen(onBack = onBack) }
        ),
        MiniGameSpec(
            id = SpeedCalcStatsStore.let { "speedcalc" },
            title = "速算与倍数秒杀",
            subtitle = "增长量 A/(n±1) · 截位直除 · 整除倍数",
            category = GameCategory.QUANT,
            tags = listOf("无限出题", "8大技巧", "错题加练"),
            isAvailable = true,
            summaryProvider = {
                genericSummary(
                    SpeedCalcStatsStore,
                    defaultModeId = SpeedCalcMode.MIXED.id,
                    defaultDesc = "每局 10 题",
                    unit = "类"
                )
            },
            screen = { onBack -> SpeedCalcScreen(onBack = onBack) }
        )
    )

    private fun genericSummary(
        store: GenericPairStatsStore,
        defaultModeId: String,
        defaultDesc: String,
        unit: String = "张"
    ): MiniGameSummary {
        val bestMs = store.getBestTimeMs(defaultModeId)
        val pendingCount = store.pendingReviewPairCount()
        val weakCount = store.weakPairCount()
        val rounds = store.totalRounds()
        return MiniGameSummary(
            primaryStat = if (bestMs != null) "最佳 ${formatMillisTenths(bestMs)}" else "尚未通关",
            secondaryStat = if (rounds > 0) "已练 $rounds 局" else defaultDesc,
            badgeText = when {
                pendingCount > 0 -> "待巩固 $pendingCount $unit"
                weakCount > 0 -> "弱项 $weakCount $unit"
                else -> "状态良好"
            }
        )
    }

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
