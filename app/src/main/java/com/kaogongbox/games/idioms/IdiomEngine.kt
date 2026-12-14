package com.kaogongbox.games.idioms

import com.kaogongbox.core.matching.GenericPairStatsStore
import com.kaogongbox.core.matching.GenericWeaknessCalculator
import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairItem
import com.kaogongbox.core.matching.MatchPairStat
import kotlin.random.Random

val IdiomPairItems: List<MatchPairItem> = IdiomData.allItems.map { it.toMatchPairItem() }

val IdiomStatsStore = GenericPairStatsStore(
    gameId = IdiomData.GAME_ID,
    allPairs = IdiomPairItems
)

data class IdiomQuestionDisplay(
    val item: IdiomQuestionItem,
    val leftWord: String,
    val rightWord: String,
    val correctIsLeft: Boolean
)

data class IdiomGameState(
    val mode: MatchModeOption,
    val questions: List<IdiomQuestionDisplay>,
    val currentIndex: Int = 0,
    val correctCount: Int = 0,
    val mistakesCount: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val roundWrongIds: Set<String> = emptySet(),
    val reviewPushCount: Int = 0,
    val selectedIsLeft: Boolean? = null,
    val lastWasCorrect: Boolean? = null,
    val isCompleted: Boolean = false
) {
    val totalQuestions: Int get() = questions.size
    val currentQuestion: IdiomQuestionDisplay? get() = questions.getOrNull(currentIndex)
    val accuracyPercent: Int
        get() {
            val total = correctCount + mistakesCount
            return if (total == 0) 100 else ((correctCount * 100f) / total).toInt()
        }
}

sealed class IdiomAnswerOutcome {
    data object Ignored : IdiomAnswerOutcome()
    data class Correct(
        val item: IdiomQuestionItem,
        val combo: Int,
        val reactionMs: Long,
        val completed: Boolean
    ) : IdiomAnswerOutcome()

    data class Wrong(
        val item: IdiomQuestionItem,
        val completed: Boolean
    ) : IdiomAnswerOutcome()
}

class IdiomDrillEngine(
    private val random: Random = Random
) {
    private val itemById = IdiomData.allItems.associateBy { it.id }

    var state: IdiomGameState = IdiomGameState(
        mode = IdiomData.modes.first(),
        questions = emptyList()
    )
        private set

    private var questionStartElapsedMs: Long = 0L

    fun startNewRound(
        mode: MatchModeOption,
        statsMap: Map<String, MatchPairStat>,
        count: Int = 10
    ): IdiomGameState {
        questionStartElapsedMs = 0L
        val selection = GenericWeaknessCalculator.selectPairsForRound(
            mode = mode,
            allPairs = IdiomPairItems,
            statsMap = statsMap,
            count = count,
            random = random
        )
        val questions = selection.pairs.mapNotNull { pair ->
            val item = itemById[pair.id] ?: return@mapNotNull null
            val correctIsLeft = random.nextBoolean()
            IdiomQuestionDisplay(
                item = item,
                leftWord = if (correctIsLeft) item.correctWord else item.distractorWord,
                rightWord = if (correctIsLeft) item.distractorWord else item.correctWord,
                correctIsLeft = correctIsLeft
            )
        }
        state = IdiomGameState(
            mode = mode,
            questions = questions,
            reviewPushCount = selection.reviewPushCount
        )
        return state
    }

    fun submitAnswer(choseLeft: Boolean, currentElapsedMs: Long): IdiomAnswerOutcome {
        if (state.isCompleted || state.selectedIsLeft != null) {
            return IdiomAnswerOutcome.Ignored
        }
        val q = state.currentQuestion ?: return IdiomAnswerOutcome.Ignored
        val isCorrect = (choseLeft == q.correctIsLeft)
        val reactionMs = (currentElapsedMs - questionStartElapsedMs).coerceAtLeast(300L)
        val isLast = state.currentIndex >= state.questions.lastIndex

        return if (isCorrect) {
            val nextCombo = state.combo + 1
            state = state.copy(
                selectedIsLeft = choseLeft,
                lastWasCorrect = true,
                correctCount = state.correctCount + 1,
                combo = nextCombo,
                maxCombo = maxOf(state.maxCombo, nextCombo)
            )
            IdiomAnswerOutcome.Correct(
                item = q.item,
                combo = nextCombo,
                reactionMs = reactionMs,
                completed = isLast
            )
        } else {
            state = state.copy(
                selectedIsLeft = choseLeft,
                lastWasCorrect = false,
                mistakesCount = state.mistakesCount + 1,
                combo = 0,
                roundWrongIds = state.roundWrongIds + q.item.id
            )
            IdiomAnswerOutcome.Wrong(
                item = q.item,
                completed = isLast
            )
        }
    }

    fun advanceToNextQuestion(currentElapsedMs: Long): Boolean {
        if (state.isCompleted) return true
        val nextIndex = state.currentIndex + 1
        return if (nextIndex >= state.questions.size) {
            state = state.copy(
                selectedIsLeft = null,
                lastWasCorrect = null,
                isCompleted = true
            )
            true
        } else {
            questionStartElapsedMs = currentElapsedMs
            state = state.copy(
                currentIndex = nextIndex,
                selectedIsLeft = null,
                lastWasCorrect = null
            )
            false
        }
    }
}
