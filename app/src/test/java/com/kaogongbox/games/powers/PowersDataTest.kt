package com.kaogongbox.games.powers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PowersDataTest {

    @Test
    fun datasetHas35StrictlyUniqueValuesAndValidMnemonics() {
        val pairs = PowersData.allPairs
        assertEquals(35, pairs.size)
        assertEquals(19, pairs.count { it.groupId == PowersData.GROUP_SQUARES })
        assertEquals(16, pairs.count { it.groupId == PowersData.GROUP_CUBES })

        assertEquals(pairs.size, pairs.map { it.id }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.leftText }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.rightText }.toSet().size)

        for (p in pairs) {
            assertTrue("Blank tag for ${p.id}", p.mnemonicTag.isNotBlank())
            assertTrue("Short guide for ${p.id}", p.memoryGuide.length >= 8)
            assertTrue("Unexpected '?' in guide for ${p.id}", "?" !in p.memoryGuide)
        }
    }

    @Test
    fun everyPowerExpressionEqualsItsRightHandValue() {
        for (p in PowersData.allPairs) {
            val expected = p.rightText.toInt()
            val actual = evalPowerText(p.leftText)
            assertEquals("Math mismatch for ${p.leftText}", expected, actual)
        }
    }

    private fun evalPowerText(expr: String): Int {
        val supMap = mapOf(
            '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
            '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9'
        )
        val splitIdx = expr.indexOfFirst { it in supMap }
        val base = expr.substring(0, splitIdx).toDouble()
        val exp = expr.substring(splitIdx).map { supMap.getValue(it) }.joinToString("").toInt()
        return base.pow(exp).toInt()
    }
}
