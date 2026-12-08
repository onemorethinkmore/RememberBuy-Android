package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StorageItem
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CatFrozenColors
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.VividRedCTA
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.ui.theme.EmptyIconBg
import com.example.ui.viewmodel.CATEGORIES
import com.example.ui.viewmodel.ShoppingViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.AppLanguage
import com.example.util.Strings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StorageInventoryDialog(
    viewModel: ShoppingViewModel,
    // v54.20：由到期清單撳入時，直接開返嗰件存放商品嘅編輯框
    initialEditingItemId: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val storageUiState by viewModel.storageItemsState.collectAsState()
    val filteredItems by viewModel.filteredStorageItems.collectAsState()
    val selectedCategory by viewModel.storageCategoryFilter.collectAsState()
    val searchQuery by viewModel.storageSearchQuery.collectAsState()
    val availableCategories by viewModel.availableCategories.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()
    val customCategoryIcons by viewModel.customCategoryIcons.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    // v54.20：存放商品到期日（本地 only）
    val storageExpiries by viewModel.storageExpiries.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<StorageItem?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }

    // v54.20：由到期清單指定要編輯嘅存放商品時，資料一到就自動開編輯框
    LaunchedEffect(initialEditingItemId, storageUiState) {
        if (initialEditingItemId != null) {
            val items = (storageUiState as? UiState.Success)?.data.orEmpty()
            items.firstOrNull { it.id == initialEditingItemId }?.let { editingItem = it }
        }
    }

    errorMessage?.let { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearError()
    }

    val allStorageItems = (storageUiState as? UiState.Success)?.data ?: emptyList()
    val totalItemTypes = allStorageItems.size
    val totalQuantity = allStorageItems.sumOf { it.quantity }
    val outOfStockCount = allStorageItems.count { it.quantity == 0 }

    val groupedByCategory = remember(filteredItems, availableCategories) {
        val ordered = availableCategories.filter { it != "全部" }
        val byCat = filteredItems.groupBy { Strings.normalizeCategory(it.category, it.name) }
        buildList {
            ordered.forEach { cat ->
                val list = byCat[cat]
                if (!list.isNullOrEmpty()) add(cat to list)
            }
            byCat.keys.filter { it !in ordered }.forEach { extra ->
                val list = byCat[extra]
                if (!list.isNullOrEmpty()) add(extra to list)
            }
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("storage_inventory_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                // Header Row (matching TopAppBar Package icon)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CatFrozenColors.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Package,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = Strings.storageInventoryTitle(currentLanguage),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (currentLanguage == AppLanguage.EN) "Home stock & pantry quantities" else "記錄家中商品種類與即時存放數量",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier.testTag("storage_search_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (searchQuery.isNotBlank()) CoralCTA else AmberSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Search,
                                    contentDescription = if (currentLanguage == AppLanguage.EN) "Search stored items" else "搜尋存放商品",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_storage_dialog")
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
                                    contentDescription = Strings.close(currentLanguage),
                                    tint = OnCloseCancelButton,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = DarkWarmBorder)

                // Summary Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorageStatTile(
                        label = if (currentLanguage == AppLanguage.EN) "Item Types" else "存放種類",
                        value = "$totalItemTypes",
                        containerColor = OceanBlueSolid,
                        modifier = Modifier.weight(1f)
                    )
                    StorageStatTile(
                        label = if (currentLanguage == AppLanguage.EN) "Total Stock" else "總存放數量",
                        value = "$totalQuantity",
                        containerColor = EmeraldSolid,
                        modifier = Modifier.weight(1f)
                    )
                    StorageStatTile(
                        label = if (currentLanguage == AppLanguage.EN) "Out (0)" else "已用完 (0)",
                        value = "$outOfStockCount",
                        containerColor = if (outOfStockCount > 0) CrimsonSolid else CatFrozenColors.solidDeep,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Active Search Chip
                if (searchQuery.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AmberSolid.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AmberSolid),
                        modifier = Modifier
                            .clickable { showSearchDialog = true }
                            .testTag("storage_active_search_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(LucideIcons.Search, contentDescription = null, tint = AmberSolid, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (currentLanguage == AppLanguage.EN) "Search: $searchQuery" else "搜尋：$searchQuery",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = LucideIcons.X,
                                contentDescription = Strings.clearSearch(currentLanguage),
                                tint = WarmSandSubtext,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.setStorageSearchQuery("") }
                            )
                        }
                    }
                }

                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    availableCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        val catColors = categoryColorScheme(cat)
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setStorageCategoryFilter(cat) },
                            leadingIcon = if (cat != "全部") {
                                {
                                    Icon(
                                        imageVector = Strings.categoryIcon(cat, customCategoryIcons),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = Strings.category(cat, currentLanguage),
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
                                borderColor = Color.Transparent,
                                selectedBorderColor = Color.White.copy(alpha = 0.85f),
                                borderWidth = 0.dp,
                                selectedBorderWidth = 1.5.dp
                            ),
                            modifier = Modifier.testTag("storage_filter_$cat")
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showCustomCategoryDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = LucideIcons.Plus,
                                contentDescription = null,
                                tint = WarmIvoryText,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = Strings.addCustomCategoryShort(currentLanguage),
                                fontSize = 13.sp,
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
                            borderColor = DarkWarmBorder,
                            borderWidth = 1.dp
                        ),
                        modifier = Modifier.testTag("storage_add_custom_category_chip")
                    )
                }

                // Main Scrollable Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        storageUiState is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = CatFrozenColors.accent)
                            }
                        }
                        groupedByCategory.isEmpty() -> {
                            val isFilteredEmpty = searchQuery.isNotBlank() || selectedCategory != "全部"
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isFilteredEmpty) EmptyIconBg else CatFrozenColors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFilteredEmpty) LucideIcons.Search else LucideIcons.Package,
                                        contentDescription = null,
                                        tint = if (isFilteredEmpty) Color(0xFF6B7280) else Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (isFilteredEmpty) Strings.noMatchTitle(currentLanguage) else Strings.storageEmptyTitle(currentLanguage),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (currentLanguage == AppLanguage.EN) "Tap 'Add Item' below to record home stock!" else "點擊下方「新增商品」開始記錄家中存貨數量！",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmSandSubtext
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(
                                    items = groupedByCategory,
                                    key = { (cat, _) -> cat }
                                ) { (cat, categoryItems) ->
                                    StorageCategoryCard(
                                        category = cat,
                                        items = categoryItems,
                                        customCategoryIcons = customCategoryIcons,
                                        lang = currentLanguage,
                                        expiries = storageExpiries,
                                        onAdjustQty = { item, delta -> viewModel.adjustStorageQuantity(item, delta) },
                                        onEdit = { item -> editingItem = item },
                                        onAddToShoppingList = { item ->
                                            if (viewModel.addStorageItemToShoppingList(item)) {
                                                Toast.makeText(
                                                    context,
                                                    Strings.storageAddedToCartToast(item.name, currentLanguage),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onDelete = { item -> viewModel.deleteStorageItem(item.id, context) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = DarkWarmBorder)

                // Footer Actions（新增商品 + 關閉）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VividRedCTA,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("fab_add_storage_item")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Strings.addStorageItemBtn(currentLanguage), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloseCancelButtonBg,
                            contentColor = OnCloseCancelButton
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("storage_dialog_close_btn")
                    ) {
                        Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

    if (showAddDialog) {
        AddEditStorageItemDialog(
            initialItem = null,
            availableCategories = availableCategories.filter { it != "全部" },
            initialCategory = selectedCategory,
            customCategoryIcons = customCategoryIcons,
            onAddCustomCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            lang = currentLanguage,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, category, quantity, unit, notes, expiryDateMillis ->
                viewModel.addStorageItem(name, category, quantity, unit, notes, expiryDateMillis, context)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        AddEditStorageItemDialog(
            initialItem = item,
            availableCategories = availableCategories.filter { it != "全部" },
            initialCategory = item.category,
            customCategoryIcons = customCategoryIcons,
            onAddCustomCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            lang = currentLanguage,
            initialExpiryDateMillis = storageExpiries[item.id],
            onDismiss = { editingItem = null },
            onConfirm = { name, category, quantity, unit, notes, expiryDateMillis ->
                viewModel.updateStorageItem(
                    item.copy(
                        name = name,
                        category = category,
                        quantity = quantity,
                        unit = unit,
                        notes = notes
                    )
                )
                // v54.20：到期日唔經 updateStorageItem，獨立存本地
                viewModel.saveStorageExpiry(context, item.id, expiryDateMillis)
                editingItem = null
            }
        )
    }

    if (showCustomCategoryDialog) {
        CustomCategoryDialog(
            customCategories = customCategories,
            customCategoryIcons = customCategoryIcons,
            lang = currentLanguage,
            onAddCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            onUpdateCategoryIcon = { name, iconKey -> viewModel.updateCustomCategoryIcon(name, iconKey) },
            onDeleteCategory = { viewModel.deleteCustomCategory(it) },
            onSelectCategory = { viewModel.setStorageCategoryFilter(it) },
            onDismiss = { showCustomCategoryDialog = false }
        )
    }

    if (showSearchDialog) {
        var draftQuery by remember(showSearchDialog) { mutableStateOf(searchQuery) }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(showSearchDialog) {
            focusRequester.requestFocus()
        }

        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AmberSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Search,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (currentLanguage == AppLanguage.EN) "Search Stored Items" else "搜尋存放商品",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
            },
            text = {
                OutlinedTextField(
                    value = draftQuery,
                    onValueChange = { draftQuery = it },
                    placeholder = { Text(Strings.searchPlaceholder(currentLanguage)) },
                    leadingIcon = {
                        Icon(LucideIcons.Search, contentDescription = null, tint = WarmSandSubtext, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = if (draftQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { draftQuery = "" }) {
                                Icon(LucideIcons.X, contentDescription = Strings.clearSearch(currentLanguage), modifier = Modifier.size(17.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = AmberSolid
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            viewModel.setStorageSearchQuery(draftQuery.trim())
                            showSearchDialog = false
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("storage_search_input")
                )
            },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot）
            confirmButton = {
                Button(
                    onClick = { showSearchDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("storage_search_cancel_btn")
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (searchQuery.isNotBlank()) {
                        Button(
                            onClick = {
                                viewModel.setStorageSearchQuery("")
                                showSearchDialog = false
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonSolid, contentColor = Color.White),
                            modifier = Modifier.testTag("storage_search_clear_btn")
                        ) {
                            Text(if (currentLanguage == AppLanguage.EN) "Clear" else "清除", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.setStorageSearchQuery(draftQuery.trim())
                            showSearchDialog = false
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = OnCoralCTA),
                        modifier = Modifier.testTag("storage_search_confirm_btn")
                    ) {
                        Text(if (currentLanguage == AppLanguage.EN) "Search" else "搜尋", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun StorageStatTile(
    label: String,
    value: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun StorageCategoryCard(
    category: String,
    items: List<StorageItem>,
    customCategoryIcons: Map<String, String>,
    lang: AppLanguage,
    onAdjustQty: (StorageItem, Int) -> Unit,
    onEdit: (StorageItem) -> Unit,
    onAddToShoppingList: (StorageItem) -> Unit,
    onDelete: (StorageItem) -> Unit,
    modifier: Modifier = Modifier,
    // v54.20：存放商品到期日（itemId → 到期日毫秒，本地 only）
    expiries: Map<String, Long> = emptyMap()
) {
    val catColors = categoryColorScheme(category)
    val categoryTotalQty = items.sumOf { it.quantity }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 20.dp,
                elevation = 5.dp,
                containerColor = DarkCardSurface,
                borderColor = DarkWarmBorder
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = catColors.solidDeep,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.White.copy(alpha = 0.95f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Strings.categoryIcon(category, customCategoryIcons),
                            contentDescription = Strings.category(category, lang),
                            tint = catColors.solidDeep,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = Strings.category(category, lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (lang == AppLanguage.EN) "${items.size} items · $categoryTotalQty" else "${items.size} 款 · 共 $categoryTotalQty",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        color = DarkWarmBorder.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                StorageItemRow(
                    item = item,
                    accentColor = catColors.accent,
                    lang = lang,
                    expiryMillis = expiries[item.id],
                    onAdjustQty = { delta -> onAdjustQty(item, delta) },
                    onEdit = { onEdit(item) },
                    onAddToShoppingList = { onAddToShoppingList(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }
}

@Composable
private fun StorageItemRow(
    item: StorageItem,
    accentColor: Color,
    lang: AppLanguage,
    onAdjustQty: (Int) -> Unit,
    onEdit: () -> Unit,
    onAddToShoppingList: () -> Unit,
    onDelete: () -> Unit,
    // v54.20：呢件存放商品嘅到期日（本地 only，null = 未設定）
    expiryMillis: Long? = null
) {
    val isOut = item.quantity == 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("storage_item_row_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isOut) WarmSandSubtext else WarmIvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOut) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CrimsonSolid.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CrimsonSolid.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = Strings.storageOutOfStock(lang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CrimsonSolid,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val metaParts = buildList {
                    if (item.unit.isNotBlank()) add(Strings.unit(item.unit, lang))
                    if (item.notes.isNotBlank()) add(item.notes)
                    add(item.formatUpdatedDate(lang == AppLanguage.EN))
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = WarmSandSubtext,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // v54.20：到期日標籤（過期紅／3 日內橙／其餘灰）
                if (expiryMillis != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Clock,
                            contentDescription = null,
                            tint = storageExpiryColor(expiryMillis),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = formatStorageExpiryLabel(expiryMillis, lang),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = storageExpiryColor(expiryMillis),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(DarkCardElevated, RoundedCornerShape(50))
                    .border(1.dp, if (isOut) CrimsonSolid.copy(alpha = 0.45f) else DarkWarmBorder, RoundedCornerShape(50))
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DarkButtonNeutral)
                        .clickable { onAdjustQty(-1) }
                        .testTag("storage_row_dec_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Minus,
                        contentDescription = Strings.decrease(lang),
                        tint = OnDarkButtonNeutral,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Text(
                    text = "${item.quantity}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isOut) CrimsonSolid else WarmIvoryText,
                    modifier = Modifier
                        .clickable { onEdit() }
                        .padding(horizontal = 10.dp)
                )

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable { onAdjustQty(1) }
                        .testTag("storage_row_inc_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Plus,
                        contentDescription = Strings.increase(lang),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = OceanBlueSolid.copy(alpha = 0.12f),
                modifier = Modifier
                    .clickable { onAddToShoppingList() }
                    .testTag("storage_to_cart_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.ShoppingCart,
                        contentDescription = Strings.storageAddToCart(lang),
                        tint = OceanBlueSolid,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (lang == AppLanguage.EN) "+List" else "+購物車",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = OceanBlueSolid
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = CatFrozenColors.accent.copy(alpha = 0.12f),
                modifier = Modifier
                    .clickable { onEdit() }
                    .testTag("storage_edit_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Pencil,
                        contentDescription = Strings.editItem(lang),
                        tint = CatFrozenColors.solidDeep,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (lang == AppLanguage.EN) "Edit" else "編輯",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = CatFrozenColors.solidDeep
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonSolid.copy(alpha = 0.10f),
                modifier = Modifier
                    .clickable { onDelete() }
                    .testTag("storage_delete_${item.id}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Trash2,
                        contentDescription = Strings.deleteItem(lang),
                        tint = CrimsonSolid,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
