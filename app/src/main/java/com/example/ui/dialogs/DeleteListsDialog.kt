package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingList
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

@Composable
fun DeleteListsDialog(
    lists: List<ShoppingList>,
    currentListId: String?,
    lang: AppLanguage = AppLanguage.ZH,
    onDismiss: () -> Unit,
    onConfirmDelete: (Set<String>) -> Unit
) {
    var selectedIds by remember(lists, currentListId) {
        val initial = if (currentListId != null && lists.any { it.id == currentListId }) {
            setOf(currentListId)
        } else {
            emptySet()
        }
        mutableStateOf(initial)
    }

    val allSelected = lists.isNotEmpty() && selectedIds.size == lists.size

    StandardNavDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCardSurface,
        surfaceModifier = Modifier.testTag("delete_lists_dialog")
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
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CrimsonSolid),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Trash2,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (lang == AppLanguage.EN) "Delete Shopping Lists" else "刪除記住買清單",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                Text(
                    text = if (lang == AppLanguage.EN) {
                        "Select one or multiple lists to delete"
                    } else {
                        "可勾選一個或多個清單一次刪除"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                // Header count + Select All / Deselect All toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == AppLanguage.EN) {
                            "Selected ${selectedIds.size} / ${lists.size}"
                        } else {
                            "已選取 ${selectedIds.size} / ${lists.size} 個清單"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedIds.isNotEmpty()) CrimsonSolid else WarmSandSubtext
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DarkButtonNeutral,
                        modifier = Modifier
                            .clickable {
                                selectedIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    lists.map { it.id }.toSet()
                                }
                            }
                            .testTag("delete_lists_toggle_all_btn")
                    ) {
                        Text(
                            text = if (allSelected) {
                                if (lang == AppLanguage.EN) "Deselect All" else "取消全選"
                            } else {
                                if (lang == AppLanguage.EN) "Select All" else "全選"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = OnDarkButtonNeutral,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Multi-select list rows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lists.forEach { list ->
                        val isChecked = list.id in selectedIds
                        val isDefaultDailyList = list.name == "日常採買清單" || list.name == "日常採購清單" || list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                        val displayName = if (isDefaultDailyList) Strings.defaultListName(lang) else list.name
                        val listDotColor = if (isDefaultDailyList && (list.colorHex == "#006C4C" || list.colorHex == "#B67C5E" || list.colorHex == "#1BCBF2" || list.colorHex.isBlank())) {
                            PlumSolid
                        } else {
                            try {
                                Color(android.graphics.Color.parseColor(list.colorHex))
                            } catch (_: Exception) {
                                PlumSolid
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isChecked) CrimsonSolid.copy(alpha = 0.08f) else DarkCardElevated,
                            border = BorderStroke(
                                width = if (isChecked) 1.5.dp else 1.dp,
                                color = if (isChecked) CrimsonSolid else DarkWarmBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (isChecked) {
                                        selectedIds - list.id
                                    } else {
                                        selectedIds + list.id
                                    }
                                }
                                .testTag("delete_list_option_${list.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Check indicator
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isChecked) CrimsonSolid else Color.White)
                                        .border(
                                            width = 1.6.dp,
                                            color = if (isChecked) CrimsonSolid else DarkWarmBorder,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = LucideIcons.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                // List color dot
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(listDotColor)
                                )

                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = WarmIvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (list.isShared) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = OceanBlueSolid.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.EN) "Shared" else "協作",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = OceanBlueSolid,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (list.id == currentListId) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = listDotColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.EN) "Current" else "使用中",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                            color = listDotColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Warning hint
                Text(
                    text = if (lang == AppLanguage.EN) {
                        "Items inside the selected list(s) will also be permanently removed."
                    } else {
                        "提醒：所選清單內的商品將一併移除且無法復原。"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = WarmSandSubtext
                )
        }

        HorizontalDivider(color = DarkWarmBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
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
                    .testTag("cancel_delete_list_btn")
            ) {
                Text(Strings.cancel(lang), fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (selectedIds.isNotEmpty()) {
                        onConfirmDelete(selectedIds)
                    }
                },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonSolid,
                    contentColor = Color.White,
                    disabledContainerColor = CrimsonSolid.copy(alpha = 0.35f),
                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_list_btn")
            ) {
                Icon(
                    imageVector = LucideIcons.Trash2,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (lang == AppLanguage.EN) {
                        "Delete (${selectedIds.size})"
                    } else {
                        "確定刪除 (${selectedIds.size})"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
