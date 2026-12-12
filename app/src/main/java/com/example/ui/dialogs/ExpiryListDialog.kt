package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.StorageItem
import com.example.data.repository.daysUntilExpiryMillis
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.TrendWash
import com.example.ui.theme.DarkCardElevated
import com.example.util.AppLanguage
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Locale

/** 到期清單來源：購物清單商品／存放商品。 */
enum class ExpirySource { LIST, STORAGE }

/** 到期清單一列：已過期（daysLeft < 0）或即將到期（0..3 日）。 */
data class ExpiryListEntry(
    val name: String,
    val expiryMillis: Long,
    val daysLeft: Int,
    val source: ExpirySource,
    val shoppingItem: ShoppingItem? = null,
    val storageItem: StorageItem? = null
)

/**
 * v54.20 到期清單：由主頁「就快到期」橫幅撳入。
 * 分「已過期」同「即將到期」兩組；撳一行會開返嗰件商品嘅編輯對話框。
 */
@Composable
fun ExpiryListDialog(
    entries: List<ExpiryListEntry>,
    lang: AppLanguage,
    onEditShoppingItem: (ShoppingItem) -> Unit,
    onEditStorageItem: (StorageItem) -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    val dateFormat = remember { SimpleDateFormat("MM/dd", Locale.getDefault()) }
    val expired = remember(entries) { entries.filter { it.daysLeft < 0 }.sortedBy { it.daysLeft } }
    val soon = remember(entries) { entries.filter { it.daysLeft >= 0 }.sortedBy { it.daysLeft } }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // v54.54：標題前加 icon（時鐘＋橙色圓底，同第 3 頁「到期清單」工具格一致）
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AmberSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Clock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = Strings.expiryListTitle(lang),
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

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (entries.isEmpty()) {
                    Text(
                        text = if (lang == AppLanguage.EN) "Nothing expiring soon."
                        else "暫時冇就快到期嘅商品。",
                        fontSize = 14.sp,
                        color = WarmSandSubtext
                    )
                }

                if (expired.isNotEmpty()) {
                    ExpirySection(
                        title = Strings.expiryExpiredSection(lang),
                        entries = expired,
                        dateFormat = dateFormat,
                        lang = lang,
                        onEditShoppingItem = onEditShoppingItem,
                        onEditStorageItem = onEditStorageItem
                    )
                }
                if (soon.isNotEmpty()) {
                    ExpirySection(
                        title = Strings.expirySoonSection(lang),
                        entries = soon,
                        dateFormat = dateFormat,
                        lang = lang,
                        onEditShoppingItem = onEditShoppingItem,
                        onEditStorageItem = onEditStorageItem
                    )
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
private fun ExpirySection(
    title: String,
    entries: List<ExpiryListEntry>,
    dateFormat: SimpleDateFormat,
    lang: AppLanguage,
    onEditShoppingItem: (ShoppingItem) -> Unit,
    onEditStorageItem: (StorageItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = WarmIvoryText
        )
        entries.forEach { entry ->
            val isExpired = entry.daysLeft < 0
            val statusColor = if (isExpired) CrimsonSolid else AmberSolid
            val daysLabel = when {
                entry.daysLeft < 0 -> Strings.expiryOverdueLabel(-entry.daysLeft, lang)
                entry.daysLeft == 0 -> Strings.expiryTodayLabel(lang)
                else -> Strings.expiryDaysLeftLabel(entry.daysLeft, lang)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkCardElevated, RoundedCornerShape(12.dp))
                    .clickable {
                        entry.shoppingItem?.let { onEditShoppingItem(it) }
                        entry.storageItem?.let { onEditStorageItem(it) }
                    }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = daysLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dateFormat.format(java.util.Date(entry.expiryMillis)),
                            fontSize = 12.sp,
                            color = WarmSandSubtext
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (entry.source == ExpirySource.LIST) Strings.expirySourceList(lang)
                    else Strings.expirySourceStorage(lang),
                    fontSize = 11.sp,
                    color = WarmSandSubtext,
                    modifier = Modifier
                        .background(TrendWash, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
                Text(
                    text = "›",
                    fontSize = 18.sp,
                    color = WarmSandSubtext,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

/** 存放商品行用嘅到期標籤：例如「剩 3 天 (12/25)」／「已過期 (12/20)」。 */
fun formatStorageExpiryLabel(expiryMillis: Long, lang: AppLanguage): String {
    val days = daysUntilExpiryMillis(expiryMillis)
    val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
    val dateText = dateFormat.format(java.util.Date(expiryMillis))
    return when {
        days < 0 -> "${Strings.expiryOverdueLabel(-days, lang)} ($dateText)"
        days == 0 -> "${Strings.expiryTodayLabel(lang)} ($dateText)"
        days <= 3 -> "${Strings.expiryDaysLeftLabel(days, lang)} ($dateText)"
        else -> "($dateText)"
    }
}

/** 存放商品行用嘅到期顏色：過期紅／3 日內橙／其餘灰。 */
fun storageExpiryColor(expiryMillis: Long): Color {
    return when (daysUntilExpiryMillis(expiryMillis)) {
        in Int.MIN_VALUE..-1 -> CrimsonSolid
        in 0..3 -> AmberSolid
        else -> WarmSandSubtext
    }
}
