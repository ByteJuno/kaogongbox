package com.kaogongbox.games.idioms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class IdiomDataTest {

    @Test
    fun datasetHas32ValidConfusableIdiomItems() {
        val items = IdiomData.allItems
        assertEquals(32, items.size)
        assertEquals(16, items.count { it.group == IdiomGroup.TONE })
        assertEquals(16, items.count { it.group == IdiomGroup.SCOPE })
        assertEquals(items.size, items.map { it.id }.toSet().size)

        for (item in items) {
            assertTrue("Missing blank ____ in ${item.id}", "____" in item.sentence)
            assertNotEquals(item.correctWord, item.distractorWord)
            assertTrue("Blank tag in ${item.id}", item.mnemonicTag.isNotBlank())
            assertTrue("Short guide in ${item.id}", item.memoryGuide.length >= 10)
        }
    }

    @Test
    fun drillEngineCompletes10QuestionsAndTracksMistakes() {
        val engine = IdiomDrillEngine(Random(99))
        val initial = engine.startNewRound(IdiomData.modes.first(), emptyMap(), count = 10)
        assertEquals(10, initial.totalQuestions)

        for (idx in 0 until 10) {
            val q = engine.state.currentQuestion!!
            val out = if (idx == 2) {
                engine.submitAnswer(choseLeft = !q.correctIsLeft, currentElapsedMs = 1000L * (idx + 1))
            } else {
                engine.submitAnswer(choseLeft = q.correctIsLeft, currentElapsedMs = 1000L * (idx + 1))
            }
            if (idx == 2) assertTrue(out is IdiomAnswerOutcome.Wrong)
            else assertTrue(out is IdiomAnswerOutcome.Correct)
            val done = engine.advanceToNextQuestion(1000L * (idx + 1))
            assertEquals(idx == 9, done)
        }

        assertTrue(engine.state.isCompleted)
        assertEquals(9, engine.state.correctCount)
        assertEquals(1, engine.state.mistakesCount)
        assertEquals(1, engine.state.roundWrongIds.size)
    }
}
