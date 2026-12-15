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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.repository.ListTemplate
import com.example.data.repository.ListTemplatePresets
import com.example.data.repository.ListTemplateStore
import com.example.data.repository.PresetTemplateOverrides
import com.example.data.repository.TemplateItem
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.58 清單範本（入口：第 3 頁「掃描與工具」工具格）：
 * 預設範本（打邊爐／BBQ／去旅行／搬屋）一撳成套加入揀好嘅清單，
 * 同名未買商品唔重複；目前清單可以儲存做自訂範本（只存本地），
 * 自訂範本可以套用同刪除。
 * v54.65：預設範本可以編輯（本地覆寫，可還原原版）；揀加入邊個清單
 * 嗰步可以去「管理/新增清單」新增清單，返嚟再揀新清單。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListTemplatesDialog(
    lang: AppLanguage,
    lists: List<ShoppingList>,
    selectedListId: String?,
    currentListName: String,
    currentListItems: List<ShoppingItem>,
    onApply: (template: ListTemplate, targetListId: String) -> Unit,
    // v54.65：揀清單嗰步「新增清單」→ 開管理/新增清單頁（疊喺範本視窗上面）
    onManageLists: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { ListTemplateStore(context.applicationContext) }
    var customTemplates by remember { mutableStateOf(store.loadCustom()) }
    var applyingTemplate by remember { mutableStateOf<ListTemplate?>(null) }
    var targetListId by remember(selectedListId) {
        mutableStateOf(selectedListId ?: lists.firstOrNull()?.id)
    }
    var newTemplateName by remember { mutableStateOf("") }
    var deletingTemplate by remember { mutableStateOf<ListTemplate?>(null) }
    // v54.65：預設範本本地覆寫（編輯過嘅版本）＋正在編輯邊個預設範本
    var presetOverrides by remember { mutableStateOf(store.loadPresetOverrides()) }
    var editingPreset by remember { mutableStateOf<ListTemplate?>(null) }
    val effectivePresets = PresetTemplateOverrides.merge(ListTemplatePresets.ALL, presetOverrides)

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 標題行（icon 圓底＋標題＋圓灰底 X，同其他頁一致）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Bookmark,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = Strings.templatesTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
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

            Text(
                text = Strings.templatesHint(lang),
                fontSize = 13.sp,
                color = WarmSandSubtext
            )

            val toApply = applyingTemplate
            if (toApply != null) {
                // 揀加入邊個清單
                Text(
                    text = "${toApply.name} · ${Strings.templateChooseList(lang)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                if (lists.isEmpty()) {
                    Text(
                        text = Strings.templateNoLists(lang),
                        fontSize = 14.sp,
                        color = WarmSandSubtext
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lists.forEach { list ->
                            val selected = targetListId == list.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) EmeraldSolid else DarkCardElevated)
                                    .border(
                                        1.dp,
                                        if (selected) EmeraldSolid else DarkWarmBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { targetListId = list.id }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                    .testTag("template_target_${list.id}")
                            ) {
                                Text(
                                    text = list.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else WarmIvoryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                // v54.65：冇啱嘅清單可以即刻去新增（管理/新增清單頁），
                // 新增完返嚟呢度，新清單會出現喺上面俾佢揀
                Button(
                    onClick = onManageLists,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkCardElevated,
                        contentColor = WarmIvoryText
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("template_new_list_btn")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.templateNewList(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val target = targetListId
                            if (target != null) {
                                onApply(toApply, target)
                                applyingTemplate = null
                            }
                        },
                        enabled = targetListId != null,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSolid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("template_apply_confirm_btn")
                    ) {
                        Text(
                            text = Strings.templateApply(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { applyingTemplate = null },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloseCancelButtonBg,
                            contentColor = OnCloseCancelButton
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = Strings.close(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                // 預設範本
                Text(
                    text = Strings.templatesPresetSection(lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                effectivePresets.forEach { template ->
                    TemplateRow(
                        template = template,
                        lang = lang,
                        onApply = { applyingTemplate = template },
                        onEdit = { editingPreset = template },
                        onDelete = null
                    )
                }

                // 自訂範本
                Text(
                    text = Strings.templatesCustomSection(lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                if (customTemplates.isEmpty()) {
                    Text(
                        text = Strings.templatesCustomEmpty(lang),
                        fontSize = 13.sp,
                        color = WarmSandSubtext
                    )
                } else {
                    customTemplates.forEach { template ->
                        TemplateRow(
                            template = template,
                            lang = lang,
                            onApply = { applyingTemplate = template },
                            onDelete = { deletingTemplate = template }
                        )
                    }
                }

                // 將目前清單儲存做範本（只存未買商品）
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = Strings.templateSaveCurrent(lang) +
                        if (currentListName.isNotBlank()) "（$currentListName）" else "",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newTemplateName,
                        onValueChange = { newTemplateName = it.take(30) },
                        label = { Text(Strings.templateNameLabel(lang), fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("template_name_input")
                    )
                    Button(
                        onClick = {
                            val name = newTemplateName.trim()
                            val items = currentListItems
                                .filter { !it.isPurchased && it.name.isNotBlank() }
                                .map {
                                    TemplateItem(
                                        name = it.name.trim(),
                                        category = it.category,
                                        quantity = it.quantity.coerceAtLeast(1),
                                        unit = it.unit.ifBlank { "個" }
                                    )
                                }
                            when {
                                name.isBlank() -> Toast.makeText(
                                    context, Strings.templateNameRequired(lang),
                                    Toast.LENGTH_SHORT
                                ).show()
                                items.isEmpty() -> Toast.makeText(
                                    context, Strings.templateCurrentEmpty(lang),
                                    Toast.LENGTH_SHORT
                                ).show()
                                else -> {
                                    val updated = customTemplates +
                                        ListTemplate(name = name, items = items)
                                    customTemplates = updated
                                    store.saveCustom(updated)
                                    newTemplateName = ""
                                    Toast.makeText(
                                        context, Strings.templateSavedMsg(lang, name),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSolid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("template_save_current_btn")
                    ) {
                        Text(
                            text = Strings.save(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // 底部「關閉」（最右，同其他頁一致）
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
            Spacer(modifier = Modifier.height(2.dp))
        }
    }

    // v54.65：編輯預設範本（存本地覆寫；還原預設就刪覆寫）
    editingPreset?.let { template ->
        PresetTemplateEditorDialog(
            template = template,
            hasOverride = presetOverrides.any { it.id == template.id },
            lang = lang,
            onSave = { edited ->
                store.savePresetOverride(edited)
                presetOverrides = store.loadPresetOverrides()
                editingPreset = null
                Toast.makeText(
                    context, Strings.templateEditSavedMsg(lang, template.name),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onReset = {
                store.clearPresetOverride(template.id)
                presetOverrides = store.loadPresetOverrides()
                editingPreset = null
            },
            onDismiss = { editingPreset = null }
        )
    }

    deletingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { deletingTemplate = null },
            title = { Text(Strings.delete(lang)) },
            text = { Text(Strings.templateDeleteConfirm(lang, template.name)) },
            confirmButton = {
                TextButton(onClick = { deletingTemplate = null }) {
                    Text(Strings.close(lang))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val updated = customTemplates.filter { it.id != template.id }
                    customTemplates = updated
                    store.saveCustom(updated)
                    deletingTemplate = null
                }) {
                    Text(Strings.delete(lang), color = Color(0xFFE31837))
                }
            }
        )
    }
}

@Composable
private fun TemplateRow(
    template: ListTemplate,
    lang: AppLanguage,
    onApply: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkCardElevated)
            .border(1.dp, DarkWarmBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("template_row_${template.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = template.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = Strings.templateItemCount(lang, template.items.size) + " · " +
                    template.items.take(4).joinToString("、") { it.name } +
                    if (template.items.size > 4) "…" else "",
                fontSize = 12.sp,
                color = WarmSandSubtext,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        // v54.65：預設範本「編輯」掣（喺加入清單左邊）
        if (onEdit != null) {
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkCardSurface,
                    contentColor = WarmIvoryText
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("template_edit_${template.id}")
            ) {
                Icon(LucideIcons.Pencil, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = Strings.templateEdit(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Button(
            onClick = onApply,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldSolid,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.testTag("template_apply_${template.id}")
        ) {
            Text(
                text = Strings.templateApply(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = LucideIcons.Trash2,
                    contentDescription = Strings.delete(lang),
                    tint = Color(0xFFE31837),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * v54.65 編輯預設範本：逐項改商品名／數量／單位／分類，可以新增／刪除商品；
 * 儲存做本地覆寫（唔改程式內置原版），有覆寫嗰陣可以「還原預設」。
 */
@Composable
private fun PresetTemplateEditorDialog(
    template: ListTemplate,
    hasOverride: Boolean,
    lang: AppLanguage,
    onSave: (ListTemplate) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var items by remember(template.id) { mutableStateOf(template.items) }

    fun updateItem(index: Int, transform: (TemplateItem) -> TemplateItem) {
        items = items.mapIndexed { i, item -> if (i == index) transform(item) else item }
    }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Pencil,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = Strings.templateEditTitle(lang, template.name),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEachIndexed { index, item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkCardElevated)
                            .border(1.dp, DarkWarmBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = item.name,
                                onValueChange = { v -> updateItem(index) { it.copy(name = v) } },
                                label = { Text(Strings.templateItemNameLabel(lang), fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("template_edit_item_name_$index")
                            )
                            IconButton(
                                onClick = { items = items.filterIndexed { i, _ -> i != index } },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("template_edit_item_delete_$index")
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Trash2,
                                    contentDescription = Strings.delete(lang),
                                    tint = Color(0xFFE31837),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = if (item.quantity > 0) item.quantity.toString() else "",
                                onValueChange = { v ->
                                    val qty = v.filter { it.isDigit() }.take(3).toIntOrNull() ?: 0
                                    updateItem(index) { it.copy(quantity = qty) }
                                },
                                label = { Text(Strings.templateQuantityLabel(lang), fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = item.unit,
                                onValueChange = { v -> updateItem(index) { it.copy(unit = v.take(6)) } },
                                label = { Text(Strings.templateUnitLabel(lang), fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = item.category,
                                onValueChange = { v -> updateItem(index) { it.copy(category = v.take(20)) } },
                                label = { Text(Strings.templateCategoryLabel(lang), fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    }
                }

                Button(
                    onClick = { items = items + TemplateItem() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkCardElevated,
                        contentColor = WarmIvoryText
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("template_edit_add_item_btn")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.templateAddItem(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasOverride) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("template_edit_reset_btn")
                    ) {
                        Text(
                            text = Strings.templateResetPreset(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = Strings.close(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = {
                        val cleaned = PresetTemplateOverrides.sanitizeItems(items)
                        if (cleaned.isEmpty()) {
                            Toast.makeText(
                                context, Strings.templateEditEmptyMsg(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            onSave(template.copy(items = cleaned))
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSolid,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("template_edit_save_btn")
                ) {
                    Text(
                        text = Strings.save(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
