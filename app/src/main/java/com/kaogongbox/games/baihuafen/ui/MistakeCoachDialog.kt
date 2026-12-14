package com.kaogongbox.games.baihuafen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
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
import com.kaogongbox.games.baihuafen.BaihuafenPair
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.ui.BoxColors
import com.kaogongbox.ui.CloseCrossIcon

@Composable
fun MistakeCoachDialog(
    pairs: List<BaihuafenPair>,
    onContinue: () -> Unit,
    onDisableCoaching: () -> Unit
) {
    val distinctPairs = pairs.distinctBy { it.id }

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

                Spacer(modifier = Modifier.height(12.dp))

                if (distinctPairs.size == 2) {
                    val sorted = distinctPairs.sortedByDescending { it.exactValue }
                    val larger = sorted[0]
                    val smaller = sorted[1]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = BoxColors.HintBg,
                        border = BorderStroke(1.dp, BoxColors.HintBorder.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "大小区分：分母 ${larger.denominator} < ${smaller.denominator} → 分母越小百分数越大，所以 ${larger.fractionText}(${larger.percentText}) > ${smaller.fractionText}(${smaller.percentText})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.HintText,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (pair in distinctPairs) {
                        val pendingCount = BaihuafenStatsStore.statFor(pair.id).pendingReviews
                        CoachPairCard(pair = pair, pendingReviews = pendingCount)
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
fun CoachPairCard(
    pair: BaihuafenPair,
    pendingReviews: Int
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Miniature stacked fraction badge
                    Surface(
                        modifier = Modifier.width(44.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = BoxColors.FractionBg,
                        border = BorderStroke(1.dp, BoxColors.FractionBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = pair.numerator,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.FractionText,
                                lineHeight = 12.sp
                            )
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(1.2.dp)
                                    .background(BoxColors.FractionText)
                            )
                            Text(
                                text = pair.denominator,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.FractionText,
                                lineHeight = 12.sp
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
                        shape = RoundedCornerShape(7.dp),
                        color = BoxColors.PercentBg,
                        border = BorderStroke(1.dp, BoxColors.PercentBorder)
                    ) {
                        Text(
                            text = pair.percentText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.PercentText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = BoxColors.AccentIndigoSoft
                    ) {
                        Text(
                            text = pair.mnemonicTag,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BoxColors.AccentIndigo,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (pendingReviews > 0) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = BoxColors.AccentRoseSoft
                        ) {
                            Text(
                                text = "再推${pendingReviews}局",
                                fontSize = 10.5.sp,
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
                text = pair.memoryGuide,
                fontSize = 12.5.sp,
                color = BoxColors.InkPrimary,
                lineHeight = 18.sp
            )
        }
    }
}
