package com.kaogongbox.games.baihuafen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kaogongbox.core.formatMillisTenths
import com.kaogongbox.games.baihuafen.BaihuafenData
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.baihuafen.GameState
import com.kaogongbox.ui.BoxColors

@Composable
fun RoundCompleteDialog(
    state: GameState,
    elapsedMs: Long,
    isNewBest: Boolean,
    totalWeakCount: Int,
    pendingReviewCount: Int,
    onPlayAgain: () -> Unit,
    onPracticeWeakness: () -> Unit,
    onBackToBox: () -> Unit
) {
    val roundWeakPairs = state.roundWeakPairIds.mapNotNull { BaihuafenData.pairById[it] }
    val roundLatePairs = state.roundLatePairIds
        .filter { it !in state.roundWeakPairIds }
        .mapNotNull { BaihuafenData.pairById[it] }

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
                        SummaryStat(label = "用时", value = formatMillisTenths(elapsedMs))
                        SummaryStat(label = "准确率", value = "${state.accuracyPercent}%")
                        SummaryStat(label = "提示", value = "${state.hintsUsed}")
                        SummaryStat(label = "最高连击", value = "${state.maxCombo}")
                    }
                }

                if (roundWeakPairs.isNotEmpty() || roundLatePairs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (roundWeakPairs.isNotEmpty()) {
                            Text(
                                text = "本局易错 / 怎么记 (${roundWeakPairs.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.PercentText
                            )
                            for (pair in roundWeakPairs) {
                                val pendingCount = BaihuafenStatsStore.statFor(pair.id).pendingReviews
                                CoachPairCard(pair = pair, pendingReviews = pendingCount)
                            }
                        }
                        if (roundLatePairs.isNotEmpty()) {
                            if (roundWeakPairs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = "留到最后 / 思考较久 · 顺手记一下 (${roundLatePairs.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.HintText
                            )
                            Text(
                                text = "放在最后消或停顿较久说明还不够熟练，已安排后续多推验证",
                                fontSize = 11.sp,
                                color = BoxColors.InkSecondary
                            )
                            for (pair in roundLatePairs) {
                                val pendingCount = BaihuafenStatsStore.statFor(pair.id).pendingReviews
                                CoachPairCard(pair = pair, pendingReviews = pendingCount)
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

                if (totalWeakCount > 0 || pendingReviewCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onPracticeWeakness,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BoxColors.FractionBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = BoxColors.FractionText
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
private fun SummaryStat(label: String, value: String) {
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
