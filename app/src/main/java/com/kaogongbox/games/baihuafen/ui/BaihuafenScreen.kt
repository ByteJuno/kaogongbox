package com.kaogongbox.games.baihuafen.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.formatMillisTenths
import com.kaogongbox.games.baihuafen.BaihuafenEngine
import com.kaogongbox.games.baihuafen.BaihuafenPair
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.baihuafen.BoardTile
import com.kaogongbox.games.baihuafen.GameState
import com.kaogongbox.games.baihuafen.PracticeMode
import com.kaogongbox.games.baihuafen.TapOutcome
import com.kaogongbox.games.baihuafen.TileKind
import com.kaogongbox.ui.BackChevronIcon
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.FeedbackSettingsDialog
import com.kaogongbox.ui.RestartArrowIcon
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun BaihuafenScreen(
    onBack: () -> Unit
) {
    val engine = remember { BaihuafenEngine() }
    var gameState by remember {
        mutableStateOf(
            engine.startNewRound(
                mode = PracticeMode.ALL,
                statsMap = BaihuafenStatsStore.snapshot()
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
    var pendingCoachPairs by remember { mutableStateOf<List<BaihuafenPair>?>(null) }
    var activeCoachPairs by remember { mutableStateOf<List<BaihuafenPair>?>(null) }

    val statsRevision = BaihuafenStatsStore.statsRevision
    val weakCount = remember(statsRevision) { BaihuafenStatsStore.weakPairCount() }
    val pendingReviewCount = remember(statsRevision) { BaihuafenStatsStore.pendingReviewPairCount() }

    val isTimerRunning = !gameState.isCompleted &&
        !manualPaused &&
        !lifecyclePaused &&
        !showReferenceTable &&
        !showFeedbackSettings &&
        pendingCoachPairs == null &&
        activeCoachPairs == null

    // Monotonic elapsed timer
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

    // Pause automatically when app goes to background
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

    // Transient mismatch error shake reset
    LaunchedEffect(gameState.errorTileIds) {
        if (gameState.errorTileIds.isNotEmpty()) {
            delay(380L)
            engine.clearTransientError()
            gameState = engine.state
            pendingCoachPairs?.let { pairs ->
                pendingCoachPairs = null
                activeCoachPairs = pairs
            }
        }
    }

    // Transient match flash before tile disappears
    LaunchedEffect(gameState.justMatchedTileIds) {
        if (gameState.justMatchedTileIds.isNotEmpty()) {
            delay(170L)
            engine.clearTransientMatchFlash()
            gameState = engine.state
        }
    }

    fun startRound(mode: PracticeMode) {
        manualPaused = false
        showCompleteDialog = false
        isNewBest = false
        pendingCoachPairs = null
        activeCoachPairs = null
        elapsedMs = 0L
        gameState = engine.startNewRound(
            mode = mode,
            statsMap = BaihuafenStatsStore.snapshot()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BoxColors.CreamBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Top Navigation Bar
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
                text = "百化分",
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
                    Text(
                        text = "重开",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = BoxColors.InkPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Header Info Row: Mode subtitle + Progress + Combo badge | 0.1s Tabular Timer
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
                        text = "百化分",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    if (gameState.combo >= 2 && BoxStorage.feedbackSettings.comboEffectsEnabled) {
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
                                text = "本局推送错题 ${gameState.reviewPushCount} 张",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentRoseText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (gameState.mode == PracticeMode.WEAKNESS && gameState.weakIncludedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.AccentRoseSoft
                        ) {
                            Text(
                                text = "含弱项 ${gameState.weakIncludedCount} 张",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentRoseText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${gameState.mode.label} · ${gameState.matchedCount} / ${gameState.totalPairs}",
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

        // Mode Selector Row (4 chips)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (mode in PracticeMode.entries) {
                val active = mode == gameState.mode
                val label = if (mode == PracticeMode.WEAKNESS && weakCount > 0) {
                    "弱项($weakCount)"
                } else {
                    mode.label
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (mode != gameState.mode) {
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
                    Box(
                        modifier = Modifier.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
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

        // 4 Action Buttons Row (matches reference screenshot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToolbarButton(
                label = if (manualPaused) "继续" else "暂停",
                modifier = Modifier.weight(1f),
                highlighted = manualPaused,
                onClick = {
                    FeedbackEngine.tap()
                    manualPaused = !manualPaused
                }
            )
            ToolbarButton(
                label = "对照表",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showReferenceTable = true
                }
            )
            ToolbarButton(
                label = "提示 ${gameState.hintsUsed}",
                modifier = Modifier.weight(1f),
                highlighted = gameState.hintPairId != null,
                onClick = {
                    val result = engine.requestHint(BaihuafenStatsStore.snapshot())
                    if (result.pairId != null) {
                        if (result.newlyConsumed) {
                            BaihuafenStatsStore.recordHint(result.pairId)
                        }
                        FeedbackEngine.hint()
                        gameState = engine.state
                    }
                }
            )
            ToolbarButton(
                label = "反馈设置",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showFeedbackSettings = true
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4x6 Matching Board (takes remaining height so all 24 tiles fit cleanly with zero scroll)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 4.dp)
        ) {
            BaihuafenGrid(
                state = gameState,
                onTileTap = { tileId ->
                    val outcome = engine.onTileTap(tileId, elapsedMs)
                    gameState = engine.state
                    when (outcome) {
                        TapOutcome.Selected, TapOutcome.Deselected -> {
                            FeedbackEngine.tap()
                        }
                        is TapOutcome.Matched -> {
                            BaihuafenStatsStore.recordCorrectMatch(
                                pairId = outcome.pairId,
                                reactionMs = outcome.reactionMs,
                                cleanInRound = outcome.wasCleanInRound,
                                matchOrder = outcome.matchOrder,
                                totalPairs = outcome.totalPairs,
                                roundElapsedMs = elapsedMs
                            )
                            if (outcome.completed) {
                                FeedbackEngine.roundComplete()
                                isNewBest = BaihuafenStatsStore.recordRoundResult(gameState.mode, elapsedMs)
                                showCompleteDialog = true
                            } else {
                                FeedbackEngine.matchSuccess(outcome.combo)
                            }
                        }
                        is TapOutcome.Mismatched -> {
                            outcome.pairIds.forEach { BaihuafenStatsStore.recordMistake(it) }
                            if (BoxStorage.feedbackSettings.coachOnMistake) {
                                pendingCoachPairs = listOf(outcome.firstPair, outcome.secondPair)
                            }
                            FeedbackEngine.matchError()
                        }
                        TapOutcome.Ignored -> Unit
                    }
                }
            )

            // Pause scrim hides board cards so user cannot peek while timer is paused
            if (manualPaused && !gameState.isCompleted) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = BoxColors.CreamBg.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "已暂停",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "当前用时 ${formatMillisTenths(elapsedMs)}",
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BoxColors.InkPrimary,
                                contentColor = Color.White
                            )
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
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BoxColors.InkSecondary
                            )
                        ) {
                            Text("重新开始", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    if (showReferenceTable) {
        ReferenceTableDialog(onDismiss = { showReferenceTable = false })
    }

    if (showFeedbackSettings) {
        FeedbackSettingsDialog(
            onDismiss = { showFeedbackSettings = false },
            onResetBaihuafenStats = {
                BaihuafenStatsStore.clearAllStats()
                startRound(gameState.mode)
            }
        )
    }

    if (activeCoachPairs != null) {
        MistakeCoachDialog(
            pairs = activeCoachPairs.orEmpty(),
            onContinue = {
                FeedbackEngine.tap()
                activeCoachPairs = null
            },
            onDisableCoaching = {
                FeedbackEngine.tap()
                BoxStorage.updateFeedbackSettings(
                    BoxStorage.feedbackSettings.copy(coachOnMistake = false)
                )
                activeCoachPairs = null
            }
        )
    }

    if (showCompleteDialog) {
        RoundCompleteDialog(
            state = gameState,
            elapsedMs = elapsedMs,
            isNewBest = isNewBest,
            totalWeakCount = weakCount,
            pendingReviewCount = pendingReviewCount,
            onPlayAgain = {
                FeedbackEngine.tap()
                startRound(gameState.mode)
            },
            onPracticeWeakness = {
                FeedbackEngine.tap()
                startRound(PracticeMode.WEAKNESS)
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
private fun ToolbarButton(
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
        border = BorderStroke(
            1.dp,
            if (highlighted) BoxColors.HintBorder else BoxColors.HairlineBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) BoxColors.HintText else BoxColors.InkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BaihuafenGrid(
    state: GameState,
    onTileTap: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (rowIdx in 0 until 6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (colIdx in 0 until 4) {
                    val index = rowIdx * 4 + colIdx
                    val tile = state.tiles.getOrNull(index)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (tile != null) {
                            BaihuafenTileCard(
                                tile = tile,
                                isSelected = state.selectedTileId == tile.tileId,
                                isError = tile.tileId in state.errorTileIds,
                                isJustMatched = tile.tileId in state.justMatchedTileIds,
                                isHinted = !tile.cleared && state.hintPairId == tile.pair.id,
                                onClick = { onTileTap(tile.tileId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BaihuafenTileCard(
    tile: BoardTile,
    isSelected: Boolean,
    isError: Boolean,
    isJustMatched: Boolean,
    isHinted: Boolean,
    onClick: () -> Unit
) {
    // Keep cleared slot as an empty placeholder so adjacent tiles never shift position
    if (tile.cleared && !isJustMatched) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val shakeOffset = remember { Animatable(0f) }
    val density = LocalDensity.current
    LaunchedEffect(isError) {
        if (isError) {
            val amplitude = with(density) { 6.dp.toPx() }
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 280
                    -amplitude at 45
                    amplitude at 105
                    -amplitude * 0.65f at 170
                    amplitude * 0.45f at 225
                    0f at 280
                }
            )
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val hintPulse = if (isHinted) {
        val transition = rememberInfiniteTransition(label = "hintPulse")
        val scaleVal by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hintScale"
        )
        scaleVal
    } else {
        1.0f
    }

    val targetScale = when {
        isJustMatched -> 0.84f
        isSelected -> 1.04f
        isHinted -> hintPulse
        else -> 1.0f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "tileScale"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isJustMatched) 0.15f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "tileAlpha"
    )

    val bgColor = when {
        isError -> BoxColors.ErrorBg
        isJustMatched -> BoxColors.SuccessBg
        isHinted && !isSelected -> BoxColors.HintBg
        tile.kind == TileKind.PERCENT -> BoxColors.PercentBg
        else -> BoxColors.FractionBg
    }

    val borderColor = when {
        isError -> BoxColors.ErrorBorder
        isJustMatched -> BoxColors.SuccessBorder
        isSelected -> BoxColors.SelectedBorder
        isHinted -> BoxColors.HintBorder
        tile.kind == TileKind.PERCENT -> BoxColors.PercentBorder
        else -> BoxColors.FractionBorder
    }

    val borderWidth = if (isSelected || isError || isHinted) 2.2.dp else 1.1.dp

    val textColor = when {
        isError -> BoxColors.ErrorBorder
        isJustMatched -> BoxColors.SuccessText
        tile.kind == TileKind.PERCENT -> BoxColors.PercentText
        else -> BoxColors.FractionText
    }

    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .scale(animatedScale)
            .alpha(animatedAlpha)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isSelected) 5.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (tile.kind == TileKind.PERCENT) {
                val pctSize = if (tile.pair.percentText.length >= 5) 14.5.sp else 16.sp
                Text(
                    text = tile.pair.percentText,
                    fontSize = pctSize,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            } else {
                val denomSize = if (tile.pair.denominator.length >= 4) 14.5.sp else 16.sp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tile.pair.numerator,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        lineHeight = 17.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(1.8.dp)
                            .background(textColor)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tile.pair.denominator,
                        fontSize = denomSize,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        lineHeight = 17.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
