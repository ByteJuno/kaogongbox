package com.kaogongbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import com.kaogongbox.core.DailyStudyStats
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.HeatmapCalculator
import com.kaogongbox.core.HeatmapCell
import java.time.LocalDate

@Composable
fun CheckInHeatmapCard(
    dailyStats: DailyStudyStats,
    dailyHistory: Map<String, Int>,
    today: LocalDate = LocalDate.now()
) {
    val grid = remember(dailyHistory, today) {
        HeatmapCalculator.buildGrid(history = dailyHistory, today = today, weeks = 13)
    }
    var selectedCell by remember { mutableStateOf<HeatmapCell?>(null) }

    val activeDetail = selectedCell?.let { cell ->
        val dateText = "${cell.date.monthValue}月${cell.date.dayOfMonth}日"
        val roundsText = if (cell.rounds > 0) "完成 ${cell.rounds} 局" else "未打卡"
        "$dateText · $roundsText"
    } ?: "近 13 周已打卡 ${grid.activeDays} 天"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = BoxColors.SurfaceWhite,
        border = BorderStroke(1.dp, BoxColors.HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // Top 3 study counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudyStatCell(value = "${dailyStats.todayRounds}", unit = "局", label = "今日完成")
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(BoxColors.HairlineBorder)
                )
                StudyStatCell(value = "${dailyStats.streakDays}", unit = "天", label = "连续打卡")
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(BoxColors.HairlineBorder)
                )
                StudyStatCell(value = "${dailyStats.totalRounds}", unit = "局", label = "累计练习")
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BoxColors.HairlineBorder.copy(alpha = 0.75f))
            Spacer(modifier = Modifier.height(10.dp))

            // Heatmap header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "打卡热力图",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BoxColors.InkPrimary
                )
                Text(
                    text = activeDetail,
                    fontSize = 11.5.sp,
                    fontWeight = if (selectedCell != null) FontWeight.Medium else FontWeight.Normal,
                    color = if (selectedCell != null) BoxColors.AccentIndigo else BoxColors.InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Month labels row aligned with the 13 week columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(16.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (col in grid.columns) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (col.monthLabel != null) {
                                Text(
                                    text = col.monthLabel,
                                    fontSize = 9.5.sp,
                                    color = BoxColors.InkMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Weekday axis + 13 columns x 7 rows grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val dayLabels = listOf("一", "", "三", "", "五", "", "日")
                    for (label in dayLabels) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (label.isNotEmpty()) {
                                Text(
                                    text = label,
                                    fontSize = 9.5.sp,
                                    color = BoxColors.InkMuted
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (col in grid.columns) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (cell in col.days) {
                                val isSelected = selectedCell?.date == cell.date
                                val fillColor = heatmapColor(cell)
                                val borderModifier = when {
                                    isSelected -> Modifier.border(
                                        1.5.dp,
                                        BoxColors.AccentIndigo,
                                        RoundedCornerShape(3.5.dp)
                                    )
                                    cell.isToday -> Modifier.border(
                                        1.2.dp,
                                        BoxColors.InkPrimary,
                                        RoundedCornerShape(3.5.dp)
                                    )
                                    else -> Modifier
                                }
                                val interactionSource = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(3.5.dp))
                                        .background(fillColor)
                                        .then(borderModifier)
                                        .clickable(
                                            enabled = !cell.isFuture,
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            FeedbackEngine.tap()
                                            selectedCell = if (isSelected) null else cell
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "少",
                    fontSize = 10.sp,
                    color = BoxColors.InkMuted
                )
                Spacer(modifier = Modifier.width(5.dp))
                val legendColors = listOf(
                    BoxColors.HeatEmpty,
                    BoxColors.HeatL1,
                    BoxColors.HeatL2,
                    BoxColors.HeatL3,
                    BoxColors.HeatL4
                )
                for (color in legendColors) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "多",
                    fontSize = 10.sp,
                    color = BoxColors.InkMuted
                )
            }
        }
    }
}

@Composable
private fun StudyStatCell(value: String, unit: String, label: String) {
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

private fun heatmapColor(cell: HeatmapCell): Color {
    if (cell.isFuture) return BoxColors.HeatFuture
    return when (cell.level) {
        0 -> BoxColors.HeatEmpty
        1 -> BoxColors.HeatL1
        2 -> BoxColors.HeatL2
        3 -> BoxColors.HeatL3
        else -> BoxColors.HeatL4
    }
}
