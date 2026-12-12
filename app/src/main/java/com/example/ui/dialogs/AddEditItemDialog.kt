package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ExpiryStatus
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CatMeatColors
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LightPinkTopBar
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.VividRedCTA
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.ui.viewmodel.CATEGORIES
import com.example.ui.components.StoreTagBadge
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.Strings
import com.example.util.VoiceGroceryParser
import com.example.util.rememberVoiceSpeechController
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val COMMON_UNITS = listOf("個", "隻", "排", "包", "瓶", "盒", "份", "克", "斤", "公斤", "磅", "罐", "條", "顆")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditItemDialog(
    initialItem: ShoppingItem? = null,
    availableLists: List<ShoppingList> = emptyList(),
    selectedListId: String? = null,
    availableCategories: List<String> = CATEGORIES.filter { it != "全部" },
    initialCategory: String = CategoryCatalog.CATEGORY_OTHER,
    customCategoryIcons: Map<String, String> = CategoryCatalog.customIconRegistry,
    onAddCustomCategory: ((String, String) -> Result<String>)? = null,
    storeTags: List<com.example.data.model.StoreTag> = com.example.data.model.StoreTag.DEFAULTS,
    onManageStores: (() -> Unit)? = null,
    lang: AppLanguage = AppLanguage.ZH,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        category: String,
        quantity: Int,
        unit: String,
        price: Double?,
        notes: String,
        storeName: String,
        isPurchased: Boolean,
        createdDate: Date,
        expiryDate: Date?,
        selectedListIds: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var category by remember {
        mutableStateOf(
            initialItem?.let { Strings.normalizeCategory(it.category, it.name) }
                ?: CategoryCatalog.sanitizeCategory(initialCategory)
        )
    }
    var quantity by remember { mutableIntStateOf(initialItem?.quantity ?: 1) }
    var unit by remember { mutableStateOf(initialItem?.let { Strings.normalizeUnit(it.unit) } ?: "個") }
    var priceText by remember { mutableStateOf(initialItem?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var notes by remember { mutableStateOf(initialItem?.notes ?: "") }
    var storeName by remember { mutableStateOf(initialItem?.storeName ?: "") }
    var isPurchased by remember { mutableStateOf(initialItem?.isPurchased ?: false) }
    var createdDate by remember { mutableStateOf(initialItem?.createdAt?.toDate() ?: Date()) }
    var expiryDate by remember { mutableStateOf<Date?>(initialItem?.expiryDate?.toDate()) }
    var nameError by remember { mutableStateOf(false) }
    var listSelectionError by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showExpiryDatePickerDialog by remember { mutableStateOf(false) }
    var showInlineCustomCatDialog by remember { mutableStateOf(false) }

    val defaultSelectedLists = remember(availableLists, selectedListId, initialItem) {
        val preferredId = initialItem?.listId ?: selectedListId
        val validPreferred = preferredId?.takeIf { id -> availableLists.any { it.id == id } }
        setOfNotNull(validPreferred ?: availableLists.firstOrNull()?.id)
    }
    var selectedListIds by remember(defaultSelectedLists) { mutableStateOf(defaultSelectedLists) }

    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()) }
    val fullDateTimeFormat = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }

    val isEditing = initialItem != null

    val dialogVoiceController = rememberVoiceSpeechController(
        lang = lang,
        onResult = { spokenText ->
            val parsed = VoiceGroceryParser.parseSingleItem(spokenText, category)
            name = parsed.name
            nameError = false
            if (!isEditing) {
                if (parsed.quantity > 1) quantity = parsed.quantity
                if (parsed.unit != "個") unit = parsed.unit
            }
            Toast.makeText(context, Strings.voiceDialogFilled(parsed.name, lang), Toast.LENGTH_SHORT).show()
        },
        onError = { err ->
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StationeryCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // v54.54：標題前加 icon（購物車＋紅色圓底，同底部導覽列中間「＋」掣同色；新增／編輯共用）
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(VividRedCTA),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (isEditing) Strings.editItemDialogTitle(lang) else Strings.addItemDialogTitle(lang),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                var showPriceComparisonDialog by remember { mutableStateOf(false) }
                var showBarcodeScannerDialog by remember { mutableStateOf(false) }
                var barcodePriceInitialQuery by remember { mutableStateOf<String?>(null) }

                // Item Name Row with Voice Mic & Price Check Button
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it.isNotBlank()) {
                                nameError = false
                            }
                        },
                        label = { Text("商品名稱 *") },
                        placeholder = { Text("例如：鮮奶、青花菜（或按右側麥克風口述）") },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text("請輸入商品名稱") }
                        } else if (dialogVoiceController.isListening) {
                            {
                                Text(
                                    text = dialogVoiceController.partialText.ifBlank { Strings.voiceListening(lang) },
                                    color = CatMeatColors.accent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else null,
                        trailingIcon = {
                            IconButton(
                                onClick = { dialogVoiceController.toggleListening() },
                                modifier = Modifier.testTag("dialog_voice_name_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            // v54.54：語音輸入 icon 圓底轉紫色（全 app 一致；聆聽中保持紅底）
                                            if (dialogVoiceController.isListening) CrimsonSolid
                                            else PlumSolid
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (dialogVoiceController.isListening) LucideIcons.SquareStop else LucideIcons.Mic,
                                        contentDescription = if (dialogVoiceController.isListening) Strings.voiceStopDesc(lang) else Strings.voiceInputDesc(lang),
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = DarkCardElevated,
                            focusedContainerColor = DarkCardElevated,
                            unfocusedBorderColor = if (dialogVoiceController.isListening) CrimsonSolid else InputLightGrayBorder,
                            focusedBorderColor = if (dialogVoiceController.isListening) CrimsonSolid else Color(0xFF9AA3B0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_name_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // 香港惠康 & 百佳超市即時格價按鈕 (全實色)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .techoCardStyle(
                                cornerRadius = 22.dp,
                                elevation = 4.dp,
                                containerColor = EmeraldSolid,
                                borderColor = EmeraldSolid
                            )
                            .clickable { showPriceComparisonDialog = true }
                            .testTag("btn_compare_supermarket_prices")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Store,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "查詢香港惠康與百佳超巿即時價錢",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "香港消委會連線 • 現價/特價/優惠一鍵套用",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = LucideIcons.Search,
                                contentDescription = "格價",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // 掃描商品條碼自動填入名稱、分類與價格
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .techoCardStyle(
                                cornerRadius = 22.dp,
                                elevation = 4.dp,
                                containerColor = StampIndigo,
                                borderColor = StampIndigo
                            )
                            .clickable { showBarcodeScannerDialog = true }
                            .testTag("btn_scan_barcode_fill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ScanBarcode,
                                        contentDescription = Strings.barcodeFillActionChip(lang),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = Strings.barcodeFillActionChip(lang),
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = Strings.barcodeFillActionSub(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = LucideIcons.Camera,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (showPriceComparisonDialog) {
                    SupermarketPriceDialog(
                        initialQuery = barcodePriceInitialQuery ?: name,
                        lang = lang,
                        onTriggerBarcodeScan = {
                            showPriceComparisonDialog = false
                            barcodePriceInitialQuery = null
                            showBarcodeScannerDialog = true
                        },
                        onApplyPrice = { adoptedPrice, adoptedName, adoptedStoreName ->
                            priceText = if (adoptedPrice % 1.0 == 0.0) adoptedPrice.toInt().toString() else String.format(Locale.US, "%.1f", adoptedPrice)
                            if (name.isBlank() && adoptedName.isNotBlank()) {
                                name = adoptedName
                                nameError = false
                            }
                            // v54.40：價錢嚟自邊間超市，表單店舖牌就跟邊間
                            if (adoptedStoreName.isNotBlank()) {
                                storeName = adoptedStoreName
                            }
                        },
                        onDismiss = {
                            showPriceComparisonDialog = false
                            barcodePriceInitialQuery = null
                        }
                    )
                }

                if (showBarcodeScannerDialog) {
                    BarcodeScannerDialog(
                        lang = lang,
                        onApplyToForm = { scannedName, scannedCat, scannedUnit, scannedPrice, barcode ->
                            if (scannedName.isNotBlank()) {
                                name = scannedName
                                nameError = false
                            }
                            if (scannedCat.isNotBlank()) {
                                category = CategoryCatalog.sanitizeCategory(scannedCat)
                            }
                            if (scannedUnit.isNotBlank()) {
                                unit = Strings.normalizeUnit(scannedUnit)
                            }
                            if (scannedPrice != null) {
                                priceText = if (scannedPrice % 1.0 == 0.0) {
                                    scannedPrice.toInt().toString()
                                } else {
                                    String.format(Locale.US, "%.1f", scannedPrice)
                                }
                            }
                            if (barcode.isNotBlank()) {
                                val tag = "[條碼: $barcode]"
                                if (!notes.contains(barcode)) {
                                    notes = if (notes.isBlank()) tag else "${notes.trim()} $tag"
                                }
                            }
                            showBarcodeScannerDialog = false
                        },
                        onCompareSupermarket = { recognized, query ->
                            if (recognized.productName.isNotBlank()) {
                                name = recognized.productName
                                nameError = false
                            }
                            if (recognized.suggestedCategory.isNotBlank()) {
                                category = CategoryCatalog.sanitizeCategory(recognized.suggestedCategory)
                            }
                            if (recognized.suggestedUnit.isNotBlank()) {
                                unit = Strings.normalizeUnit(recognized.suggestedUnit)
                            }
                            showBarcodeScannerDialog = false
                            barcodePriceInitialQuery = query
                            showPriceComparisonDialog = true
                        },
                        onDismiss = { showBarcodeScannerDialog = false }
                    )
                }

                // Target Lists Multi-Selection (加入清單，可多選)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = Strings.selectTargetListsLabel(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (listSelectionError) CrimsonSolid else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (availableLists.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedListIds.isNotEmpty()) OceanBlueSolid.copy(alpha = 0.14f) else CrimsonSolid.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "${selectedListIds.size} selected" else "已選 ${selectedListIds.size} 個",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedListIds.isNotEmpty()) OceanBlueSolid else CrimsonSolid,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (availableLists.size > 1) {
                            val allSelected = selectedListIds.size == availableLists.size
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (allSelected) OceanBlueSolid else DarkButtonNeutral,
                                modifier = Modifier
                                    .clickable {
                                        selectedListIds = if (allSelected) {
                                            defaultSelectedLists
                                        } else {
                                            availableLists.map { it.id }.toSet()
                                        }
                                        listSelectionError = false
                                    }
                                    .testTag("dialog_select_all_lists_btn")
                            ) {
                                Text(
                                    text = if (allSelected) {
                                        if (lang == AppLanguage.EN) "Default" else "只選預設"
                                    } else {
                                        Strings.selectAllLists(lang)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (allSelected) Color.White else OnDarkButtonNeutral,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (availableLists.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonSolid.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CrimsonSolid),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = Strings.createListFirstPrompt(lang),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CrimsonSolid,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableLists.forEach { list ->
                                val isListSelected = list.id in selectedListIds
                                val listDotColor = try {
                                    Color(android.graphics.Color.parseColor(list.colorHex))
                                } catch (_: Exception) {
                                    CoralCTA
                                }
                                FilterChip(
                                    selected = isListSelected,
                                    onClick = {
                                        selectedListIds = if (isListSelected) {
                                            selectedListIds - list.id
                                        } else {
                                            selectedListIds + list.id
                                        }
                                        if (selectedListIds.isNotEmpty()) {
                                            listSelectionError = false
                                        }
                                    },
                                    leadingIcon = {
                                        if (isListSelected) {
                                            Icon(
                                                imageVector = LucideIcons.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(listDotColor)
                                            )
                                        }
                                    },
                                    label = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = list.name,
                                                fontWeight = if (isListSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                            if (list.isShared) {
                                                Icon(
                                                    imageVector = LucideIcons.Users,
                                                    contentDescription = Strings.collaborateShort(lang),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = DarkButtonNeutral,
                                        labelColor = OnDarkButtonNeutral,
                                        selectedContainerColor = OceanBlueSolid,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isListSelected,
                                        borderColor = if (listSelectionError) CrimsonSolid else DarkWarmBorder,
                                        selectedBorderColor = OceanBlueSolid,
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.5.dp
                                    ),
                                    modifier = Modifier.testTag("dialog_list_chip_${list.id}")
                                )
                            }
                        }

                        if (listSelectionError) {
                            Text(
                                text = Strings.selectAtLeastOneListError(lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CrimsonSolid
                            )
                        }
                    }
                }

                // Category Chips (系統分類 + 自訂分類圖示)
                Column {
                    Text(
                        text = Strings.itemCategory(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val displayCategories = remember(availableCategories, category) {
                        (availableCategories.filter { it != "全部" } + category)
                            .map { it.trim() }
                            .filter { it.isNotBlank() && it != "全部" }
                            .distinct()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        displayCategories.forEach { cat ->
                            val isSelected = category == cat
                            val catColors = categoryColorScheme(cat)
                            FilterChip(
                                selected = isSelected,
                                onClick = { category = cat },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Strings.categoryIcon(cat, customCategoryIcons),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = Strings.category(cat, lang),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = catColors.solidDeep,
                                    labelColor = Color.White,
                                    selectedContainerColor = catColors.accent,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = catColors.solidDeep,
                                    selectedBorderColor = Color.White,
                                    borderWidth = 0.dp,
                                    selectedBorderWidth = 1.5.dp
                                ),
                                modifier = Modifier.testTag("chip_category_$cat")
                            )
                        }
                        if (onAddCustomCategory != null) {
                            FilterChip(
                                selected = false,
                                onClick = { showInlineCustomCatDialog = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = LucideIcons.Plus,
                                        contentDescription = null,
                                        tint = WarmIvoryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = Strings.addCategoryInlineShort(lang),
                                        fontWeight = FontWeight.Bold,
                                        color = WarmIvoryText
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = DarkCardElevated,
                                    labelColor = WarmIvoryText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = DarkWarmBorder,
                                    borderWidth = 1.dp
                                ),
                                modifier = Modifier.testTag("dialog_add_custom_category_chip")
                            )
                        }
                    }

                    if (showInlineCustomCatDialog && onAddCustomCategory != null) {
                        var newCatDraft by remember { mutableStateOf("") }
                        var newCatIconKey by remember { mutableStateOf(CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY) }
                        var newCatError by remember { mutableStateOf<String?>(null) }
                        AlertDialog(
                            onDismissRequest = { showInlineCustomCatDialog = false },
                            containerColor = StationeryCard,
                            shape = RoundedCornerShape(20.dp),
                            title = {
                                Text(
                                    text = Strings.manageCategoriesTitle(lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 360.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newCatDraft,
                                        onValueChange = {
                                            if (it.length <= 20) {
                                                newCatDraft = it
                                                newCatError = null
                                            }
                                        },
                                        label = { Text(Strings.newCategoryInputLabel(lang)) },
                                        placeholder = { Text(Strings.newCategoryPlaceholder(lang)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = CategoryCatalog.iconForKey(newCatIconKey),
                                                contentDescription = null,
                                                tint = CoralCTA,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        isError = newCatError != null,
                                        supportingText = newCatError?.let { err -> { Text(err, color = CrimsonSolid) } },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = DarkCardElevated,
                                            focusedContainerColor = DarkCardElevated,
                                            unfocusedBorderColor = InputLightGrayBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("inline_custom_category_input")
                                    )
                                    Text(
                                        text = Strings.selectCategoryIconLabel(lang),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = WarmSandSubtext
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryCatalog.CUSTOM_ICON_OPTIONS.forEach { option ->
                                            val isChosen = newCatIconKey == option.key
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isChosen) CoralCTA else DarkCardElevated)
                                                    .border(
                                                        width = if (isChosen) 2.dp else 1.dp,
                                                        color = if (isChosen) CoralCTA else DarkWarmBorder,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable { newCatIconKey = option.key }
                                                    .testTag("inline_icon_option_${option.key}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = option.icon,
                                                    contentDescription = if (lang == AppLanguage.EN) option.labelEn else option.labelZh,
                                                    tint = if (isChosen) OnCoralCTA else WarmIvoryText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
                            confirmButton = {
                                Button(
                                    onClick = { showInlineCustomCatDialog = false },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CloseCancelButtonBg,
                                        contentColor = OnCloseCancelButton
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
                                }
                            },
                            dismissButton = {
                                Button(
                                    onClick = {
                                        onAddCustomCategory(newCatDraft, newCatIconKey).onSuccess { created ->
                                            category = created
                                            showInlineCustomCatDialog = false
                                        }.onFailure { err ->
                                            newCatError = err.message
                                        }
                                    },
                                    enabled = newCatDraft.isNotBlank(),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = OnCoralCTA),
                                    modifier = Modifier.testTag("inline_custom_category_confirm")
                                ) {
                                    Text(Strings.addCategoryBtn(lang), fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    }
                }

                // Quantity and Unit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quantity Counter
                    Column(modifier = Modifier.weight(1.0f)) {
                        Text(
                            text = Strings.itemQuantity(lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(DarkCardElevated, RoundedCornerShape(50))
                                .border(1.dp, InputLightGrayBorder, RoundedCornerShape(50))
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(DarkButtonNeutral)
                                    .clickable { if (quantity > 1) quantity-- }
                                    .testTag("qty_decrease_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Minus,
                                    contentDescription = Strings.decrease(lang),
                                    tint = OnDarkButtonNeutral,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "$quantity",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CoralCTA)
                                    .clickable { if (quantity < 999) quantity++ }
                                    .testTag("qty_increase_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Plus,
                                    contentDescription = Strings.increase(lang),
                                    tint = OnCoralCTA,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Unit Picker
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text(
                            text = if (lang == AppLanguage.EN) "Unit" else "單位",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            COMMON_UNITS.forEach { u ->
                                val isSelected = unit == u
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { unit = u },
                                    label = {
                                        Text(
                                            text = Strings.unit(u, lang),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = DarkButtonNeutral,
                                        labelColor = OnDarkButtonNeutral,
                                        selectedContainerColor = CoralCTA,
                                        selectedLabelColor = OnCoralCTA
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = DarkButtonNeutral,
                                        selectedBorderColor = CoralCTA,
                                        borderWidth = 0.dp
                                    ),
                                    modifier = Modifier.testTag("chip_unit_$u")
                                )
                            }
                        }
                    }
                }

                // Estimated Price in HKD
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) {
                            priceText = input
                        }
                    },
                    label = { Text("預估單價 (港元 HK$)") },
                    placeholder = { Text("HK$ 例如：28") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = Color(0xFF9AA3B0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_price_input")
                )

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("備註 / 偏好品牌 (選填)") },
                    placeholder = { Text("例如：挑保存期限最久的、低脂") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = Color(0xFF9AA3B0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_notes_input")
                )

                // Store Picker（店舖名＋代表色，可管理增刪改）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) "Store (Optional)" else "店舖（選填）",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmSandSubtext
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (onManageStores != null) {
                            TextButton(onClick = { onManageStores.invoke() }) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "Manage/Add Stores" else "管理/新增商店",
                                    fontWeight = FontWeight.Bold,
                                    color = OceanBlueSolid
                                )
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val isSelected = storeName.isBlank()
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) Color(0xFF868E96) else DarkCardElevated,
                                modifier = Modifier.clickable { storeName = "" }
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "None" else "無",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else WarmIvoryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                        items(storeTags) { tag ->
                            val isSelected = storeName == tag.name
                            val tagColor = Color(android.graphics.Color.parseColor(tag.displayColorHex()))
                            StoreTagBadge(
                                text = tag.name,
                                backgroundColor = if (isSelected) tagColor else tagColor.copy(alpha = 0.14f),
                                contentColor = if (isSelected) Color.White else tagColor,
                                fontSize = 13.sp,
                                height = 30.dp,
                                borderColor = tagColor.copy(alpha = 0.6f),
                                onClick = { storeName = if (isSelected) "" else tag.name }
                            )
                        }
                    }
                }

                // Creation Date (建立日期)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, InputLightGrayBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePickerDialog = true }
                        .testTag("dialog_created_date_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = LucideIcons.Calendar,
                                contentDescription = "建立日期",
                                tint = CoralCTA,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "建立日期",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isEditing) fullDateTimeFormat.format(createdDate) else "${dateFormat.format(createdDate)} (點擊可修改)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = WarmIvoryText
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OceanBlueSolid
                        ) {
                            Text(
                                text = "變更",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Expiry / Reminder Date (到期 / 提醒日期)
                val previewItemForExpiry = remember(expiryDate) {
                    ShoppingItem(expiryDate = expiryDate?.let { Timestamp(it) })
                }
                val expiryStatus = previewItemForExpiry.expiryStatus()
                val expiryAccentColor = when (expiryStatus) {
                    ExpiryStatus.EXPIRED -> CrimsonSolid
                    ExpiryStatus.EXPIRING_SOON -> AmberSolid
                    ExpiryStatus.NORMAL -> EmeraldSolid
                    ExpiryStatus.NONE -> OceanBlueSolid
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (expiryStatus == ExpiryStatus.EXPIRED || expiryStatus == ExpiryStatus.EXPIRING_SOON) 1.5.dp else 1.dp,
                        color = if (expiryStatus == ExpiryStatus.EXPIRED || expiryStatus == ExpiryStatus.EXPIRING_SOON) expiryAccentColor else InputLightGrayBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_expiry_date_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showExpiryDatePickerDialog = true }
                                .testTag("dialog_expiry_date_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Clock,
                                    contentDescription = Strings.expiryDateLabel(lang),
                                    tint = expiryAccentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = Strings.expiryDateLabel(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val statusSuffix = when (expiryStatus) {
                                        ExpiryStatus.EXPIRED -> if (lang == AppLanguage.EN) " (Expired)" else "（已過期）"
                                        ExpiryStatus.EXPIRING_SOON -> {
                                            val d = previewItemForExpiry.daysUntilExpiry() ?: 0
                                            if (d == 0) {
                                                if (lang == AppLanguage.EN) " (Due today)" else "（今天到期）"
                                            } else {
                                                if (lang == AppLanguage.EN) " (Due in ${d}d)" else "（剩 ${d} 天到期）"
                                            }
                                        }
                                        ExpiryStatus.NORMAL -> {
                                            val d = previewItemForExpiry.daysUntilExpiry() ?: 0
                                            if (lang == AppLanguage.EN) " (${d}d left)" else "（還有 $d 天）"
                                        }
                                        ExpiryStatus.NONE -> ""
                                    }
                                    Text(
                                        text = expiryDate?.let { "${dateFormat.format(it)}$statusSuffix" }
                                            ?: Strings.expiryNotSet(lang),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (expiryDate != null) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (expiryStatus == ExpiryStatus.EXPIRED || expiryStatus == ExpiryStatus.EXPIRING_SOON) {
                                            expiryAccentColor
                                        } else if (expiryDate != null) {
                                            WarmIvoryText
                                        } else {
                                            WarmSandSubtext
                                        }
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = expiryAccentColor
                            ) {
                                Text(
                                    text = if (expiryDate != null) "變更" else "設定",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Quick reminder preset chips (+3d, +7d, +14d, Clear)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(3, 7, 14).forEach { daysOffset ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = DarkButtonNeutral,
                                    modifier = Modifier
                                        .clickable {
                                            val cal = Calendar.getInstance().apply {
                                                add(Calendar.DAY_OF_YEAR, daysOffset)
                                            }
                                            expiryDate = cal.time
                                        }
                                        .testTag("chip_expiry_plus_$daysOffset")
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "+${daysOffset}d" else "+${daysOffset}天",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = OnDarkButtonNeutral,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (expiryDate != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CrimsonSolid.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, CrimsonSolid),
                                    modifier = Modifier
                                        .clickable { expiryDate = null }
                                        .testTag("chip_expiry_clear")
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "Clear" else "清除提醒",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = CrimsonSolid,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Purchase Status Toggle (方格加剔號)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPurchased) EmeraldSolid else DarkCardElevated,
                    border = BorderStroke(
                        1.2.dp,
                        if (isPurchased) EmeraldSolid else DarkWarmBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isPurchased = !isPurchased }
                        .testTag("dialog_toggle_purchased")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isPurchased) Color.White else DarkButtonNeutral
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPurchased) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = "已加剔號",
                                    tint = EmeraldSolid,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = if (isPurchased) "已購買（方格內已加剔號 ✓）" else "尚未購買（點擊在方格內加剔號）",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPurchased) Color.White else WarmIvoryText
                            )
                            Text(
                                text = if (isPurchased) "商品狀態已標記為已購，金額計入累積支出" else "點擊即可直接標記為已購買",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = if (isPurchased) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dialog_cancel_item_btn")
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    val blankName = name.isBlank()
                    val noListSelected = selectedListIds.isEmpty()
                    if (blankName) nameError = true
                    if (noListSelected) listSelectionError = true
                    if (blankName || noListSelected) return@Button

                    val price = priceText.toDoubleOrNull()
                    onConfirm(
                        name,
                        category,
                        quantity,
                        unit,
                        price,
                        notes,
                        storeName,
                        isPurchased,
                        createdDate,
                        expiryDate,
                        selectedListIds.toList()
                    )
                },
                enabled = availableLists.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("dialog_confirm_item_btn")
            ) {
                val confirmLabel = when {
                    isEditing && selectedListIds.size > 1 ->
                        if (lang == AppLanguage.EN) "Save (${selectedListIds.size} lists)" else "儲存並同步至 ${selectedListIds.size} 個清單"
                    isEditing -> "儲存變更"
                    selectedListIds.size > 1 ->
                        if (lang == AppLanguage.EN) "Add to ${selectedListIds.size} Lists" else "加入 ${selectedListIds.size} 個清單"
                    else -> "加入清單"
                }
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showDatePickerDialog) {
        DarkCalendarDatePickerDialog(
            initialDate = createdDate,
            titleText = if (lang == AppLanguage.EN) "Select Created Date" else "選擇建立日期",
            lang = lang,
            onDismiss = { showDatePickerDialog = false },
            onConfirm = { picked ->
                createdDate = picked
                showDatePickerDialog = false
            }
        )
    }

    if (showExpiryDatePickerDialog) {
        DarkCalendarDatePickerDialog(
            initialDate = expiryDate ?: Date(),
            titleText = Strings.selectExpiryDateTitle(lang),
            lang = lang,
            onDismiss = { showExpiryDatePickerDialog = false },
            onConfirm = { picked ->
                expiryDate = picked
                showExpiryDatePickerDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
/**
 * v54.20：唔再 private，等 AddEditStorageItemDialog 都可以共用呢個深色日期選擇器。
 */
fun DarkCalendarDatePickerDialog(
    initialDate: Date,
    titleText: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (Date) -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        val localCal = Calendar.getInstance().apply { time = initialDate }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }
        utcCal.timeInMillis
    }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    val pinkHeaderColor = Color(0xFFE85D88)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.dp, InputLightGrayBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("dark_calendar_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkCardSurface)
            ) {
                // Pink Top Bar with White Text
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pinkHeaderColor)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        val previewMillis = datePickerState.selectedDateMillis ?: initialUtcMillis
                        val previewText = remember(previewMillis, lang) {
                            val fmt = SimpleDateFormat(
                                if (lang == AppLanguage.EN) "EEE, MMM d, yyyy" else "yyyy年 MM月dd日 (EEE)",
                                if (lang == AppLanguage.EN) Locale.ENGLISH else Locale.TRADITIONAL_CHINESE
                            )
                            fmt.timeZone = TimeZone.getTimeZone("UTC")
                            fmt.format(Date(previewMillis))
                        }
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                // White Background + Black Text Calendar Body
                CompositionLocalProvider(LocalContentColor provides WarmIvoryText) {
                    DatePicker(
                        state = datePickerState,
                        title = null,
                        headline = null,
                        showModeToggle = false,
                        colors = DatePickerDefaults.colors(
                            containerColor = DarkCardSurface,
                            titleContentColor = WarmIvoryText,
                            headlineContentColor = WarmIvoryText,
                            weekdayContentColor = WarmIvoryText,
                            subheadContentColor = WarmIvoryText,
                            navigationContentColor = WarmIvoryText,
                            yearContentColor = WarmIvoryText,
                            disabledYearContentColor = WarmIvoryText.copy(alpha = 0.35f),
                            currentYearContentColor = pinkHeaderColor,
                            selectedYearContentColor = Color.White,
                            selectedYearContainerColor = pinkHeaderColor,
                            dayContentColor = WarmIvoryText,
                            disabledDayContentColor = WarmIvoryText.copy(alpha = 0.3f),
                            selectedDayContentColor = Color.White,
                            selectedDayContainerColor = pinkHeaderColor,
                            todayContentColor = pinkHeaderColor,
                            todayDateBorderColor = pinkHeaderColor,
                            dividerColor = DarkWarmBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Bottom Action Buttons on White Background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkCardSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    Button(
                        onClick = {
                            val selectedMillis = datePickerState.selectedDateMillis
                            if (selectedMillis != null) {
                                val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                    timeInMillis = selectedMillis
                                }
                                val localCal = Calendar.getInstance().apply {
                                    time = initialDate
                                    set(
                                        utcCal.get(Calendar.YEAR),
                                        utcCal.get(Calendar.MONTH),
                                        utcCal.get(Calendar.DAY_OF_MONTH)
                                    )
                                }
                                onConfirm(localCal.time)
                            } else {
                                onConfirm(initialDate)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pinkHeaderColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("calendar_confirm_btn")
                    ) {
                        Text(Strings.confirm(lang), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloseCancelButtonBg,
                            contentColor = OnCloseCancelButton
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("calendar_cancel_btn")
                    ) {
                        Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
