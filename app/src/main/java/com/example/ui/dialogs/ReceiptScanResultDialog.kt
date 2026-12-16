package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ScannedReceipt
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.AmberWash
import com.example.ui.theme.AmberWashText
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.19 「收據掃描入單」結果 bottom sheet（跟 demo v3 一樣）。
 *
 * 每行都可以改名、數量、價錢或者刪除；睇唔清楚嘅行會標「待覆核」，
 * 唔會靜靜丟棄。合計只計已打勾嘅行。價錢一律記錄為實付價錢。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScanResultDialog(
    receipt: ScannedReceipt,
    lang: AppLanguage,
    onSaveToPhone: (ScannedReceipt) -> Unit,
    onBackupToDrive: (ScannedReceipt) -> Unit,
    onExportPdf: (ScannedReceipt) -> Unit,
    onShare: (ScannedReceipt) -> Unit,
    onAddToList: (ScannedReceipt) -> Unit,
    // v54.66：「加入收據紀錄」— 只將收據存入收據紀錄／開支記錄計開支，
    // 唔將商品加入購物清單。記錄以收據 id 為準，之後再撳「全部加入清單」
    // 都係覆寫同一筆，唔會重複計數。
    onSaveToRecords: (ScannedReceipt) -> Unit = {},
    // v54.58：開咗「同時加入存貨」開關嗰陣，撳「全部加入清單」／
    // 「儲存到手機」會另外叫呢度，將已打勾嘅行加入家居存貨。
    onAddToStorage: (ScannedReceipt) -> Unit = {},
    onDismissRequest: () -> Unit
) {
    var alsoAddToStorage by remember(receipt.id) { mutableStateOf(false) }
    val editableLines = remember(receipt.id) {
        mutableStateListOf<EditableReceiptLine>().apply {
            addAll(receipt.lines.map { EditableReceiptLine.from(it) })
        }
    }

    fun currentReceipt(checkedOnly: Boolean = false): ScannedReceipt {
        val lines = editableLines
            .filter { !checkedOnly || it.checked }
            .map { it.toLine() }
            .filter { it.name.isNotBlank() }
        return receipt.copy(lines = lines)
    }

    val checkedTotal = editableLines.filter { it.checked }.sumOf { line ->
        val unit = line.priceText.toDoubleOrNull()
        val qty = line.qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val total = line.totalText.toDoubleOrNull()
        total ?: (unit?.let { it * qty } ?: 0.0)
    }
    val hasPricedChecked = editableLines.any { it.checked && (it.priceText.toDoubleOrNull() != null || it.totalText.toDoubleOrNull() != null) }

    // v54.55：改用 ModalBottomSheet，唔再用 Dialog 自製 bottom sheet。
    // 根因：之前 Dialog（decorFitsSystemWindows=false）入面 Box 貼底對齊，
    // 喺 Wong 部機（ColorOS）對話框視窗底邊去咗屏幕底邊下面，而 dialog 入面
    // navigationBarsPadding 又預留唔到足夠安全距離，v54.48 固定咗嘅底部掣列
    // 成行俾人推出屏幕一半（截圖：掣切一半、手勢條壓住掣）。
    // ModalBottomSheet 由系統正確錨定喺導覽列上面，連手勢區安全距離一齊處理，
    // 底部掣完整顯示喺手勢條上面；高度上限 640dp 不變，內容照舊自己捲。
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = DarkCardSurface
    ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 14.dp)
                    ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = Strings.receiptScanResultTitle(receipt.storeName, lang),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = WarmIvoryText,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissRequest,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.X,
                                contentDescription = Strings.close(lang),
                                tint = WarmSandSubtext,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Strings.receiptReviewHint(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandSubtext
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (editableLines.isEmpty()) {
                        Text(
                            text = Strings.receiptNoLines(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandSubtext
                        )
                    } else {
                        editableLines.forEachIndexed { index, line ->
                            ReceiptLineEditorRow(
                                line = line,
                                lang = lang,
                                onCheckedChange = { editableLines[index] = line.copy(checked = it) },
                                onNameChange = { editableLines[index] = line.copy(name = it) },
                                onQtyChange = { editableLines[index] = line.copy(qtyText = it.filter { c -> c.isDigit() }.take(4)) },
                                onPriceChange = { editableLines[index] = line.copy(priceText = it.filter { c -> c.isDigit() || c == '.' }.take(10)) },
                                onDelete = { editableLines.removeAt(index) }
                            )
                            if (index < editableLines.lastIndex) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = Strings.receiptTotalLabel(lang),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmIvoryText
                        )
                        Text(
                            text = if (hasPricedChecked) {
                                "$${String.format(java.util.Locale.US, "%.2f", checkedTotal)}"
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = CoralCTA
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    // 四個動作掣：儲存到手機 / 雲端備份 / 輸出 PDF / 分享
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReceiptActionButton(
                            icon = LucideIcons.Download,
                            label = Strings.receiptSaveToPhone(lang),
                            onClick = {
                                if (alsoAddToStorage) {
                                    onAddToStorage(currentReceipt(checkedOnly = true))
                                }
                                onSaveToPhone(currentReceipt())
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ReceiptActionButton(
                            icon = LucideIcons.CloudUpload,
                            label = Strings.receiptCloudBackup(lang),
                            onClick = { onBackupToDrive(currentReceipt()) },
                            modifier = Modifier.weight(1f)
                        )
                        ReceiptActionButton(
                            icon = LucideIcons.FileText,
                            label = Strings.receiptExportPdf(lang),
                            onClick = { onExportPdf(currentReceipt()) },
                            modifier = Modifier.weight(1f)
                        )
                        ReceiptActionButton(
                            icon = LucideIcons.Share2,
                            label = Strings.receiptShare(lang),
                            onClick = { onShare(currentReceipt()) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CoralCTA.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = Strings.receiptPaidPriceNote(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralCTA
                        )
                    }

                    // v54.58：同時加入存貨開關（到期日係按分類估計，寫明俾用家知）
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkCardElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.receiptAlsoAddToStorage(lang),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WarmIvoryText
                            )
                            Text(
                                text = Strings.receiptAlsoAddToStorageHint(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext
                            )
                        }
                        Switch(
                            checked = alsoAddToStorage,
                            onCheckedChange = { alsoAddToStorage = it },
                            modifier = Modifier.testTag("receipt_also_storage_switch")
                        )
                    }
                    }
                    // 固定底部掣（唔捲動）。
                    // v54.66（Wong 要求）：第一行「全部加入清單」隔籬加「加入收據紀錄」，
                    // 「關閉」移去下一行最右邊。手勢區安全距離由 ModalBottomSheet 處理。
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, top = 4.dp, end = 18.dp, bottom = 18.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (alsoAddToStorage) {
                                        onAddToStorage(currentReceipt(checkedOnly = true))
                                    }
                                    onAddToList(currentReceipt(checkedOnly = true))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralCTA),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).testTag("receipt_add_all_btn")
                            ) {
                                Text(
                                    text = Strings.receiptAddAllToList(lang),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            // v54.66：加入收據紀錄（唔加清單，只計開支）。
                            // 「同時加入存貨」開關開咗就一齊入存貨（同其他儲存掣一致，
                            // 同一張收據只入一次存貨嘅去重不變）。
                            Button(
                                onClick = {
                                    if (alsoAddToStorage) {
                                        onAddToStorage(currentReceipt(checkedOnly = true))
                                    }
                                    onSaveToRecords(currentReceipt())
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldSolid
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).testTag("receipt_add_records_btn")
                            ) {
                                Text(
                                    text = Strings.receiptAddToRecords(lang),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // v54.56：「關閉」掣深灰底白字（CloseCancelButtonBg），同其他頁一致
                            Button(
                                onClick = onDismissRequest,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CloseCancelButtonBg
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("receipt_result_close_btn")
                            ) {
                                Text(
                                    text = Strings.close(lang),
                                    color = OnCloseCancelButton,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
    }
}

private data class EditableReceiptLine(
    val checked: Boolean = true,
    val name: String = "",
    val qtyText: String = "1",
    val priceText: String = "",
    val totalText: String = "",
    val needsReview: Boolean = false
) {
    fun toLine(): ReceiptLineItem {
        val qty = qtyText.toIntOrNull()?.coerceIn(1, 9999) ?: 1
        val unit = priceText.toDoubleOrNull()
        val total = totalText.toDoubleOrNull() ?: unit?.let { it * qty }
        return ReceiptLineItem(
            name = name.trim(),
            quantity = qty,
            unitPrice = unit,
            lineTotal = total,
            rawText = name.trim(),
            needsReview = needsReview && unit == null && total == null
        )
    }

    companion object {
        fun from(line: ReceiptLineItem): EditableReceiptLine {
            return EditableReceiptLine(
                checked = true,
                name = line.name,
                qtyText = line.quantity.toString(),
                priceText = line.unitPrice?.let { trimMoney(it) } ?: "",
                totalText = line.lineTotal?.let { trimMoney(it) } ?: "",
                needsReview = line.needsReview
            )
        }

        private fun trimMoney(value: Double): String {
            return if (value == value.toLong().toDouble()) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", value)
            }
        }
    }
}

@Composable
private fun ReceiptActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, DarkWarmBorder),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = WarmIvoryText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = WarmIvoryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReceiptLineEditorRow(
    line: EditableReceiptLine,
    lang: AppLanguage,
    onCheckedChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = CoralCTA,
        unfocusedIndicatorColor = DarkWarmBorder
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (line.needsReview) AmberWash else Color.Transparent)
            .padding(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = line.checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = CoralCTA),
                modifier = Modifier.size(36.dp)
            )
            TextField(
                value = line.name,
                onValueChange = onNameChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = line.qtyText,
                onValueChange = onQtyChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = fieldColors,
                modifier = Modifier.width(52.dp)
            )
            TextField(
                value = line.priceText,
                onValueChange = onPriceChange,
                singleLine = true,
                placeholder = { Text("$", color = WarmSandSubtext) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = fieldColors,
                modifier = Modifier.width(76.dp)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.X,
                    contentDescription = Strings.delete(lang),
                    tint = WarmSandSubtext,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        if (line.needsReview) {
            Text(
                text = Strings.receiptNeedsReview(lang),
                style = MaterialTheme.typography.labelSmall,
                color = AmberWashText,
                modifier = Modifier.padding(start = 44.dp)
            )
        }
    }
}
