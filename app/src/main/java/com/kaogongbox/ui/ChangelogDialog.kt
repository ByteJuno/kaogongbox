package com.kaogongbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.ChangelogEntry
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.core.UpdateVersionComparator

@Composable
fun ChangelogDialog(
    onDismiss: () -> Unit,
    onRequestUpdate: () -> Unit
) {
    LaunchedEffect(Unit) {
        AppUpdater.refreshChangelog()
    }

    val entries = AppUpdater.changelogEntries
    val currentNorm = UpdateVersionComparator.normalize(AppUpdater.currentVersionName)
    val syncHint = AppUpdater.changelogSyncHint
    val subtitle = buildString {
        append("共 ${entries.size} 个版本 · 当前 v$currentNorm")
        if (!syncHint.isNullOrBlank()) {
            append(" · $syncHint")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .fillMaxHeight(0.82f),
            shape = RoundedCornerShape(24.dp),
            color = BoxColors.SurfaceWhite,
            border = BorderStroke(1.dp, BoxColors.HairlineBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "更新记录",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = BoxColors.InkSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        CloseCrossIcon()
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entries, key = { it.version }) { entry ->
                        val normEntry = UpdateVersionComparator.normalize(entry.version)
                        val isCurrent = normEntry == currentNorm
                        val isNewer = UpdateVersionComparator.isNewer(normEntry, currentNorm)
                        val canDirectUpdate = isNewer && AppUpdater.availableRelease?.version == normEntry
                        ChangelogEntryCard(
                            entry = entry,
                            isCurrent = isCurrent,
                            isNewer = isNewer,
                            showDirectUpdateButton = canDirectUpdate,
                            onDirectUpdate = {
                                FeedbackEngine.tap()
                                onRequestUpdate()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        FeedbackEngine.tap()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoxColors.InkPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ChangelogEntryCard(
    entry: ChangelogEntry,
    isCurrent: Boolean,
    isNewer: Boolean,
    showDirectUpdateButton: Boolean,
    onDirectUpdate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) BoxColors.AccentIndigoSoft.copy(alpha = 0.45f) else BoxColors.CreamBg,
        border = BorderStroke(1.dp, if (isCurrent) BoxColors.FractionBorder else BoxColors.HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isCurrent) BoxColors.AccentIndigo else BoxColors.SoftSurface
                    ) {
                        Text(
                            text = "v${entry.version}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Color.White else BoxColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (isCurrent) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = BoxColors.SuccessBg
                        ) {
                            Text(
                                text = "当前版本",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.SuccessText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    } else if (isNewer) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = BoxColors.HintBg
                        ) {
                            Text(
                                text = "有新版本",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BoxColors.HintText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (entry.date.isNotBlank()) {
                    Text(
                        text = entry.date,
                        fontSize = 11.5.sp,
                        color = BoxColors.InkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = entry.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = BoxColors.InkPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                entry.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BoxColors.AccentIndigo,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = item,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = BoxColors.InkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (showDirectUpdateButton) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDirectUpdate,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BoxColors.AccentIndigo),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxColors.AccentIndigo),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "去更新 v${entry.version} →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
