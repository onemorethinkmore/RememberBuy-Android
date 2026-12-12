package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.data.repository.LoyaltyCard
import com.example.data.repository.LoyaltyCardStore
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.BarcodeEncoder
import com.example.util.LoyaltyBarcodeFormat
import com.example.util.Strings

// 錢包紫（頂欄 icon 圓底，同其他功能 icon 一樣大細）
val WalletPurple = Color(0xFF8B5CF6)

private data class CardPreset(
    val nameZh: String,
    val nameEn: String,
    val colorHex: String,
    /** 預設條碼格式；null = 唔改現有格式 */
    val format: LoyaltyBarcodeFormat? = null
)

private val CARD_PRESETS = listOf(
    CardPreset("易賞錢", "MoneyBack", "#005EB8", LoyaltyBarcodeFormat.QR),
    CardPreset("yuu", "yuu", "#5B2D8E", LoyaltyBarcodeFormat.QR),
    CardPreset("屈臣氏", "Watsons", "#00B2A9"),
    CardPreset("萬寧", "Mannings", "#E31837"),
    CardPreset("百佳", "PARKnSHOP", "#005EB8"),
    CardPreset("惠康", "Wellcome", "#E31837"),
    CardPreset("759阿信屋", "759 Store", "#005BAC"),
    CardPreset("優品360", "Best Mart 360", "#00A651"),
    CardPreset("真好城", "JHC", "#1F8FEB"),
    CardPreset("大生", "DS Groceries", "#8B5CF6"),
    CardPreset("佳宝", "Kai Bo", "#E84C8E")
)

private val CARD_COLORS = listOf(
    "#8B5CF6", "#005EB8", "#E31837", "#00B2A9", "#00A651",
    "#F08A17", "#E84C8E", "#1F8FEB", "#12B5BC", "#4B5563"
)

private fun parseHexColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(WalletPurple)

/** 易賞錢卡（按卡名認，俾專屬提示用）。 */
private fun isMoneyBack(card: LoyaltyCard): Boolean =
    card.name.contains("易賞錢") || card.name.contains("MoneyBack", ignoreCase = true)

/** yuu 卡（按卡名認，俾專屬提示用）。 */
private fun isYuu(card: LoyaltyCard): Boolean =
    card.name.trim().equals("yuu", ignoreCase = true)

/**
 * v54.32 會員卡錢包：卡列表、加入／編輯（手動輸入或掃描卡上條碼）、
 * 撳卡全屏顯示條碼俾收銀掃（顯示期間螢幕最光）。
 * v54.34：QR 卡生成真 QR（ZXing），易賞錢預設 QR 格式。
 * 卡資料只存手機本地，唔同步。
 * v54.51：優惠券已分拆去獨立新視窗 CouponWalletDialog，呢度只係會員卡。
 * v54.47：動態二維碼 — QR 卡可以開「動態二維碼（加即時時間戳）」，
 * 全屏 QR 內容係「<卡號>;<即時 epoch millis>」，每次打開／撳「刷新二維碼」
 * 重新生成；預設關，靜態卡唔受影響。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoyaltyWalletDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { LoyaltyCardStore(context.applicationContext) }
    var cards by remember { mutableStateOf(store.load()) }
    // null = 列表；editing = 正在加／改嘅卡（新卡 id 預先生成）
    var editing by remember { mutableStateOf<LoyaltyCard?>(null) }
    var isNewCard by remember { mutableStateOf(false) }
    var showing by remember { mutableStateOf<LoyaltyCard?>(null) }
    var deleting by remember { mutableStateOf<LoyaltyCard?>(null) }
    var showScanner by remember { mutableStateOf(false) }

    fun persist(updated: List<LoyaltyCard>) {
        cards = updated
        store.save(updated)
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
                // v54.52：標題 icon 加返紫色圓底＋白色圖（同其他頁標題 icon 一樣）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(WalletPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Wallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.walletTitle(lang),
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

            val showCard = showing
            val editCard = editing
            when {
                showCard != null -> {
                    CardShowSection(
                        card = showCard,
                        lang = lang,
                        onBack = { showing = null }
                    )
                }
                editCard != null -> {
                    CardEditSection(
                        card = editCard,
                        isNew = isNewCard,
                        lang = lang,
                        onScan = { showScanner = true },
                        onChange = { editing = it },
                        onSave = { saved ->
                            val updated = if (cards.any { it.id == saved.id }) {
                                cards.map { if (it.id == saved.id) saved else it }
                            } else {
                                cards + saved
                            }
                            persist(updated)
                            editing = null
                        },
                        onDelete = if (isNewCard) null else ({ deleting = editCard }),
                        onBack = { editing = null }
                    )
                }
                else -> {
                    Text(
                        text = Strings.walletHint(lang),
                        fontSize = 13.sp,
                        color = WarmSandSubtext
                    )
                    if (cards.isEmpty()) {
                        Text(
                            text = Strings.walletEmpty(lang),
                            fontSize = 14.sp,
                            color = WarmSandSubtext,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        cards.forEach { card ->
                            CardRow(
                                card = card,
                                onTap = { showing = card },
                                onEdit = {
                                    isNewCard = false
                                    editing = card
                                },
                                onDelete = { deleting = card }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            isNewCard = true
                            editing = LoyaltyCard()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WalletPurple,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_add_btn")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.walletAddCard(lang),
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

    if (showScanner) {
        BarcodeScannerDialog(
            lang = lang,
            onRawBarcodeScanned = { value, formatLabel ->
                showScanner = false
                editing = (editing ?: LoyaltyCard()).copy(
                    barcodeValue = value,
                    format = if (formatLabel == "手動輸入") {
                        BarcodeEncoder.detectFormat(value).name
                    } else {
                        BarcodeEncoder.formatFromScanLabel(formatLabel).name
                    }
                )
            },
            onDismiss = { showScanner = false }
        )
    }

    deleting?.let { card ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(Strings.walletDelete(lang)) },
            text = { Text(Strings.walletDeleteConfirm(lang, card.name)) },
            // 關閉最右：confirm 槽放關閉，dismiss 槽放刪除（同全 app 慣例一致）
            confirmButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(Strings.close(lang))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    persist(cards.filter { it.id != card.id })
                    deleting = null
                    if (editing?.id == card.id) editing = null
                    if (showing?.id == card.id) showing = null
                }) {
                    Text(Strings.walletDelete(lang), color = Color(0xFFE31837))
                }
            }
        )
    }

}

@Composable
private fun CardRow(
    card: LoyaltyCard,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(parseHexColor(card.colorHex))
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("wallet_card_${card.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = card.barcodeValue,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = LucideIcons.Pencil,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = LucideIcons.Trash2,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardEditSection(
    card: LoyaltyCard,
    isNew: Boolean,
    lang: AppLanguage,
    onScan: () -> Unit,
    onChange: (LoyaltyCard) -> Unit,
    onSave: (LoyaltyCard) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit
) {    val context = LocalContext.current
    Text(
        text = if (isNew) Strings.walletAddCard(lang) else Strings.walletEditCard(lang),
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = WarmIvoryText
    )

    // 常用卡預設（撳一下填名同色）
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CARD_PRESETS.forEach { preset ->
            val label = if (lang == AppLanguage.EN) preset.nameEn else preset.nameZh
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(parseHexColor(preset.colorHex))
                    .clickable {
                        onChange(
                            card.copy(
                                name = label,
                                colorHex = preset.colorHex,
                                format = preset.format?.name ?: card.format
                            )
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }

    OutlinedTextField(
        value = card.name,
        onValueChange = { onChange(card.copy(name = it)) },
        label = { Text(Strings.walletCardName(lang), fontSize = 13.sp) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_name_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = card.barcodeValue,
            onValueChange = { input ->
                val format = if (card.barcodeFormat == LoyaltyBarcodeFormat.QR) {
                    LoyaltyBarcodeFormat.QR
                } else {
                    BarcodeEncoder.detectFormat(input)
                }
                onChange(card.copy(barcodeValue = input, format = format.name))
            },
            label = { Text(Strings.walletCardNumber(lang), fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("wallet_number_input")
        )
        Button(
            onClick = onScan,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1F8FEB),
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.testTag("wallet_scan_btn")
        ) {
            Icon(
                imageVector = LucideIcons.ScanBarcode,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = Strings.walletScanCard(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1
            )
        }
    }

    // 格式選擇
    Text(
        text = Strings.walletFormat(lang),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = WarmSandSubtext
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            LoyaltyBarcodeFormat.CODE128 to "Code 128",
            LoyaltyBarcodeFormat.EAN13 to "EAN-13",
            LoyaltyBarcodeFormat.QR to "QR"
        ).forEach { (format, label) ->
            val selected = card.barcodeFormat == format
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) WalletPurple else DarkCardElevated)
                    .border(
                        1.dp,
                        if (selected) WalletPurple else DarkWarmBorder,
                        RoundedCornerShape(50)
                    )
                    .clickable { onChange(card.copy(format = format.name)) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else WarmIvoryText,
                    maxLines = 1
                )
            }
        }
    }
    if (card.barcodeFormat == LoyaltyBarcodeFormat.QR) {
        Text(
            text = Strings.walletQrNote(lang),
            fontSize = 12.sp,
            color = WarmSandSubtext
        )
    }
    // v54.47 動態二維碼開關（只適用於 QR 卡；預設關，舊卡唔受影響）
    if (card.barcodeFormat == LoyaltyBarcodeFormat.QR) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Strings.walletDynamicQr(lang),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                Text(
                    text = Strings.walletDynamicQrNote(lang),
                    fontSize = 12.sp,
                    color = WarmSandSubtext
                )
            }
            Switch(
                checked = card.dynamicQr,
                onCheckedChange = { onChange(card.copy(dynamicQr = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = WalletPurple
                ),
                modifier = Modifier.testTag("wallet_dynamic_qr_toggle")
            )
        }
    }
    if (isMoneyBack(card)) {
        Text(
            text = Strings.walletMoneyBackHint(lang),
            fontSize = 12.sp,
            color = WarmSandSubtext
        )
    }
    if (isYuu(card)) {
        Text(
            text = Strings.walletYuuHint(lang),
            fontSize = 12.sp,
            color = WarmSandSubtext
        )
    }

    // 顏色選擇
    Text(
        text = Strings.walletColor(lang),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = WarmSandSubtext
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CARD_COLORS.forEach { hex ->
            val selected = card.colorHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .then(
                        if (selected) Modifier.border(3.dp, WarmIvoryText, CircleShape)
                        else Modifier
                    )
                    .clickable { onChange(card.copy(colorHex = hex)) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = LucideIcons.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // 預覽（動態 QR 卡顯示即時時間戳內容；卡號本身唔變）
    if (card.barcodeFormat == LoyaltyBarcodeFormat.QR) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QrPreview(
                card = card,
                sizeDp = 190,
                content = if (card.dynamicQr) card.dynamicQrContent() else null
            )
        }
    } else {
        BarcodePreview(card = card, heightDp = 90)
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
                    card.name.isBlank() -> Toast.makeText(
                        context, Strings.walletNameRequired(lang), Toast.LENGTH_SHORT
                    ).show()
                    card.barcodeValue.isBlank() -> Toast.makeText(
                        context, Strings.walletNumberRequired(lang), Toast.LENGTH_SHORT
                    ).show()
                    !BarcodeEncoder.isEncodable(card.barcodeValue, card.barcodeFormat) ->
                        Toast.makeText(
                            context, Strings.walletNumberInvalid(lang), Toast.LENGTH_SHORT
                        ).show()
                    else -> onSave(
                        card.copy(
                            name = card.name.trim(),
                            barcodeValue = card.barcodeValue.trim()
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
            modifier = Modifier.testTag("wallet_save_btn")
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
}

@Composable
private fun CardShowSection(
    card: LoyaltyCard,
    lang: AppLanguage,
    onBack: () -> Unit
) {
    // 顯示條碼期間螢幕最光，離開還原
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

    // v54.47：動態 QR 卡每次打開都用新時間戳生成；撳刷新再換一個
    var qrContent by remember(card.id) { mutableStateOf(card.dynamicQrContent()) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(parseHexColor(card.colorHex))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = card.name,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (card.barcodeFormat == LoyaltyBarcodeFormat.QR) {
            QrPreview(
                card = card,
                sizeDp = 280,
                content = if (card.dynamicQr) qrContent else null
            )
            // v54.47 動態 QR：刷新二維碼掣（撳一下用新時間戳重新生成）
            if (card.dynamicQr) {
                Button(
                    onClick = { qrContent = card.dynamicQrContent() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WalletPurple,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("wallet_refresh_qr_btn")
                ) {
                    Icon(
                        imageVector = LucideIcons.RefreshCw,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.walletRefreshQr(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Text(
                    text = Strings.walletDynamicQrLive(lang),
                    fontSize = 13.sp,
                    color = WarmSandSubtext,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = card.barcodeValue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = WarmIvoryText,
                textAlign = TextAlign.Center
            )
            Text(
                text = Strings.walletQrShowHint(lang),
                fontSize = 13.sp,
                color = WarmSandSubtext,
                textAlign = TextAlign.Center
            )
            if (isMoneyBack(card)) {
                Text(
                    text = Strings.walletMoneyBackHint(lang),
                    fontSize = 12.sp,
                    color = WarmSandSubtext,
                    textAlign = TextAlign.Center
                )
            }
            if (isYuu(card)) {
                Text(
                    text = Strings.walletYuuHint(lang),
                    fontSize = 12.sp,
                    color = WarmSandSubtext,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            BarcodePreview(card = card, heightDp = 190)
            Text(
                text = displayNumber(card),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = WarmIvoryText,
                textAlign = TextAlign.Center
            )
            Text(
                text = Strings.walletShowHint(lang),
                fontSize = 13.sp,
                color = WarmSandSubtext
            )
        }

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

private fun displayNumber(card: LoyaltyCard): String =
    if (card.barcodeFormat == LoyaltyBarcodeFormat.EAN13) {
        BarcodeEncoder.ean13FullDigits(card.barcodeValue) ?: card.barcodeValue
    } else {
        card.barcodeValue
    }

/** 白底黑格 QR 圖（四邊各留 4 模組靜區）；內容唔合格式唔畫。content 指定嗰陣用佢，否則用卡號。 */
@Composable
internal fun QrPreview(card: LoyaltyCard, sizeDp: Int, content: String? = null) {
    val value = content ?: card.barcodeValue
    val modules = remember(value) {
        BarcodeEncoder.encodeQr(value)
    } ?: return
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.size(sizeDp.dp)) {
            val quiet = 4
            val totalModules = modules.size + quiet * 2
            val moduleSize = size.width / totalModules
            for (y in modules.indices) {
                var runStart = -1
                for (x in modules[y].indices) {
                    if (modules[y][x] && runStart < 0) runStart = x
                    if ((!modules[y][x] || x == modules[y].lastIndex) && runStart >= 0) {
                        val runEnd = if (modules[y][x] && x == modules[y].lastIndex) x + 1 else x
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(
                                (quiet + runStart) * moduleSize,
                                (quiet + y) * moduleSize
                            ),
                            // +0.5px 重疊，避免模組之間出現白線
                            size = Size((runEnd - runStart) * moduleSize + 0.5f, moduleSize + 0.5f)
                        )
                        runStart = -1
                    }
                }
            }
        }
    }
}

/** 白底黑條條碼圖（左右各留 10 模組靜區）；QR／唔合格式唔畫。 */
@Composable
internal fun BarcodePreview(card: LoyaltyCard, heightDp: Int) {
    val modules = remember(card.barcodeValue, card.format) {
        BarcodeEncoder.encode(card.barcodeValue, card.barcodeFormat)
    } ?: return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
        ) {
            val quiet = 10
            val totalModules = modules.size + quiet * 2
            val moduleWidth = size.width / totalModules
            var runStart = -1
            for (i in modules.indices) {
                if (modules[i] && runStart < 0) runStart = i
                if ((!modules[i] || i == modules.lastIndex) && runStart >= 0) {
                    val runEnd = if (modules[i] && i == modules.lastIndex) i + 1 else i
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((quiet + runStart) * moduleWidth, 0f),
                        size = Size((runEnd - runStart) * moduleWidth, size.height)
                    )
                    runStart = -1
                }
            }
        }
    }
}
