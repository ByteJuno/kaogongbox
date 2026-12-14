package com.kaogongbox.games.formulas

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.kaogongbox.core.matching.GenericMatchingGameScreen
import com.kaogongbox.core.matching.GenericPairStatsStore
import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairItem
import com.kaogongbox.core.matching.MatchingPalette

object FormulaData {
    const val GAME_ID = "formulas"
    const val GROUP_GROWTH = "growth"
    const val GROUP_RATIO = "ratio"

    val modes: List<MatchModeOption> = listOf(
        MatchModeOption("all", "全部混合"),
        MatchModeOption("growth", "增长核心", groupIdFilter = GROUP_GROWTH),
        MatchModeOption("ratio", "比重倍数", groupIdFilter = GROUP_RATIO),
        MatchModeOption("weakness", "弱项强化", isWeaknessMode = true)
    )

    val allPairs: List<MatchPairItem> = listOf(
        // 增长核心 (12组)
        MatchPairItem(
            "fm_base_rate", "基期量\n(现期与r)", "现期 ÷ (1 + r)",
            GROUP_GROWTH, "增长核心", "高频必背",
            "已知现期和增长率 r，求基期用除法：现期 ÷ (1 + r)。"
        ),
        MatchPairItem(
            "fm_base_inc", "基期量\n(增量与r)", "增长量 ÷ r",
            GROUP_GROWTH, "增长核心", "定义反推",
            "因为 增长量 = 基期 × r，所以 基期 = 增长量 ÷ r（注意不要加 1）。"
        ),
        MatchPairItem(
            "fm_cur_from_base", "现期量\n(基期与r)", "基期 × (1 + r)",
            GROUP_GROWTH, "增长核心", "高频必背",
            "求未来/现期值用乘法：基期 × (1 + r)。"
        ),
        MatchPairItem(
            "fm_rate_basic", "增长率\n(现期基期)", "(现期 - 基期) ÷ 基期",
            GROUP_GROWTH, "增长核心", "定义式",
            "增长率 = 增长量 ÷ 基期 = (现期 - 基期) ÷ 基期 = 现期/基期 - 1。"
        ),
        MatchPairItem(
            "fm_rate_inc", "增长率\n(增量现期)", "增量 ÷ (现期 - 增量)",
            GROUP_GROWTH, "增长核心", "易错坑点",
            "分母必须是基期！当题干只给现期和增量时，先用 现期 - 增量 算出基期。"
        ),
        MatchPairItem(
            "fm_inc_exact", "增长量\n精确公式", "现期×r ÷ (1 + r)",
            GROUP_GROWTH, "增长核心", "高频必背",
            "由 基期×r 和 基期 = 现期÷(1+r) 联立可得：增长量 = 现期×r ÷ (1+r)。"
        ),
        MatchPairItem(
            "fm_inc_bhf", "增长量\n百化分", "现期 ÷ (n + 1)",
            GROUP_GROWTH, "增长核心", "百化分秒杀",
            "r ≈ +1/n 时大大简化：增长量 ≈ 现期 ÷ (n + 1)，分母加 1 别记反！"
        ),
        MatchPairItem(
            "fm_dec_bhf", "减少量\n百化分", "现期 ÷ (n - 1)",
            GROUP_GROWTH, "增长核心", "百化分秒杀",
            "r ≈ -1/n（减少）时：减少量 ≈ 现期 ÷ (n - 1)，增减符号与分母 ±1 同步。"
        ),
        MatchPairItem(
            "fm_interval_rate", "间隔增长率", "r₁ + r₂ + r₁·r₂",
            GROUP_GROWTH, "增长核心", "高频必背",
            "隔一年求总增长率：两期增长率相加，再加上两者的乘积 r₁·r₂（注意百分号化小数）。"
        ),
        MatchPairItem(
            "fm_avg_inc", "年均增长量", "(末期 - 初期) ÷ 年份差",
            GROUP_GROWTH, "增长核心", "易混区分",
            "年均增长量 = 总增量 ÷ 年份差（五年规划如 2021-2025 江苏多往前推一年，国考一般直接相减）。"
        ),
        MatchPairItem(
            "fm_avg_rate", "年均增长率", "(1 + r)ⁿ = 末期 ÷ 初期",
            GROUP_GROWTH, "增长核心", "估算比较",
            "比较年均增长率大小，只需直接比较 末期 ÷ 初期 的大小；估算可用 1+nr 或代入验证。"
        ),
        MatchPairItem(
            "fm_pull_rate", "拉动增长率", "部分增量 ÷ 整体基期",
            GROUP_GROWTH, "增长核心", "易混区分",
            "拉动增长看整体基期（部分增量 ÷ 整体基期），和「贡献率」的分母是整体增量区分开！"
        ),

        // 比重·平均·倍数 (12组)
        MatchPairItem(
            "fm_cur_ratio", "现期比重", "部分 ÷ 整体",
            GROUP_RATIO, "比重倍数", "基础概念",
            "「A 占 B 的比重」= A ÷ B，前除后。"
        ),
        MatchPairItem(
            "fm_base_ratio", "基期比重", "(A/B) × (1+b)/(1+a)",
            GROUP_RATIO, "比重倍数", "高频必背",
            "A(部分)增速 a，B(整体)增速 b：先算现期 A/B，再乘以 (1+b)/(1+a)，分子分母增速交叉写。"
        ),
        MatchPairItem(
            "fm_ratio_diff", "两期比重差", "(A/B) × (a-b)/(1+a)",
            GROUP_RATIO, "比重倍数", "必考秒杀",
            "先用 a - b 判升降与绝对值上界（结果一定小于 |a - b|），再乘现期比重 A/B。"
        ),
        MatchPairItem(
            "fm_ratio_trend", "两期比重\n升降判断", "a > b 升 / a < b 降",
            GROUP_RATIO, "比重倍数", "十字口诀",
            "口诀「部分跑得快，比重就上升」：部分增速 a > 整体增速 b → 上升；反之下降。"
        ),
        MatchPairItem(
            "fm_avg_growth", "平均数增长率", "(a - b) ÷ (1 + b)",
            GROUP_RATIO, "比重倍数", "易混区分",
            "分子增速 a、分母增速 b：平均数增长率 = (a - b) ÷ (1 + b)，记住分母是 1 + b（带单位的百分比）。"
        ),
        MatchPairItem(
            "fm_contrib", "贡献率", "部分增量 ÷ 整体增量",
            GROUP_RATIO, "比重倍数", "易混区分",
            "贡献率 = 部分增量 ÷ 整体增量（各部分贡献率之和为 100%），别和拉动增长率混用。"
        ),
        MatchPairItem(
            "fm_multi_more", "多几倍\n(增长倍数)", "A ÷ B - 1",
            GROUP_RATIO, "比重倍数", "文字陷阱",
            "「A 是 B 的几倍」= A ÷ B；「A 比 B 多(增长了)几倍」= A ÷ B - 1（恰好等于增长率）。"
        ),
        MatchPairItem(
            "fm_double_n", "翻 n 番", "基期 × 2ⁿ",
            GROUP_RATIO, "比重倍数", "概念辨析",
            "翻一番 = ×2（2¹），翻两番 = ×4（2²），翻三番 = ×8（2³），不是简单的加倍！"
        ),
        MatchPairItem(
            "fm_mix_rate", "混合增长率", "r小 < r混 < r大",
            GROUP_RATIO, "比重倍数", "线段法口诀",
            "整体增速介于各部分之间，且偏向基期量更大的一方（十字交叉/距离与量成反比）。"
        ),
        MatchPairItem(
            "fm_trade_surplus", "贸易顺差", "出口额 - 进口额",
            GROUP_RATIO, "比重倍数", "常识概念",
            "顺差 = 出口 - 进口（钱流进来为顺）；逆差 = 进口 - 出口。"
        ),
        MatchPairItem(
            "fm_yoy_mom", "同比与环比", "同比去年 / 环比上期",
            GROUP_RATIO, "比重倍数", "时间轴",
            "同比和去年同一时期比（年跨度）；环比和紧邻的上一周期比（如 8 月比 7 月）。"
        ),
        MatchPairItem(
            "fm_cheng_pp", "成数与百分点", "一成=10% / 百分点作差",
            GROUP_RATIO, "比重倍数", "单位陷阱",
            "「三成五」就是 35%；比重/增长率升高或降低几个百分点，直接用加减法算，不做乘除！"
        )
    )
}

val FormulaStatsStore = GenericPairStatsStore(
    gameId = FormulaData.GAME_ID,
    allPairs = FormulaData.allPairs
)

private val FormulaPalette = MatchingPalette(
    leftBg = Color(0xFFFFF9EC),
    leftBorder = Color(0xFFDFAF58),
    leftText = Color(0xFF7C4B00),
    rightBg = Color(0xFFEEF6FF),
    rightBorder = Color(0xFF7EAEE6),
    rightText = Color(0xFF1D4273)
)

@Composable
fun FormulaScreen(onBack: () -> Unit) {
    GenericMatchingGameScreen(
        title = "资料公式",
        referenceTitle = "高频资料公式对照表",
        allPairs = FormulaData.allPairs,
        modes = FormulaData.modes,
        statsStore = FormulaStatsStore,
        palette = FormulaPalette,
        columns = 3,
        rows = 6,
        pairsPerRound = 9,
        tileTextSize = 13.5.sp,
        onBack = onBack
    )
}
