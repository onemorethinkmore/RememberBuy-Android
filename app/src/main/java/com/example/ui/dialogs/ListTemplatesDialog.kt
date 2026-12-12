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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.repository.ListTemplate
import com.example.data.repository.ListTemplatePresets
import com.example.data.repository.ListTemplateStore
import com.example.data.repository.TemplateItem
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardElevated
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
                ListTemplatePresets.ALL.forEach { template ->
                    TemplateRow(
                        template = template,
                        lang = lang,
                        onApply = { applyingTemplate = template },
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
