package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.example.data.model.StoreTag
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.categoryColorScheme
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.51：首頁篩選器「更多」選擇視窗。
 * 商品種類／商店只喺首頁顯示「全部＋更多」，撳「更多」開呢個視窗揀，揀完首頁即刻出該篩選嘅貨品。
 * 視窗本身用返 StandardNavDialog（同掃描收據頁一樣嘅標題樣式：右邊 X 圓灰底、底部「取消」掣）。
 */
@Composable
private fun PickerHeader(
    title: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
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
}

@Composable
private fun PickerRow(
    label: String,
    iconBg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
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
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = WarmIvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun CategoryPickerDialog(
    categories: List<String>,
    selectedCategory: String,
    lang: AppLanguage,
    onSelectCategory: (String) -> Unit,
    onAddCustomCategory: () -> Unit,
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
            PickerHeader(title = Strings.categoryPickerTitle(lang), onDismiss = onDismiss)
            categories.forEach { cat ->
                val catColors = categoryColorScheme(cat)
                PickerRow(
                    label = Strings.category(cat, lang),
                    iconBg = if (cat == selectedCategory) catColors.accent else catColors.solidDeep,
                    icon = Strings.categoryIcon(cat),
                    isSelected = cat == selectedCategory,
                    onClick = {
                        onSelectCategory(cat)
                        onDismiss()
                    },
                    testTag = "category_picker_$cat"
                )
            }
            HorizontalDivider(color = DarkWarmBorder)
            // v54.63：改名「管理/新增分類」，icon 由「＋」轉做一支筆（跟管理商店行一樣）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAddCustomCategory() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("category_picker_add_custom"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Pencil,
                    contentDescription = null,
                    tint = WarmIvoryText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = Strings.manageAddCategoriesLabel(lang),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 10.dp)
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
}

@Composable
fun StorePickerDialog(
    storeTags: List<StoreTag>,
    selectedStoreFilter: String?,
    lang: AppLanguage,
    onSelectStore: (String?) -> Unit,
    onManageStores: () -> Unit,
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
            PickerHeader(title = Strings.storePickerTitle(lang), onDismiss = onDismiss)
            PickerRow(
                label = Strings.allStoresLabel(lang),
                iconBg = DarkCardElevated,
                icon = LucideIcons.Store,
                isSelected = selectedStoreFilter == null,
                onClick = {
                    onSelectStore(null)
                    onDismiss()
                },
                testTag = "store_picker_all"
            )
            storeTags.forEach { tag ->
                val tagColor = try {
                    Color(android.graphics.Color.parseColor(tag.displayColorHex()))
                } catch (_: Exception) {
                    DarkCardElevated
                }
                PickerRow(
                    label = tag.name,
                    iconBg = tagColor,
                    icon = LucideIcons.Store,
                    isSelected = selectedStoreFilter == tag.name,
                    onClick = {
                        onSelectStore(tag.name)
                        onDismiss()
                    },
                    testTag = "store_picker_${tag.name}"
                )
            }
            HorizontalDivider(color = DarkWarmBorder)
            // v54.63：改名「管理/新增商店」（原本店舖列建立／編輯／刪除掣搬入嚟）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onManageStores() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("store_picker_manage"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Pencil,
                    contentDescription = null,
                    tint = WarmIvoryText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (lang == AppLanguage.EN) "Manage/Add Stores" else "管理/新增商店",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 10.dp)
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
}
