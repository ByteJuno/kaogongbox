package com.kaogongbox.games.formulas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaDataTest {

    @Test
    fun datasetHas24UniqueFormulasAndMnemonics() {
        val pairs = FormulaData.allPairs
        assertEquals(24, pairs.size)
        assertEquals(12, pairs.count { it.groupId == FormulaData.GROUP_GROWTH })
        assertEquals(12, pairs.count { it.groupId == FormulaData.GROUP_RATIO })

        assertEquals(pairs.size, pairs.map { it.id }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.leftText }.toSet().size)
        assertEquals(pairs.size, pairs.map { it.rightText }.toSet().size)

        for (p in pairs) {
            assertTrue("Blank tag for ${p.id}", p.mnemonicTag.isNotBlank())
            assertTrue("Short guide for ${p.id}", p.memoryGuide.length >= 8)
        }
    }
}
