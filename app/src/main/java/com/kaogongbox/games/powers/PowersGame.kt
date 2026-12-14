package com.kaogongbox.games.powers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.kaogongbox.core.matching.GenericMatchingGameScreen
import com.kaogongbox.core.matching.GenericPairStatsStore
import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairItem
import com.kaogongbox.core.matching.MatchingPalette

object PowersData {
    const val GAME_ID = "powers"
    const val GROUP_SQUARES = "squares"
    const val GROUP_CUBES = "cubes"

    val modes: List<MatchModeOption> = listOf(
        MatchModeOption("all", "全部混合"),
        MatchModeOption("squares", "11²-29²", groupIdFilter = GROUP_SQUARES),
        MatchModeOption("cubes", "立方次幂", groupIdFilter = GROUP_CUBES),
        MatchModeOption("weakness", "弱项强化", isWeaknessMode = true)
    )

    // All 35 rightText values are strictly unique so no two cards on a board share the same number.
    val allPairs: List<MatchPairItem> = listOf(
        // 基础平方 11² ~ 29² (19组)
        MatchPairItem("sq_11", "11²", "121", GROUP_SQUARES, "11²-29²", "十几平方速算", "(11+1)×10 + 1² = 120 + 1 = 121，两边 1 中间 2。"),
        MatchPairItem("sq_12", "12²", "144", GROUP_SQUARES, "11²-29²", "十几平方速算", "(12+2)×10 + 2² = 140 + 4 = 144，翻倍 12×12。"),
        MatchPairItem("sq_13", "13²", "169", GROUP_SQUARES, "11²-29²", "十几平方速算", "(13+3)×10 + 3² = 160 + 9 = 169（对比 14²=196 后两位互换）。"),
        MatchPairItem("sq_14", "14²", "196", GROUP_SQUARES, "11²-29²", "十几平方速算", "(14+4)×10 + 4² = 180 + 16 = 196（比 13²=169 更大）。"),
        MatchPairItem("sq_15", "15²", "225", GROUP_SQUARES, "11²-29²", "尾数5速算", "尾数为 5 的平方：十位 1×(1+1)=2，后面接 25 → 225。"),
        MatchPairItem("sq_16", "16²", "256", GROUP_SQUARES, "11²-29²", "十几平方速算", "(16+6)×10 + 6² = 220 + 36 = 256（同时也是 2⁸ = 4⁴）。"),
        MatchPairItem("sq_17", "17²", "289", GROUP_SQUARES, "11²-29²", "十几平方速算", "(17+7)×10 + 7² = 240 + 49 = 289，10 秒内直接心算推出！"),
        MatchPairItem("sq_18", "18²", "324", GROUP_SQUARES, "11²-29²", "十几平方速算", "(18+8)×10 + 8² = 260 + 64 = 324，不用死背。"),
        MatchPairItem("sq_19", "19²", "361", GROUP_SQUARES, "11²-29²", "十几平方速算", "(19+9)×10 + 9² = 280 + 81 = 361（或 (20-1)² = 400-40+1）。"),
        MatchPairItem("sq_20", "20²", "400", GROUP_SQUARES, "11²-29²", "整十基准", "20×20 = 400，作为 20 档分界线。"),
        MatchPairItem("sq_21", "21²", "441", GROUP_SQUARES, "11²-29²", "25对称法则", "距 25 差 4：(25+4)² 与 (25-4)² 同尾 41，21² = 400+40+1 = 441。"),
        MatchPairItem("sq_22", "22²", "484", GROUP_SQUARES, "11²-29²", "25对称法则", "距 25 差 3：(22 = 2×11)² = 4×121 = 484，和 28² 同尾 84。"),
        MatchPairItem("sq_23", "23²", "529", GROUP_SQUARES, "11²-29²", "25对称法则", "距 25 差 2：23²=529 与 27²=729 同尾 29（差正好 200！）。"),
        MatchPairItem("sq_24", "24²", "576", GROUP_SQUARES, "11²-29²", "25对称法则", "距 25 差 1：24²=576 与 26²=676 同尾 76（差正好 100！）。"),
        MatchPairItem("sq_25", "25²", "625", GROUP_SQUARES, "11²-29²", "尾数5速算", "十位 2×(2+1)=6，后面接 25 → 625（同时也是 5⁴）。"),
        MatchPairItem("sq_26", "26²", "676", GROUP_SQUARES, "11²-29²", "25对称法则", "由 24²=576 直接加 100 → 676（因 (25+1)² - (25-1)² = 100）。"),
        MatchPairItem("sq_27", "27²", "729", GROUP_SQUARES, "11²-29²", "25对称法则", "由 23²=529 直接加 200 → 729（同时等于 9³ = 3⁶）。"),
        MatchPairItem("sq_28", "28²", "784", GROUP_SQUARES, "11²-29²", "25对称法则", "由 22²=484 直接加 300 → 784（因 (25+3)² - (25-3)² = 300）。"),
        MatchPairItem("sq_29", "29²", "841", GROUP_SQUARES, "11²-29²", "25对称法则", "由 21²=441 直接加 400 → 841（亦等于 900 - 60 + 1）。"),

        // 立方与常用次幂 (16组，数值与上面完全不重复)
        MatchPairItem("cu_2", "2³", "8", GROUP_CUBES, "立方次幂", "立方基准", "2×2×2 = 8，注意别和 2²=4 混淆。"),
        MatchPairItem("cu_3", "3³", "27", GROUP_CUBES, "立方次幂", "百化分联动", "3×3×3 = 27，正好和百化分 1/2.7≈37% 的 27 呼应。"),
        MatchPairItem("cu_4", "4³", "64", GROUP_CUBES, "立方次幂", "多重恒等", "4³ = 64（同时等于 2⁶ = 8²），数列题超级常客。"),
        MatchPairItem("cu_5", "5³", "125", GROUP_CUBES, "立方次幂", "凑整神数", "5³ = 125，牢记 8×125 = 1000。"),
        MatchPairItem("cu_6", "6³", "216", GROUP_CUBES, "立方次幂", "顺口溜", "6³ = 216（记住尾数还是 6，记「二一六」）。"),
        MatchPairItem("cu_7", "7³", "343", GROUP_CUBES, "立方次幂", "对称回文", "7³ = 343，左右对称的回文三位数（7×49）。"),
        MatchPairItem("cu_8", "8³", "512", GROUP_CUBES, "立方次幂", "多重恒等", "8³ = 512（同时等于 2⁹），半个 1024。"),
        MatchPairItem("cu_10", "10³", "1000", GROUP_CUBES, "立方次幂", "千位基准", "10 的立方等于 1000，3 个零。"),
        MatchPairItem("cu_11", "11³", "1331", GROUP_CUBES, "立方次幂", "杨辉三角", "11³ = 1331，对应杨辉三角第 4 行 1-3-3-1（无进位）。"),
        MatchPairItem("cu_12", "12³", "1728", GROUP_CUBES, "立方次幂", "谐音口诀", "12³ = 1728，谐音「一起爱吧(1728)」，8 结尾（2³=8）。"),
        MatchPairItem("cu_13", "13³", "2197", GROUP_CUBES, "立方次幂", "尾数定位", "13³ = 2197（13×169），3³ 尾数为 7，略超 2000。"),
        MatchPairItem("pow_2_5", "2⁵", "32", GROUP_CUBES, "立方次幂", "2的次幂", "2⁵ = 32（16×2），2 的次幂序列：2,4,8,16,32,64,128,256,512,1024。"),
        MatchPairItem("pow_2_7", "2⁷", "128", GROUP_CUBES, "立方次幂", "2的次幂", "2⁷ = 128（64×2），夹在 64 和 256 中间。"),
        MatchPairItem("pow_2_10", "2¹⁰", "1024", GROUP_CUBES, "立方次幂", "程序员节", "2¹⁰ = 1024，10 月 24 日程序员节，计算器与数列必记。"),
        MatchPairItem("pow_3_4", "3⁴", "81", GROUP_CUBES, "立方次幂", "3的次幂", "3⁴ = 9² = 81，比 80 多 1。"),
        MatchPairItem("pow_3_5", "3⁵", "243", GROUP_CUBES, "立方次幂", "3的次幂", "3⁵ = 81×3 = 243（和 7³=343 区分：243 < 343）。")
    )
}

val PowersStatsStore = GenericPairStatsStore(
    gameId = PowersData.GAME_ID,
    allPairs = PowersData.allPairs
)

private val PowersPalette = MatchingPalette(
    leftBg = Color(0xFFFFF6EC),
    leftBorder = Color(0xFFE2A86B),
    leftText = Color(0xFF8C4B0C),
    rightBg = Color(0xFFECF8F4),
    rightBorder = Color(0xFF6ABFA7),
    rightText = Color(0xFF17604B)
)

@Composable
fun PowersScreen(onBack: () -> Unit) {
    GenericMatchingGameScreen(
        title = "平方立方",
        referenceTitle = "平方与立方速记表",
        allPairs = PowersData.allPairs,
        modes = PowersData.modes,
        statsStore = PowersStatsStore,
        palette = PowersPalette,
        columns = 4,
        rows = 6,
        pairsPerRound = 12,
        tileTextSize = 16.sp,
        onBack = onBack
    )
}
