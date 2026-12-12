package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.51：管理／新增清單（由首頁搬入「我的」頁）。
 * 列出所有清單：撳列名打開該清單；每列有編輯／刪除／多人協力；底部有新增清單掣。
 */
@Composable
fun ManageListsDialog(
    lists: List<ShoppingList>,
    selectedListId: String?,
    lang: AppLanguage,
    onSelectList: (String) -> Unit,
    onCreateList: () -> Unit,
    onEditList: (ShoppingList) -> Unit,
    onDeleteList: (ShoppingList) -> Unit,
    onCollaborateList: (ShoppingList) -> Unit,
    onDismiss: () -> Unit
) {
    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v54.52：標題前加返個 icon（ShoppingBag 圓底，同「我的」頁入口 icon 一樣）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(OceanBlueSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.ShoppingBag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.manageListsTitle(lang),
                    fontSize = 19.sp,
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
                            contentDescription = null,
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = Strings.manageListsHint(lang),
                fontSize = 13.sp,
                color = WarmSandSubtext
            )

            if (lists.isEmpty()) {
                Text(
                    text = Strings.noListsYetHint(lang),
                    fontSize = 14.sp,
                    color = WarmSandSubtext,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                lists.forEach { list ->
                    val isSelected = list.id == selectedListId
                    val chipColor = try {
                        Color(android.graphics.Color.parseColor(list.colorHex))
                    } catch (_: Exception) {
                        PlumSolid
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) DarkCardElevated else DarkCardSurface)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectList(list.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("manage_list_row_${list.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(chipColor)
                        )
                        Text(
                            text = list.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmIvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (list.isShared) {
                            Icon(
                                imageVector = LucideIcons.Users,
                                contentDescription = Strings.collaborateShort(lang),
                                tint = WarmSandSubtext,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(
                            onClick = { onEditList(list) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Pencil,
                                contentDescription = Strings.editListShort(lang),
                                tint = WarmIvoryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteList(list) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Trash2,
                                contentDescription = Strings.deleteListShort(lang),
                                tint = CrimsonSolid,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onCollaborateList(list) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            // v54.54：多人協力掣轉藍色圓底＋白色圖案（同「我的」頁入口一致）
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(OceanBlueSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Users,
                                    contentDescription = Strings.collaborateShort(lang),
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)
            Button(
                onClick = onCreateList,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBlueSolid,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_lists_add_btn")
            ) {
                Icon(
                    imageVector = LucideIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = Strings.createNewList(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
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
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
