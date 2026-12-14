package com.kaogongbox.games.baihuafen

enum class PairGroup(val label: String) {
    INTEGER("基础整数"),
    DECIMAL("高频小数")
}

enum class PracticeMode(val id: String, val label: String) {
    ALL("all", "全部混合"),
    INTEGER("integer", "基础整数"),
    DECIMAL("decimal", "高频小数"),
    WEAKNESS("weakness", "弱项强化")
}

data class BaihuafenPair(
    val id: String,
    val numerator: String,
    val denominator: String,
    val percentText: String,
    val exactValue: Double,
    val group: PairGroup,
    val memoryTip: String
) {
    val fractionText: String
        get() = "$numerator/$denominator"
}

object BaihuafenData {
    val allPairs: List<BaihuafenPair> = listOf(
        // 基础整数分母 (19组：1/2 ~ 1/20)
        BaihuafenPair("int_2", "1", "2", "50%", 50.0, PairGroup.INTEGER, "精确值，一半"),
        BaihuafenPair("int_3", "1", "3", "33.3%", 33.33, PairGroup.INTEGER, "33.33% 循环"),
        BaihuafenPair("int_4", "1", "4", "25%", 25.0, PairGroup.INTEGER, "精确值，四分之一"),
        BaihuafenPair("int_5", "1", "5", "20%", 20.0, PairGroup.INTEGER, "精确值"),
        BaihuafenPair("int_6", "1", "6", "16.7%", 16.67, PairGroup.INTEGER, "1/3 的一半"),
        BaihuafenPair("int_7", "1", "7", "14.3%", 14.29, PairGroup.INTEGER, "7 与 14.3 对应记"),
        BaihuafenPair("int_8", "1", "8", "12.5%", 12.5, PairGroup.INTEGER, "精确值，1/4 的一半"),
        BaihuafenPair("int_9", "1", "9", "11.1%", 11.11, PairGroup.INTEGER, "9 与 11 互换记"),
        BaihuafenPair("int_10", "1", "10", "10%", 10.0, PairGroup.INTEGER, "精确值"),
        BaihuafenPair("int_11", "1", "11", "9.1%", 9.09, PairGroup.INTEGER, "11 与 9 互换记"),
        BaihuafenPair("int_12", "1", "12", "8.3%", 8.33, PairGroup.INTEGER, "1/6 的一半"),
        BaihuafenPair("int_13", "1", "13", "7.7%", 7.69, PairGroup.INTEGER, "13 与 7.7 对应记"),
        BaihuafenPair("int_14", "1", "14", "7.1%", 7.14, PairGroup.INTEGER, "1/7 的一半"),
        BaihuafenPair("int_15", "1", "15", "6.7%", 6.67, PairGroup.INTEGER, "15 对应 6.7%"),
        BaihuafenPair("int_16", "1", "16", "6.25%", 6.25, PairGroup.INTEGER, "精确值，1/8 的一半"),
        BaihuafenPair("int_17", "1", "17", "5.9%", 5.88, PairGroup.INTEGER, "17 与 5.9 互换记"),
        BaihuafenPair("int_18", "1", "18", "5.6%", 5.56, PairGroup.INTEGER, "1/9 的一半"),
        BaihuafenPair("int_19", "1", "19", "5.3%", 5.26, PairGroup.INTEGER, "19 与 5.3 互换记"),
        BaihuafenPair("int_20", "1", "20", "5%", 5.0, PairGroup.INTEGER, "精确值"),

        // 高频小数分母 (19组：含截图全部小数卡片 + 资料分析高频放缩点)
        BaihuafenPair("dec_1_5", "1", "1.5", "66.7%", 66.67, PairGroup.DECIMAL, "即 2/3"),
        BaihuafenPair("dec_1_6", "1", "1.6", "62.5%", 62.5, PairGroup.DECIMAL, "即 5/8，精确值"),
        BaihuafenPair("dec_2_25", "1", "2.25", "44.4%", 44.44, PairGroup.DECIMAL, "即 4/9"),
        BaihuafenPair("dec_2_4", "1", "2.4", "41.7%", 41.67, PairGroup.DECIMAL, "即 5/12"),
        BaihuafenPair("dec_2_5", "1", "2.5", "40%", 40.0, PairGroup.DECIMAL, "即 2/5，精确值"),
        BaihuafenPair("dec_2_6", "1", "2.6", "38.5%", 38.46, PairGroup.DECIMAL, "即 5/13"),
        BaihuafenPair("dec_2_7", "1", "2.7", "37%", 37.04, PairGroup.DECIMAL, "37.04%，增长率高频"),
        BaihuafenPair("dec_3_5", "1", "3.5", "28.6%", 28.57, PairGroup.DECIMAL, "即 2/7（14.3%×2）"),
        BaihuafenPair("dec_4_5", "1", "4.5", "22.2%", 22.22, PairGroup.DECIMAL, "即 2/9（11.1%×2）"),
        BaihuafenPair("dec_5_5", "1", "5.5", "18.2%", 18.18, PairGroup.DECIMAL, "即 2/11（9.1%×2）"),
        BaihuafenPair("dec_6_5", "1", "6.5", "15.4%", 15.38, PairGroup.DECIMAL, "即 2/13（7.7%×2）"),
        BaihuafenPair("dec_7_5", "1", "7.5", "13.3%", 13.33, PairGroup.DECIMAL, "即 2/15（6.7%×2）"),
        BaihuafenPair("dec_8_5", "1", "8.5", "11.8%", 11.76, PairGroup.DECIMAL, "即 2/17（5.9%×2）"),
        BaihuafenPair("dec_9_5", "1", "9.5", "10.5%", 10.53, PairGroup.DECIMAL, "即 2/19（5.3%×2）"),
        BaihuafenPair("dec_10_5", "1", "10.5", "9.5%", 9.52, PairGroup.DECIMAL, "即 2/21，10.5 与 9.5 互换"),
        BaihuafenPair("dec_11_5", "1", "11.5", "8.7%", 8.70, PairGroup.DECIMAL, "即 2/23"),
        BaihuafenPair("dec_12_5", "1", "12.5", "8%", 8.0, PairGroup.DECIMAL, "即 2/25，精确值"),
        BaihuafenPair("dec_13_5", "1", "13.5", "7.4%", 7.41, PairGroup.DECIMAL, "即 2/27"),
        BaihuafenPair("dec_14_5", "1", "14.5", "6.9%", 6.90, PairGroup.DECIMAL, "即 2/29")
    )

    val pairById: Map<String, BaihuafenPair> = allPairs.associateBy { it.id }
}
