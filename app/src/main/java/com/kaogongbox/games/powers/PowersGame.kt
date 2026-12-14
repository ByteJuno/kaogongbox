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
        MatchPairItem("sq_11", "11²", "121", GROUP_SQUARES, "11²-29²", "对称平方", "11×11 = 121，两边是 1 中间是 2，左右对称。"),
        MatchPairItem("sq_12", "12²", "144", GROUP_SQUARES, "11²-29²", "首尾法则", "12² = 144，倒过来 21² = 441，成对记忆最省力。"),
        MatchPairItem("sq_13", "13²", "169", GROUP_SQUARES, "11²-29²", "互换双胞胎", "13² = 169 与 14² = 196 只把后两位 69 和 96 互换。"),
        MatchPairItem("sq_14", "14²", "196", GROUP_SQUARES, "11²-29²", "互换双胞胎", "14² = 196 与 13² = 169 后两位互换（14 更大对应 96）。"),
        MatchPairItem("sq_15", "15²", "225", GROUP_SQUARES, "11²-29²", "尾数5速算", "尾数为 5 的平方：十位 1×(1+1)=2，后面接 25 → 225。"),
        MatchPairItem("sq_16", "16²", "256", GROUP_SQUARES, "11²-29²", "黄金2次幂", "16² = 256（同时也是 2⁸ = 4⁴），内存容量经典数字。"),
        MatchPairItem("sq_17", "17²", "289", GROUP_SQUARES, "11²-29²", "谐音口诀", "记「一起(17)去买两把酒(289)」，7×7 尾数必为 9。"),
        MatchPairItem("sq_18", "18²", "324", GROUP_SQUARES, "11²-29²", "谐音口诀", "18 岁成人礼刚过 324，8×8 尾数为 4。"),
        MatchPairItem("sq_19", "19²", "361", GROUP_SQUARES, "11²-29²", "围棋棋盘", "标准围棋 19×19 路共有 361 个交叉点，9×9 尾数为 1。"),
        MatchPairItem("sq_20", "20²", "400", GROUP_SQUARES, "11²-29²", "整十基准", "20×20 = 400，作为 20 档分界线。"),
        MatchPairItem("sq_21", "21²", "441", GROUP_SQUARES, "11²-29²", "尾41同组", "12² = 144 倒写就是 21² = 441，且 21²、29² 尾数都是 41。"),
        MatchPairItem("sq_22", "22²", "484", GROUP_SQUARES, "11²-29²", "倍数拆分", "22² = (2×11)² = 4×121 = 484，也是对称数。"),
        MatchPairItem("sq_23", "23²", "529", GROUP_SQUARES, "11²-29²", "尾29同组", "23² = 529（记「5·29 爱上我」），23 和 27 后两位相差 50（29/71? 记529配729）。"),
        MatchPairItem("sq_24", "24²", "576", GROUP_SQUARES, "11²-29²", "尾76同组", "24² = 576 与 26² = 676 后两位都是 76（围绕 25²=625 左右±50）。"),
        MatchPairItem("sq_25", "25²", "625", GROUP_SQUARES, "11²-29²", "尾数5速算", "十位 2×(2+1)=6，后面接 25 → 625（同时也是 5⁴）。"),
        MatchPairItem("sq_26", "26²", "676", GROUP_SQUARES, "11²-29²", "尾76同组", "26² = 676 与 24² = 576 同尾 76，居中对称回文。"),
        MatchPairItem("sq_27", "27²", "729", GROUP_SQUARES, "11²-29²", "多重恒等", "27² = 729（同时等于 9³ = 3⁶），数量关系高频考点！"),
        MatchPairItem("sq_28", "28²", "784", GROUP_SQUARES, "11²-29²", "尾84同组", "28² = 784 与 22² = 484 同尾 84，4×196 = 784。"),
        MatchPairItem("sq_29", "29²", "841", GROUP_SQUARES, "11²-29²", "尾41同组", "29² = 841 与 21² = 441 后两位都是 41（(30-1)² = 900-60+1）。"),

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
