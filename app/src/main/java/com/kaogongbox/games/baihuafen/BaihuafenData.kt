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
    val memoryTip: String,
    val mnemonicTag: String,
    val memoryGuide: String
) {
    val fractionText: String
        get() = "$numerator/$denominator"
}

object BaihuafenData {
    val allPairs: List<BaihuafenPair> = listOf(
        // 基础整数分母 (19组：1/2 ~ 1/20)
        BaihuafenPair(
            "int_2", "1", "2", "50%", 50.0, PairGroup.INTEGER,
            "精确值，一半", "黄金基准", "精确值，一半就是 50%。"
        ),
        BaihuafenPair(
            "int_3", "1", "3", "33.3%", 33.33, PairGroup.INTEGER,
            "33.33% 循环", "黄金基准", "100÷3 = 33.33% 无限循环，是记 1/6、1/12 的母数。"
        ),
        BaihuafenPair(
            "int_4", "1", "4", "25%", 25.0, PairGroup.INTEGER,
            "精确值，四分之一", "黄金基准", "精确值，一半的一半（50%÷2 = 25%）。"
        ),
        BaihuafenPair(
            "int_5", "1", "5", "20%", 20.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "精确值，5×20 = 100，秒出 20%。"
        ),
        BaihuafenPair(
            "int_6", "1", "6", "16.7%", 16.67, PairGroup.INTEGER,
            "1/3 的一半", "折半推导", "记住 1/3 = 33.3%，直接折半 → 16.67% ≈ 16.7%。"
        ),
        BaihuafenPair(
            "int_7", "1", "7", "14.3%", 14.29, PairGroup.INTEGER,
            "7 与 14.3 对应记", "倍数口诀", "口诀「1/7 记 142857」→ 前三位 14.3%，正好 7×2 = 14 开头。"
        ),
        BaihuafenPair(
            "int_8", "1", "8", "12.5%", 12.5, PairGroup.INTEGER,
            "精确值，1/4 的一半", "折半推导", "1/4 = 25% 直接折半 → 精确 12.5%，牢记 8×125 = 1000。"
        ),
        BaihuafenPair(
            "int_9", "1", "9", "11.1%", 11.11, PairGroup.INTEGER,
            "9 与 11 互换记", "互换对称", "9 和 11 是互换双胞胎：1/9 ≈ 11.1%，1/11 ≈ 9.1%。"
        ),
        BaihuafenPair(
            "int_10", "1", "10", "10%", 10.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "精确值，10×10 = 100。"
        ),
        BaihuafenPair(
            "int_11", "1", "11", "9.1%", 9.09, PairGroup.INTEGER,
            "11 与 9 互换记", "互换对称", "9 和 11 互换双胞胎：1/11 ≈ 9.09% ≈ 9.1%，和 1/9(11.1%) 成对背。"
        ),
        BaihuafenPair(
            "int_12", "1", "12", "8.3%", 8.33, PairGroup.INTEGER,
            "1/6 的一半", "折半推导", "1/6 = 16.7% 直接折半 → 8.33% ≈ 8.3%（12×8 = 96 差一点到 100）。"
        ),
        BaihuafenPair(
            "int_13", "1", "13", "7.7%", 7.69, PairGroup.INTEGER,
            "13 与 7.7 对应记", "谐音口诀", "口诀「十三七七」→ 想成「13 岁遇七夕(7.7)」，且 13×7.7 ≈ 100.1。"
        ),
        BaihuafenPair(
            "int_14", "1", "14", "7.1%", 7.14, PairGroup.INTEGER,
            "1/7 的一半", "折半推导", "1/7 = 14.3% 直接折半 → 7.14% ≈ 7.1%（7 与 14 也互换记）。"
        ),
        BaihuafenPair(
            "int_15", "1", "15", "6.7%", 6.67, PairGroup.INTEGER,
            "15 对应 6.7%", "折半推导", "1/5 = 20% 除以 3 → 6.67% ≈ 6.7%，口诀「十五六七」。"
        ),
        BaihuafenPair(
            "int_16", "1", "16", "6.25%", 6.25, PairGroup.INTEGER,
            "精确值，1/8 的一半", "折半推导", "1/8 = 12.5% 直接折半 → 精确 6.25%，口诀「十六六二五」。"
        ),
        BaihuafenPair(
            "int_17", "1", "17", "5.9%", 5.88, PairGroup.INTEGER,
            "17 与 5.9 互换记", "谐音口诀", "口诀「十七五九」→ 谐音「石漆(17)捂酒(5.9)」，17×5.9 = 100.3。"
        ),
        BaihuafenPair(
            "int_18", "1", "18", "5.6%", 5.56, PairGroup.INTEGER,
            "1/9 的一半", "折半推导", "1/9 = 11.1% 直接折半 → 5.56% ≈ 5.6%，口诀「十八五六」。"
        ),
        BaihuafenPair(
            "int_19", "1", "19", "5.3%", 5.26, PairGroup.INTEGER,
            "19 与 5.3 互换记", "谐音口诀", "口诀「十九五三」→ 谐音「喝酒(19)误事(5.3)」，19×5.3 = 100.7。"
        ),
        BaihuafenPair(
            "int_20", "1", "20", "5%", 5.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "精确值，20×5 = 100。"
        ),

        // 高频小数分母 (19组)
        BaihuafenPair(
            "dec_1_5", "1", "1.5", "66.7%", 66.67, PairGroup.DECIMAL,
            "即 2/3", "化简分子", "分子分母同乘 2 → 2/3，即 33.3%×2 = 66.7%。"
        ),
        BaihuafenPair(
            "dec_1_6", "1", "1.6", "62.5%", 62.5, PairGroup.DECIMAL,
            "即 5/8，精确值", "小数点移位", "由 1/16 = 6.25% 移小数点：分母缩 10 倍，结果扩 10 倍 → 62.5%（即 5/8）。"
        ),
        BaihuafenPair(
            "dec_2_25", "1", "2.25", "44.4%", 44.44, PairGroup.DECIMAL,
            "即 4/9", "化简分子", "2.25 = 9/4，所以 1/2.25 = 4/9 = 11.1%×4 = 44.4%。"
        ),
        BaihuafenPair(
            "dec_2_4", "1", "2.4", "41.7%", 41.67, PairGroup.DECIMAL,
            "即 5/12", "化简分子", "分子分母同乘 5 → 5/12 = 1/12(8.33%)×5 = 41.7%（比 1/2.5=40% 略大）。"
        ),
        BaihuafenPair(
            "dec_2_5", "1", "2.5", "40%", 40.0, PairGroup.DECIMAL,
            "即 2/5，精确值", "小数点移位", "分子分母同乘 2 得 2/5，精确 40%（2.5×40 = 100）。"
        ),
        BaihuafenPair(
            "dec_2_6", "1", "2.6", "38.5%", 38.46, PairGroup.DECIMAL,
            "即 5/13", "折半推导", "13÷5 = 2.6，所以 1/2.6 = 5/13 = 7.7%×5 = 38.5%。"
        ),
        BaihuafenPair(
            "dec_2_7", "1", "2.7", "37%", 37.04, PairGroup.DECIMAL,
            "37.04%，增长率高频", "黄金乘法", "牢记神仙等式 27×37 = 999 ≈ 1000！2.7 与 37% 天生一对，考场超高频。"
        ),
        BaihuafenPair(
            "dec_3_5", "1", "3.5", "28.6%", 28.57, PairGroup.DECIMAL,
            "即 2/7（14.3%×2）", "同乘2法", "见 .5 分母就同乘 2 → 2/7 = 14.3%×2 = 28.6%。"
        ),
        BaihuafenPair(
            "dec_4_5", "1", "4.5", "22.2%", 22.22, PairGroup.DECIMAL,
            "即 2/9（11.1%×2）", "同乘2法", "见 .5 同乘 2 → 2/9 = 11.1%×2 = 22.2%（全是 2 超好记）。"
        ),
        BaihuafenPair(
            "dec_5_5", "1", "5.5", "18.2%", 18.18, PairGroup.DECIMAL,
            "即 2/11（9.1%×2）", "同乘2法", "见 .5 同乘 2 → 2/11 = 9.1%×2 = 18.2%。"
        ),
        BaihuafenPair(
            "dec_6_5", "1", "6.5", "15.4%", 15.38, PairGroup.DECIMAL,
            "即 2/13（7.7%×2）", "同乘2法", "见 .5 同乘 2 → 2/13 = 7.7%×2 = 15.4%。"
        ),
        BaihuafenPair(
            "dec_7_5", "1", "7.5", "13.3%", 13.33, PairGroup.DECIMAL,
            "即 2/15（6.7%×2）", "同乘2法", "见 .5 同乘 2 → 2/15 = 6.67%×2 = 13.3%。"
        ),
        BaihuafenPair(
            "dec_8_5", "1", "8.5", "11.8%", 11.76, PairGroup.DECIMAL,
            "即 2/17（5.9%×2）", "同乘2法", "见 .5 同乘 2 → 2/17 = 5.9%×2 = 11.8%。"
        ),
        BaihuafenPair(
            "dec_9_5", "1", "9.5", "10.5%", 10.53, PairGroup.DECIMAL,
            "即 2/19（5.3%×2）", "互换对称", "9.5 和 10.5 是互换双胞胎：1/9.5 ≈ 10.5%，1/10.5 ≈ 9.5%（或 2/19 = 5.3%×2）。"
        ),
        BaihuafenPair(
            "dec_10_5", "1", "10.5", "9.5%", 9.52, PairGroup.DECIMAL,
            "即 2/21，10.5 与 9.5 互换", "互换对称", "10.5 和 9.5 互换双胞胎：1/10.5 ≈ 9.5%，1/9.5 ≈ 10.5%。"
        ),
        BaihuafenPair(
            "dec_11_5", "1", "11.5", "8.7%", 8.70, PairGroup.DECIMAL,
            "即 2/23", "中值估算", "夹在 1/11(9.1%) 和 1/12(8.3%) 正中间 → 取平均 (9.1+8.3)÷2 = 8.7%。"
        ),
        BaihuafenPair(
            "dec_12_5", "1", "12.5", "8%", 8.0, PairGroup.DECIMAL,
            "即 2/25，精确值", "小数点移位", "由 1/8 = 12.5% 互换得 1/12.5 = 8% 精确值（8×12.5 = 100）。"
        ),
        BaihuafenPair(
            "dec_13_5", "1", "13.5", "7.4%", 7.41, PairGroup.DECIMAL,
            "即 2/27", "中值估算", "夹在 1/13(7.7%) 和 1/14(7.1%) 正中间 → 取平均 (7.7+7.1)÷2 = 7.4%。"
        ),
        BaihuafenPair(
            "dec_14_5", "1", "14.5", "6.9%", 6.90, PairGroup.DECIMAL,
            "即 2/29", "中值估算", "夹在 1/14(7.1%) 和 1/15(6.7%) 正中间 → 取平均 (7.1+6.7)÷2 = 6.9%。"
        )
    )

    val pairById: Map<String, BaihuafenPair> = allPairs.associateBy { it.id }
}
