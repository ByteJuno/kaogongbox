package com.kaogongbox.ui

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.UpdateUiState
import java.util.Locale

@Composable
fun UpdateDialog() {
    val context = LocalContext.current
    val state = AppUpdater.uiState

    Dialog(
        onDismissRequest = {
            if (state !is UpdateUiState.Downloading) {
                AppUpdater.dismissForLater()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = state !is UpdateUiState.Downloading,
            dismissOnClickOutside = false
        )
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
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                when (state) {
                    is UpdateUiState.Available -> {
                        val rel = state.release
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "发现新版本 v${rel.version}",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = BoxColors.InkPrimary
                            )
                            Surface(shape = RoundedCornerShape(7.dp), color = BoxColors.AccentIndigoSoft) {
                                Text(
                                    text = "当前 v${state.currentVersion}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BoxColors.AccentIndigo,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (rel.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = BoxColors.CreamBg,
                                border = BorderStroke(1.dp, BoxColors.HairlineBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 200.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = rel.notes,
                                        fontSize = 12.5.sp,
                                        color = BoxColors.InkPrimary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }

                        if (rel.apkSizeBytes > 0L) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "安装包大小：${formatMb(rel.apkSizeBytes)}",
                                fontSize = 11.5.sp,
                                color = BoxColors.InkSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.startDownload(context, rel)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BoxColors.InkPrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Text("立即下载更新", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TextButton(onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.dismissForLater()
                            }) {
                                Text("暂不更新", fontSize = 12.5.sp, color = BoxColors.InkSecondary)
                            }
                            if (rel.htmlUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    FeedbackEngine.tap()
                                    AppUpdater.openInBrowser(context, rel.htmlUrl)
                                }) {
                                    Text("浏览器下载", fontSize = 12.5.sp, color = BoxColors.AccentIndigo)
                                }
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val total = state.totalBytes.coerceAtLeast(1L)
                        val progress = (state.downloadedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Text(
                            text = "正在下载 v${state.release.version}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${formatMb(state.downloadedBytes)} / ${formatMb(total)} (${(progress * 100).toInt()}%)",
                            fontSize = 12.5.sp,
                            color = BoxColors.InkSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = BoxColors.AccentIndigo,
                            trackColor = BoxColors.HairlineBorder
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.cancelDownload()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.InkSecondary)
                        ) {
                            Text("取消下载", fontSize = 13.5.sp)
                        }
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "下载完成 · v${state.release.version}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.needsInstallPermission) {
                                "请在系统设置中开启「允许安装未知应用」后，回来点击下方按钮安装。"
                            } else {
                                "安装包已准备就绪，如果系统安装界面未自动弹出可手动点击。"
                            },
                            fontSize = 12.5.sp,
                            color = BoxColors.InkSecondary,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.installApk(context, state.apkFile)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BoxColors.InkPrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Text("立即安装", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.dismissForLater()
                            }) {
                                Text("稍后安装", fontSize = 12.5.sp, color = BoxColors.InkSecondary)
                            }
                        }
                    }

                    is UpdateUiState.Error -> {
                        Text(
                            text = "更新遇到一点问题",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            fontSize = 12.5.sp,
                            color = BoxColors.PercentText,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        val rel = state.release
                        if (rel != null) {
                            Button(
                                onClick = {
                                    FeedbackEngine.tap()
                                    AppUpdater.startDownload(context, rel)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BoxColors.InkPrimary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("重试下载", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (rel.htmlUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        FeedbackEngine.tap()
                                        AppUpdater.openInBrowser(context, rel.htmlUrl)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BoxColors.HairlineBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.AccentIndigo)
                                ) {
                                    Text("在浏览器中打开", fontSize = 13.5.sp)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            TextButton(onClick = {
                                FeedbackEngine.tap()
                                AppUpdater.dismissForLater()
                            }) {
                                Text("关闭", fontSize = 12.5.sp, color = BoxColors.InkSecondary)
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
