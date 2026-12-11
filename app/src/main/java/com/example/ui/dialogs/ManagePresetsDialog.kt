package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PresetItem
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.ui.viewmodel.CATEGORIES
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.Strings
import java.util.UUID

private val QUICK_EMOJIS = listOf(
    "🥛", "🥚", "🍞", "🍎", "🥬", "🥩", "☕", "🧻",
    "🧴", "🧀", "🍌", "🍪", "🧃", "🍜", "🧼", "🍺",
    "🍚", "🛒", "🥐", "🍗", "🐟", "🥤", "🍯", "🥫"
)

private val PRESET_COMMON_UNITS = listOf("個", "隻", "排", "瓶", "盒", "包", "份", "克", "罐", "條", "串", "袋", "斤", "公斤", "磅")

@Composable
fun ManagePresetsDialog(
    presets: List<PresetItem>,
    availableCategories: List<String> = CATEGORIES.filter { it != "全部" },
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAddPreset: (PresetItem) -> Unit,
    onUpdatePreset: (PresetItem) -> Unit,
    onDeletePreset: (String) -> Unit,
    onResetPresets: () -> Unit
) {
    var editingPreset by remember { mutableStateOf<PresetItem?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("manage_presets_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v54.52：標題前加返個 icon（SlidersHorizontal 圓底，同「我的」頁入口 icon 一樣）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(OceanBlueSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.SlidersHorizontal,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.managePresetsTitle(lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Strings.managePresetsSubtitle(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_presets_dialog")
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            isAddingNew = true
                            editingPreset = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralCTA,
                            contentColor = OnCoralCTA
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("add_preset_button")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Strings.addPresetBtn(lang), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showResetConfirm = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkButtonNeutral,
                            contentColor = OnDarkButtonNeutral
                        ),
                        modifier = Modifier.testTag("reset_presets_button")
                    ) {
                        Icon(
                            imageVector = LucideIcons.RotateCcw,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Strings.resetToDefault(lang), style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp), fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (presets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) "No quick presets configured." else "目前沒有快捷品項，可點擊上方按鈕新增或恢復預設。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(presets, key = { it.id }) { preset ->
                            PresetRowItem(
                                preset = preset,
                                lang = lang,
                                onEdit = { editingPreset = preset },
                                onDelete = { onDeletePreset(preset.id) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("done_presets_button"),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(Strings.close(lang), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), fontWeight = FontWeight.Bold)
                }
            }
    }

    if (isAddingNew || editingPreset != null) {
        val targetPreset = editingPreset
        PresetEditDialog(
            preset = targetPreset,
            availableCategories = availableCategories,
            lang = lang,
            onDismiss = {
                isAddingNew = false
                editingPreset = null
            },
            onSave = { updated ->
                if (targetPreset == null) {
                    onAddPreset(updated)
                } else {
                    onUpdatePreset(updated)
                }
                isAddingNew = false
                editingPreset = null
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = StationeryCard,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = Strings.resetToDefault(lang),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (lang == AppLanguage.EN)
                        "Are you sure you want to restore the 8 default HK grocery quick presets? Your custom modifications will be reset."
                    else
                        "確定要恢復預設的 8 種常用商品快捷嗎？此操作將覆寫您目前的自訂快捷設定。"
                )
            },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showResetConfirm = false },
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
                        onResetPresets()
                        showResetConfirm = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonSolid,
                        contentColor = Color.White
                    )
                ) {
                    Text(Strings.confirm(lang), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun PresetRowItem(
    preset: PresetItem,
    lang: AppLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 14.dp,
                elevation = 3.dp,
                containerColor = DarkCardElevated,
                borderColor = DarkWarmBorder
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StationeryCard)
                    .border(1.dp, DarkWarmBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = preset.emoji, fontSize = 21.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val pCatColors = categoryColorScheme(preset.category)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pCatColors.solidDeep
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Strings.categoryIcon(preset.category),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = Strings.category(preset.category, lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${Strings.itemUnit(lang)}: ${Strings.unit(preset.unit, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (preset.estimatedPrice != null && preset.estimatedPrice > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "約 HK$${String.format("%.1f", preset.estimatedPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = com.example.ui.theme.BurntTerracotta
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(OceanBlueSolid)
                        .clickable(onClick = onEdit)
                        .testTag("edit_preset_${preset.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Pencil,
                        contentDescription = Strings.editItem(lang),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CrimsonSolid)
                        .clickable(onClick = onDelete)
                        .testTag("delete_preset_${preset.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Trash2,
                        contentDescription = Strings.delete(lang),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetEditDialog(
    preset: PresetItem?,
    availableCategories: List<String> = CATEGORIES.filter { it != "全部" },
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (PresetItem) -> Unit
) {
    val isEdit = preset != null
    var name by remember { mutableStateOf(preset?.name ?: "") }
    var emoji by remember { mutableStateOf(preset?.emoji ?: "🛒") }
    var category by remember {
        mutableStateOf(
            preset?.let { Strings.normalizeCategory(it.category, it.name) }
                ?: CategoryCatalog.CATEGORY_OTHER
        )
    }
    var unit by remember { mutableStateOf(preset?.let { Strings.normalizeUnit(it.unit) } ?: "個") }
    var priceText by remember {
        mutableStateOf(preset?.estimatedPrice?.let { if (it > 0) String.format("%.1f", it) else "" } ?: "")
    }

    var categoryExpanded by remember { mutableStateOf(false) }
    var isNameError by remember { mutableStateOf(false) }

    val categories = remember(availableCategories, category) {
        (availableCategories.filter { it != "全部" } + category)
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "全部" }
            .distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StationeryCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEdit) Strings.editPresetTitle(lang) else Strings.newPresetTitle(lang),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = Strings.selectEmoji(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QUICK_EMOJIS.forEach { em ->
                            val isSelected = em == emoji
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) CoralCTA
                                        else DarkButtonNeutral
                                    )
                                    .clickable { emoji = em },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = em, fontSize = 20.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) {
                            isNameError = false
                        }
                    },
                    label = { Text(Strings.itemName(lang)) },
                    placeholder = { Text(if (lang == AppLanguage.EN) "e.g. Milk, Eggs, Bread" else "例如：鮮奶、雞蛋、吐司") },
                    isError = isNameError,
                    supportingText = if (isNameError) {
                        { Text(if (lang == AppLanguage.EN) "Item name cannot be empty" else "商品名稱不能為空") }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = Strings.category(category, lang),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(Strings.itemCategory(lang)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Strings.categoryIcon(category),
                                contentDescription = null,
                                tint = categoryColorScheme(category).solidDeep,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = DarkCardElevated,
                            focusedContainerColor = DarkCardElevated,
                            unfocusedBorderColor = DarkWarmBorder
                        ),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                        containerColor = StationeryCard
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(Strings.category(cat, lang)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Strings.categoryIcon(cat),
                                        contentDescription = null,
                                        tint = categoryColorScheme(cat).solidDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = Strings.itemUnit(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PRESET_COMMON_UNITS.forEach { u ->
                            val isSelected = u == unit
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) CoralCTA else DarkButtonNeutral,
                                modifier = Modifier.clickable { unit = u }
                            ) {
                                Text(
                                    text = Strings.unit(u, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) OnCoralCTA else OnDarkButtonNeutral,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(Strings.estPrice(lang)) },
                    placeholder = { Text("0.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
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
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        isNameError = true
                        return@Button
                    }
                    val price = priceText.toDoubleOrNull()
                    val result = PresetItem(
                        id = preset?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        category = category,
                        unit = unit.ifBlank { "個" },
                        estimatedPrice = price,
                        emoji = emoji
                    )
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text(Strings.save(lang), fontWeight = FontWeight.Bold)
            }
        }
    )
}
