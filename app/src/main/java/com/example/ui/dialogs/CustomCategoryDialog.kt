package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.categoryColorScheme
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.Strings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCategoryDialog(
    customCategories: List<String>,
    customCategoryIcons: Map<String, String> = CategoryCatalog.customIconRegistry,
    lang: AppLanguage = AppLanguage.ZH,
    onAddCategory: (String, String) -> Result<String>,
    onUpdateCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit,
    onSelectCategory: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var inputName by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf(CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var editingIconForCategory by remember { mutableStateOf<String?>(null) }

    fun submitNewCategory() {
        val trimmed = inputName.trim()
        if (trimmed.isBlank()) {
            inputError = if (lang == AppLanguage.EN) "Please enter a category name" else "請輸入分類名稱"
            return
        }
        onAddCategory(trimmed, selectedIconKey).onSuccess { added ->
            inputName = ""
            selectedIconKey = CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY
            inputError = null
            keyboardController?.hide()
            val msg = if (lang == AppLanguage.EN) "Added category \"$added\"" else "已新增分類「$added」"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            inputError = err.message ?: if (lang == AppLanguage.EN) "Unable to add category" else "無法新增分類"
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("custom_category_dialog")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PlumSolid),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryCatalog.iconForKey(selectedIconKey),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Strings.manageCategoriesTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                Text(
                    text = Strings.manageCategoriesSubtitle(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandSubtext
                )
            }
            IconButton(
                onClick = onDismiss,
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
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = {
                        if (it.length <= 20) {
                            inputName = it
                            inputError = null
                        }
                    },
                    label = { Text(Strings.newCategoryInputLabel(lang)) },
                    placeholder = { Text(Strings.newCategoryPlaceholder(lang)) },
                    leadingIcon = {
                        Icon(
                            imageVector = CategoryCatalog.iconForKey(selectedIconKey),
                            contentDescription = null,
                            tint = PlumSolid,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    isError = inputError != null,
                    supportingText = inputError?.let { msg -> { Text(msg, color = CrimsonSolid) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = PlumSolid
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNewCategory() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            val isChosen = selectedIconKey == option.key
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChosen) PlumSolid else DarkCardElevated)
                                    .border(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) PlumSolid else DarkWarmBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIconKey = option.key }
                                    .testTag("custom_icon_option_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = if (lang == AppLanguage.EN) option.labelEn else option.labelZh,
                                    tint = if (isChosen) Color.White else WarmIvoryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { submitNewCategory() },
                    enabled = inputName.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralCTA,
                        contentColor = OnCoralCTA,
                        disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                        disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_add_btn")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Strings.addCategoryBtn(lang), fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = DarkWarmBorder)

                Text(
                    text = Strings.builtInCategoriesHeader(lang),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmSandSubtext
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryCatalog.ITEM_CATEGORIES.forEach { cat ->
                        val catColors = categoryColorScheme(cat)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = catColors.solidDeep,
                            modifier = Modifier.then(
                                if (onSelectCategory != null) {
                                    Modifier.clickable {
                                        onSelectCategory(cat)
                                        onDismiss()
                                    }
                                } else Modifier
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Strings.categoryIcon(cat, customCategoryIcons),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = Strings.category(cat, lang),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Text(
                    text = Strings.customCategoriesHeader(lang),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmSandSubtext
                )

                if (customCategories.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkCardElevated,
                        border = BorderStroke(1.dp, DarkWarmBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = Strings.noCustomCategoriesHint(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        customCategories.forEach { customCat ->
                            val catColors = categoryColorScheme(customCat)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DarkCardElevated,
                                border = BorderStroke(1.dp, catColors.solidDeep.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (onSelectCategory != null) {
                                            Modifier.clickable {
                                                onSelectCategory(customCat)
                                                onDismiss()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("custom_category_row_$customCat")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(catColors.solidDeep)
                                                .clickable { editingIconForCategory = customCat }
                                                .testTag("edit_custom_category_icon_$customCat"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Strings.categoryIcon(customCat, customCategoryIcons),
                                                contentDescription = Strings.selectCategoryIconLabel(lang),
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = customCat,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = WarmIvoryText
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCategory(customCat) },
                                        modifier = Modifier.testTag("delete_custom_category_$customCat")
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Trash2,
                                            contentDescription = Strings.delete(lang),
                                            tint = CrimsonSolid,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }

        HorizontalDivider(color = DarkWarmBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("custom_category_close_btn")
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        }
    }

    editingIconForCategory?.let { targetCat ->
        val currentKey = customCategoryIcons[targetCat] ?: CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY
        AlertDialog(
            onDismissRequest = { editingIconForCategory = null },
            containerColor = StationeryCard,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (lang == AppLanguage.EN) "Change Icon: $targetCat" else "更換「$targetCat」圖示",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
            },
            text = {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryCatalog.CUSTOM_ICON_OPTIONS.forEach { option ->
                        val isChosen = currentKey == option.key
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isChosen) PlumSolid else DarkCardElevated)
                                .border(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) PlumSolid else DarkWarmBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onUpdateCategoryIcon(targetCat, option.key)
                                    editingIconForCategory = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = if (lang == AppLanguage.EN) option.labelEn else option.labelZh,
                                tint = if (isChosen) Color.White else WarmIvoryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { editingIconForCategory = null },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
