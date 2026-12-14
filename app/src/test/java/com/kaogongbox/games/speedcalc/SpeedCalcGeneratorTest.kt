package com.kaogongbox.games.speedcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SpeedCalcGeneratorTest {

    @Test
    fun generated200QuestionsHave4DistinctOptionsAndExactDivisibilityWinner() {
        val rng = Random(2026)
        repeat(50) {
            for (mode in SpeedCalcMode.entries) {
                val (questions, _, _) = SpeedCalcGenerator.generateRound(mode, emptyMap(), count = 4, random = rng)
                assertEquals(4, questions.size)
                for (q in questions) {
                    assertEquals(4, q.options.size)
                    assertEquals("Duplicate options in ${q.prompt}: ${q.options}", 4, q.options.toSet().size)
                    assertTrue(q.correctIndex in 0..3)
                    assertTrue(q.solutionGuide.isNotBlank())

                    if (q.skill.mode == SpeedCalcMode.DIVISIBILITY) {
                        val divisor = q.badge.removeSuffix("的倍数").toInt()
                        val nums = q.options.map { it.toInt() }
                        val divisibleFlags = nums.map { it % divisor == 0 }
                        assertEquals(
                            "Expected exactly 1 divisible by $divisor in $nums",
                            1,
                            divisibleFlags.count { it }
                        )
                        assertTrue(divisibleFlags[q.correctIndex])
                    }
                }
            }
        }
    }
}
