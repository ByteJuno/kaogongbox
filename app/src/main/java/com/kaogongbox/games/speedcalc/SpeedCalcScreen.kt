package com.kaogongbox.games.speedcalc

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.kaogongbox.core.matching.MatchPairStat
import com.kaogongbox.ui.BackChevronIcon
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.CloseCrossIcon
import com.kaogongbox.ui.FeedbackSettingsDialog
import com.kaogongbox.ui.RestartArrowIcon
import kotlinx.coroutines.delay

@Composable
fun SpeedCalcScreen(
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(SpeedCalcMode.MIXED) }
    var questions by remember { mutableStateOf<List<SpeedQuestion>>(emptyList()) }
    var weakIncluded by remember { mutableIntStateOf(0) }
    var pushedSkillCount by remember { mutableIntStateOf(0) }
    var viewingIndex by remember { mutableIntStateOf(0) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var answeredOptions by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var correctCount by remember { mutableIntStateOf(0) }
    var mistakesCount by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var roundWrongSkills by remember { mutableStateOf<Set<SpeedSkill>>(emptySet()) }
    var isCompleted by remember { mutableStateOf(false) }

    var elapsedMs by remember { mutableLongStateOf(0L) }
    var questionStartElapsedMs by remember { mutableLongStateOf(0L) }
    var manualPaused by remember { mutableStateOf(false) }
    var lifecyclePaused by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showFeedbackSettings by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var isNewBest by remember { mutableStateOf(false) }
    var coachQuestion by remember { mutableStateOf<SpeedQuestion?>(null) }
    var stayOnCurrentToReview by remember { mutableStateOf(false) }

    val selectedOption = answeredOptions[viewingIndex]
    val isReviewingCurrent = viewingIndex in answeredOptions

    fun startRound(targetMode: SpeedCalcMode) {
        val (generated, weakCnt, pushedCnt) = SpeedCalcGenerator.generateRound(
            mode = targetMode,
            statsMap = SpeedCalcStatsStore.snapshot(),
            count = 10
        )
        mode = targetMode
        questions = generated
        weakIncluded = weakCnt
        pushedSkillCount = pushedCnt
        viewingIndex = 0
        activeIndex = 0
        answeredOptions = emptyMap()
        correctCount = 0
        mistakesCount = 0
        combo = 0
        maxCombo = 0
        roundWrongSkills = emptySet()
        isCompleted = false
        elapsedMs = 0L
        questionStartElapsedMs = 0L
        manualPaused = false
        showCompleteDialog = false
        isNewBest = false
        coachQuestion = null
        stayOnCurrentToReview = false
    }

    LaunchedEffect(Unit) {
        if (questions.isEmpty()) {
            startRound(SpeedCalcMode.MIXED)
        }
    }

    val isTimerRunning = !isCompleted &&
        questions.isNotEmpty() &&
        !manualPaused &&
        !lifecyclePaused &&
        !showGuideDialog &&
        !showFeedbackSettings &&
        coachQuestion == null &&
        !isReviewingCurrent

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

    fun advanceStep() {
        stayOnCurrentToReview = false
        if (viewingIndex >= questions.lastIndex) {
            isCompleted = true
            FeedbackEngine.roundComplete()
            isNewBest = SpeedCalcStatsStore.recordRoundResult(mode.id, elapsedMs)
            showCompleteDialog = true
        } else {
            val nextIdx = viewingIndex + 1
            viewingIndex = nextIdx
            if (nextIdx == activeIndex) {
                questionStartElapsedMs = elapsedMs
            }
        }
    }

    // Auto-advance only on fresh answers (never when reviewing previous questions or staying to inspect)
    LaunchedEffect(viewingIndex, selectedOption, coachQuestion, stayOnCurrentToReview) {
        val chosen = selectedOption ?: return@LaunchedEffect
        val q = questions.getOrNull(viewingIndex) ?: return@LaunchedEffect
        if (coachQuestion != null || stayOnCurrentToReview) return@LaunchedEffect
        if (viewingIndex != activeIndex - 1) return@LaunchedEffect
        val delayMs = if (chosen == q.correctIndex) 380L else 650L
        delay(delayMs)
        if (coachQuestion == null && !stayOnCurrentToReview) {
            advanceStep()
        }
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
            modifier = Modifier.fillMaxWidth().height(42.dp),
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

            Text("速算与倍数", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        FeedbackEngine.tap()
                        startRound(mode)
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
                    Text("速算与倍数", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                    if (isReviewingCurrent && viewingIndex < activeIndex - 1) {
                        Surface(shape = RoundedCornerShape(8.dp), color = BoxColors.AccentIndigoSoft) {
                            Text(
                                text = "回看中",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentIndigo,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (combo >= 2 && BoxStorage.feedbackSettings.comboEffectsEnabled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.HintBg,
                            border = BorderStroke(1.dp, BoxColors.HintBorder)
                        ) {
                            Text(
                                text = "$combo 连击",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.HintText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (pushedSkillCount > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = BoxColors.AccentRoseSoft) {
                            Text(
                                text = "加练薄弱题型 $pushedSkillCount 类",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentRoseText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val qNum = if (questions.isEmpty()) 0 else (viewingIndex + 1).coerceAtMost(questions.size)
                Text(
                    text = "${mode.label} · 第 $qNum / ${questions.size} 题",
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
            for (m in SpeedCalcMode.entries) {
                val active = m == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (m != mode) {
                                FeedbackEngine.tap()
                                startRound(m)
                            }
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) BoxColors.InkPrimary else BoxColors.SurfaceWhite,
                    border = BorderStroke(1.dp, if (active) BoxColors.InkPrimary else BoxColors.HairlineBorder)
                ) {
                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = m.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else BoxColors.InkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpeedToolbarBtn(
                label = if (manualPaused) "继续" else "暂停",
                modifier = Modifier.weight(1f),
                highlighted = manualPaused,
                onClick = {
                    FeedbackEngine.tap()
                    manualPaused = !manualPaused
                }
            )
            SpeedToolbarBtn(
                label = "口诀表",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showGuideDialog = true
                }
            )
            SpeedToolbarBtn(
                label = "反馈设置",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showFeedbackSettings = true
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main question + 2x2 options + review nav bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 6.dp)
        ) {
            val question = questions.getOrNull(viewingIndex)
            if (question != null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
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
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BoxColors.AccentIndigoSoft
                            ) {
                                Text(
                                    text = question.badge,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BoxColors.AccentIndigo,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = question.prompt,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.InkPrimary,
                                textAlign = TextAlign.Center,
                                lineHeight = 32.sp
                            )

                            val subtitleText = when {
                                isReviewingCurrent -> "已作答 · 可核对题目或点下方「看拆解」"
                                question.subPrompt != null -> question.subPrompt
                                else -> null
                            }
                            if (subtitleText != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = subtitleText,
                                    fontSize = 13.sp,
                                    color = BoxColors.InkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2x2 Grid of Macaron option cards
                    Column(
                        modifier = Modifier.fillMaxWidth().height(176.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val labels = listOf("A", "B", "C", "D")
                        for (rowIdx in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (colIdx in 0 until 2) {
                                    val optIdx = rowIdx * 2 + colIdx
                                    val optText = question.options.getOrNull(optIdx) ?: ""
                                    SpeedOptionCard(
                                        prefix = labels[optIdx],
                                        text = optText,
                                        index = optIdx,
                                        correctIndex = question.correctIndex,
                                        selectedOption = selectedOption,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = {
                                            if (viewingIndex != activeIndex || selectedOption != null) return@SpeedOptionCard
                                            answeredOptions = answeredOptions + (viewingIndex to optIdx)
                                            activeIndex = viewingIndex + 1
                                            val reactionMs = (elapsedMs - questionStartElapsedMs).coerceAtLeast(300L)
                                            if (optIdx == question.correctIndex) {
                                                correctCount += 1
                                                combo += 1
                                                maxCombo = maxOf(maxCombo, combo)
                                                SpeedCalcStatsStore.recordCorrectMatch(
                                                    pairId = question.skill.id,
                                                    reactionMs = reactionMs,
                                                    cleanInRound = question.skill !in roundWrongSkills
                                                )
                                                FeedbackEngine.matchSuccess(combo)
                                            } else {
                                                mistakesCount += 1
                                                combo = 0
                                                roundWrongSkills = roundWrongSkills + question.skill
                                                SpeedCalcStatsStore.recordMistake(question.skill.id)
                                                FeedbackEngine.matchError()
                                                if (BoxStorage.feedbackSettings.coachOnMistake) {
                                                    coachQuestion = question
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Review Navigation Bar
                    if (viewingIndex > 0 || isReviewingCurrent) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedNavButton(
                                label = "← 上一题",
                                enabled = viewingIndex > 0,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    FeedbackEngine.tap()
                                    if (viewingIndex > 0) {
                                        stayOnCurrentToReview = true
                                        coachQuestion = null
                                        viewingIndex -= 1
                                    }
                                }
                            )
                            if (isReviewingCurrent) {
                                SpeedNavButton(
                                    label = "看拆解",
                                    enabled = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        FeedbackEngine.tap()
                                        coachQuestion = question
                                    }
                                )
                                val nextLabel = if (viewingIndex >= questions.lastIndex) "查看结算" else "下一题 →"
                                SpeedNavButton(
                                    label = nextLabel,
                                    enabled = true,
                                    isPrimary = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        FeedbackEngine.tap()
                                        advanceStep()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (manualPaused && !isCompleted) {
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
                        Text("当前用时 ${formatMillisTenths(elapsedMs)}", fontSize = 14.sp, color = BoxColors.InkSecondary)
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
                                startRound(mode)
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

    coachQuestion?.let { q ->
        val isLastQ = viewingIndex >= questions.lastIndex
        SpeedCoachDialog(
            question = q,
            pendingReviews = SpeedCalcStatsStore.statFor(q.skill.id).pendingReviews,
            nextButtonLabel = if (isLastQ) "查看结算" else "下一题 →",
            onDismissToReview = {
                FeedbackEngine.tap()
                stayOnCurrentToReview = true
                coachQuestion = null
            },
            onNextQuestion = {
                FeedbackEngine.tap()
                coachQuestion = null
                advanceStep()
            },
            onDisableCoaching = {
                FeedbackEngine.tap()
                BoxStorage.updateFeedbackSettings(
                    BoxStorage.feedbackSettings.copy(coachOnMistake = false)
                )
                stayOnCurrentToReview = true
                coachQuestion = null
            }
        )
    }

    if (showGuideDialog) {
        SpeedRulesDialog(onDismiss = { showGuideDialog = false })
    }

    if (showFeedbackSettings) {
        FeedbackSettingsDialog(onDismiss = { showFeedbackSettings = false })
    }

    if (showCompleteDialog) {
        val totalAttempts = correctCount + mistakesCount
        val acc = if (totalAttempts == 0) 100 else ((correctCount * 100f) / totalAttempts).toInt()
        SpeedCompleteDialog(
            modeLabel = mode.label,
            totalQuestions = questions.size,
            elapsedMs = elapsedMs,
            accuracyPercent = acc,
            maxCombo = maxCombo,
            isNewBest = isNewBest,
            wrongSkills = roundWrongSkills.toList(),
            onPlayAgain = {
                FeedbackEngine.tap()
                startRound(mode)
            },
            onBackToBox = {
                FeedbackEngine.tap()
                showCompleteDialog = false
                onBack()
            }
        )
    }
}

@Composable
private fun SpeedToolbarBtn(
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
private fun SpeedNavButton(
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
        border = BorderStroke(1.dp, if (!enabled || !isPrimary) BoxColors.HairlineBorder else BoxColors.InkPrimary)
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
private fun SpeedOptionCard(
    prefix: String,
    text: String,
    index: Int,
    correctIndex: Int,
    selectedOption: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val showFeedback = selectedOption != null
    val isThisSelected = selectedOption == index
    val isCorrect = index == correctIndex

    val bgColor = when {
        showFeedback && isCorrect -> BoxColors.SuccessBg
        showFeedback && isThisSelected && !isCorrect -> BoxColors.ErrorBg
        index % 2 == 0 -> BoxColors.FractionBg
        else -> BoxColors.PercentBg
    }
    val borderColor = when {
        showFeedback && isCorrect -> BoxColors.SuccessBorder
        showFeedback && isThisSelected && !isCorrect -> BoxColors.ErrorBorder
        index % 2 == 0 -> BoxColors.FractionBorder
        else -> BoxColors.PercentBorder
    }
    val textColor = when {
        showFeedback && isCorrect -> BoxColors.SuccessText
        showFeedback && isThisSelected && !isCorrect -> BoxColors.ErrorBorder
        index % 2 == 0 -> BoxColors.FractionText
        else -> BoxColors.PercentText
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !showFeedback, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (showFeedback && (isCorrect || isThisSelected)) 2.dp else 1.2.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$prefix.  $text",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SpeedCoachDialog(
    question: SpeedQuestion,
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
                    Text("选错啦 · 速算拆解", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                    IconButton(onClick = onDismissToReview) {
                        CloseCrossIcon()
                    }
                }
                Text(
                    "已加强「${question.skill.label}」题型的推送频率",
                    fontSize = 12.sp,
                    color = BoxColors.InkSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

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
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BoxColors.SuccessBg,
                                border = BorderStroke(1.dp, BoxColors.SuccessBorder)
                            ) {
                                Text(
                                    text = "正确答案 ${question.options[question.correctIndex]}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BoxColors.SuccessText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (pendingReviews > 0) {
                                Surface(shape = RoundedCornerShape(6.dp), color = BoxColors.AccentRoseSoft) {
                                    Text(
                                        text = "加练权重×$pendingReviews",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BoxColors.AccentRoseText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = question.solutionGuide,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.InkPrimary,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "通用口诀：${question.skill.ruleGuide}",
                            fontSize = 12.sp,
                            color = BoxColors.InkSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }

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
                        Text("不再弹出（仍会后台加练薄弱题型，可在反馈设置重开）", fontSize = 11.sp, color = BoxColors.InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedRulesDialog(onDismiss: () -> Unit) {
    val statsMap = remember(SpeedCalcStatsStore.statsRevision) { SpeedCalcStatsStore.snapshot() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.93f).fillMaxHeight(0.80f),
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
                        Text("速算与整除口诀表", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                        Text("资料分析 + 数量关系 8 大高频秒杀法", fontSize = 12.sp, color = BoxColors.InkSecondary)
                    }
                    IconButton(onClick = onDismiss) { CloseCrossIcon() }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(SpeedSkill.entries, key = { it.id }) { skill ->
                        val stat = statsMap[skill.id] ?: MatchPairStat(skill.id)
                        val isWeak = GenericWeaknessCalculator.isWeak(stat)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = BoxColors.SurfaceWhite,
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
                                        Text(skill.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
                                        Surface(shape = RoundedCornerShape(6.dp), color = BoxColors.AccentIndigoSoft) {
                                            Text(
                                                text = skill.mnemonicTag,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BoxColors.AccentIndigo,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (stat.pendingReviews > 0) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = BoxColors.AccentRoseSoft) {
                                            Text(
                                                text = "重点加练",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BoxColors.AccentRoseText,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (!isWeak && stat.attempts >= 3) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = BoxColors.SuccessBg) {
                                            Text(
                                                text = "熟练",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BoxColors.SuccessText,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(skill.ruleGuide, fontSize = 12.5.sp, color = BoxColors.InkSecondary, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedCompleteDialog(
    modeLabel: String,
    totalQuestions: Int,
    elapsedMs: Long,
    accuracyPercent: Int,
    maxCombo: Int,
    isNewBest: Boolean,
    wrongSkills: List<SpeedSkill>,
    onPlayAgain: () -> Unit,
    onBackToBox: () -> Unit
) {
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
                    Text("训练完成！", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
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
                Text("$modeLabel · 共 $totalQuestions 题", fontSize = 12.5.sp, color = BoxColors.InkSecondary)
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
                        SpeedStatCell("用时", formatMillisTenths(elapsedMs))
                        SpeedStatCell("准确率", "$accuracyPercent%")
                        SpeedStatCell("最高连击", "$maxCombo")
                    }
                }

                if (wrongSkills.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "本局需加强题型 (${wrongSkills.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.PercentText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (skill in wrongSkills) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = BoxColors.CreamBg,
                                    border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "${skill.label} · ${skill.mnemonicTag}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BoxColors.InkPrimary
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = skill.ruleGuide,
                                            fontSize = 12.sp,
                                            color = BoxColors.InkSecondary,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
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
                    Text("再来一组", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
private fun SpeedStatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BoxColors.InkPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = BoxColors.InkSecondary)
    }
}
