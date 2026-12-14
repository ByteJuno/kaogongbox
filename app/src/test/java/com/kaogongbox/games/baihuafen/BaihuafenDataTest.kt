package com.kaogongbox.games.baihuafen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BaihuafenDataTest {

    @Test
    fun datasetHas38UniquePairsSplitEvenly() {
        val pairs = BaihuafenData.allPairs
        assertEquals(38, pairs.size)
        assertEquals(19, pairs.count { it.group == PairGroup.INTEGER })
        assertEquals(19, pairs.count { it.group == PairGroup.DECIMAL })

        assertEquals(pairs.size, pairs.map { it.id }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.fractionText }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.percentText }.toSet().size)
    }

    @Test
    fun allPairsAreMathematicallyConsistent() {
        for (pair in BaihuafenData.allPairs) {
            val num = pair.numerator.toDouble()
            val den = pair.denominator.toDouble()
            val calculated = (num / den) * 100.0
            val displayed = pair.percentText.removeSuffix("%").toDouble()

            assertTrue(
                "exactValue mismatch for ${pair.id}: $calculated vs ${pair.exactValue}",
                abs(calculated - pair.exactValue) <= 0.06
            )
            assertTrue(
                "percentText mismatch for ${pair.id}: $calculated vs $displayed",
                abs(calculated - displayed) <= 0.15
            )
        }
    }

    @Test
    fun includesAllKeyPairsFromReferenceScreenshots() {
        val expectedFractions = setOf(
            "1/14", "1/16", "1/2", "1/19", "1/8",
            "1/8.5", "1/10.5", "1/4.5", "1/2.7",
            "1/6", "1/3.5", "1/7"
        )
        val actualFractions = BaihuafenData.allPairs.map { it.fractionText }.toSet()
        for (f in expectedFractions) {
            assertTrue("Missing reference fraction $f", f in actualFractions)
        }
    }

    @Test
    fun everyPairHasActionableMnemonicTagAndGuide() {
        val bannedPhrases = listOf("互换双胞胎", "石漆", "喝酒")
        for (pair in BaihuafenData.allPairs) {
            assertTrue("Blank mnemonicTag for ${pair.id}", pair.mnemonicTag.isNotBlank())
            assertTrue("Short memoryGuide for ${pair.id}: ${pair.memoryGuide}", pair.memoryGuide.length >= 8)
            for (banned in bannedPhrases) {
                assertTrue(
                    "Found rote phrase '$banned' in ${pair.id}: ${pair.memoryGuide}",
                    banned !in pair.memoryGuide
                )
            }
        }
    }
}
