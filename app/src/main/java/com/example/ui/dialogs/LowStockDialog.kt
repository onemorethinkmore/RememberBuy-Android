package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StorageItem
import com.example.data.repository.LowStockSettings
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.techoCardStyle
import com.example.ui.theme.LowStockWash
import com.example.util.AppLanguage
import com.example.util.Strings

// 低水位橫幅／行嘅淺藍（跟批准 demo）
private val LowStockBlue = Color(0xFF1F8FEB)

/**
 * v54.22 主頁低水位橫幅：淺藍色幼橫幅，喺價格追蹤卡（同到期橫幅）
 * 下面；只有存貨跌到提醒水平先出現，撳入開低水位清單。
 */
@Composable
fun LowStockBanner(
    lowItems: List<StorageItem>,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (lowItems.isEmpty()) return
    val samples = lowItems.take(3).joinToString(" · ") { item ->
        Strings.lowStockSample(item.name, item.quantity, item.unit, lang)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 16.dp,
                elevation = 5.dp,
                containerColor = LowStockWash,
                borderColor = LowStockBlue,
                borderWidth = 1.3.dp
            )
            .clickable { onClick() }
            .testTag("low_stock_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(LowStockBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Package,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Strings.lowStockBannerHeadline(lowItems.size, lang),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = LowStockBlue
                )
                Text(
                    text = samples,
                    fontSize = 12.5.sp,
                    color = WarmSandSubtext,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "›",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = LowStockBlue
            )
        }
    }
}

/**
 * v54.22 存貨低水位清單：全部存貨（低水位排先兼淺藍highlight），
 * 每件可以改提醒水平（stepper，預設 1），低水位嗰啲有「加入清單」掣；
 * 頂部有「自動加入購物清單」開關。
 */
@Composable
fun LowStockDialog(
    storageItems: List<StorageItem>,
    settings: LowStockSettings,
    lang: AppLanguage,
    onThresholdChange: (itemId: String, threshold: Int) -> Unit,
    onAutoAddChange: (enabled: Boolean) -> Unit,
    onAddToList: (StorageItem) -> Boolean,
    onDismiss: () -> Unit
) {
    var addedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val sortedItems = remember(storageItems, settings.thresholds) {
        storageItems.sortedWith(
            compareBy<StorageItem> { it.quantity > settings.thresholdFor(it.id) }
                .thenBy { it.quantity }
                .thenBy { it.name }
        )
    }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = LucideIcons.Package,
                    contentDescription = null,
                    tint = LowStockBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.lowStockTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                // v54.54：X 跟返 v54.48/v54.49 樣式（圓灰底 X）
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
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

            // 自動加入開關
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LowStockWash)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.lowStockAutoAdd(lang),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvoryText
                    )
                    Text(
                        text = Strings.lowStockAutoAddHint(lang),
                        fontSize = 12.sp,
                        color = WarmSandSubtext
                    )
                }
                Switch(
                    checked = settings.autoAddEnabled,
                    onCheckedChange = onAutoAddChange
                )
            }

            if (sortedItems.isEmpty()) {
                Text(
                    text = Strings.lowStockEmpty(lang),
                    fontSize = 14.sp,
                    color = WarmSandSubtext,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 4.dp)
                ) {
                    items(sortedItems, key = { it.id }) { item ->
                        val threshold = settings.thresholdFor(item.id)
                        val isLow = item.quantity <= threshold
                        LowStockRow(
                            item = item,
                            threshold = threshold,
                            isLow = isLow,
                            added = item.id in addedIds,
                            lang = lang,
                            onThresholdChange = { newValue ->
                                onThresholdChange(item.id, newValue.coerceIn(0, 99))
                            },
                            onAdd = {
                                if (onAddToList(item)) {
                                    addedIds = addedIds + item.id
                                }
                            }
                        )
                    }
                }
            }

            // v54.54：右下「關閉」掣（分隔線＋右下圓角深灰底白字，同其他頁一致）
            HorizontalDivider(color = DarkWarmBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = Strings.close(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LowStockRow(
    item: StorageItem,
    threshold: Int,
    isLow: Boolean,
    added: Boolean,
    lang: AppLanguage,
    onThresholdChange: (Int) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isLow) LowStockWash else DarkCardSurface)
            .border(1.dp, if (isLow) LowStockBlue else DarkWarmBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = Strings.lowStockRemaining(item.quantity, item.unit, lang),
                fontSize = 12.5.sp,
                fontWeight = if (isLow) FontWeight.Bold else FontWeight.Normal,
                color = if (isLow) LowStockBlue else WarmSandSubtext
            )
            Spacer(modifier = Modifier.height(6.dp))
            // 提醒水平 stepper
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Strings.lowStockThresholdLabel(lang),
                    fontSize = 12.sp,
                    color = WarmSandSubtext
                )
                Spacer(modifier = Modifier.width(8.dp))
                StepperButton(
                    icon = LucideIcons.Minus,
                    enabled = threshold > 0,
                    onClick = { onThresholdChange(threshold - 1) }
                )
                Text(
                    text = threshold.toString(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(36.dp)
                )
                StepperButton(
                    icon = LucideIcons.Plus,
                    enabled = threshold < 99,
                    onClick = { onThresholdChange(threshold + 1) }
                )
            }
        }
        if (isLow) {
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAdd,
                enabled = !added,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSolid,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldSolid.copy(alpha = 0.35f),
                    disabledContentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (added) LucideIcons.Check else LucideIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = Strings.lowStockAddToList(lang),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) OceanBlueSolid else DarkWarmBorder)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}
