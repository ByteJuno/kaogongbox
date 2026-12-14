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
    val activeIndex: Int = 0,
    val answeredChoices: Map<Int, Boolean> = emptyMap(),
    val correctCount: Int = 0,
    val mistakesCount: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val roundWrongIds: Set<String> = emptySet(),
    val reviewPushCount: Int = 0,
    val isCompleted: Boolean = false
) {
    val totalQuestions: Int get() = questions.size
    val currentQuestion: IdiomQuestionDisplay? get() = questions.getOrNull(currentIndex)
    val currentSelectedIsLeft: Boolean? get() = answeredChoices[currentIndex]
    val isReviewingCurrent: Boolean get() = currentIndex in answeredChoices
    val lastWasCorrect: Boolean?
        get() {
            val chosen = currentSelectedIsLeft ?: return null
            val q = currentQuestion ?: return null
            return chosen == q.correctIsLeft
        }
    val canGoPrevious: Boolean get() = currentIndex > 0
    val canGoNext: Boolean
        get() = isReviewingCurrent && (currentIndex < questions.lastIndex || activeIndex >= questions.size)

    // Kept for existing property access compatibility
    val selectedIsLeft: Boolean? get() = currentSelectedIsLeft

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
        val idx = state.currentIndex
        if (state.isCompleted || idx != state.activeIndex || idx in state.answeredChoices) {
            return IdiomAnswerOutcome.Ignored
        }
        val q = state.currentQuestion ?: return IdiomAnswerOutcome.Ignored
        val isCorrect = (choseLeft == q.correctIsLeft)
        val reactionMs = (currentElapsedMs - questionStartElapsedMs).coerceAtLeast(300L)
        val isLast = idx >= state.questions.lastIndex
        val nextChoices = state.answeredChoices + (idx to choseLeft)
        val nextActive = idx + 1

        return if (isCorrect) {
            val nextCombo = state.combo + 1
            state = state.copy(
                activeIndex = nextActive,
                answeredChoices = nextChoices,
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
                activeIndex = nextActive,
                answeredChoices = nextChoices,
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

    fun goToPrevious(): Boolean {
        if (state.currentIndex <= 0) return false
        state = state.copy(currentIndex = state.currentIndex - 1)
        return true
    }

    fun advanceToNextQuestion(currentElapsedMs: Long): Boolean {
        if (state.isCompleted) return true
        if (state.currentIndex !in state.answeredChoices) return false

        val nextIndex = state.currentIndex + 1
        return if (nextIndex >= state.questions.size) {
            state = state.copy(isCompleted = true)
            true
        } else {
            if (nextIndex == state.activeIndex) {
                questionStartElapsedMs = currentElapsedMs
            }
            state = state.copy(currentIndex = nextIndex)
            false
        }
    }
}
