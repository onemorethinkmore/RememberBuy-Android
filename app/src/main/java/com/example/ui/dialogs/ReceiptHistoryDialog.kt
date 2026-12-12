package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.ScannedReceipt
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.LucideIcons
import com.example.util.AppLanguage
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v54.19 「收據掃描入單」：本地收據記錄（由 ⋮ 選單入）。
 * 撳一張收據會重開結果頁（可再輸出 PDF／分享）；刪除會一併刪埋相片。
 */
@Composable
fun ReceiptHistoryDialog(
    receipts: List<ScannedReceipt>,
    lang: AppLanguage,
    onOpenReceipt: (ScannedReceipt) -> Unit,
    onDeleteReceipt: (ScannedReceipt) -> Unit,
    onDismissRequest: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<ScannedReceipt?>(null) }

    StandardNavDialog(
        onDismissRequest = onDismissRequest,
        containerColor = DarkCardSurface,
        surfaceModifier = Modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // v54.52：標題 icon 用返「我的」頁入口同款（紫色 PlumSolid 圓底）
                // v54.54：icon 圖案轉收據形狀（鋸齒邊＋幾行字），同「我的」頁入口一致，紫色圓底不變
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PlumSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Receipt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = Strings.receiptHistoryTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
            }
            IconButton(
                onClick = onDismissRequest,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CloseCancelButtonBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = Strings.close(lang),
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = DarkWarmBorder)

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (receipts.isEmpty()) {
                Text(
                    text = Strings.receiptNoRecords(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
            } else {
                receipts.forEach { receipt ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable { onOpenReceipt(receipt) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CoralCTA.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Receipt,
                                contentDescription = null,
                                tint = CoralCTA,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = receipt.storeName.ifBlank { Strings.receiptUnknownStore(lang) },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                            val dateLabel = when {
                                receipt.dateText.isNotBlank() -> receipt.dateText
                                else -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                                    .format(Date(receipt.createdAtMillis))
                            }
                            Text(
                                text = "$dateLabel · ${receipt.lines.size} ${Strings.receiptItemsCount(lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = receipt.displayTotal()?.let {
                                    "$${String.format(Locale.US, "%.2f", it)}"
                                } ?: "—",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                        }
                        IconButton(
                            onClick = { pendingDelete = receipt },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Trash2,
                                contentDescription = Strings.delete(lang),
                                tint = WarmSandSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = DarkWarmBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDismissRequest,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        }
    }

    pendingDelete?.let { receipt ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = DarkCardSurface,
            title = {
                Text(
                    text = Strings.receiptDeleteTitle(lang),
                    color = WarmIvoryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = Strings.receiptDeleteMessage(receipt.storeName, lang),
                    color = WarmSandSubtext
                )
            },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(Strings.close(lang), color = WarmIvoryText)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteReceipt(receipt)
                        pendingDelete = null
                    }
                ) {
                    Text(Strings.delete(lang), color = CoralCTA, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
