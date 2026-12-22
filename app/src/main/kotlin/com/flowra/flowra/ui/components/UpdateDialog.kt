package com.flowra.flowra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.flowra.flowra.core.update.AppUpdateInfo
import com.flowra.flowra.core.update.AppUpdateState
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import java.io.File
import java.util.Locale

@Composable
fun AppUpdateDialog(
    state: AppUpdateState,
    currentVersion: String,
    onUpdateNow: (AppUpdateInfo) -> Unit,
    onInstallApk: (AppUpdateInfo, File) -> Unit,
    onOpenBrowser: (String) -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is AppUpdateState.Idle) return

    val ax = LocalAstryxTheme.current
    val accentTone = ax.tone(AstryxTone.ACCENT)
    val successTone = ax.tone(AstryxTone.SUCCESS)
    val warningTone = ax.tone(AstryxTone.WARNING)
    val errorTone = ax.tone(AstryxTone.ERROR)

    Dialog(
        onDismissRequest = {
            if (state !is AppUpdateState.Downloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AstryxCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            elevation = AstryxElevation.HIGH,
            cornerRadius = AstryxRadius.sheet,
            customBorderColor = if (ax.isDark) Color.White.copy(alpha = 0.14f) else accentTone.border,
            contentPadding = PaddingValues(24.dp),
        ) {
            when (state) {
                is AppUpdateState.Checking -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(
                            color = ax.accent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Checking for updates…",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Current version: v$currentVersion",
                            fontSize = 13.sp,
                            color = ax.textSecondary,
                        )
                    }
                }

                is AppUpdateState.UpToDate -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(successTone.muted, RoundedCornerShape(16.dp))
                                .border(1.dp, successTone.border, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = successTone.icon,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "You're up to date",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Flowraa v${state.currentVersion} is the latest available release.",
                            fontSize = 13.5.sp,
                            color = ax.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        AstryxButton(
                            label = "Done",
                            fillMaxWidth = true,
                            onClick = onDismiss,
                        )
                    }
                }

                is AppUpdateState.Available -> {
                    val info = state.info
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(accentTone.muted, RoundedCornerShape(14.dp))
                                    .border(1.dp, accentTone.border, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = accentTone.icon,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update Available",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ax.textPrimary,
                                )
                                Text(
                                    text = "v$currentVersion → v${info.version}",
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = ax.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        AstryxCard(
                            variant = AstryxCardVariant.MUTED,
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.apkFileName,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ax.textPrimary,
                                    )
                                    if (info.publishedDate.isNotEmpty()) {
                                        Text(
                                            text = "Published ${info.publishedDate}",
                                            fontSize = 11.5.sp,
                                            color = ax.textSecondary,
                                        )
                                    }
                                }
                                AstryxBadge(
                                    label = info.sizeMbLabel,
                                    tone = AstryxTone.ACCENT,
                                    isCompact = true,
                                )
                            }
                            if (info.sha256.length == 64) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = successTone.icon,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SHA-256 verified automatically after download",
                                        fontSize = 11.5.sp,
                                        color = ax.textSecondary,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        AstryxButton(
                            label = "Update Now",
                            icon = Icons.Rounded.Download,
                            fillMaxWidth = true,
                            size = AstryxButtonSize.LG,
                            onClick = { onUpdateNow(info) },
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(onClick = { onOpenBrowser(info.downloadUrl) }) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Browser")
                            }
                            TextButton(onClick = onDismiss) {
                                Text("Later")
                            }
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    val dlMb = String.format(Locale.US, "%.1f", state.downloadedBytes / (1024.0 * 1024.0))
                    val totalMb = if (state.totalBytes > 0L) {
                        String.format(Locale.US, "%.1f MB", state.totalBytes / (1024.0 * 1024.0))
                    } else {
                        state.info.sizeMbLabel
                    }
                    val pct = (state.progress * 100).toInt()
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Downloading v${state.info.version}…",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$dlMb MB / $totalMb",
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            color = ax.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AstryxProgressBar(
                            value = state.progress,
                            label = state.info.apkFileName,
                            valueLabel = "$pct%",
                            tone = AstryxTone.ACCENT,
                            height = 9.dp,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onCancelDownload) {
                                Text("Cancel")
                            }
                        }
                    }
                }

                is AppUpdateState.NeedsInstallPermission -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxBanner(
                            tone = AstryxTone.WARNING,
                            title = "Allow APK installs",
                            description = "Enable \"Allow from this source\" for Flowraa in Settings to install v${state.info.version} directly.",
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AstryxButton(
                            label = "Allow & Install",
                            icon = Icons.Rounded.InstallMobile,
                            fillMaxWidth = true,
                            customColor = warningTone.solid,
                            onClick = { onInstallApk(state.info, state.apkFile) },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Later")
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(successTone.muted, RoundedCornerShape(16.dp))
                                .border(1.dp, successTone.border, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                tint = successTone.icon,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Ready to install v${state.info.version}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your tasks, expenses, and settings stay intact during the update.",
                            fontSize = 13.sp,
                            color = ax.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        AstryxButton(
                            label = "Install APK",
                            icon = Icons.Rounded.InstallMobile,
                            fillMaxWidth = true,
                            onClick = { onInstallApk(state.info, state.apkFile) },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                    }
                }

                is AppUpdateState.Error -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = errorTone.icon,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = "Update Check Failed",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = ax.textPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.message,
                            fontSize = 13.5.sp,
                            color = ax.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        if (!state.fallbackUrl.isNullOrBlank()) {
                            AstryxButton(
                                label = "Download in Browser",
                                icon = Icons.Rounded.OpenInBrowser,
                                fillMaxWidth = true,
                                onClick = {
                                    onOpenBrowser(state.fallbackUrl)
                                    onDismiss()
                                },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Close")
                        }
                    }
                }

                AppUpdateState.Idle -> Unit
            }
        }
    }
}
