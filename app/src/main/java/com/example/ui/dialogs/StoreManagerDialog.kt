package com.example.ui.dialogs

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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StoreTag
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.components.StoreTagBadge
import com.example.util.AppLanguage
import com.example.util.Strings

// 店舖管理：新增／修改／刪除店舖名同代表色
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreManagerDialog(
    storeTags: List<StoreTag>,
    lang: AppLanguage = AppLanguage.ZH,
    onAddStore: (String, String) -> Unit,
    onUpdateStore: (String, String, String) -> Unit,
    onDeleteStore: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingOldName by remember { mutableStateOf<String?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var colorInput by remember { mutableStateOf(StoreTag.COLOR_CHOICES.first()) }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("store_manager_dialog")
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
                    imageVector = LucideIcons.Tag,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = if (lang == AppLanguage.EN) "Manage/Add Stores" else "管理/新增商店",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.X,
                    contentDescription = Strings.close(lang),
                    tint = WarmSandSubtext,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 新增／修改表單
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when {
                        editingOldName == null && lang == AppLanguage.EN -> "Add Store"
                        editingOldName == null -> "新增店舖"
                        lang == AppLanguage.EN -> "Edit Store"
                        else -> "修改店舖"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmSandSubtext
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(if (lang == AppLanguage.EN) "Store Name" else "店舖名稱") },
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
                        .testTag("store_name_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTag.COLOR_CHOICES.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = colorInput == hex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) WarmIvoryText else DarkWarmBorder,
                                    shape = CircleShape
                                )
                                .clickable { colorInput = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val trimmed = nameInput.trim()
                            if (trimmed.isNotBlank()) {
                                val old = editingOldName
                                if (old != null) {
                                    onUpdateStore(old, trimmed, colorInput)
                                } else {
                                    onAddStore(trimmed, colorInput)
                                }
                                editingOldName = null
                                nameInput = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralCTA,
                            contentColor = OnCoralCTA
                        ),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("store_save_btn")
                    ) {
                        // v54.65：新增掣加返「+」icon（同管理分類頁一致）
                        if (editingOldName == null) {
                            Icon(
                                imageVector = LucideIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                editingOldName == null && lang == AppLanguage.EN -> "Add"
                                editingOldName == null -> "新增"
                                lang == AppLanguage.EN -> "Save"
                                else -> "儲存修改"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (editingOldName != null) {
                        Button(
                            onClick = {
                                editingOldName = null
                                nameInput = ""
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CloseCancelButtonBg,
                                contentColor = OnCloseCancelButton
                            ),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text(if (lang == AppLanguage.EN) "Cancel Edit" else "取消修改", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            // 現有店舖
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                storeTags.forEach { tag ->
                    val color = Color(android.graphics.Color.parseColor(tag.displayColorHex()))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DarkCardElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StoreTagBadge(
                                text = tag.name,
                                backgroundColor = color,
                                fontSize = 13.sp,
                                height = 30.dp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    editingOldName = tag.name
                                    nameInput = tag.name
                                    colorInput = tag.displayColorHex()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Pencil,
                                    contentDescription = null,
                                    tint = PlumSolid,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (editingOldName == tag.name) {
                                        editingOldName = null
                                        nameInput = ""
                                    }
                                    onDeleteStore(tag.name)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Trash2,
                                    contentDescription = null,
                                    tint = CrimsonSolid,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismiss,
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
    }
}
