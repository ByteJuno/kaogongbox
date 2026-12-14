package com.kaogongbox.games.baihuafen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.games.baihuafen.BaihuafenData
import com.kaogongbox.games.baihuafen.BaihuafenPair
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.baihuafen.PairGroup
import com.kaogongbox.games.baihuafen.PairStat
import com.kaogongbox.games.baihuafen.WeaknessCalculator
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.CloseCrossIcon

private enum class RefFilter(val label: String) {
    ALL("全部"),
    INTEGER("整数"),
    DECIMAL("小数"),
    WEAK("弱项")
}

@Composable
fun ReferenceTableDialog(
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(RefFilter.ALL) }
    val statsMap = remember(BaihuafenStatsStore.statsRevision) { BaihuafenStatsStore.snapshot() }

    val intPairs = remember { BaihuafenData.allPairs.filter { it.group == PairGroup.INTEGER } }
    val decPairs = remember { BaihuafenData.allPairs.filter { it.group == PairGroup.DECIMAL } }
    val weakPairs = remember(statsMap) {
        BaihuafenData.allPairs
            .filter { WeaknessCalculator.isWeak(statsMap[it.id] ?: PairStat(it.id)) }
            .sortedWith(
                compareByDescending<BaihuafenPair> { (statsMap[it.id] ?: PairStat(it.id)).pendingReviews }
                    .thenByDescending { WeaknessCalculator.weaknessScore(statsMap[it.id] ?: PairStat(it.id)) }
            )
    }

    val visiblePairs = when (filter) {
        RefFilter.ALL -> BaihuafenData.allPairs
        RefFilter.INTEGER -> intPairs
        RefFilter.DECIMAL -> decPairs
        RefFilter.WEAK -> weakPairs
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
                            text = "百化分对照表",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Text(
                            text = "共 ${BaihuafenData.allPairs.size} 组考公高频换算",
                            fontSize = 12.sp,
                            color = BoxColors.InkSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        CloseCrossIcon()
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val counts = mapOf(
                        RefFilter.ALL to BaihuafenData.allPairs.size,
                        RefFilter.INTEGER to intPairs.size,
                        RefFilter.DECIMAL to decPairs.size,
                        RefFilter.WEAK to weakPairs.size
                    )
                    for (tab in RefFilter.entries) {
                        val selected = tab == filter
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    FeedbackEngine.tap()
                                    filter = tab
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
                                    text = "${tab.label}(${counts[tab] ?: 0})",
                                    fontSize = 11.5.sp,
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
                        items(visiblePairs, key = { it.id }) { pair ->
                            val stat = statsMap[pair.id] ?: PairStat(pair.id)
                            ReferencePairRow(pair = pair, stat = stat)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferencePairRow(
    pair: BaihuafenPair,
    stat: PairStat
) {
    val isWeak = WeaknessCalculator.isWeak(stat)
    val isMastered = !isWeak && stat.attempts >= 3 && stat.mistakeStreak == 0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = BoxColors.SurfaceWhite,
        border = BorderStroke(1.dp, BoxColors.HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniature fraction badge
            Surface(
                modifier = Modifier.width(52.dp),
                shape = RoundedCornerShape(8.dp),
                color = BoxColors.FractionBg,
                border = BorderStroke(1.dp, BoxColors.FractionBorder)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pair.numerator,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.FractionText,
                        lineHeight = 13.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(1.3.dp)
                            .background(BoxColors.FractionText)
                    )
                    Text(
                        text = pair.denominator,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.FractionText,
                        lineHeight = 13.sp
                    )
                }
            }

            Text(
                text = "≈",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BoxColors.InkSecondary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            // Miniature percent badge
            Surface(
                modifier = Modifier.width(64.dp),
                shape = RoundedCornerShape(8.dp),
                color = BoxColors.PercentBg,
                border = BorderStroke(1.dp, BoxColors.PercentBorder)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pair.percentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.PercentText,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = BoxColors.AccentIndigoSoft
                    ) {
                        Text(
                            text = pair.mnemonicTag,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentIndigo,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = pair.group.label,
                        fontSize = 10.sp,
                        color = BoxColors.InkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = pair.memoryGuide,
                    fontSize = 12.sp,
                    color = BoxColors.InkPrimary,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            when {
                stat.pendingReviews > 0 -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.AccentRoseSoft
                    ) {
                        Text(
                            text = "再推${stat.pendingReviews}局",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentRoseText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                stat.lateClearCount >= 2 -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.HintBg
                    ) {
                        Text(
                            text = "常留最后",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.HintText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                isWeak -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.AccentRoseSoft
                    ) {
                        val detail = if (stat.mistakes > 0) "弱项·错${stat.mistakes}" else "弱项"
                        Text(
                            text = detail,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentRoseText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                isMastered -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.SuccessBg
                    ) {
                        Text(
                            text = "熟练",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.SuccessText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                stat.attempts > 0 -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.SoftSurface
                    ) {
                        Text(
                            text = "练${stat.attempts}次",
                            fontSize = 10.5.sp,
                            color = BoxColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BoxColors.SoftSurface
                    ) {
                        Text(
                            text = "未练",
                            fontSize = 10.5.sp,
                            color = BoxColors.InkMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
