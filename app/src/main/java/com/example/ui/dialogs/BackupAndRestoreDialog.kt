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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.AlmondBeigeLight
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.StampMatcha
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.techoCardStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndRestoreDialog(
    userEmail: String?,
    isWeeklyBackupEnabled: Boolean,
    lastBackupInfo: LastBackupInfo?,
    lastLocalBackupInfo: LastBackupInfo?,
    isBackingUp: Boolean,
    onToggleWeeklyBackup: (Boolean) -> Unit,
    onQuickLocalBackupClick: () -> Unit,
    onQuickLocalRestoreClick: () -> Unit,
    onExportFileClick: () -> Unit,
    onImportFileClick: () -> Unit,
    onShareBackupClick: () -> Unit,
    onDriveManualBackupClick: () -> Unit,
    onDriveRestoreClick: () -> Unit,
    onGoogleSignInClick: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLocalRestoreConfirm by remember { mutableStateOf(false) }
    var showDriveRestoreConfirm by remember { mutableStateOf(false) }

    StandardNavDialog(
        onDismissRequest = {
            if (!isBackingUp) onDismiss()
        },
        containerColor = StationeryCard,
        surfaceModifier = Modifier.testTag("backup_restore_dialog")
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
                    .clip(CircleShape)
                    .background(EmeraldSolid),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Cloud,
                    contentDescription = "備份與還原",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "資料備份與還原",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (selectedTab == 0) "手機本機離線儲存 • 支援檔案存取" else (userEmail ?: "Google Drive 雲端"),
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
                SecondaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = AlmondBeigeLight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, WashiRuleLine, RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = LucideIcons.Smartphone,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("手機本機儲存", fontSize = 16.sp, fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal)
                            }
                        },
                        modifier = Modifier.testTag("tab_local_backup")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = LucideIcons.Cloud,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Google 雲端", fontSize = 16.sp, fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal)
                            }
                        },
                        modifier = Modifier.testTag("tab_drive_backup")
                    )
                }

                if (selectedTab == 0) {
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "上次本機備份狀態",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (lastLocalBackupInfo != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("備份時間：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(lastLocalBackupInfo.formattedTime, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("儲存位置：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = LucideIcons.CheckCircle,
                                            contentDescription = null,
                                            tint = StampMatcha,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "手機本機安全儲存",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StampMatcha,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("資料量：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${lastLocalBackupInfo.listCount} 個清單 / ${lastLocalBackupInfo.itemCount} 個商品", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            } else {
                                Text(
                                    text = "尚未在手機建立本機備份，建議立即點擊下方「一鍵備份到手機」！",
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
                            onClick = onQuickLocalBackupClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralCTA,
                                contentColor = OnCoralCTA
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_local_backup_button"),
                            enabled = !isBackingUp,
                            shape = RoundedCornerShape(50)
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
                                Icon(LucideIcons.Zap, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("一鍵立即備份到手機", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { showLocalRestoreConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlueSolid,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_local_restore_button"),
                            enabled = !isBackingUp,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("一鍵從本機快速還原", fontWeight = FontWeight.SemiBold)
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
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "手機檔案存取與轉移",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "可將備份匯出至手機「下載/文件」資料夾，或從其他手機傳來的備份檔直接還原：",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportFileClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSolid,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_file_button"),
                                    enabled = !isBackingUp,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(LucideIcons.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("匯出到手機", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Button(
                                    onClick = onImportFileClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PlumSolid,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_file_button"),
                                    enabled = !isBackingUp,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(LucideIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("選取檔案還原", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Button(
                                onClick = onShareBackupClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurntTerracotta,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("share_backup_button"),
                                enabled = !isBackingUp,
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(LucideIcons.Share2, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("分享備份檔 (傳送至 LINE / 通訊軟體)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .techoCardStyle(
                                cornerRadius = 16.dp,
                                elevation = 4.dp,
                                containerColor = DarkCardElevated,
                                borderColor = if (userEmail != null) EmeraldSolid else DarkWarmBorder
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (userEmail != null) LucideIcons.CloudCheck else LucideIcons.Cloud,
                                    contentDescription = null,
                                    tint = if (userEmail != null) EmeraldSolid else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (userEmail != null) "已連結 Google 帳號" else "尚未登入 Google 帳號",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = userEmail ?: "備份至 Google Drive 需先登入並授權您的 Google 雲端硬碟",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (userEmail == null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onGoogleSignInClick,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoralCTA,
                                        contentColor = OnCoralCTA
                                    )
                                ) {
                                    Icon(LucideIcons.UserCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("登入 Google 帳號以啟用雲端備份", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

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
                                Text("每星期自動雲端備份", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "每 7 天自動於背景將清單與品項同步至 Google Drive",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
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
                                    text = "上次 Google Drive 雲端備份",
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
                                    text = "尚未進行過雲端備份，您可以隨時點擊下方手動備份。",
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
                            onClick = onDriveManualBackupClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralCTA,
                                contentColor = OnCoralCTA
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_backup_button"),
                            enabled = !isBackingUp,
                            shape = RoundedCornerShape(50)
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
                            onClick = { showDriveRestoreConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlueSolid,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_backup_button"),
                            enabled = !isBackingUp,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("從 Google Drive 雲端還原", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

        HorizontalDivider(color = WashiRuleLine)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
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
                    .testTag("backup_dialog_close_btn")
            ) {
                Text("關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showLocalRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showLocalRestoreConfirm = false },
            containerColor = StationeryCard,
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "確認執行本機還原？", fontWeight = FontWeight.Bold) },
            text = { Text("這將會讀取手機本機儲存的備份資料，並將所有清單與購物項目回復至您的帳號中。") },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showLocalRestoreConfirm = false },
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
                        showLocalRestoreConfirm = false
                        onQuickLocalRestoreClick()
                    },
                    shape = RoundedCornerShape(50),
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

    if (showDriveRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showDriveRestoreConfirm = false },
            containerColor = StationeryCard,
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "確認執行雲端還原？", fontWeight = FontWeight.Bold) },
            text = { Text("這將會從 Google Drive 雲端硬碟下載最新的備份檔案，並回復所有清單與購物項目。") },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showDriveRestoreConfirm = false },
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
                        showDriveRestoreConfirm = false
                        onDriveRestoreClick()
                    },
                    shape = RoundedCornerShape(50),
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
