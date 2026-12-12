package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.Coupon
import com.example.data.repository.CouponReminders
import com.example.data.repository.CouponStore
import com.example.data.repository.LoyaltyCard
import com.example.notifications.CouponReminderScheduler
import com.example.util.BarcodeEncoder
import com.example.util.LoyaltyBarcodeFormat
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v54.51：優惠券獨立新視窗（由會員卡錢包分出嚟，原本係錢包入面嘅「優惠券」分頁）。
 * 內容同行為原封不動：手動加入優惠券、到期前 3 日＋當日提醒、已使用標示、本地儲存。
 * 會員卡錢包（LoyaltyWalletDialog）而家只係會員卡。
 */
@Composable
fun CouponWalletDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val couponStore = remember { CouponStore(context.applicationContext) }
    var coupons by remember { mutableStateOf(couponStore.load()) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var isNewCoupon by remember { mutableStateOf(false) }
    var deletingCoupon by remember { mutableStateOf<Coupon?>(null) }
    // v54.58：出示優惠券條碼／掃描優惠券條碼
    var showingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var showCodeScanner by remember { mutableStateOf(false) }

    fun persistCoupons(updated: List<Coupon>) {
        coupons = updated
        couponStore.save(updated)
        // 改完券即刻同步每日提醒排程（有有效券先排，冇就取消）
        val now = System.currentTimeMillis()
        CouponReminderScheduler.syncSchedule(
            context.applicationContext,
            updated.any { CouponReminders.isActive(it, now) }
        )
    }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 標題行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v54.54：標題 icon 加返紫色圓底＋白色 tag 圖案（同會員卡錢包標題 icon 一致）
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(WalletPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Tag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = Strings.couponTabCoupons(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                // v54.48：右邊 X 跟「掃描收據」頁一樣用圓灰底（34dp 圓，CloseCancelButtonBg）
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
                            contentDescription = null,
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val editCoupon = editingCoupon
            val showCoupon = showingCoupon
            when {
                showCoupon != null -> {
                    CouponShowSection(
                        coupon = showCoupon,
                        lang = lang,
                        onBack = { showingCoupon = null }
                    )
                }
                editCoupon != null -> {
                    CouponEditSection(
                        coupon = editCoupon,
                        isNew = isNewCoupon,
                        lang = lang,
                        onChange = { editingCoupon = it },
                        onSave = { saved ->
                            val updated = if (coupons.any { it.id == saved.id }) {
                                coupons.map { if (it.id == saved.id) saved else it }
                            } else {
                                coupons + saved
                            }
                            persistCoupons(updated)
                            editingCoupon = null
                        },
                        onDelete = if (isNewCoupon) null else ({ deletingCoupon = editCoupon }),
                        onScanCode = { showCodeScanner = true },
                        onBack = { editingCoupon = null }
                    )
                }
                else -> {
                    Text(
                        text = Strings.couponHint(lang),
                        fontSize = 13.sp,
                        color = WarmSandSubtext
                    )
                    if (coupons.isEmpty()) {
                        Text(
                            text = Strings.couponEmpty(lang),
                            fontSize = 14.sp,
                            color = WarmSandSubtext,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        val now = System.currentTimeMillis()
                        val sorted = coupons.sortedWith(
                            compareBy<Coupon> { it.used || CouponReminders.isExpired(it, now) }
                                .thenBy { it.expiryDateMillis }
                        )
                        sorted.forEach { coupon ->
                            CouponRow(
                                coupon = coupon,
                                lang = lang,
                                nowMillis = now,
                                onToggleUsed = {
                                    persistCoupons(
                                        coupons.map {
                                            if (it.id == coupon.id) it.copy(used = !it.used) else it
                                        }
                                    )
                                },
                                onEdit = {
                                    isNewCoupon = false
                                    editingCoupon = coupon
                                },
                                onShowCode = if (coupon.codeValue.isNotBlank()) {
                                    { showingCoupon = coupon }
                                } else null,
                                onDelete = { deletingCoupon = coupon }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            isNewCoupon = true
                            editingCoupon = Coupon()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WalletPurple,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coupon_add_btn")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.couponAdd(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    // 取消（最右）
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
            Spacer(modifier = Modifier.height(2.dp))
        }
    }

    // v54.58：掃描優惠券條碼／二維碼（原始掃描模式，同會員卡一樣）
    if (showCodeScanner) {
        BarcodeScannerDialog(
            lang = lang,
            onRawBarcodeScanned = { value, formatLabel ->
                showCodeScanner = false
                editingCoupon = (editingCoupon ?: Coupon()).copy(
                    codeValue = value,
                    codeFormat = if (formatLabel == "手動輸入") {
                        BarcodeEncoder.detectFormat(value).name
                    } else {
                        BarcodeEncoder.formatFromScanLabel(formatLabel).name
                    }
                )
            },
            onDismiss = { showCodeScanner = false }
        )
    }

    // v54.44 刪除優惠券確認
    deletingCoupon?.let { coupon ->
        AlertDialog(
            onDismissRequest = { deletingCoupon = null },
            title = { Text(Strings.walletDelete(lang)) },
            text = {
                Text(
                    Strings.couponDeleteConfirm(
                        lang,
                        listOf(coupon.store, coupon.title).filter { it.isNotBlank() }
                            .joinToString(" ").ifBlank { coupon.title }
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { deletingCoupon = null }) {
                    Text(Strings.close(lang))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    persistCoupons(coupons.filter { it.id != coupon.id })
                    deletingCoupon = null
                    if (editingCoupon?.id == coupon.id) editingCoupon = null
                }) {
                    Text(Strings.walletDelete(lang), color = Color(0xFFE31837))
                }
            }
        )
    }
}

/** v54.44：優惠券到期日顯示（例如 2026年12月20日）。 */
private fun formatCouponDate(millis: Long, lang: AppLanguage): String {
    if (millis <= 0L) return ""
    val pattern = if (lang == AppLanguage.EN) "MMM d, yyyy" else "yyyy年MM月dd日"
    val fmt = SimpleDateFormat(
        pattern,
        if (lang == AppLanguage.EN) Locale.ENGLISH else Locale.TRADITIONAL_CHINESE
    )
    return fmt.format(Date(millis))
}

/** v54.44：一張優惠券嘅行（已過期／已使用灰色顯示）。 */
@Composable
private fun CouponRow(
    coupon: Coupon,
    lang: AppLanguage,
    nowMillis: Long,
    onToggleUsed: () -> Unit,
    onEdit: () -> Unit,
    onShowCode: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val expired = CouponReminders.isExpired(coupon, nowMillis)
    val daysLeft = CouponReminders.daysUntilExpiry(coupon, nowMillis)
    val dimmed = expired || coupon.used
    val statusText = when {
        coupon.used -> Strings.couponUsed(lang)
        expired -> Strings.couponExpired(lang)
        daysLeft != null -> Strings.couponDueText(lang, daysLeft)
        else -> ""
    }
    val statusColor = when {
        coupon.used -> WarmSandSubtext
        expired -> Color(0xFFE31837)
        daysLeft == 0 -> Color(0xFFE85D88)
        daysLeft != null && daysLeft <= 3 -> Color(0xFFF08A17)
        else -> Color.White
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (dimmed) DarkCardElevated else WalletPurple)
            .border(
                1.dp,
                if (dimmed) DarkWarmBorder else WalletPurple,
                RoundedCornerShape(16.dp)
            )
            .clickable { onEdit() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("wallet_coupon_${coupon.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = coupon.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (dimmed) WarmSandSubtext else Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOfNotNull(
                coupon.store.takeIf { it.isNotBlank() },
                formatCouponDate(coupon.expiryDateMillis, lang).takeIf { it.isNotBlank() },
                if (coupon.codeValue.isNotBlank()) Strings.couponHasCode(lang) else null
            ).joinToString(" • ")
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    fontSize = 13.sp,
                    color = if (dimmed) WarmSandSubtext else Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (coupon.notes.isNotBlank()) {
                Text(
                    text = coupon.notes,
                    fontSize = 12.sp,
                    color = if (dimmed) WarmSandSubtext else Color.White.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (statusText.isNotBlank()) {
                Text(
                    text = statusText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
        }
        if (onShowCode != null) {
            IconButton(
                onClick = onShowCode,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("coupon_show_code_${coupon.id}")
            ) {
                Icon(
                    imageVector = LucideIcons.ScanBarcode,
                    contentDescription = Strings.couponShowCode(lang),
                    tint = if (dimmed) WarmSandSubtext else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        IconButton(
            onClick = onToggleUsed,
            modifier = Modifier
                .size(36.dp)
                .testTag("coupon_used_${coupon.id}")
        ) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = Strings.couponMarkUsed(lang),
                tint = if (coupon.used) Color(0xFF00A651) else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = LucideIcons.Pencil,
                contentDescription = null,
                tint = if (dimmed) WarmSandSubtext else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = LucideIcons.Trash2,
                contentDescription = null,
                tint = if (dimmed) WarmSandSubtext else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** v54.44：加入／編輯優惠券（商戶、名稱、到期日曆、備註）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CouponEditSection(
    coupon: Coupon,
    isNew: Boolean,
    lang: AppLanguage,
    onChange: (Coupon) -> Unit,
    onSave: (Coupon) -> Unit,
    onDelete: (() -> Unit)?,
    onScanCode: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    Text(
        text = if (isNew) Strings.couponAdd(lang) else Strings.couponEdit(lang),
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = WarmIvoryText
    )

    // 常用商戶快選（撳一下填商戶）
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("百佳", "惠康", "萬寧", "屈臣氏", "759阿信屋", "易賞錢", "yuu").forEach { storeName ->
            val selected = coupon.store == storeName
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) WalletPurple else DarkCardElevated)
                    .border(
                        1.dp,
                        if (selected) WalletPurple else DarkWarmBorder,
                        RoundedCornerShape(50)
                    )
                    .clickable { onChange(coupon.copy(store = storeName)) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = storeName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else WarmIvoryText,
                    maxLines = 1
                )
            }
        }
    }

    OutlinedTextField(
        value = coupon.store,
        onValueChange = { onChange(coupon.copy(store = it)) },
        label = { Text(Strings.couponStore(lang), fontSize = 13.sp) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coupon_store_input")
    )

    OutlinedTextField(
        value = coupon.title,
        onValueChange = { onChange(coupon.copy(title = it)) },
        label = { Text(Strings.couponTitleField(lang), fontSize = 13.sp) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coupon_title_input")
    )

    // 到期日（撳開日曆）
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkCardElevated)
            .border(1.dp, DarkWarmBorder, RoundedCornerShape(14.dp))
            .clickable { showDatePicker = true }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("coupon_expiry_input"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = LucideIcons.Calendar,
            contentDescription = null,
            tint = WalletPurple,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = formatCouponDate(coupon.expiryDateMillis, lang)
                .takeIf { it.isNotBlank() } ?: Strings.couponSelectExpiry(lang),
            fontSize = 15.sp,
            color = if (coupon.expiryDateMillis > 0L) WarmIvoryText else WarmSandSubtext,
            modifier = Modifier.weight(1f)
        )
        if (coupon.expiryDateMillis > 0L) {
            val daysLeft = CouponReminders.daysUntilExpiry(coupon)
            if (daysLeft != null) {
                Text(
                    text = if (daysLeft < 0) Strings.couponExpired(lang)
                    else Strings.couponDueText(lang, daysLeft),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (daysLeft < 0) Color(0xFFE31837) else Color(0xFFF08A17)
                )
            }
        }
    }

    // v54.58：優惠券條碼／二維碼（掃描或手打，可唔填）
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = coupon.codeValue,
            onValueChange = {
                onChange(coupon.copy(codeValue = it, codeFormat = ""))
            },
            label = { Text(Strings.couponCodeLabel(lang), fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("coupon_code_input")
        )
        Button(
            onClick = onScanCode,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = WalletPurple,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.testTag("coupon_scan_code_btn")
        ) {
            Icon(
                imageVector = LucideIcons.ScanBarcode,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = Strings.couponScanCode(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }

    OutlinedTextField(
        value = coupon.notes,
        onValueChange = { onChange(coupon.copy(notes = it)) },
        label = { Text(Strings.couponNotes(lang), fontSize = 13.sp) },
        shape = RoundedCornerShape(14.dp),
        maxLines = 3,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coupon_notes_input")
    )

    if (coupon.used) {
        Text(
            text = Strings.couponUsed(lang),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00A651)
        )
    }

    // 按鈕行：刪除（左）… 儲存、關閉（最右）
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onDelete != null) {
            Button(
                onClick = onDelete,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE31837),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = Strings.walletDelete(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = {
                when {
                    coupon.title.isBlank() -> Toast.makeText(
                        context, Strings.couponTitleRequired(lang), Toast.LENGTH_SHORT
                    ).show()
                    coupon.expiryDateMillis <= 0L -> Toast.makeText(
                        context, Strings.couponExpiryRequired(lang), Toast.LENGTH_SHORT
                    ).show()
                    else -> onSave(
                        coupon.copy(
                            store = coupon.store.trim(),
                            title = coupon.title.trim(),
                            notes = coupon.notes.trim(),
                            codeValue = coupon.codeValue.trim(),
                            // 手打碼冇掃描格式就按內容估（同會員卡一樣）
                            codeFormat = coupon.codeFormat.ifBlank {
                                if (coupon.codeValue.isBlank()) ""
                                else BarcodeEncoder.detectFormat(coupon.codeValue).name
                            }
                        )
                    )
                }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = WalletPurple,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
            modifier = Modifier.testTag("coupon_save_btn")
        ) {
            Text(
                text = Strings.walletSave(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Button(
            onClick = onBack,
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

    if (showDatePicker) {
        DarkCalendarDatePickerDialog(
            initialDate = if (coupon.expiryDateMillis > 0L) Date(coupon.expiryDateMillis) else Date(),
            titleText = Strings.couponSelectExpiry(lang),
            lang = lang,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                onChange(
                    coupon.copy(
                        expiryDateMillis = CouponReminders.startOfDayMillis(picked.time)
                    )
                )
                showDatePicker = false
            }
        )
    }
}

/**
 * v54.58：出示優惠券條碼／二維碼俾收銀掃（顯示期間螢幕最光，
 * 重用會員卡錢包嘅 QrPreview／BarcodePreview 繪製，格式自動估）。
 */
@Composable
private fun CouponShowSection(
    coupon: Coupon,
    lang: AppLanguage,
    onBack: () -> Unit
) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.parent as? DialogWindowProvider)?.window
        val original = window?.attributes?.screenBrightness
        window?.let {
            val attrs = it.attributes
            attrs.screenBrightness = 1f
            it.attributes = attrs
        }
        onDispose {
            window?.let {
                val attrs = it.attributes
                attrs.screenBrightness = original ?: -1f
                it.attributes = attrs
            }
        }
    }

    val format = runCatching { LoyaltyBarcodeFormat.valueOf(coupon.codeFormat) }
        .getOrDefault(BarcodeEncoder.detectFormat(coupon.codeValue))
    val asCard = LoyaltyCard(
        name = coupon.title,
        barcodeValue = coupon.codeValue,
        format = format.name
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(WalletPurple)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column {
                Text(
                    text = coupon.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (coupon.store.isNotBlank()) {
                    Text(
                        text = coupon.store,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (format == LoyaltyBarcodeFormat.QR) {
            QrPreview(card = asCard, sizeDp = 280)
        } else {
            BarcodePreview(card = asCard, heightDp = 190)
        }
        Text(
            text = coupon.codeValue,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = WarmIvoryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = Strings.couponShowCodeHint(lang),
            fontSize = 13.sp,
            color = WarmSandSubtext,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onBack,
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
