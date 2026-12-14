package com.kaogongbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.GameCategory
import com.kaogongbox.core.GameRegistry
import com.kaogongbox.core.MiniGameSpec
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.formulas.FormulaData
import com.kaogongbox.games.formulas.FormulaStatsStore
import com.kaogongbox.games.idioms.IdiomData
import com.kaogongbox.games.idioms.IdiomStatsStore
import com.kaogongbox.games.powers.PowersData
import com.kaogongbox.games.powers.PowersStatsStore
import com.kaogongbox.games.speedcalc.SpeedCalcGenerator
import com.kaogongbox.games.speedcalc.SpeedCalcStatsStore

@Composable
fun HomeHubScreen(
    onOpenGame: (String) -> Unit
) {
    // Observe revisions from all 5 mini-games so stats update immediately on return
    val dailyStats = BoxStorage.dailyStats
    val dailyHistory = BoxStorage.dailyHistory
    @Suppress("UNUSED_VARIABLE")
    val rev1 = BaihuafenStatsStore.statsRevision
    @Suppress("UNUSED_VARIABLE")
    val rev2 = PowersStatsStore.statsRevision
    @Suppress("UNUSED_VARIABLE")
    val rev3 = FormulaStatsStore.statsRevision
    @Suppress("UNUSED_VARIABLE")
    val rev4 = IdiomStatsStore.statsRevision
    @Suppress("UNUSED_VARIABLE")
    val rev5 = SpeedCalcStatsStore.statsRevision

    var showSettings by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<GameCategory?>(null) }
    val pendingRelease = AppUpdater.availableRelease

    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == null) GameRegistry.games
        else GameRegistry.games.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BoxColors.CreamBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "考公小盒",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = BoxColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "碎片时间 · 轻松上岸",
                    fontSize = 13.sp,
                    color = BoxColors.InkSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BoxColors.SurfaceWhite,
                border = BorderStroke(1.dp, BoxColors.HairlineBorder)
            ) {
                IconButton(
                    onClick = {
                        FeedbackEngine.tap()
                        showSettings = true
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    SettingsGearIcon(tint = BoxColors.InkPrimary, size = 19.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (pendingRelease != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        FeedbackEngine.tap()
                        AppUpdater.openDialogForAvailable()
                    },
                shape = RoundedCornerShape(14.dp),
                color = BoxColors.HintBg,
                border = BorderStroke(1.dp, BoxColors.HintBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "发现新版本 v${pendingRelease.version}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.HintText
                        )
                        Text(
                            text = "点击直接在应用内下载更新",
                            fontSize = 11.5.sp,
                            color = BoxColors.InkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = BoxColors.InkPrimary
                    ) {
                        Text(
                            text = "立即更新 →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        CheckInHeatmapCard(
            dailyStats = dailyStats,
            dailyHistory = dailyHistory
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "速记小游戏 (${GameRegistry.games.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = BoxColors.InkPrimary
            )
            Text(
                text = "纯离线保存",
                fontSize = 11.5.sp,
                color = BoxColors.InkMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Row
        val categories = listOf(
            null to "全部(${GameRegistry.games.size})",
            GameCategory.DATA_ANALYSIS to "资料(${GameRegistry.games.count { it.category == GameCategory.DATA_ANALYSIS }})",
            GameCategory.QUANT to "数量(${GameRegistry.games.count { it.category == GameCategory.QUANT }})",
            GameCategory.VERBAL to "言语(${GameRegistry.games.count { it.category == GameCategory.VERBAL }})"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for ((cat, label) in categories) {
                val active = selectedCategory == cat
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            FeedbackEngine.tap()
                            selectedCategory = cat
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) BoxColors.InkPrimary else BoxColors.SurfaceWhite,
                    border = BorderStroke(
                        1.dp,
                        if (active) BoxColors.InkPrimary else BoxColors.HairlineBorder
                    )
                ) {
                    Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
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

        Spacer(modifier = Modifier.height(12.dp))

        for (game in filteredGames) {
            GameHeroCard(
                spec = game,
                onClick = {
                    FeedbackEngine.tap()
                    onOpenGame(game.id)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showSettings) {
        FeedbackSettingsDialog(
            onDismiss = { showSettings = false },
            onResetBaihuafenStats = { BaihuafenStatsStore.clearAllStats() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameHeroCard(
    spec: MiniGameSpec,
    onClick: () -> Unit
) {
    val summary = spec.summaryProvider()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = BoxColors.SurfaceWhite,
        border = BorderStroke(1.dp, BoxColors.HairlineBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BoxColors.AccentIndigoSoft
                        ) {
                            Text(
                                text = spec.category.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.AccentIndigo,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (summary.badgeText != null) {
                            val hasWeak = summary.badgeText.startsWith("弱项") ||
                                summary.badgeText.startsWith("待巩固")
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasWeak) BoxColors.AccentRoseSoft else BoxColors.SuccessBg
                            ) {
                                Text(
                                    text = summary.badgeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasWeak) BoxColors.AccentRoseText else BoxColors.SuccessText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = spec.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spec.subtitle,
                        fontSize = 13.sp,
                        color = BoxColors.InkSecondary
                    )
                }

                GameMiniaturePreview(gameId = spec.id)
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (tag in spec.tags) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BoxColors.SoftSurface
                    ) {
                        Text(
                            text = tag,
                            fontSize = 11.sp,
                            color = BoxColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.primaryStat,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BoxColors.InkPrimary
                    )
                    if (summary.secondaryStat != null) {
                        Text(
                            text = "· ${summary.secondaryStat}",
                            fontSize = 12.sp,
                            color = BoxColors.InkSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BoxColors.InkPrimary
                ) {
                    Text(
                        text = "开始练习 →",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GameMiniaturePreview(gameId: String) {
    when (gameId) {
        GameRegistry.GAME_ID_BAIHUAFEN -> {
            Box(modifier = Modifier.size(width = 86.dp, height = 68.dp), contentAlignment = Alignment.Center) {
                MiniTile(
                    text = "14.3%",
                    bg = BoxColors.PercentBg,
                    border = BoxColors.PercentBorder,
                    textColor = BoxColors.PercentText,
                    modifier = Modifier.size(width = 48.dp, height = 42.dp).offset(x = 14.dp, y = (-10).dp)
                )
                Surface(
                    modifier = Modifier.size(width = 46.dp, height = 44.dp).offset(x = (-14).dp, y = 10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = BoxColors.FractionBg,
                    border = BorderStroke(1.2.dp, BoxColors.FractionBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("1", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BoxColors.FractionText, lineHeight = 12.sp)
                        Box(modifier = Modifier.width(18.dp).height(1.3.dp).background(BoxColors.FractionText))
                        Text("7", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BoxColors.FractionText, lineHeight = 12.sp)
                    }
                }
            }
        }
        PowersData.GAME_ID -> {
            Box(modifier = Modifier.size(width = 86.dp, height = 68.dp), contentAlignment = Alignment.Center) {
                MiniTile(
                    text = "729",
                    bg = Color(0xFFECF8F4),
                    border = Color(0xFF6ABFA7),
                    textColor = Color(0xFF17604B),
                    modifier = Modifier.size(width = 48.dp, height = 42.dp).offset(x = 14.dp, y = (-10).dp)
                )
                MiniTile(
                    text = "27²",
                    bg = Color(0xFFFFF6EC),
                    border = Color(0xFFE2A86B),
                    textColor = Color(0xFF8C4B0C),
                    elevation = 2.dp,
                    modifier = Modifier.size(width = 46.dp, height = 44.dp).offset(x = (-14).dp, y = 10.dp)
                )
            }
        }
        FormulaData.GAME_ID -> {
            Box(modifier = Modifier.size(width = 86.dp, height = 68.dp), contentAlignment = Alignment.Center) {
                MiniTile(
                    text = "A/(n+1)",
                    bg = Color(0xFFEEF6FF),
                    border = Color(0xFF7EAEE6),
                    textColor = Color(0xFF1D4273),
                    fontSize = 10.sp,
                    modifier = Modifier.size(width = 54.dp, height = 38.dp).offset(x = 12.dp, y = (-10).dp)
                )
                MiniTile(
                    text = "增长量",
                    bg = Color(0xFFFFF9EC),
                    border = Color(0xFFDFAF58),
                    textColor = Color(0xFF7C4B00),
                    fontSize = 10.5.sp,
                    elevation = 2.dp,
                    modifier = Modifier.size(width = 50.dp, height = 38.dp).offset(x = (-12).dp, y = 12.dp)
                )
            }
        }
        IdiomData.GAME_ID -> {
            Box(modifier = Modifier.size(width = 86.dp, height = 68.dp), contentAlignment = Alignment.Center) {
                MiniTile(
                    text = "差强人意",
                    bg = BoxColors.PercentBg,
                    border = BoxColors.PercentBorder,
                    textColor = BoxColors.PercentText,
                    fontSize = 9.5.sp,
                    modifier = Modifier.size(width = 56.dp, height = 34.dp).offset(x = 12.dp, y = (-12).dp)
                )
                MiniTile(
                    text = "✓ 选词",
                    bg = BoxColors.FractionBg,
                    border = BoxColors.FractionBorder,
                    textColor = BoxColors.FractionText,
                    fontSize = 10.sp,
                    elevation = 2.dp,
                    modifier = Modifier.size(width = 52.dp, height = 34.dp).offset(x = (-12).dp, y = 12.dp)
                )
            }
        }
        SpeedCalcGenerator.GAME_ID -> {
            Box(modifier = Modifier.size(width = 86.dp, height = 68.dp), contentAlignment = Alignment.Center) {
                MiniTile(
                    text = "÷ 7/11",
                    bg = BoxColors.HintBg,
                    border = BoxColors.HintBorder,
                    textColor = BoxColors.HintText,
                    fontSize = 10.5.sp,
                    modifier = Modifier.size(width = 52.dp, height = 38.dp).offset(x = 12.dp, y = (-10).dp)
                )
                MiniTile(
                    text = "秒杀",
                    bg = BoxColors.SuccessBg,
                    border = BoxColors.SuccessBorder,
                    textColor = BoxColors.SuccessText,
                    fontSize = 11.sp,
                    elevation = 2.dp,
                    modifier = Modifier.size(width = 48.dp, height = 38.dp).offset(x = (-12).dp, y = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniTile(
    text: String,
    bg: Color,
    border: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp,
    elevation: androidx.compose.ui.unit.Dp = 0.dp
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.2.dp, border),
        shadowElevation = elevation
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}
