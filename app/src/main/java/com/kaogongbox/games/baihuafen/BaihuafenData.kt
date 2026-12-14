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
            "精确值，一半", "黄金基准", "一半就是 50%，精确值。"
        ),
        BaihuafenPair(
            "int_3", "1", "3", "33.3%", 33.33, PairGroup.INTEGER,
            "33.33% 循环", "黄金基准", "100÷3 = 33.33% 循环，是推导 1/6、1/12 的母数。"
        ),
        BaihuafenPair(
            "int_4", "1", "4", "25%", 25.0, PairGroup.INTEGER,
            "精确值，四分之一", "黄金基准", "一半的一半（50%÷2 = 25%），推导 1/8、1/16 的母数。"
        ),
        BaihuafenPair(
            "int_5", "1", "5", "20%", 20.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "5×20 = 100，秒出 20%。"
        ),
        BaihuafenPair(
            "int_6", "1", "6", "16.7%", 16.67, PairGroup.INTEGER,
            "1/3 的一半", "折半链", "由 1/3(33.3%) 直接折半 → 16.67% ≈ 16.7%。"
        ),
        BaihuafenPair(
            "int_7", "1", "7", "14.3%", 14.29, PairGroup.INTEGER,
            "7→14→28 倍增", "倍增规律", "7 翻倍得 14，14 再翻倍得 28 → 14.28% 四舍五入 14.3%（142857循环）。"
        ),
        BaihuafenPair(
            "int_8", "1", "8", "12.5%", 12.5, PairGroup.INTEGER,
            "精确值，1/4 的一半", "折半链", "由 1/4(25%) 直接折半 → 精确 12.5%（牢记 8×125 = 1000）。"
        ),
        BaihuafenPair(
            "int_9", "1", "9", "11.1%", 11.11, PairGroup.INTEGER,
            "凑 20 法：20-9=11", "凑20法", "围绕 10 相加凑 20：20 - 9 = 11，因 9×11 = 99 差 1，补 .1 得 11.1%（满屏都是 1）。"
        ),
        BaihuafenPair(
            "int_10", "1", "10", "10%", 10.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "10×10 = 100，也是周边「凑 20 法」的对称中心。"
        ),
        BaihuafenPair(
            "int_11", "1", "11", "9.1%", 9.09, PairGroup.INTEGER,
            "凑 20 法：20-11=9", "凑20法", "围绕 10 相加凑 20：20 - 11 = 9，因 11×9 = 99 差 1，补 .1 得 9.1%（9.09循环）。"
        ),
        BaihuafenPair(
            "int_12", "1", "12", "8.3%", 8.33, PairGroup.INTEGER,
            "1/6 的一半", "折半链", "由 1/6(16.7%) 直接折半 → 8.33% ≈ 8.3%（3→6→12 连砍两半）。"
        ),
        BaihuafenPair(
            "int_13", "1", "13", "7.7%", 7.69, PairGroup.INTEGER,
            "夹在 1/12 与 1/14 中间", "夹心中值", "夹在 1/12(8.3%) 与 1/14(7.1%) 正中间 → 取平均 (8.3+7.1)÷2 = 7.7%（叠数 7.7）。"
        ),
        BaihuafenPair(
            "int_14", "1", "14", "7.1%", 7.14, PairGroup.INTEGER,
            "1/7 的一半", "折半链", "由 1/7(14.3%) 直接折半 → 7.14% ≈ 7.1%，记住 1/7 就能白送 1/14。"
        ),
        BaihuafenPair(
            "int_15", "1", "15", "6.7%", 6.67, PairGroup.INTEGER,
            "1/5 再除以 3", "拆分口算", "把分母拆成 5×3：1/5(20%) ÷ 3 = 6.67% ≈ 6.7%，无需死背。"
        ),
        BaihuafenPair(
            "int_16", "1", "16", "6.25%", 6.25, PairGroup.INTEGER,
            "1/8 的一半", "折半链", "折半链 1/4(25%) → 1/8(12.5%) → 1/16 = 6.25%（精确值）。"
        ),
        BaihuafenPair(
            "int_17", "1", "17", "5.9%", 5.88, PairGroup.INTEGER,
            "从 1/20 倒推加 0.3%", "20倒推0.3", "以 1/20 = 5.0% 往回每减 1 分母加 0.3%：20→5.0、19→5.3、18→5.6、17→5.9%！"
        ),
        BaihuafenPair(
            "int_18", "1", "18", "5.6%", 5.56, PairGroup.INTEGER,
            "1/9 折半 / 倒推 0.3", "折半链", "由 1/9(11.1%) 直接折半得 5.56% ≈ 5.6%（同时也符合 20 倒推等差 0.3：5.0→5.3→5.6%）。"
        ),
        BaihuafenPair(
            "int_19", "1", "19", "5.3%", 5.26, PairGroup.INTEGER,
            "从 1/20 倒推加 0.3%", "20倒推0.3", "从 1/20 = 5.0% 往回退 1 格加 0.3% → 5.3%！（17/18/19/20 记住 5.9/5.6/5.3/5.0 等差 0.3）。"
        ),
        BaihuafenPair(
            "int_20", "1", "20", "5%", 5.0, PairGroup.INTEGER,
            "精确值", "黄金基准", "20×5 = 100 精确 5%，是倒推 1/19、1/18、1/17 等差 0.3 的起点。"
        ),

        // 高频小数分母 (19组)
        BaihuafenPair(
            "dec_1_5", "1", "1.5", "66.7%", 66.67, PairGroup.DECIMAL,
            "同乘 2 化为 2/3", "同乘2化整", "分子分母同乘 2 变 2/3 → 33.3%×2 = 66.7%。"
        ),
        BaihuafenPair(
            "dec_1_6", "1", "1.6", "62.5%", 62.5, PairGroup.DECIMAL,
            "由 1/16 移小数点", "小数点移位", "由 1/16 = 6.25% 移位：分母缩 10 倍，结果扩 10 倍 → 62.5%（即 5/8）。"
        ),
        BaihuafenPair(
            "dec_2_25", "1", "2.25", "44.4%", 44.44, PairGroup.DECIMAL,
            "1/4.5 的 2 倍", "折半翻倍", "分母 2.25 是 4.5 的一半，所以结果是 1/4.5(22.2%) 的 2 倍 → 44.4%（满屏 4）。"
        ),
        BaihuafenPair(
            "dec_2_4", "1", "2.4", "41.7%", 41.67, PairGroup.DECIMAL,
            "化为 5/12", "拆分口算", "1/2.4 = 5/12，由 1/12(8.33%) × 5 = 41.7%（也可看作比 1/2.5=40% 略大）。"
        ),
        BaihuafenPair(
            "dec_2_5", "1", "2.5", "40%", 40.0, PairGroup.DECIMAL,
            "同乘 2 化为 2/5", "同乘2化整", "分子分母同乘 2 变 2/5 → 20%×2 = 40%（精确值，25×4 = 100）。"
        ),
        BaihuafenPair(
            "dec_2_6", "1", "2.6", "38.5%", 38.46, PairGroup.DECIMAL,
            "由 1/13 移位折半", "移位折半", "由 1/13 = 7.7% 小数点左移得 1/1.3 = 77%，再折半 77%÷2 = 38.5%！"
        ),
        BaihuafenPair(
            "dec_2_7", "1", "2.7", "37%", 37.04, PairGroup.DECIMAL,
            "27×37 = 999 ≈ 1000", "黄金乘法", "牢记 3×37 = 111 → 再乘 9 得 27×37 = 999 ≈ 1000，移小数点即 2.7 配 37%！"
        ),
        BaihuafenPair(
            "dec_3_5", "1", "3.5", "28.6%", 28.57, PairGroup.DECIMAL,
            "同乘 2 化为 2/7", "同乘2化整", "分母带 .5 先同乘 2 变 2/7 → 把 1/7(14.3%) 翻倍得 28.6%。"
        ),
        BaihuafenPair(
            "dec_4_5", "1", "4.5", "22.2%", 22.22, PairGroup.DECIMAL,
            "同乘 2 化为 2/9", "同乘2化整", "分母带 .5 同乘 2 变 2/9 → 把 1/9(11.1%) 翻倍得 22.2%（全是 2）。"
        ),
        BaihuafenPair(
            "dec_5_5", "1", "5.5", "18.2%", 18.18, PairGroup.DECIMAL,
            "同乘 2 化为 2/11", "同乘2化整", "分母带 .5 同乘 2 变 2/11 → 把 1/11(9.1%) 翻倍得 18.2%。"
        ),
        BaihuafenPair(
            "dec_6_5", "1", "6.5", "15.4%", 15.38, PairGroup.DECIMAL,
            "1/6 与 1/7 取中值", "夹心中值", "夹在 1/6(16.7%) 与 1/7(14.3%) 之间取中值 ≈ 15.5%，同乘 2 得 2/13 = 7.7%×2 = 15.4%。"
        ),
        BaihuafenPair(
            "dec_7_5", "1", "7.5", "13.3%", 13.33, PairGroup.DECIMAL,
            "1/7 与 1/8 取中值", "夹心中值", "夹在 1/7(14.3%) 与 1/8(12.5%) 之间取中值 ≈ 13.4%，同乘 2 得 2/15 = 6.67%×2 = 13.3%。"
        ),
        BaihuafenPair(
            "dec_8_5", "1", "8.5", "11.8%", 11.76, PairGroup.DECIMAL,
            "1/8 与 1/9 取中值", "夹心中值", "夹在 1/8(12.5%) 与 1/9(11.1%) 正中间 → (12.5+11.1)÷2 = 11.8%，零误差秒出！"
        ),
        BaihuafenPair(
            "dec_9_5", "1", "9.5", "10.5%", 10.53, PairGroup.DECIMAL,
            "凑 20 法：20-9.5=10.5", "凑20法", "围绕 10 相加凑 20：20 - 9.5 = 10.5%（因 9.5×10.5 = 99.75 ≈ 100），也可取 1/9 与 1/10 中值。"
        ),
        BaihuafenPair(
            "dec_10_5", "1", "10.5", "9.5%", 9.52, PairGroup.DECIMAL,
            "凑 20 法：20-10.5=9.5", "凑20法", "围绕 10 相加凑 20：20 - 10.5 = 9.5%（因 10.5×9.5 = 99.75 ≈ 100），比 1/11(9.1%) 更大。"
        ),
        BaihuafenPair(
            "dec_11_5", "1", "11.5", "8.7%", 8.70, PairGroup.DECIMAL,
            "1/11 与 1/12 取中值", "夹心中值", "夹在 1/11(9.1%) 与 1/12(8.3%) 正中间 → (9.1+8.3)÷2 = 8.7%，零误差秒出！"
        ),
        BaihuafenPair(
            "dec_12_5", "1", "12.5", "8%", 8.0, PairGroup.DECIMAL,
            "12.5×8 = 100", "凑整乘法", "牢记 8×125 = 1000 → 移位得 12.5×8 = 100，精确 8%（亦为 1/12 与 1/13 正中点）。"
        ),
        BaihuafenPair(
            "dec_13_5", "1", "13.5", "7.4%", 7.41, PairGroup.DECIMAL,
            "1/13 与 1/14 取中值", "夹心中值", "夹在 1/13(7.7%) 与 1/14(7.1%) 正中间 → (7.7+7.1)÷2 = 7.4%，零误差秒出！"
        ),
        BaihuafenPair(
            "dec_14_5", "1", "14.5", "6.9%", 6.90, PairGroup.DECIMAL,
            "1/14 与 1/15 取中值", "夹心中值", "夹在 1/14(7.1%) 与 1/15(6.7%) 正中间 → (7.1+6.7)÷2 = 6.9%，零误差秒出！"
        )
    )

    val pairById: Map<String, BaihuafenPair> = allPairs.associateBy { it.id }
}
