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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpiryStatus
import com.example.data.model.StorageItem
import com.example.data.repository.daysUntilExpiryMillis
import com.example.data.repository.expiryStatusForMillis
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CatFrozenColors
import com.example.ui.theme.CatMeatColors
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.categoryColorScheme
import com.example.ui.viewmodel.CATEGORIES
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.Strings
import com.example.util.VoiceGroceryParser
import com.example.util.rememberVoiceSpeechController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditStorageItemDialog(
    initialItem: StorageItem? = null,
    availableCategories: List<String> = CATEGORIES.filter { it != "全部" },
    initialCategory: String = CategoryCatalog.CATEGORY_OTHER,
    customCategoryIcons: Map<String, String> = CategoryCatalog.customIconRegistry,
    onAddCustomCategory: ((String, String) -> Result<String>)? = null,
    lang: AppLanguage = AppLanguage.ZH,
    // v54.20：存放商品到期日（本地 only）；編輯時帶入現有到期日
    initialExpiryDateMillis: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        category: String,
        quantity: Int,
        unit: String,
        notes: String,
        // v54.20：回傳到期日毫秒（null = 冇設定／已清除）
        expiryDateMillis: Long?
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
    var quantityText by remember { mutableStateOf((initialItem?.quantity ?: 1).toString()) }
    var unit by remember { mutableStateOf(initialItem?.let { Strings.normalizeUnit(it.unit) } ?: "個") }
    var notes by remember { mutableStateOf(initialItem?.notes ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var showInlineCustomCatDialog by remember { mutableStateOf(false) }
    // v54.20：到期日狀態（本地 only）
    var expiryDateMillis by remember { mutableStateOf<Long?>(initialExpiryDateMillis) }
    var showExpiryDatePickerDialog by remember { mutableStateOf(false) }
    val expiryDateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()) }

    val isEditing = initialItem != null
    val parsedQuantity = (quantityText.toIntOrNull() ?: 0).coerceIn(0, 99999)

    val voiceController = rememberVoiceSpeechController(
        lang = lang,
        onResult = { spokenText ->
            val parsed = VoiceGroceryParser.parseSingleItem(spokenText, category)
            name = parsed.name
            nameError = false
            if (!isEditing) {
                if (parsed.quantity > 1) quantityText = parsed.quantity.toString()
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CatFrozenColors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Package,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (isEditing) Strings.editStorageDialogTitle(lang) else Strings.addStorageDialogTitle(lang),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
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
                // Item Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 100) {
                            name = it
                            if (it.isNotBlank()) {
                                nameError = false
                            }
                        }
                    },
                    label = { Text(Strings.storageItemNameLabel(lang)) },
                    placeholder = { Text(Strings.storageItemNamePlaceholder(lang)) },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(if (lang == AppLanguage.EN) "Please enter item name" else "請輸入商品名稱") }
                    } else if (voiceController.isListening) {
                        {
                            Text(
                                text = voiceController.partialText.ifBlank { Strings.voiceListening(lang) },
                                color = CatMeatColors.accent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else null,
                    trailingIcon = {
                        IconButton(
                            onClick = { voiceController.toggleListening() },
                            modifier = Modifier.testTag("storage_dialog_voice_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    // v54.54：語音輸入 icon 圓底轉紫色（全 app 一致；聆聽中保持紅底）
                                    .background(if (voiceController.isListening) CrimsonSolid else PlumSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (voiceController.isListening) LucideIcons.SquareStop else LucideIcons.Mic,
                                    contentDescription = if (voiceController.isListening) Strings.voiceStopDesc(lang) else Strings.voiceInputDesc(lang),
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
                        unfocusedBorderColor = if (voiceController.isListening) CrimsonSolid else InputLightGrayBorder,
                        focusedBorderColor = if (voiceController.isListening) CrimsonSolid else CatFrozenColors.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storage_item_name_input")
                )

                // Category Chips (所屬種類 - 系統分類 / 自訂分類)
                Column {
                    Text(
                        text = Strings.storageCategoryLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                                        fontSize = 14.sp,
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
                                modifier = Modifier.testTag("storage_chip_category_$cat")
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
                                        fontSize = 14.sp,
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
                                    borderColor = InputLightGrayBorder,
                                    borderWidth = 1.dp
                                ),
                                modifier = Modifier.testTag("storage_dialog_add_custom_category_chip")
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
                                        modifier = Modifier.fillMaxWidth()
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
                                                    .clickable { newCatIconKey = option.key },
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
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = OnCoralCTA)
                                ) {
                                    Text(Strings.addCategoryBtn(lang), fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    }
                }

                // Quantity Stepper + Direct Editable Field
                Column {
                    Text(
                        text = Strings.storageQuantityLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DarkButtonNeutral)
                                .clickable {
                                    val next = (parsedQuantity - 1).coerceAtLeast(0)
                                    quantityText = next.toString()
                                }
                                .testTag("storage_qty_decrease_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Minus,
                                contentDescription = Strings.decrease(lang),
                                tint = OnDarkButtonNeutral,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }.take(5)
                                quantityText = digits
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = DarkCardElevated,
                                focusedContainerColor = DarkCardElevated,
                                unfocusedBorderColor = InputLightGrayBorder,
                                focusedBorderColor = CatFrozenColors.accent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("storage_item_qty_input")
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CoralCTA)
                                .clickable {
                                    val next = (parsedQuantity + 1).coerceAtMost(99999)
                                    quantityText = next.toString()
                                }
                                .testTag("storage_qty_increase_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Plus,
                                contentDescription = Strings.increase(lang),
                                tint = OnCoralCTA,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Unit Picker
                Column {
                    Text(
                        text = if (lang == AppLanguage.EN) "Unit" else "單位",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                                        fontSize = 14.sp,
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
                                modifier = Modifier.testTag("storage_chip_unit_$u")
                            )
                        }
                    }
                }

                // Optional Notes / Location
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text(Strings.notes(lang)) },
                    placeholder = { Text(Strings.storageNotesPlaceholder(lang)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = CatFrozenColors.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storage_item_notes_input")
                )

                // v54.20：到期日（選填，本地 only，唔經 Firestore）
                val expiryStatus = expiryDateMillis?.let { expiryStatusForMillis(it) } ?: ExpiryStatus.NONE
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
                        .testTag("storage_dialog_expiry_date_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showExpiryDatePickerDialog = true }
                                .testTag("storage_dialog_expiry_date_row"),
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
                                            val d = expiryDateMillis?.let { daysUntilExpiryMillis(it) } ?: 0
                                            if (d == 0) {
                                                if (lang == AppLanguage.EN) " (Due today)" else "（今天到期）"
                                            } else {
                                                if (lang == AppLanguage.EN) " (Due in ${d}d)" else "（剩 ${d} 天到期）"
                                            }
                                        }
                                        ExpiryStatus.NORMAL -> {
                                            val d = expiryDateMillis?.let { daysUntilExpiryMillis(it) } ?: 0
                                            if (lang == AppLanguage.EN) " (${d}d left)" else "（還有 $d 天）"
                                        }
                                        ExpiryStatus.NONE -> ""
                                    }
                                    Text(
                                        text = expiryDateMillis?.let { "${expiryDateFormat.format(Date(it))}$statusSuffix" }
                                            ?: Strings.expiryNotSet(lang),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (expiryDateMillis != null) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (expiryStatus == ExpiryStatus.EXPIRED || expiryStatus == ExpiryStatus.EXPIRING_SOON) {
                                            expiryAccentColor
                                        } else if (expiryDateMillis != null) {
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
                                    text = if (expiryDateMillis != null) "變更" else "設定",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Quick preset chips (+3d, +7d, +14d, Clear)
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
                                            expiryDateMillis = cal.timeInMillis
                                        }
                                        .testTag("storage_chip_expiry_plus_$daysOffset")
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "+${daysOffset}d" else "+${daysOffset}天",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = OnDarkButtonNeutral,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (expiryDateMillis != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CrimsonSolid.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, CrimsonSolid),
                                    modifier = Modifier
                                        .clickable { expiryDateMillis = null }
                                        .testTag("storage_chip_expiry_clear")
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
                    .testTag("storage_dialog_cancel_btn")
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                        return@Button
                    }
                    onConfirm(
                        name.trim(),
                        category,
                        parsedQuantity,
                        unit,
                        notes.trim(),
                        expiryDateMillis
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("storage_dialog_confirm_btn")
            ) {
                Text(
                    text = if (isEditing) (if (lang == AppLanguage.EN) "Save" else "儲存變更")
                    else (if (lang == AppLanguage.EN) "Add" else "新增商品"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )

    // v54.20：共用 AddEditItemDialog 嘅深色日期選擇器
    if (showExpiryDatePickerDialog) {
        DarkCalendarDatePickerDialog(
            initialDate = expiryDateMillis?.let { Date(it) } ?: Date(),
            titleText = Strings.selectExpiryDateTitle(lang),
            lang = lang,
            onDismiss = { showExpiryDatePickerDialog = false },
            onConfirm = { picked ->
                expiryDateMillis = picked.time
                showExpiryDatePickerDialog = false
            }
        )
    }
}
