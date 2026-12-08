package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.backup.LastBackupInfo
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.StampMatcha
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.techoCardStyle

@Composable
fun GoogleDriveBackupDialog(
    userEmail: String?,
    isWeeklyBackupEnabled: Boolean,
    lastBackupInfo: LastBackupInfo?,
    isBackingUp: Boolean,
    onToggleWeeklyBackup: (Boolean) -> Unit,
    onManualBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDismiss: () -> Unit
) {
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    StandardNavDialog(
        onDismissRequest = {
            if (!isBackingUp) onDismiss()
        },
        containerColor = StationeryCard
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BurntTerracotta),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Cloud,
                    contentDescription = "Google Drive 備份",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Google Drive 雲端備份",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = userEmail ?: "Google 帳號",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { if (!isBackingUp) onDismiss() },
                enabled = !isBackingUp,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CloseCancelButtonBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = "關閉",
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = WashiRuleLine)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .techoCardStyle(
                            cornerRadius = 16.dp,
                            elevation = 4.dp,
                            containerColor = DarkCardElevated,
                            borderColor = if (isWeeklyBackupEnabled) CoralCTA else DarkWarmBorder
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = LucideIcons.Clock,
                            contentDescription = null,
                            tint = if (isWeeklyBackupEnabled) CoralCTA else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("每星期自動備份", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "每 7 天自動於背景將清單與品項同步至 Google Drive",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isWeeklyBackupEnabled,
                            onCheckedChange = { onToggleWeeklyBackup(it) },
                            enabled = !isBackingUp,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnCoralCTA,
                                checkedTrackColor = CoralCTA
                            ),
                            modifier = Modifier.testTag("weekly_backup_switch")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .techoCardStyle(
                            cornerRadius = 16.dp,
                            elevation = 4.dp,
                            containerColor = DarkCardElevated,
                            borderColor = DarkWarmBorder
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = LucideIcons.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "上次備份紀錄",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (lastBackupInfo != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("備份時間：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(lastBackupInfo.formattedTime, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("備份狀態：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(LucideIcons.CloudCheck, contentDescription = null, tint = StampMatcha, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lastBackupInfo.status, style = MaterialTheme.typography.bodySmall, color = StampMatcha, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("資料量：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${lastBackupInfo.listCount} 個清單 / ${lastBackupInfo.itemCount} 個商品", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        } else {
                            Text(
                                text = "尚未進行過備份，您可以隨時點擊下方手動備份。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onManualBackupClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralCTA,
                            contentColor = OnCoralCTA
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_backup_button"),
                        enabled = !isBackingUp,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isBackingUp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = OnCoralCTA,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在處理中...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(LucideIcons.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("立即備份到 Google Drive", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = { showRestoreConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBlueSolid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_backup_button"),
                        enabled = !isBackingUp,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("從 Google Drive 還原數據", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

        HorizontalDivider(color = WashiRuleLine)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismiss,
                enabled = !isBackingUp,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton,
                    disabledContainerColor = CloseCancelButtonBg.copy(alpha = 0.5f),
                    disabledContentColor = OnCloseCancelButton.copy(alpha = 0.7f)
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_backup_dialog_button")
            ) {
                Text("關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            containerColor = StationeryCard,
            shape = RoundedCornerShape(24.dp),
            title = { Text("確認從 Google Drive 還原？", fontWeight = FontWeight.Bold) },
            text = { Text("還原將會下載 Google Drive 上的備份檔案，並復原所有記住買清單與購物項目。現有資料不會被清空，相同編號的項目將會被更新。") },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showRestoreConfirmDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    )
                ) {
                    Text("關閉", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreClick()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralCTA,
                        contentColor = OnCoralCTA
                    )
                ) {
                    Text("確定還原", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
