package com.kaogongbox.games.idioms

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.formatMillisTenths
import com.kaogongbox.core.matching.GenericWeaknessCalculator
import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairStat
import com.kaogongbox.ui.BackChevronIcon
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.CloseCrossIcon
import com.kaogongbox.ui.FeedbackSettingsDialog
import com.kaogongbox.ui.RestartArrowIcon
import kotlinx.coroutines.delay

@Composable
fun IdiomScreen(
    onBack: () -> Unit
) {
    val engine = remember { IdiomDrillEngine() }
    val itemById = remember { IdiomData.allItems.associateBy { it.id } }

    var gameState by remember {
        mutableStateOf(
            engine.startNewRound(
                mode = IdiomData.modes.first(),
                statsMap = IdiomStatsStore.snapshot(),
                count = 10
            )
        )
    }

    var elapsedMs by remember { mutableLongStateOf(0L) }
    var manualPaused by remember { mutableStateOf(false) }
    var lifecyclePaused by remember { mutableStateOf(false) }
    var showReferenceTable by remember { mutableStateOf(false) }
    var showFeedbackSettings by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var isNewBest by remember { mutableStateOf(false) }
    var coachItem by remember { mutableStateOf<IdiomQuestionItem?>(null) }
    var stayOnCurrentToReview by remember { mutableStateOf(false) }

    val statsRevision = IdiomStatsStore.statsRevision
    val weakCount = remember(statsRevision) { IdiomStatsStore.weakPairCount() }
    val pendingReviewCount = remember(statsRevision) { IdiomStatsStore.pendingReviewPairCount() }

    val isTimerRunning = !gameState.isCompleted &&
        !manualPaused &&
        !lifecyclePaused &&
        !showReferenceTable &&
        !showFeedbackSettings &&
        coachItem == null &&
        !gameState.isReviewingCurrent

    LaunchedEffect(isTimerRunning) {
        if (!isTimerRunning) return@LaunchedEffect
        var lastTick = SystemClock.elapsedRealtime()
        while (true) {
            delay(50L)
            val now = SystemClock.elapsedRealtime()
            elapsedMs += (now - lastTick).coerceAtLeast(0L)
            lastTick = now
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> lifecyclePaused = true
                Lifecycle.Event.ON_RESUME -> lifecyclePaused = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun moveToNext() {
        stayOnCurrentToReview = false
        val completed = engine.advanceToNextQuestion(elapsedMs)
        gameState = engine.state
        if (completed) {
            FeedbackEngine.roundComplete()
            isNewBest = IdiomStatsStore.recordRoundResult(gameState.mode.id, elapsedMs)
            showCompleteDialog = true
        }
    }

    // Auto-advance only on fresh answers (never when reviewing previous questions or staying to inspect)
    LaunchedEffect(gameState.currentIndex, gameState.currentSelectedIsLeft, coachItem, stayOnCurrentToReview) {
        val selected = gameState.currentSelectedIsLeft ?: return@LaunchedEffect
        if (coachItem != null || stayOnCurrentToReview) return@LaunchedEffect
        if (gameState.currentIndex != gameState.activeIndex - 1) return@LaunchedEffect
        val delayMs = if (gameState.lastWasCorrect == true) 360L else 620L
        delay(delayMs)
        if (coachItem == null && !stayOnCurrentToReview) {
            moveToNext()
        }
        @Suppress("UNUSED_EXPRESSION")
        selected
    }

    fun startRound(mode: MatchModeOption) {
        manualPaused = false
        showCompleteDialog = false
        isNewBest = false
        coachItem = null
        stayOnCurrentToReview = false
        elapsedMs = 0L
        gameState = engine.startNewRound(
            mode = mode,
            statsMap = IdiomStatsStore.snapshot(),
            count = 10
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BoxColors.CreamBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    FeedbackEngine.tap()
                    onBack()
                },
                modifier = Modifier.size(38.dp)
            ) {
                BackChevronIcon(tint = BoxColors.InkPrimary, size = 20.dp)
            }

            Text(
                text = "易混成语",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BoxColors.InkPrimary
            )

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        FeedbackEngine.tap()
                        startRound(gameState.mode)
                    },
                shape = RoundedCornerShape(10.dp),
                color = BoxColors.SurfaceWhite,
                border = BorderStroke(1.dp, BoxColors.HairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RestartArrowIcon(tint = BoxColors.InkPrimary, size = 14.dp)
                    Text("重开", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = BoxColors.InkPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Header Info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "易混成语",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    if (gameState.isReviewingCurrent && gameState.currentIndex < gameState.activeIndex - 1) {
                        Surface(shape = RoundedCornerShape(8.dp), color = BoxColors.AccentIndigoSoft) {
                            Text(
                                text = "回看中",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentIndigo,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (gameState.combo >= 2 && BoxStorage.feedbackSettings.comboEffectsEnabled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.HintBg,
                            border = BorderStroke(1.dp, BoxColors.HintBorder)
                        ) {
                            Text(
                                text = "${gameState.combo} 连击",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.HintText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (gameState.reviewPushCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.AccentRoseSoft
                        ) {
                            Text(
                                text = "本局推送错题 ${gameState.reviewPushCount} 题",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentRoseText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val qNum = (gameState.currentIndex + 1).coerceAtMost(gameState.totalQuestions)
                Text(
                    text = "${gameState.mode.label} · 第 $qNum / ${gameState.totalQuestions} 题",
                    fontSize = 12.5.sp,
                    color = BoxColors.InkSecondary
                )
            }

            Text(
                text = formatMillisTenths(elapsedMs),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = BoxColors.InkPrimary,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Mode chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (mode in IdiomData.modes) {
                val active = mode.id == gameState.mode.id
                val label = if (mode.isWeaknessMode && weakCount > 0) {
                    "弱项($weakCount)"
                } else {
                    mode.label
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (mode.id != gameState.mode.id) {
                                FeedbackEngine.tap()
                                startRound(mode)
                            }
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) BoxColors.InkPrimary else BoxColors.SurfaceWhite,
                    border = BorderStroke(
                        1.dp,
                        if (active) BoxColors.InkPrimary else BoxColors.HairlineBorder
                    )
                ) {
                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else BoxColors.InkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Toolbar (3 items)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IdiomToolbarBtn(
                label = if (manualPaused) "继续" else "暂停",
                modifier = Modifier.weight(1f),
                highlighted = manualPaused,
                onClick = {
                    FeedbackEngine.tap()
                    manualPaused = !manualPaused
                }
            )
            IdiomToolbarBtn(
                label = "辨析表",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showReferenceTable = true
                }
            )
            IdiomToolbarBtn(
                label = "反馈设置",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showFeedbackSettings = true
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main drill area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 6.dp)
        ) {
            val question = gameState.currentQuestion
            if (question != null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Sentence Context Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = BoxColors.SurfaceWhite,
                        border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = BoxColors.AccentIndigoSoft
                                ) {
                                    Text(
                                        text = question.item.group.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BoxColors.AccentIndigo,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = if (gameState.isReviewingCurrent) "已作答 · 可核对句意或点下方看解析" else "选择最恰当的一项填入横线",
                                    fontSize = 12.sp,
                                    color = BoxColors.InkSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            val parts = question.item.sentence.split("____")
                            val annotated = buildAnnotatedString {
                                append(parts.getOrElse(0) { question.item.sentence })
                                if (parts.size > 1) {
                                    if (gameState.isReviewingCurrent) {
                                        withStyle(
                                            SpanStyle(
                                                color = BoxColors.SuccessText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append("「${question.item.correctWord}」")
                                        }
                                    } else {
                                        withStyle(
                                            SpanStyle(
                                                color = BoxColors.AccentIndigo,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append("  （    ）  ")
                                        }
                                    }
                                    append(parts[1])
                                }
                            }
                            Text(
                                text = annotated,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = BoxColors.InkPrimary,
                                lineHeight = 30.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Two large choice cards
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IdiomChoiceButton(
                            prefix = "A",
                            word = question.leftWord,
                            isLeft = true,
                            question = question,
                            selectedIsLeft = gameState.currentSelectedIsLeft,
                            onClick = {
                                handleIdiomTap(
                                    choseLeft = true,
                                    engine = engine,
                                    elapsedMs = elapsedMs,
                                    onUpdateState = { gameState = it },
                                    onCoach = { coachItem = it }
                                )
                            }
                        )
                        IdiomChoiceButton(
                            prefix = "B",
                            word = question.rightWord,
                            isLeft = false,
                            question = question,
                            selectedIsLeft = gameState.currentSelectedIsLeft,
                            onClick = {
                                handleIdiomTap(
                                    choseLeft = false,
                                    engine = engine,
                                    elapsedMs = elapsedMs,
                                    onUpdateState = { gameState = it },
                                    onCoach = { coachItem = it }
                                )
                            }
                        )
                    }

                    // Bottom Review Navigation Bar (prevents trapping & lets user inspect previous questions)
                    if (gameState.canGoPrevious || gameState.isReviewingCurrent) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IdiomNavButton(
                                label = "← 上一题",
                                enabled = gameState.canGoPrevious,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    FeedbackEngine.tap()
                                    if (engine.goToPrevious()) {
                                        stayOnCurrentToReview = true
                                        coachItem = null
                                        gameState = engine.state
                                    }
                                }
                            )
                            if (gameState.isReviewingCurrent) {
                                IdiomNavButton(
                                    label = "看解析",
                                    enabled = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        FeedbackEngine.tap()
                                        coachItem = question.item
                                    }
                                )
                                val nextLabel = if (gameState.currentIndex >= gameState.questions.lastIndex) {
                                    "查看结算"
                                } else {
                                    "下一题 →"
                                }
                                IdiomNavButton(
                                    label = nextLabel,
                                    enabled = gameState.canGoNext,
                                    isPrimary = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        FeedbackEngine.tap()
                                        moveToNext()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (manualPaused && !gameState.isCompleted) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(18.dp),
                    color = BoxColors.CreamBg.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("已暂停", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "当前用时 ${formatMillisTenths(elapsedMs)}",
                            fontSize = 14.sp,
                            color = BoxColors.InkSecondary
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                FeedbackEngine.tap()
                                manualPaused = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BoxColors.InkPrimary, contentColor = Color.White)
                        ) {
                            Text("继续练习", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                FeedbackEngine.tap()
                                startRound(gameState.mode)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.InkSecondary)
                        ) {
                            Text("重新开始", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    coachItem?.let { item ->
        val isLastQ = gameState.currentIndex >= gameState.questions.lastIndex
        IdiomCoachDialog(
            item = item,
            pendingReviews = IdiomStatsStore.statFor(item.id).pendingReviews,
            nextButtonLabel = if (isLastQ) "查看结算" else "下一题 →",
            onDismissToReview = {
                FeedbackEngine.tap()
                stayOnCurrentToReview = true
                coachItem = null
            },
            onNextQuestion = {
                FeedbackEngine.tap()
                coachItem = null
                moveToNext()
            },
            onDisableCoaching = {
                FeedbackEngine.tap()
                BoxStorage.updateFeedbackSettings(
                    BoxStorage.feedbackSettings.copy(coachOnMistake = false)
                )
                stayOnCurrentToReview = true
                coachItem = null
            }
        )
    }

    if (showReferenceTable) {
        IdiomReferenceDialog(onDismiss = { showReferenceTable = false })
    }

    if (showFeedbackSettings) {
        FeedbackSettingsDialog(onDismiss = { showFeedbackSettings = false })
    }

    if (showCompleteDialog) {
        IdiomCompleteDialog(
            state = gameState,
            elapsedMs = elapsedMs,
            isNewBest = isNewBest,
            totalWeakCount = weakCount,
            pendingReviewCount = pendingReviewCount,
            itemById = itemById,
            onPlayAgain = {
                FeedbackEngine.tap()
                startRound(gameState.mode)
            },
            onPracticeWeakness = {
                FeedbackEngine.tap()
                startRound(IdiomData.modes.last())
            },
            onBackToBox = {
                FeedbackEngine.tap()
                showCompleteDialog = false
                onBack()
            }
        )
    }
}

private fun handleIdiomTap(
    choseLeft: Boolean,
    engine: IdiomDrillEngine,
    elapsedMs: Long,
    onUpdateState: (IdiomGameState) -> Unit,
    onCoach: (IdiomQuestionItem) -> Unit
) {
    val outcome = engine.submitAnswer(choseLeft, elapsedMs)
    onUpdateState(engine.state)
    when (outcome) {
        is IdiomAnswerOutcome.Correct -> {
            IdiomStatsStore.recordCorrectMatch(
                pairId = outcome.item.id,
                reactionMs = outcome.reactionMs,
                cleanInRound = true
            )
            FeedbackEngine.matchSuccess(outcome.combo)
        }
        is IdiomAnswerOutcome.Wrong -> {
            IdiomStatsStore.recordMistake(outcome.item.id)
            FeedbackEngine.matchError()
            if (BoxStorage.feedbackSettings.coachOnMistake) {
                onCoach(outcome.item)
            }
        }
        IdiomAnswerOutcome.Ignored -> Unit
    }
}

@Composable
private fun IdiomToolbarBtn(
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) BoxColors.HintBg else BoxColors.SurfaceWhite,
        border = BorderStroke(1.dp, if (highlighted) BoxColors.HintBorder else BoxColors.HairlineBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) BoxColors.HintText else BoxColors.InkPrimary
            )
        }
    }
}

@Composable
private fun IdiomNavButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = when {
            !enabled -> BoxColors.SoftSurface
            isPrimary -> BoxColors.InkPrimary
            else -> BoxColors.SurfaceWhite
        },
        border = BorderStroke(
            1.dp,
            when {
                !enabled -> BoxColors.HairlineBorder
                isPrimary -> BoxColors.InkPrimary
                else -> BoxColors.HairlineBorder
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    !enabled -> BoxColors.InkMuted
                    isPrimary -> Color.White
                    else -> BoxColors.InkPrimary
                }
            )
        }
    }
}

@Composable
private fun IdiomChoiceButton(
    prefix: String,
    word: String,
    isLeft: Boolean,
    question: IdiomQuestionDisplay,
    selectedIsLeft: Boolean?,
    onClick: () -> Unit
) {
    val isThisSelected = selectedIsLeft == isLeft
    val isCorrectChoice = isLeft == question.correctIsLeft
    val showFeedback = selectedIsLeft != null

    val bgColor = when {
        showFeedback && isCorrectChoice -> BoxColors.SuccessBg
        showFeedback && isThisSelected && !isCorrectChoice -> BoxColors.ErrorBg
        isLeft -> BoxColors.FractionBg
        else -> BoxColors.PercentBg
    }
    val borderColor = when {
        showFeedback && isCorrectChoice -> BoxColors.SuccessBorder
        showFeedback && isThisSelected && !isCorrectChoice -> BoxColors.ErrorBorder
        isLeft -> BoxColors.FractionBorder
        else -> BoxColors.PercentBorder
    }
    val textColor = when {
        showFeedback && isCorrectChoice -> BoxColors.SuccessText
        showFeedback && isThisSelected && !isCorrectChoice -> BoxColors.ErrorBorder
        isLeft -> BoxColors.FractionText
        else -> BoxColors.PercentText
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !showFeedback, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (showFeedback && (isCorrectChoice || isThisSelected)) 2.dp else 1.2.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$prefix.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = 0.7f)
            )
            Text(
                text = word,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    showFeedback && isCorrectChoice -> "✓"
                    showFeedback && isThisSelected && !isCorrectChoice -> "✕"
                    else -> ""
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun IdiomCoachCard(item: IdiomQuestionItem, pendingReviews: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BoxColors.CreamBg,
        border = BorderStroke(1.dp, BoxColors.HairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BoxColors.SuccessBg,
                        border = BorderStroke(1.dp, BoxColors.SuccessBorder)
                    ) {
                        Text(
                            text = "正选 ${item.correctWord}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.SuccessText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BoxColors.PercentBg,
                        border = BorderStroke(1.dp, BoxColors.PercentBorder)
                    ) {
                        Text(
                            text = "易混 ${item.distractorWord}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BoxColors.PercentText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (pendingReviews > 0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = BoxColors.AccentRoseSoft) {
                        Text(
                            text = "再推${pendingReviews}局",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentRoseText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = item.memoryGuide,
                fontSize = 12.5.sp,
                color = BoxColors.InkPrimary,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun IdiomCoachDialog(
    item: IdiomQuestionItem,
    pendingReviews: Int,
    nextButtonLabel: String,
    onDismissToReview: () -> Unit,
    onNextQuestion: () -> Unit,
    onDisableCoaching: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissToReview,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("选错啦 · 辨析口诀", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                    IconButton(onClick = onDismissToReview) {
                        CloseCrossIcon()
                    }
                }
                Text(
                    "已加入巩固队列，接下来会多推 3 局，在新一局答对后逐步移出",
                    fontSize = 12.sp,
                    color = BoxColors.InkSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                IdiomCoachCard(item = item, pendingReviews = pendingReviews)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismissToReview,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.InkPrimary)
                    ) {
                        Text("回看本题", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Button(
                        onClick = onNextQuestion,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BoxColors.InkPrimary, contentColor = Color.White)
                    ) {
                        Text(nextButtonLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = onDisableCoaching) {
                        Text("不再弹出（仍会后台多推巩固，可在反馈设置重开）", fontSize = 11.sp, color = BoxColors.InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun IdiomReferenceDialog(onDismiss: () -> Unit) {
    var selectedId by remember { mutableStateOf(IdiomData.modes.first().id) }
    val statsMap = remember(IdiomStatsStore.statsRevision) { IdiomStatsStore.snapshot() }
    val selectedMode = IdiomData.modes.firstOrNull { it.id == selectedId } ?: IdiomData.modes.first()

    val visibleItems = remember(selectedId, statsMap) {
        when {
            selectedMode.isWeaknessMode -> IdiomData.allItems.filter {
                GenericWeaknessCalculator.isWeak(statsMap[it.id] ?: MatchPairStat(it.id))
            }
            selectedMode.groupIdFilter != null -> IdiomData.allItems.filter { it.group.id == selectedMode.groupIdFilter }
            else -> IdiomData.allItems
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.93f).fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            color = BoxColors.CreamBg,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("易混成语辨析表", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                        Text("共 ${IdiomData.allItems.size} 组考公高频易混成语", fontSize = 12.sp, color = BoxColors.InkSecondary)
                    }
                    IconButton(onClick = onDismiss) { CloseCrossIcon() }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (tab in IdiomData.modes) {
                        val selected = tab.id == selectedId
                        val tabCount = when {
                            tab.isWeaknessMode -> IdiomData.allItems.count {
                                GenericWeaknessCalculator.isWeak(statsMap[it.id] ?: MatchPairStat(it.id))
                            }
                            tab.groupIdFilter != null -> IdiomData.allItems.count { it.group.id == tab.groupIdFilter }
                            else -> IdiomData.allItems.size
                        }
                        val shortLabel = when {
                            tab.isWeaknessMode -> "弱项"
                            tab.groupIdFilter == null -> "全部"
                            else -> tab.label
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    FeedbackEngine.tap()
                                    selectedId = tab.id
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BoxColors.InkPrimary else BoxColors.SurfaceWhite,
                            border = BorderStroke(1.dp, if (selected) BoxColors.InkPrimary else BoxColors.HairlineBorder)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$shortLabel($tabCount)",
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else BoxColors.InkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (visibleItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("暂无错题弱项，继续保持！", fontSize = 14.sp, color = BoxColors.SuccessText, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(visibleItems, key = { it.id }) { item ->
                            val stat = statsMap[item.id] ?: MatchPairStat(item.id)
                            IdiomCoachCard(item = item, pendingReviews = stat.pendingReviews)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdiomCompleteDialog(
    state: IdiomGameState,
    elapsedMs: Long,
    isNewBest: Boolean,
    totalWeakCount: Int,
    pendingReviewCount: Int,
    itemById: Map<String, IdiomQuestionItem>,
    onPlayAgain: () -> Unit,
    onPracticeWeakness: () -> Unit,
    onBackToBox: () -> Unit
) {
    val wrongItems = state.roundWrongIds.mapNotNull { itemById[it] }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("本局完成！", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                    if (isNewBest) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.HintBg,
                            border = BorderStroke(1.dp, BoxColors.HintBorder)
                        ) {
                            Text(
                                "新纪录",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.HintText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("${state.mode.label} · 共 ${state.totalQuestions} 题", fontSize = 12.5.sp, color = BoxColors.InkSecondary)
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BoxColors.CreamBg,
                    border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IdiomStatCell("用时", formatMillisTenths(elapsedMs))
                        IdiomStatCell("准确率", "${state.accuracyPercent}%")
                        IdiomStatCell("最高连击", "${state.maxCombo}")
                    }
                }

                if (wrongItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "本局错题辨析 (${wrongItems.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.PercentText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (item in wrongItems) {
                                IdiomCoachCard(
                                    item = item,
                                    pendingReviews = IdiomStatsStore.statFor(item.id).pendingReviews
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BoxColors.InkPrimary, contentColor = Color.White)
                ) {
                    Text("再来一局", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                if (totalWeakCount > 0 || pendingReviewCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onPracticeWeakness,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BoxColors.FractionBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.FractionText)
                    ) {
                        val label = if (pendingReviewCount > 0) {
                            "专项巩固错题 ($pendingReviewCount 题待复习)"
                        } else {
                            "专项练弱项 ($totalWeakCount 题)"
                        }
                        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onBackToBox) {
                    Text("返回考公小盒", fontSize = 13.sp, color = BoxColors.InkSecondary)
                }
            }
        }
    }
}

@Composable
private fun IdiomStatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = BoxColors.InkSecondary)
    }
}
