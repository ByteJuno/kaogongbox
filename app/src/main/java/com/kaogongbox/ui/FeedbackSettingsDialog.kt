package com.kaogongbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.UpdateUiState

@Composable
fun FeedbackSettingsDialog(
    onDismiss: () -> Unit,
    onResetBaihuafenStats: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val settings = BoxStorage.feedbackSettings
    var confirmClear by remember { mutableStateOf(false) }
    var showChangelog by remember { mutableStateOf(false) }
    val updateState = AppUpdater.uiState
    val isCheckingUpdate = updateState is UpdateUiState.Checking
    val manualMsg = AppUpdater.lastManualCheckMessage

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "反馈设置",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxColors.InkPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        CloseCrossIcon()
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                SettingSwitchRow(
                    title = "音效反馈",
                    subtitle = "点击卡片与配对成功时的柔和提示音",
                    checked = settings.soundEnabled,
                    onCheckedChange = { enabled ->
                        BoxStorage.updateFeedbackSettings(settings.copy(soundEnabled = enabled))
                        if (enabled) FeedbackEngine.tap()
                    }
                )

                HorizontalDivider(color = BoxColors.HairlineBorder.copy(alpha = 0.7f))

                SettingSwitchRow(
                    title = "震动反馈",
                    subtitle = "配对成功与误触时的轻触震动提示",
                    checked = settings.hapticEnabled,
                    onCheckedChange = { enabled ->
                        BoxStorage.updateFeedbackSettings(settings.copy(hapticEnabled = enabled))
                        if (enabled) FeedbackEngine.tap()
                    }
                )

                HorizontalDivider(color = BoxColors.HairlineBorder.copy(alpha = 0.7f))

                SettingSwitchRow(
                    title = "连击提示",
                    subtitle = "连续配对时显示连击数并递增音阶",
                    checked = settings.comboEffectsEnabled,
                    onCheckedChange = { enabled ->
                        BoxStorage.updateFeedbackSettings(settings.copy(comboEffectsEnabled = enabled))
                        FeedbackEngine.tap()
                    }
                )

                HorizontalDivider(color = BoxColors.HairlineBorder.copy(alpha = 0.7f))

                SettingSwitchRow(
                    title = "错题速记指导",
                    subtitle = "配错时自动暂停并展示记忆口诀，同时多推几局巩固",
                    checked = settings.coachOnMistake,
                    onCheckedChange = { enabled ->
                        BoxStorage.updateFeedbackSettings(settings.copy(coachOnMistake = enabled))
                        FeedbackEngine.tap()
                    }
                )

                HorizontalDivider(color = BoxColors.HairlineBorder.copy(alpha = 0.7f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "应用版本 v${AppUpdater.currentVersionName}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BoxColors.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val statusSubtitle = when {
                        isCheckingUpdate -> "正在检查 GitHub 最新版本..."
                        manualMsg != null -> manualMsg
                        AppUpdater.availableRelease != null -> "发现新版本 v${AppUpdater.availableRelease?.version}"
                        else -> "启动时自动静默检查更新"
                    }
                    Text(
                        text = statusSubtitle,
                        fontSize = 12.sp,
                        color = if (AppUpdater.availableRelease != null) BoxColors.HintText else BoxColors.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                FeedbackEngine.tap()
                                showChangelog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.InkPrimary)
                        ) {
                            Text(
                                text = "更新记录",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                FeedbackEngine.tap()
                                if (AppUpdater.availableRelease != null) {
                                    AppUpdater.openDialogForAvailable()
                                } else {
                                    AppUpdater.checkForUpdate(context, silent = false)
                                }
                            },
                            enabled = !isCheckingUpdate,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BoxColors.AccentIndigo),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.AccentIndigo)
                        ) {
                            Text(
                                text = when {
                                    isCheckingUpdate -> "检查中"
                                    AppUpdater.availableRelease != null -> "去更新"
                                    else -> "检查更新"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (onResetBaihuafenStats != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    if (!confirmClear) {
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BoxColors.PercentBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BoxColors.PercentText
                            )
                        ) {
                            Text("清空百化分弱项与统计", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { confirmClear = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = BoxColors.InkSecondary
                                )
                            ) {
                                Text("取消", fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    onResetBaihuafenStats()
                                    confirmClear = false
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BoxColors.ErrorBorder,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("确认清空", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoxColors.InkPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("完成", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showChangelog) {
        ChangelogDialog(
            onDismiss = { showChangelog = false },
            onRequestUpdate = {
                showChangelog = false
                onDismiss()
                AppUpdater.openDialogForAvailable()
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = BoxColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = BoxColors.InkSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BoxColors.AccentIndigo,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = BoxColors.HairlineBorder
            )
        )
    }
}
