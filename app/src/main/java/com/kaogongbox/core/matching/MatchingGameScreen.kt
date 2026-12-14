package com.kaogongbox.core.matching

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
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
import com.kaogongbox.ui.BackChevronIcon
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.CloseCrossIcon
import com.kaogongbox.ui.FeedbackSettingsDialog
import com.kaogongbox.ui.RestartArrowIcon
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class MatchingPalette(
    val leftBg: Color,
    val leftBorder: Color,
    val leftText: Color,
    val rightBg: Color,
    val rightBorder: Color,
    val rightText: Color
)

@Composable
fun GenericMatchingGameScreen(
    title: String,
    referenceTitle: String,
    allPairs: List<MatchPairItem>,
    modes: List<MatchModeOption>,
    statsStore: GenericPairStatsStore,
    palette: MatchingPalette,
    columns: Int,
    rows: Int,
    pairsPerRound: Int,
    tileTextSize: TextUnit = 15.sp,
    onBack: () -> Unit
) {
    val engine = remember(allPairs, pairsPerRound) {
        GenericMatchingEngine(allPairs = allPairs, pairsPerRound = pairsPerRound)
    }
    val weaknessMode = remember(modes) { modes.firstOrNull { it.isWeaknessMode } }
    val pairById = remember(allPairs) { allPairs.associateBy { it.id } }

    var gameState by remember {
        mutableStateOf(engine.startNewRound(mode = modes.first(), statsMap = statsStore.snapshot()))
    }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var manualPaused by remember { mutableStateOf(false) }
    var lifecyclePaused by remember { mutableStateOf(false) }
    var showReferenceTable by remember { mutableStateOf(false) }
    var showFeedbackSettings by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var isNewBest by remember { mutableStateOf(false) }
    var pendingCoachItems by remember { mutableStateOf<List<MatchPairItem>?>(null) }
    var activeCoachItems by remember { mutableStateOf<List<MatchPairItem>?>(null) }

    val statsRevision = statsStore.statsRevision
    val weakCount = remember(statsRevision) { statsStore.weakPairCount() }
    val pendingReviewCount = remember(statsRevision) { statsStore.pendingReviewPairCount() }

    val isTimerRunning = !gameState.isCompleted &&
        !manualPaused &&
        !lifecyclePaused &&
        !showReferenceTable &&
        !showFeedbackSettings &&
        pendingCoachItems == null &&
        activeCoachItems == null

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

    LaunchedEffect(gameState.errorTileIds) {
        if (gameState.errorTileIds.isNotEmpty()) {
            delay(380L)
            engine.clearTransientError()
            gameState = engine.state
            pendingCoachItems?.let { items ->
                pendingCoachItems = null
                activeCoachItems = items
            }
        }
    }

    LaunchedEffect(gameState.justMatchedTileIds) {
        if (gameState.justMatchedTileIds.isNotEmpty()) {
            delay(170L)
            engine.clearTransientMatchFlash()
            gameState = engine.state
        }
    }

    fun startRound(mode: MatchModeOption) {
        manualPaused = false
        showCompleteDialog = false
        isNewBest = false
        pendingCoachItems = null
        activeCoachItems = null
        elapsedMs = 0L
        gameState = engine.startNewRound(mode = mode, statsMap = statsStore.snapshot())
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
                text = title,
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

        // Header Info Row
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
                        text = title,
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
                    } else if (gameState.mode.isWeaknessMode && gameState.weakIncludedCount > 0) {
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

        // Mode chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (mode in modes) {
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

        // 4 Toolbar buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GenericToolbarButton(
                label = if (manualPaused) "继续" else "暂停",
                modifier = Modifier.weight(1f),
                highlighted = manualPaused,
                onClick = {
                    FeedbackEngine.tap()
                    manualPaused = !manualPaused
                }
            )
            GenericToolbarButton(
                label = "对照表",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showReferenceTable = true
                }
            )
            GenericToolbarButton(
                label = "提示 ${gameState.hintsUsed}",
                modifier = Modifier.weight(1f),
                highlighted = gameState.hintPairId != null,
                onClick = {
                    val result = engine.requestHint(statsStore.snapshot())
                    if (result.pairId != null) {
                        if (result.newlyConsumed) {
                            statsStore.recordHint(result.pairId)
                        }
                        FeedbackEngine.hint()
                        gameState = engine.state
                    }
                }
            )
            GenericToolbarButton(
                label = "反馈设置",
                modifier = Modifier.weight(1f),
                onClick = {
                    FeedbackEngine.tap()
                    showFeedbackSettings = true
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Board
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (colIdx in 0 until columns) {
                            val index = rowIdx * columns + colIdx
                            val tile = gameState.tiles.getOrNull(index)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                if (tile != null) {
                                    GenericTileCard(
                                        tile = tile,
                                        palette = palette,
                                        baseTextSize = tileTextSize,
                                        isSelected = gameState.selectedTileId == tile.tileId,
                                        isError = tile.tileId in gameState.errorTileIds,
                                        isJustMatched = tile.tileId in gameState.justMatchedTileIds,
                                        isHinted = !tile.cleared && gameState.hintPairId == tile.item.id,
                                        onClick = {
                                            val outcome = engine.onTileTap(tile.tileId, elapsedMs)
                                            gameState = engine.state
                                            when (outcome) {
                                                GenericTapOutcome.Selected, GenericTapOutcome.Deselected -> {
                                                    FeedbackEngine.tap()
                                                }
                                                is GenericTapOutcome.Matched -> {
                                                    statsStore.recordCorrectMatch(
                                                        pairId = outcome.pairId,
                                                        reactionMs = outcome.reactionMs,
                                                        cleanInRound = outcome.wasCleanInRound,
                                                        matchOrder = outcome.matchOrder,
                                                        totalPairs = outcome.totalPairs,
                                                        roundElapsedMs = elapsedMs
                                                    )
                                                    if (outcome.completed) {
                                                        FeedbackEngine.roundComplete()
                                                        isNewBest = statsStore.recordRoundResult(
                                                            gameState.mode.id,
                                                            elapsedMs
                                                        )
                                                        showCompleteDialog = true
                                                    } else {
                                                        FeedbackEngine.matchSuccess(outcome.combo)
                                                    }
                                                }
                                                is GenericTapOutcome.Mismatched -> {
                                                    outcome.pairIds.forEach { statsStore.recordMistake(it) }
                                                    if (BoxStorage.feedbackSettings.coachOnMistake) {
                                                        pendingCoachItems = listOf(
                                                            outcome.firstItem,
                                                            outcome.secondItem
                                                        )
                                                    }
                                                    FeedbackEngine.matchError()
                                                }
                                                GenericTapOutcome.Ignored -> Unit
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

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

    if (activeCoachItems != null) {
        GenericMistakeCoachDialog(
            items = activeCoachItems.orEmpty(),
            palette = palette,
            statsStore = statsStore,
            onContinue = {
                FeedbackEngine.tap()
                activeCoachItems = null
            },
            onDisableCoaching = {
                FeedbackEngine.tap()
                BoxStorage.updateFeedbackSettings(
                    BoxStorage.feedbackSettings.copy(coachOnMistake = false)
                )
                activeCoachItems = null
            }
        )
    }

    if (showReferenceTable) {
        GenericReferenceTableDialog(
            title = referenceTitle,
            allPairs = allPairs,
            modes = modes,
            statsStore = statsStore,
            palette = palette,
            onDismiss = { showReferenceTable = false }
        )
    }

    if (showFeedbackSettings) {
        FeedbackSettingsDialog(
            onDismiss = { showFeedbackSettings = false }
        )
    }

    if (showCompleteDialog) {
        GenericRoundCompleteDialog(
            state = gameState,
            elapsedMs = elapsedMs,
            isNewBest = isNewBest,
            totalWeakCount = weakCount,
            pendingReviewCount = pendingReviewCount,
            pairById = pairById,
            statsStore = statsStore,
            palette = palette,
            showWeaknessButton = weaknessMode != null && (weakCount > 0 || pendingReviewCount > 0),
            onPlayAgain = {
                FeedbackEngine.tap()
                startRound(gameState.mode)
            },
            onPracticeWeakness = {
                FeedbackEngine.tap()
                weaknessMode?.let { startRound(it) }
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
private fun GenericToolbarButton(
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
private fun GenericTileCard(
    tile: GenericBoardTile,
    palette: MatchingPalette,
    baseTextSize: TextUnit,
    isSelected: Boolean,
    isError: Boolean,
    isJustMatched: Boolean,
    isHinted: Boolean,
    onClick: () -> Unit
) {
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
        val transition = rememberInfiniteTransition(label = "genericHintPulse")
        val scaleVal by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "genericHintScale"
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
        label = "genericTileScale"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isJustMatched) 0.15f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "genericTileAlpha"
    )

    val bgColor = when {
        isError -> BoxColors.ErrorBg
        isJustMatched -> BoxColors.SuccessBg
        isHinted && !isSelected -> BoxColors.HintBg
        tile.side == GenericTileSide.LEFT -> palette.leftBg
        else -> palette.rightBg
    }
    val borderColor = when {
        isError -> BoxColors.ErrorBorder
        isJustMatched -> BoxColors.SuccessBorder
        isSelected -> BoxColors.SelectedBorder
        isHinted -> BoxColors.HintBorder
        tile.side == GenericTileSide.LEFT -> palette.leftBorder
        else -> palette.rightBorder
    }
    val borderWidth = if (isSelected || isError || isHinted) 2.2.dp else 1.1.dp
    val textColor = when {
        isError -> BoxColors.ErrorBorder
        isJustMatched -> BoxColors.SuccessText
        tile.side == GenericTileSide.LEFT -> palette.leftText
        else -> palette.rightText
    }

    val text = tile.displayText
    val dynamicSize = when {
        text.length >= 13 -> (baseTextSize.value - 2.5f).coerceAtLeast(10.5f).sp
        text.length >= 9 -> (baseTextSize.value - 1.5f).coerceAtLeast(11.5f).sp
        else -> baseTextSize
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
                .padding(horizontal = 5.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = dynamicSize,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                lineHeight = (dynamicSize.value + 3f).sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GenericPairCoachCard(
    item: MatchPairItem,
    pendingReviews: Int,
    palette: MatchingPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BoxColors.CreamBg,
        border = BorderStroke(1.dp, BoxColors.HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = palette.leftBg,
                        border = BorderStroke(1.dp, palette.leftBorder)
                    ) {
                        Text(
                            text = item.leftText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.leftText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "=",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkSecondary,
                        modifier = Modifier.padding(horizontal = 5.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = palette.rightBg,
                        border = BorderStroke(1.dp, palette.rightBorder)
                    ) {
                        Text(
                            text = item.rightText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.rightText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = BoxColors.AccentIndigoSoft
                    ) {
                        Text(
                            text = item.mnemonicTag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentIndigo,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    if (pendingReviews > 0) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = BoxColors.AccentRoseSoft
                        ) {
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
private fun GenericMistakeCoachDialog(
    items: List<MatchPairItem>,
    palette: MatchingPalette,
    statsStore: GenericPairStatsStore,
    onContinue: () -> Unit,
    onDisableCoaching: () -> Unit
) {
    val distinctItems = items.distinctBy { it.id }

    Dialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "配错啦 · 这样记更快",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    IconButton(onClick = onContinue) {
                        CloseCrossIcon()
                    }
                }
                Text(
                    text = "已加入巩固队列，接下来会自动多推 3 局，连续答对后移出",
                    fontSize = 12.sp,
                    color = BoxColors.InkSecondary,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (item in distinctItems) {
                        GenericPairCoachCard(
                            item = item,
                            pendingReviews = statsStore.statFor(item.id).pendingReviews,
                            palette = palette
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoxColors.InkPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("记住了，继续", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = onDisableCoaching) {
                        Text(
                            text = "不再弹出（仍会后台多推巩固，可在反馈设置重开）",
                            fontSize = 11.sp,
                            color = BoxColors.InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenericReferenceTableDialog(
    title: String,
    allPairs: List<MatchPairItem>,
    modes: List<MatchModeOption>,
    statsStore: GenericPairStatsStore,
    palette: MatchingPalette,
    onDismiss: () -> Unit
) {
    var selectedFilterId by remember { mutableStateOf(modes.first().id) }
    val statsMap = remember(statsStore.statsRevision) { statsStore.snapshot() }

    val selectedMode = modes.firstOrNull { it.id == selectedFilterId } ?: modes.first()
    val visiblePairs = remember(selectedFilterId, statsMap, allPairs) {
        when {
            selectedMode.isWeaknessMode -> allPairs
                .filter { GenericWeaknessCalculator.isWeak(statsMap[it.id] ?: MatchPairStat(it.id)) }
                .sortedWith(
                    compareByDescending<MatchPairItem> { (statsMap[it.id] ?: MatchPairStat(it.id)).pendingReviews }
                        .thenByDescending { GenericWeaknessCalculator.weaknessScore(statsMap[it.id] ?: MatchPairStat(it.id)) }
                )
            selectedMode.groupIdFilter != null -> allPairs.filter { it.groupId == selectedMode.groupIdFilter }
            else -> allPairs
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            color = BoxColors.CreamBg,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Text(
                            text = "共 ${allPairs.size} 组高频速记",
                            fontSize = 12.sp,
                            color = BoxColors.InkSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        CloseCrossIcon()
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (tab in modes) {
                        val selected = tab.id == selectedFilterId
                        val tabCount = when {
                            tab.isWeaknessMode -> allPairs.count {
                                GenericWeaknessCalculator.isWeak(statsMap[it.id] ?: MatchPairStat(it.id))
                            }
                            tab.groupIdFilter != null -> allPairs.count { it.groupId == tab.groupIdFilter }
                            else -> allPairs.size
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
                                    selectedFilterId = tab.id
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BoxColors.InkPrimary else BoxColors.SurfaceWhite,
                            border = BorderStroke(
                                1.dp,
                                if (selected) BoxColors.InkPrimary else BoxColors.HairlineBorder
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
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

                if (visiblePairs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "太棒了，当前没有弱项卡片！",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.SuccessText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "配错或点提示的卡片会自动记录到这里",
                                fontSize = 12.sp,
                                color = BoxColors.InkSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(visiblePairs, key = { it.id }) { item ->
                            val stat = statsMap[item.id] ?: MatchPairStat(item.id)
                            GenericPairCoachCard(
                                item = item,
                                pendingReviews = stat.pendingReviews,
                                palette = palette
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenericRoundCompleteDialog(
    state: GenericGameState,
    elapsedMs: Long,
    isNewBest: Boolean,
    totalWeakCount: Int,
    pendingReviewCount: Int,
    pairById: Map<String, MatchPairItem>,
    statsStore: GenericPairStatsStore,
    palette: MatchingPalette,
    showWeaknessButton: Boolean,
    onPlayAgain: () -> Unit,
    onPracticeWeakness: () -> Unit,
    onBackToBox: () -> Unit
) {
    val roundWeakItems = state.roundWeakPairIds.mapNotNull { pairById[it] }
    val roundLateItems = state.roundLatePairIds
        .filter { it !in state.roundWeakPairIds }
        .mapNotNull { pairById[it] }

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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "本局通关！",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    if (isNewBest) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.HintBg,
                            border = BorderStroke(1.dp, BoxColors.HintBorder)
                        ) {
                            Text(
                                text = "新纪录",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.HintText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.mode.label} · 已完成 ${state.totalPairs} 对配对",
                    fontSize = 12.5.sp,
                    color = BoxColors.InkSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BoxColors.CreamBg,
                    border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        GenericSummaryStat(label = "用时", value = formatMillisTenths(elapsedMs))
                        GenericSummaryStat(label = "准确率", value = "${state.accuracyPercent}%")
                        GenericSummaryStat(label = "提示", value = "${state.hintsUsed}")
                        GenericSummaryStat(label = "最高连击", value = "${state.maxCombo}")
                    }
                }

                if (roundWeakItems.isNotEmpty() || roundLateItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (roundWeakItems.isNotEmpty()) {
                            Text(
                                text = "本局易错 / 怎么记 (${roundWeakItems.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.PercentText
                            )
                            for (item in roundWeakItems) {
                                GenericPairCoachCard(
                                    item = item,
                                    pendingReviews = statsStore.statFor(item.id).pendingReviews,
                                    palette = palette
                                )
                            }
                        }
                        if (roundLateItems.isNotEmpty()) {
                            if (roundWeakItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = "留到最后 / 思考较久 · 顺手记一下 (${roundLateItems.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.HintText
                            )
                            Text(
                                text = "放在最后消或停顿较久说明还不够熟练，已安排后续多推验证",
                                fontSize = 11.sp,
                                color = BoxColors.InkSecondary
                            )
                            for (item in roundLateItems) {
                                GenericPairCoachCard(
                                    item = item,
                                    pendingReviews = statsStore.statFor(item.id).pendingReviews,
                                    palette = palette
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoxColors.InkPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("再来一局", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                if (showWeaknessButton) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onPracticeWeakness,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.rightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = palette.rightText
                        )
                    ) {
                        val weakLabel = if (pendingReviewCount > 0) {
                            "专项巩固错题 ($pendingReviewCount 张待复习)"
                        } else {
                            "专项练弱项 ($totalWeakCount 张)"
                        }
                        Text(weakLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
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
private fun GenericSummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = BoxColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = BoxColors.InkSecondary
        )
    }
}
