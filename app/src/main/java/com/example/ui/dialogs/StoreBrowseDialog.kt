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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.StoreTag
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

// 店舖頁：按店舖睇商品（所有清單）
@Composable
fun StoreBrowseDialog(
    storeTags: List<StoreTag>,
    allItems: List<ShoppingItem>,
    allLists: List<ShoppingList>,
    lang: AppLanguage = AppLanguage.ZH,
    onManageStores: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStore by remember { mutableStateOf<String?>(null) }
    val storeItems: List<ShoppingItem> = when (val sel = selectedStore) {
        null -> emptyList()
        "" -> allItems.filter { it.storeName.isBlank() }
        else -> allItems.filter { it.storeName == sel }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("store_browse_dialog")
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
                    .background(Color(0xFFE31837)),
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
                text = if (lang == AppLanguage.EN) "Items by Store" else "各店舖的物品",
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                storeTags.forEach { tag ->
                    val count = allItems.count { it.storeName == tag.name }
                    val color = Color(android.graphics.Color.parseColor(tag.colorHex))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedStore == tag.name) color.copy(alpha = 0.14f) else DarkCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStore = tag.name }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Tag,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = WarmIvoryText
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(50), color = color) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "$count items" else "$count 件",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (selectedStore == tag.name) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                                contentDescription = null,
                                tint = WarmSandSubtext,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                val unassigned = allItems.count { it.storeName.isBlank() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedStore == "") Color(0xFF868E96).copy(alpha = 0.18f) else DarkCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedStore = "" }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF868E96)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Tag,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (lang == AppLanguage.EN) "No Store" else "未指定店舖",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = WarmIvoryText
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFF868E96)) {
                            Text(
                                text = if (lang == AppLanguage.EN) "$unassigned items" else "$unassigned 件",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (selectedStore != null) {
                HorizontalDivider(color = DarkWarmBorder)
                if (storeItems.isEmpty()) {
                    Text(
                        text = if (lang == AppLanguage.EN) "No items for this store yet." else "呢間店舖暫時冇商品。",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = WarmSandSubtext
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        storeItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DarkCardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.isPurchased) {
                                        Icon(
                                            imageVector = LucideIcons.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF18B26B),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .border(1.5.dp, WarmSandSubtext, CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textDecoration = if (item.isPurchased) TextDecoration.LineThrough else null
                                                ),
                                                color = if (item.isPurchased) Color(0xFF868E96) else WarmIvoryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.isPurchased) {
                                                Surface(shape = RoundedCornerShape(50), color = Color(0xFF868E96)) {
                                                    Text(
                                                        text = if (lang == AppLanguage.EN) "Bought" else "已購",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${item.quantity} ${Strings.unit(item.unit, lang)} · ${allLists.firstOrNull { it.id == item.listId }?.name ?: ""}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = WarmSandSubtext,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.price != null) {
                                        Text(
                                            text = "HK$${(item.price * item.quantity).toInt()}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                            color = if (item.isPurchased) Color(0xFF868E96) else CoralCTA
                                        )
                                    }
                                }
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
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            Button(
                onClick = onManageStores,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBlueSolid,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (lang == AppLanguage.EN) "Manage Stores" else "管理店舖", fontWeight = FontWeight.Bold)
            }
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
