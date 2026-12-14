package com.kaogongbox.games.speedcalc

import com.kaogongbox.core.matching.GenericPairStatsStore
import com.kaogongbox.core.matching.GenericWeaknessCalculator
import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairItem
import com.kaogongbox.core.matching.MatchPairStat
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

enum class SpeedCalcMode(val id: String, val label: String) {
    MIXED("mixed", "综合速算"),
    GROWTH("growth", "增长量秒杀"),
    DIVISION("division", "截位直除"),
    DIVISIBILITY("divisibility", "倍数秒杀")
}

enum class SpeedSkill(
    val id: String,
    val label: String,
    val mode: SpeedCalcMode,
    val mnemonicTag: String,
    val ruleGuide: String
) {
    GROWTH_INC(
        "growth_inc", "增长量 A/(n+1)", SpeedCalcMode.GROWTH, "百化分秒杀",
        "增长率 r ≈ +1/n 时，增长量 ≈ 现期 ÷ (n + 1)，千万别忘记分母 +1。"
    ),
    GROWTH_DEC(
        "growth_dec", "减少量 A/(n-1)", SpeedCalcMode.GROWTH, "百化分秒杀",
        "减少率 r ≈ -1/n 时，减少量 ≈ 现期 ÷ (n - 1)，减少对应分母 -1。"
    ),
    DIV_THREE(
        "div_three", "截三位直除", SpeedCalcMode.DIVISION, "首位/前两位",
        "选项差距 ≥ 10% 时，分母四舍五入截三位，算出前两位即可秒选。"
    ),
    DIV_BASE(
        "div_base", "基期直除估算", SpeedCalcMode.DIVISION, "化除为乘/截位",
        "求基期 A ÷ (1 + r)：|r| ≤ 5% 可近似 A × (1 - r)，否则分母截三位直除。"
    ),
    MULT_3_9(
        "mult_3_9", "3与9的倍数", SpeedCalcMode.DIVISIBILITY, "各位数字和",
        "各位数字相加（可边加边消去 9 或 3），和能被 3(或 9) 整除，原数即能整除。"
    ),
    MULT_4_8(
        "mult_4_8", "4与8的倍数", SpeedCalcMode.DIVISIBILITY, "看末二/末三位",
        "判 4 看末两位能否被 4 整除；判 8 看末三位能否被 8 整除，前面位数全忽略。"
    ),
    MULT_11(
        "mult_11", "11的倍数", SpeedCalcMode.DIVISIBILITY, "奇偶位作差",
        "奇数位数字和 与 偶数位数字和 的差是 0 或 11 的倍数，即可被 11 整除。"
    ),
    MULT_7_13(
        "mult_7_13", "7与13的倍数", SpeedCalcMode.DIVISIBILITY, "末三位作差",
        "从右截出末三位与前面剩余数作差，差能被 7(或 13) 整除即可。"
    );

    fun toMatchPairItem(): MatchPairItem = MatchPairItem(
        id = id,
        leftText = label,
        rightText = mnemonicTag,
        groupId = mode.id,
        groupLabel = mode.label,
        mnemonicTag = mnemonicTag,
        memoryGuide = ruleGuide
    )
}

val SpeedSkillPairItems: List<MatchPairItem> = SpeedSkill.entries.map { it.toMatchPairItem() }

val SpeedCalcStatsStore = GenericPairStatsStore(
    gameId = SpeedCalcGenerator.GAME_ID,
    allPairs = SpeedSkillPairItems
)

data class SpeedQuestion(
    val skill: SpeedSkill,
    val badge: String,
    val prompt: String,
    val subPrompt: String?,
    val options: List<String>,
    val correctIndex: Int,
    val solutionGuide: String
)

private data class FractionSample(
    val percentLabel: String,
    val nText: String,
    val nValue: Double
)

object SpeedCalcGenerator {
    const val GAME_ID = "speedcalc"

    private val growthFractions = listOf(
        FractionSample("33.3%", "3", 3.0),
        FractionSample("25%", "4", 4.0),
        FractionSample("20%", "5", 5.0),
        FractionSample("16.7%", "6", 6.0),
        FractionSample("14.3%", "7", 7.0),
        FractionSample("12.5%", "8", 8.0),
        FractionSample("11.1%", "9", 9.0),
        FractionSample("9.1%", "11", 11.0),
        FractionSample("8.3%", "12", 12.0),
        FractionSample("7.7%", "13", 13.0),
        FractionSample("7.1%", "14", 14.0),
        FractionSample("6.7%", "15", 15.0),
        FractionSample("28.6%", "3.5", 3.5),
        FractionSample("22.2%", "4.5", 4.5)
    )

    fun selectRoundSkills(
        mode: SpeedCalcMode,
        statsMap: Map<String, MatchPairStat>,
        count: Int = 10,
        random: Random = Random
    ): Pair<List<SpeedSkill>, Int> {
        val candidateSkills = when (mode) {
            SpeedCalcMode.MIXED -> SpeedSkill.entries.toList()
            else -> SpeedSkill.entries.filter { it.mode == mode }
        }
        val pendingSkills = candidateSkills.filter { (statsMap[it.id]?.pendingReviews ?: 0) > 0 }
        val result = mutableListOf<SpeedSkill>()

        // Push pending weak skills twice so the user gets extra drills immediately
        for (skill in pendingSkills.shuffled(random)) {
            if (result.size < count) result.add(skill)
            if (result.size < count) result.add(skill)
        }

        // Fill remaining slots weighted by weaknessScore
        while (result.size < count) {
            val weights = candidateSkills.map { skill ->
                val stat = statsMap[skill.id] ?: MatchPairStat(skill.id)
                1.0 + GenericWeaknessCalculator.weaknessScore(stat) * 0.5
            }
            val total = weights.sum()
            var r = random.nextDouble() * total
            var picked = candidateSkills.last()
            for (i in candidateSkills.indices) {
                r -= weights[i]
                if (r <= 0.0) {
                    picked = candidateSkills[i]
                    break
                }
            }
            result.add(picked)
        }

        return result.shuffled(random) to pendingSkills.size
    }

    fun generateRound(
        mode: SpeedCalcMode,
        statsMap: Map<String, MatchPairStat>,
        count: Int = 10,
        random: Random = Random
    ): Triple<List<SpeedQuestion>, Int, Int> {
        val (skills, pushedSkillCount) = selectRoundSkills(mode, statsMap, count, random)
        val questions = skills.map { generateQuestion(it, random) }
        val weakIncluded = skills.distinct().count {
            GenericWeaknessCalculator.isWeak(statsMap[it.id] ?: MatchPairStat(it.id))
        }
        return Triple(questions, weakIncluded, pushedSkillCount)
    }

    fun generateQuestion(skill: SpeedSkill, random: Random = Random): SpeedQuestion {
        return when (skill) {
            SpeedSkill.GROWTH_INC -> generateGrowthQuestion(isIncrease = true, skill = skill, random = random)
            SpeedSkill.GROWTH_DEC -> generateGrowthQuestion(isIncrease = false, skill = skill, random = random)
            SpeedSkill.DIV_THREE -> generateDivThreeQuestion(skill, random)
            SpeedSkill.DIV_BASE -> generateDivBaseQuestion(skill, random)
            SpeedSkill.MULT_3_9 -> generateDivisibilityQuestion(
                divisors = listOf(3, 9),
                skill = skill,
                random = random
            )
            SpeedSkill.MULT_4_8 -> generateDivisibilityQuestion(
                divisors = listOf(4, 8),
                skill = skill,
                random = random
            )
            SpeedSkill.MULT_11 -> generateDivisibilityQuestion(
                divisors = listOf(11),
                skill = skill,
                random = random
            )
            SpeedSkill.MULT_7_13 -> generateDivisibilityQuestion(
                divisors = listOf(7, 13),
                skill = skill,
                random = random
            )
        }
    }

    private fun generateGrowthQuestion(
        isIncrease: Boolean,
        skill: SpeedSkill,
        random: Random
    ): SpeedQuestion {
        val frac = growthFractions[random.nextInt(growthFractions.size)]
        val present = random.nextInt(1800, 9600)
        val denom = if (isIncrease) frac.nValue + 1.0 else frac.nValue - 1.0
        val exact = (present / denom).roundToInt()

        // Realistic exam traps: forgetting ±1, wrong sign, or ±12% shift
        val rawDistractors = listOf(
            (present / frac.nValue).roundToInt(),
            (present / (denom + 1.0)).roundToInt(),
            (present / (denom - 0.8).coerceAtLeast(1.2)).roundToInt(),
            (exact * 1.14).roundToInt(),
            (exact * 0.86).roundToInt(),
            (exact * 1.24).roundToInt(),
            (exact * 0.76).roundToInt()
        )
        val (options, correctIdx) = buildDistinctIntOptions(exact, rawDistractors, minPercentGap = 0.06, random = random)

        val opLabel = if (isIncrease) "增长" else "减少"
        val denomSign = if (isIncrease) "+" else "-"
        val prompt = "现期 = $present，同比$opLabel ${frac.percentLabel}"
        val subPrompt = if (isIncrease) "估算增长量约是多少？" else "估算减少量约是多少？"
        val guide = "${frac.percentLabel} ≈ 1/${frac.nText} → $opLabel 量 ≈ $present ÷ (${frac.nText} $denomSign 1) = $present ÷ ${formatCleanDouble(denom)} ≈ $exact"

        return SpeedQuestion(
            skill = skill,
            badge = skill.label,
            prompt = prompt,
            subPrompt = subPrompt,
            options = options,
            correctIndex = correctIdx,
            solutionGuide = guide
        )
    }

    private fun generateDivThreeQuestion(skill: SpeedSkill, random: Random): SpeedQuestion {
        val numerator = random.nextInt(1400, 9500)
        val denominator = random.nextInt(1100, 8800)
        val exactPercent = (numerator.toDouble() / denominator.toDouble()) * 100.0
        val roundedAnswer = exactPercent.roundToInt().coerceAtLeast(10)

        val multipliers = listOf(0.76, 0.88, 1.13, 1.26, 0.65, 1.38)
        val rawDistractors = multipliers.map { m -> (roundedAnswer * m).roundToInt().coerceAtLeast(3) }
        val (optionsInt, correctIdx) = buildDistinctIntOptions(
            answer = roundedAnswer,
            candidates = rawDistractors,
            minPercentGap = 0.08,
            random = random
        )

        val truncDen = ((denominator + 5) / 10) // 3-digit rounded prefix
        val options = optionsInt.map { "$it%" }
        val guide = "选项差距较大，分母 $denominator 截三位看作 $truncDen（即前三位 $truncDen），$numerator ÷ $denominator ≈ ${String.format("%.1f", exactPercent)}%，选 $roundedAnswer%。"

        return SpeedQuestion(
            skill = skill,
            badge = skill.label,
            prompt = "$numerator ÷ $denominator ≈ ?",
            subPrompt = "用截三位直除估算百分比（选最接近项）",
            options = options,
            correctIndex = correctIdx,
            solutionGuide = guide
        )
    }

    private fun generateDivBaseQuestion(skill: SpeedSkill, random: Random): SpeedQuestion {
        val present = random.nextInt(2200, 9400)
        val ratePercent = listOf(8, 12, 15, 18, 22, 26, 32).random(random)
        val exactBase = (present / (1.0 + ratePercent / 100.0)).roundToInt()

        val rawDistractors = listOf(
            (exactBase * 0.84).roundToInt(),
            (exactBase * 0.91).roundToInt(),
            (exactBase * 1.09).roundToInt(),
            (exactBase * 1.18).roundToInt(),
            (present * (1.0 + ratePercent / 100.0)).roundToInt() // trap: multiplied instead of divided
        )
        val (options, correctIdx) = buildDistinctIntOptions(
            answer = exactBase,
            candidates = rawDistractors,
            minPercentGap = 0.07,
            random = random
        )
        val denomScaled = 100 + ratePercent
        val guide = "基期 = $present ÷ 1.$ratePercent，把分母看作三位 $denomScaled 直除，得首位和次位约 $exactBase。"

        return SpeedQuestion(
            skill = skill,
            badge = skill.label,
            prompt = "现期 = $present，增长率 = $ratePercent%",
            subPrompt = "估算基期量约是多少？",
            options = options,
            correctIndex = correctIdx,
            solutionGuide = guide
        )
    }

    private fun generateDivisibilityQuestion(
        divisors: List<Int>,
        skill: SpeedSkill,
        random: Random
    ): SpeedQuestion {
        val divisor = divisors[random.nextInt(divisors.size)]
        val minMult = (1000 + divisor - 1) / divisor
        val maxMult = 9999 / divisor
        val correctNum = random.nextInt(minMult, maxMult + 1) * divisor

        val distractors = mutableSetOf<Int>()
        var attempts = 0
        while (distractors.size < 3 && attempts < 200) {
            attempts++
            val candidate = random.nextInt(1000, 10000)
            if (candidate != correctNum && candidate % divisor != 0) {
                distractors.add(candidate)
            }
        }
        // Fallback deterministic non-multiples if needed
        var offset = 1
        while (distractors.size < 3) {
            val candidate = (correctNum + offset).coerceIn(1000, 9999)
            if (candidate != correctNum && candidate % divisor != 0) {
                distractors.add(candidate)
            }
            offset++
        }

        val combined = (listOf(correctNum) + distractors.take(3)).shuffled(random)
        val correctIndex = combined.indexOf(correctNum)
        val guide = buildDivisibilityGuide(correctNum, divisor)

        return SpeedQuestion(
            skill = skill,
            badge = "${divisor}的倍数",
            prompt = "下面哪个数能被 $divisor 整除？",
            subPrompt = "利用数字特征 3 秒秒杀",
            options = combined.map { it.toString() },
            correctIndex = correctIndex,
            solutionGuide = guide
        )
    }

    private fun buildDivisibilityGuide(number: Int, divisor: Int): String {
        val digits = number.toString().map { it.digitToInt() }
        return when (divisor) {
            3, 9 -> {
                val sum = digits.sum()
                "各位数字和 = ${digits.joinToString("+")} = $sum，能被 $divisor 整除，所以选 $number。"
            }
            4 -> {
                val lastTwo = number % 100
                "判 4 看末两位：$number 的末两位是 ${lastTwo.toString().padStart(2, '0')}，$lastTwo ÷ 4 = ${lastTwo / 4}，可整除！"
            }
            8 -> {
                val lastThree = number % 1000
                "判 8 看末三位：$number 的末三位是 ${lastThree.toString().padStart(3, '0')}，$lastThree ÷ 8 = ${lastThree / 8}，可整除！"
            }
            11 -> {
                val oddSum = digits[0] + digits[2]
                val evenSum = digits[1] + digits[3]
                val diff = abs(oddSum - evenSum)
                "奇位和(${digits[0]}+${digits[2]}=$oddSum) 与 偶位和(${digits[1]}+${digits[3]}=$evenSum) 之差为 $diff，是 11 的倍数！"
            }
            else -> { // 7 or 13
                val head = number / 1000
                val tail = number % 1000
                val diff = abs(tail - head)
                "末三位 $tail 与前面 $head 作差 = $diff，$diff ÷ $divisor = ${diff / divisor}，能被 $divisor 整除！"
            }
        }
    }

    private fun buildDistinctIntOptions(
        answer: Int,
        candidates: List<Int>,
        minPercentGap: Double,
        random: Random
    ): Pair<List<String>, Int> {
        val chosen = mutableListOf(answer)
        fun fitsGap(v: Int): Boolean {
            if (v <= 0) return false
            return chosen.all { existing ->
                val maxAbs = maxOf(existing, v).toDouble()
                abs(existing - v) >= maxOf(3.0, maxAbs * minPercentGap)
            }
        }
        for (c in candidates) {
            if (chosen.size >= 4) break
            if (fitsGap(c)) chosen.add(c)
        }
        var step = 1
        while (chosen.size < 4) {
            val delta = maxOf(5, (answer * (0.09 * step)).roundToInt())
            val candUp = answer + delta
            val candDown = (answer - delta).coerceAtLeast(2)
            if (fitsGap(candUp)) chosen.add(candUp)
            if (chosen.size < 4 && fitsGap(candDown)) chosen.add(candDown)
            step++
        }
        val shuffled = chosen.shuffled(random)
        val idx = shuffled.indexOf(answer)
        return shuffled.map { it.toString() } to idx
    }

    private fun formatCleanDouble(v: Double): String {
        return if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
    }
}
