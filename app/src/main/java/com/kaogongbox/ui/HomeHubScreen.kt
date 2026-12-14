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
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.GameRegistry
import com.kaogongbox.core.MiniGameSpec
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeHubScreen(
    onOpenGame: (String) -> Unit
) {
    // Observe revisions so returning from a game updates stats immediately
    val dailyStats = BoxStorage.dailyStats
    @Suppress("UNUSED_VARIABLE")
    val statsRev = BaihuafenStatsStore.statsRevision
    var showSettings by remember { mutableStateOf(false) }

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

        // Daily study bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 13.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatCell(value = "${dailyStats.todayRounds}", unit = "局", label = "今日完成")
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(BoxColors.HairlineBorder)
                )
                StatCell(value = "${dailyStats.streakDays}", unit = "天", label = "连续打卡")
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(BoxColors.HairlineBorder)
                )
                StatCell(value = "${dailyStats.totalRounds}", unit = "局", label = "累计练习")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "可玩小游戏",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = BoxColors.InkPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        for (game in GameRegistry.games) {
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

        Text(
            text = "更多小游戏 · 持续扩展",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = BoxColors.InkSecondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BoxColors.SoftSurface.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, BoxColors.HairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = "后续可以往小盒子里继续加入更多考公速记模块：",
                    fontSize = 12.sp,
                    color = BoxColors.InkSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (idea in GameRegistry.futureGameIdeas) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BoxColors.SurfaceWhite,
                            border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = idea.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BoxColors.InkPrimary
                                )
                                Text(
                                    text = "${idea.category.label} · ${idea.note}",
                                    fontSize = 10.sp,
                                    color = BoxColors.InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showSettings) {
        FeedbackSettingsDialog(
            onDismiss = { showSettings = false },
            onResetBaihuafenStats = { BaihuafenStatsStore.clearAllStats() }
        )
    }
}

@Composable
private fun StatCell(value: String, unit: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BoxColors.InkPrimary
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = unit,
                fontSize = 11.sp,
                color = BoxColors.InkSecondary,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = BoxColors.InkSecondary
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
                            val hasWeak = summary.badgeText.startsWith("弱项")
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

                // Miniature Macaron tiles preview
                Box(
                    modifier = Modifier.size(width = 86.dp, height = 68.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .offset(x = 14.dp, y = (-10).dp),
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.PercentBg,
                        border = BorderStroke(1.2.dp, BoxColors.PercentBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "14.3%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.PercentText
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(width = 46.dp, height = 44.dp)
                            .offset(x = (-14).dp, y = 10.dp),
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
                            Text(
                                text = "1",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.FractionText,
                                lineHeight = 12.sp
                            )
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(1.3.dp)
                                    .background(BoxColors.FractionText)
                            )
                            Text(
                                text = "7",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.FractionText,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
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
