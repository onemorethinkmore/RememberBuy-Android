package com.example.ui.dialogs

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PriceWatchItem
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.techoCardStyle
import com.example.util.AppLanguage
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PriceMonitorDialog(
    watches: List<PriceWatchItem>,
    currentListItems: List<ShoppingItem>,
    availableLists: List<ShoppingList> = emptyList(),
    selectedListId: String? = null,
    isChecking: Boolean,
    notificationsEnabled: Boolean,
    lastCheckMillis: Long,
    lang: AppLanguage,
    onToggleNotifications: (Boolean) -> Unit,
    onCheckAllNow: () -> Unit,
    onAddWatch: (keyword: String, targetPrice: Double?) -> Unit,
    onUpdateWatch: (watchId: String, newKeyword: String, customProductName: String?, newTargetPrice: Double?) -> Unit = { _, _, _, _ -> },
    onRemoveWatch: (watchId: String) -> Unit,
    onCompareWatch: (PriceWatchItem) -> Unit,
    onAddToShoppingList: (PriceWatchItem, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var keywordInput by remember { mutableStateOf("") }
    var targetPriceInput by remember { mutableStateOf("") }
    var pendingWatchForListPick by remember { mutableStateOf<PriceWatchItem?>(null) }
    var pendingWatchToEdit by remember { mutableStateOf<PriceWatchItem?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val quickSuggestions = remember(currentListItems, watches) {
        currentListItems
            .asSequence()
            .filter { !it.isPurchased && it.name.trim().length >= 2 }
            .map { it.name.trim() }
            .distinctBy { it.lowercase() }
            .filter { candidate ->
                watches.none { w ->
                    w.searchKeyword.equals(candidate, ignoreCase = true) ||
                        w.productName.equals(candidate, ignoreCase = true) ||
                        w.matchesListItemName(candidate)
                }
            }
            .take(8)
            .toList()
    }

    fun submitNewWatch() {
        val cleanKeyword = keywordInput.trim()
        if (cleanKeyword.isEmpty()) return
        val parsedTarget = targetPriceInput.trim().replace("$", "").toDoubleOrNull()?.takeIf { it > 0.0 }
        keyboardController?.hide()
        onAddWatch(cleanKeyword, parsedTarget)
        keywordInput = ""
        targetPriceInput = ""
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val controlsPaneContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Notification setting & check now card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkCardElevated,
                border = BorderStroke(1.dp, DarkWarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = Strings.priceMonitorBgAlertsLabel(lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                            Text(
                                text = Strings.priceMonitorBgAlertsHint(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandSubtext
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldSolid
                            ),
                            modifier = Modifier.testTag("price_monitor_notify_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val lastCheckedText = remember(lastCheckMillis, lang) {
                            if (lastCheckMillis > 0L) {
                                val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                                if (lang == AppLanguage.EN) {
                                    "Last checked: ${fmt.format(Date(lastCheckMillis))}"
                                } else {
                                    "上次檢查：${fmt.format(Date(lastCheckMillis))}"
                                }
                            } else {
                                if (lang == AppLanguage.EN) "Not checked yet" else "尚未執行檢查"
                            }
                        }
                        Text(
                            text = lastCheckedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandSubtext
                        )

                        Button(
                            onClick = onCheckAllNow,
                            enabled = !isChecking && watches.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralCTA,
                                contentColor = OnCoralCTA,
                                disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                                disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("price_monitor_check_now_btn")
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = OnCoralCTA,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = Strings.checkingDealsBtn(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Icon(
                                    imageVector = LucideIcons.RefreshCw,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = Strings.checkAllDealsNowBtn(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Add New Watched Item Form
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        label = { Text(Strings.watchKeywordLabel(lang), fontSize = 12.sp) },
                        placeholder = { Text(Strings.watchKeywordPlaceholder(lang), fontSize = 12.sp) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("watch_barcode_scan_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(StampIndigo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ScanBarcode,
                                        contentDescription = Strings.barcodeScanMenu(lang),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = DarkCardElevated,
                            focusedContainerColor = DarkCardElevated,
                            unfocusedBorderColor = DarkWarmBorder
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitNewWatch() }),
                        modifier = Modifier
                            .weight(1.45f)
                            .testTag("price_watch_keyword_input")
                    )
                    OutlinedTextField(
                        value = targetPriceInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                targetPriceInput = filtered
                            }
                        },
                        label = { Text(Strings.watchTargetPriceLabel(lang), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("HK$", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = DarkCardElevated,
                            focusedContainerColor = DarkCardElevated,
                            unfocusedBorderColor = DarkWarmBorder
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitNewWatch() }),
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("price_watch_target_input")
                    )
                }

                Button(
                    onClick = { submitNewWatch() },
                    enabled = !isChecking && keywordInput.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OceanBlueSolid,
                        contentColor = Color.White,
                        disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                        disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("add_price_watch_btn")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Strings.addPriceWatchBtn(lang), fontWeight = FontWeight.Bold)
                }
            }

            // Quick Add chips from current Shopping List
            if (quickSuggestions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = Strings.quickWatchFromListLabel(lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmSandSubtext
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSuggestions.forEach { itemName ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = DarkCardElevated,
                                border = BorderStroke(1.dp, OceanBlueSolid.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable(enabled = !isChecking) {
                                        onAddWatch(itemName, null)
                                    }
                                    .testTag("quick_watch_chip_$itemName")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Bell,
                                        contentDescription = null,
                                        tint = OceanBlueSolid,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = itemName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = WarmIvoryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val emptyWatchesState: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StampApricot.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Bell,
                    contentDescription = null,
                    tint = StampApricot,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = Strings.emptyPriceWatchTitle(lang),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText
            )
            Text(
                text = Strings.emptyPriceWatchHint(lang),
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandSubtext
            )
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("price_monitor_dialog")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 8.dp,
                    top = if (isLandscape) 8.dp else 14.dp,
                    bottom = if (isLandscape) 6.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isLandscape) 34.dp else 40.dp)
                    .clip(CircleShape)
                    .background(StampApricot),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Bell,
                    contentDescription = Strings.priceMonitorShort(lang),
                    tint = Color.White,
                    modifier = Modifier.size(if (isLandscape) 18.dp else 20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Strings.priceMonitorMenu(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Strings.priceMonitorSubtitle(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandSubtext,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("price_monitor_header_close_btn")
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
                        contentDescription = if (lang == AppLanguage.EN) "Close" else "關閉",
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = WashiRuleLine)

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    controlsPaneContent()
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(WashiRuleLine)
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (watches.isEmpty()) {
                        item(key = "empty_watches") { emptyWatchesState() }
                    } else {
                        items(
                            items = watches,
                            key = { it.id.ifBlank { "${it.itemCode}_${it.productName}" } }
                        ) { watch ->
                            PriceWatchCard(
                                watch = watch,
                                lang = lang,
                                onCompare = { onCompareWatch(watch) },
                                onAddToList = {
                                    if (availableLists.isEmpty()) {
                                        onAddToShoppingList(watch, emptyList())
                                    } else {
                                        pendingWatchForListPick = watch
                                    }
                                },
                                onEdit = { pendingWatchToEdit = watch },
                                onRemove = { onRemoveWatch(watch.id) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "controls_pane") {
                    controlsPaneContent()
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = WashiRuleLine)
                }

                if (watches.isEmpty()) {
                    item(key = "empty_watches") { emptyWatchesState() }
                } else {
                    items(
                        items = watches,
                        key = { it.id.ifBlank { "${it.itemCode}_${it.productName}" } }
                    ) { watch ->
                        PriceWatchCard(
                            watch = watch,
                            lang = lang,
                            onCompare = { onCompareWatch(watch) },
                            onAddToList = {
                                if (availableLists.isEmpty()) {
                                    onAddToShoppingList(watch, emptyList())
                                } else {
                                    pendingWatchForListPick = watch
                                }
                            },
                            onEdit = { pendingWatchToEdit = watch },
                            onRemove = { onRemoveWatch(watch.id) }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = WashiRuleLine)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("price_monitor_close_btn")
            ) {
                Text(if (lang == AppLanguage.EN) "Close" else "關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    pendingWatchForListPick?.let { watch ->
        WatchTargetListPickerDialog(
            watch = watch,
            availableLists = availableLists,
            defaultListId = selectedListId,
            lang = lang,
            onDismiss = { pendingWatchForListPick = null },
            onConfirm = { chosenIds ->
                pendingWatchForListPick = null
                onAddToShoppingList(watch, chosenIds)
            }
        )
    }

    pendingWatchToEdit?.let { watch ->
        EditPriceWatchDialog(
            watch = watch,
            lang = lang,
            onDismiss = { pendingWatchToEdit = null },
            onSave = { newKeyword, customName, newTargetPrice ->
                pendingWatchToEdit = null
                onUpdateWatch(watch.id, newKeyword, customName, newTargetPrice)
            }
        )
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            lang = lang,
            onApplyToForm = { scannedName, _, _, scannedPrice, _ ->
                if (scannedName.isNotBlank()) {
                    keywordInput = scannedName
                }
                if (scannedPrice != null && targetPriceInput.isBlank()) {
                    targetPriceInput = if (scannedPrice % 1.0 == 0.0) {
                        scannedPrice.toInt().toString()
                    } else {
                        String.format(Locale.US, "%.1f", scannedPrice)
                    }
                }
                showBarcodeScanner = false
            },
            onTrackDeal = { kw, bestPrice ->
                showBarcodeScanner = false
                onAddWatch(kw, bestPrice)
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
internal fun WatchTargetListPickerDialog(
    watch: PriceWatchItem,
    availableLists: List<ShoppingList>,
    defaultListId: String?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val initialSelectedIds = remember(availableLists, defaultListId, watch.id) {
        val preferred = defaultListId?.takeIf { id -> availableLists.any { it.id == id } }
            ?: availableLists.firstOrNull()?.id
        setOfNotNull(preferred)
    }
    var selectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StationeryCard,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("watch_target_list_picker_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(EmeraldSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.selectTargetListsLabel(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    Text(
                        text = watch.productName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = WarmSandSubtext,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bestPrice = watch.lastLowestPrice ?: watch.lastWellcomePrice ?: watch.lastParknshopPrice
                if (bestPrice != null || !watch.alertSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkCardElevated,
                        border = BorderStroke(1.dp, DarkWarmBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (bestPrice != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BurntTerracotta
                                ) {
                                    Text(
                                        text = "HK$${formatWatchPrice(bestPrice)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = watch.alertSummary?.takeIf { it.isNotBlank() }
                                    ?: watch.lastBestStore
                                    ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandSubtext,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (availableLists.size > 1) {
                    val allSelected = selectedIds.size == availableLists.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "${selectedIds.size} of ${availableLists.size} selected"
                            } else {
                                "已選 ${selectedIds.size} / ${availableLists.size} 個清單"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selectedIds.isNotEmpty()) OceanBlueSolid else CrimsonSolid
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (allSelected) OceanBlueSolid else DarkButtonNeutral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    selectedIds = if (allSelected) {
                                        initialSelectedIds
                                    } else {
                                        availableLists.map { it.id }.toSet()
                                    }
                                }
                                .testTag("watch_picker_select_all_btn")
                        ) {
                            Text(
                                text = if (allSelected) {
                                    if (lang == AppLanguage.EN) "Default" else "只選預設"
                                } else {
                                    Strings.selectAllLists(lang)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (allSelected) Color.White else OnDarkButtonNeutral,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    availableLists.forEach { list ->
                        val isChosen = list.id in selectedIds
                        val isDefaultDaily = list.name == "日常採買清單" || list.name == "日常採購清單" ||
                            list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                        val displayName = if (isDefaultDaily) Strings.defaultListName(lang) else list.name
                        val dotColor = try {
                            Color(android.graphics.Color.parseColor(list.colorHex))
                        } catch (_: Exception) {
                            CoralCTA
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isChosen) EmeraldSolid.copy(alpha = 0.12f) else DarkCardElevated,
                            border = BorderStroke(
                                width = if (isChosen) 1.5.dp else 1.dp,
                                color = if (isChosen) EmeraldSolid else DarkWarmBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedIds = if (isChosen) {
                                        selectedIds - list.id
                                    } else {
                                        selectedIds + list.id
                                    }
                                }
                                .testTag("watch_pick_list_${list.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = WarmIvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (list.isShared) {
                                    Icon(
                                        imageVector = LucideIcons.Users,
                                        contentDescription = Strings.collaborateShort(lang),
                                        tint = OceanBlueSolid,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isChosen) EmeraldSolid else Color.Transparent)
                                        .then(
                                            if (!isChosen) Modifier.background(DarkWarmBorder.copy(alpha = 0.45f), CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChosen) {
                                        Icon(
                                            imageVector = LucideIcons.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
        confirmButton = {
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
        },
        dismissButton = {
            Button(
                onClick = { onConfirm(selectedIds.toList()) },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSolid,
                    contentColor = Color.White,
                    disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                    disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_watch_add_to_list_btn")
            ) {
                Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = Strings.addToListFromWatchBtn(lang),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun PriceWatchCard(
    watch: PriceWatchItem,
    lang: AppLanguage,
    onCompare: () -> Unit,
    onAddToList: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val hasDeal = watch.hasDealAlert
    val borderColor = when {
        watch.hasActivePromo -> StampApricot
        watch.hasPriceDrop -> EmeraldSolid
        else -> DarkWarmBorder
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 16.dp,
                elevation = if (hasDeal) 6.dp else 3.dp,
                containerColor = if (hasDeal) StampApricot.copy(alpha = 0.06f) else DarkCardElevated,
                borderColor = borderColor,
                borderWidth = if (hasDeal) 1.5.dp else 1.dp
            )
            .testTag("price_watch_card_${watch.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = watch.productName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (watch.searchKeyword.isNotBlank() && !watch.searchKeyword.equals(watch.productName, ignoreCase = true)) {
                        Text(
                            text = if (lang == AppLanguage.EN) "Keyword: ${watch.searchKeyword}" else "搜尋詞：${watch.searchKeyword}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (watch.hasActivePromo) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StampApricot
                        ) {
                            Text(
                                text = Strings.promoDealTag(lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (watch.hasPriceDrop) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSolid
                        ) {
                            Text(
                                text = Strings.priceDropTag(lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (hasDeal && !watch.alertSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StampApricot.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StampApricot.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Tag,
                            contentDescription = null,
                            tint = StampApricot,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = watch.alertSummary,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = BurntTerracotta
                        )
                    }
                }
            }

            // Wellcome & PARKnSHOP Latest Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StoreWatchMiniBox(
                    storeName = if (lang == AppLanguage.EN) "Wellcome" else "惠康",
                    accentColor = StampRose,
                    price = watch.lastWellcomePrice,
                    offer = watch.lastWellcomeOffer,
                    lang = lang,
                    modifier = Modifier.weight(1f)
                )
                StoreWatchMiniBox(
                    storeName = if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳",
                    accentColor = StampIndigo,
                    price = watch.lastParknshopPrice,
                    offer = watch.lastParknshopOffer,
                    lang = lang,
                    modifier = Modifier.weight(1f)
                )
            }

            // Target Price + Last Checked info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (watch.targetPrice != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AmberSolid.copy(alpha = 0.15f),
                        border = BorderStroke(0.8.dp, AmberSolid.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "Target ≤ HK$${formatWatchPrice(watch.targetPrice)}"
                            } else {
                                "目標提醒 ≤ HK$${formatWatchPrice(watch.targetPrice)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AmberSolid,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (watch.lastCheckedAtMillis > 0L) {
                    val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                    Text(
                        text = fmt.format(Date(watch.lastCheckedAtMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandSubtext
                    )
                }
            }

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = OceanBlueSolid,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onCompare() }
                            .testTag("watch_compare_btn_${watch.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(LucideIcons.Store, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Strings.viewCompareBtn(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldSolid,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onAddToList() }
                            .testTag("watch_add_list_btn_${watch.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(LucideIcons.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Strings.addToListFromWatchBtn(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StampIndigo.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StampIndigo.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onEdit() }
                            .testTag("watch_edit_btn_${watch.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = LucideIcons.Pencil,
                                contentDescription = Strings.editWatchBtn(lang),
                                tint = StampIndigo,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = Strings.editWatchBtn(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                                color = StampIndigo,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CrimsonSolid.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, CrimsonSolid.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onRemove() }
                            .testTag("watch_remove_btn_${watch.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = LucideIcons.Trash2,
                                contentDescription = Strings.removeWatchBtn(lang),
                                tint = CrimsonSolid,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Strings.removeWatchBtn(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                color = CrimsonSolid,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPriceWatchDialog(
    watch: PriceWatchItem,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (newKeyword: String, customDisplayName: String?, newTargetPrice: Double?) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var keywordText by remember(watch.id) {
        mutableStateOf(watch.searchKeyword.ifBlank { watch.productName })
    }
    var customDisplayNameText by remember(watch.id) {
        mutableStateOf("")
    }
    var targetPriceText by remember(watch.id) {
        mutableStateOf(watch.targetPrice?.let { formatWatchPrice(it) }.orEmpty())
    }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    fun submitEdit() {
        val cleanKeyword = keywordText.trim()
        if (cleanKeyword.isEmpty()) return
        val parsedTarget = targetPriceText.trim().replace("$", "").toDoubleOrNull()?.takeIf { it > 0.0 }
        keyboardController?.hide()
        onSave(
            cleanKeyword,
            customDisplayNameText.trim().takeIf { it.isNotBlank() },
            parsedTarget
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StationeryCard,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("edit_price_watch_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(StampIndigo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Pencil,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.editWatchDialogTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    Text(
                        text = watch.productName,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = keywordText,
                    onValueChange = { keywordText = it },
                    label = { Text(Strings.editWatchKeywordLabel(lang), fontSize = 12.sp) },
                    placeholder = { Text(Strings.watchKeywordPlaceholder(lang), fontSize = 12.sp) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (keywordText.isNotEmpty()) {
                                IconButton(
                                    onClick = { keywordText = "" },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.X,
                                        contentDescription = if (lang == AppLanguage.EN) "Clear" else "清除",
                                        tint = WarmSandSubtext,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("edit_watch_barcode_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(StampIndigo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ScanBarcode,
                                        contentDescription = Strings.barcodeScanMenu(lang),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_watch_keyword_input")
                )

                Text(
                    text = Strings.editWatchKeywordHint(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandSubtext
                )

                OutlinedTextField(
                    value = customDisplayNameText,
                    onValueChange = { customDisplayNameText = it },
                    label = { Text(Strings.editWatchDisplayNameLabel(lang), fontSize = 11.5.sp) },
                    placeholder = { Text(Strings.editWatchDisplayNamePlaceholder(lang), fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_watch_display_name_input")
                )

                OutlinedTextField(
                    value = targetPriceText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            targetPriceText = filtered
                        }
                    },
                    label = { Text(Strings.watchTargetPriceLabel(lang), fontSize = 12.sp) },
                    placeholder = { Text("HK$", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitEdit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_watch_target_price_input")
                )
            }
        },
        // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
        confirmButton = {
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
        },
        dismissButton = {
            Button(
                onClick = { submitEdit() },
                enabled = keywordText.isNotBlank(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StampIndigo,
                    contentColor = Color.White,
                    disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                    disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_edit_watch_btn")
            ) {
                Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Strings.saveAndRecheckBtn(lang), fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            lang = lang,
            onApplyToForm = { scannedName, _, _, scannedPrice, _ ->
                if (scannedName.isNotBlank()) {
                    keywordText = scannedName
                }
                if (scannedPrice != null && targetPriceText.isBlank()) {
                    targetPriceText = formatWatchPrice(scannedPrice)
                }
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
private fun StoreWatchMiniBox(
    storeName: String,
    accentColor: Color,
    price: Double?,
    offer: String?,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StationeryCard,
        border = BorderStroke(1.dp, WashiRuleLine),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
            }
            Text(
                text = price?.let { "HK$${formatWatchPrice(it)}" }
                    ?: if (lang == AppLanguage.EN) "No quote" else "暫無報價",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                color = if (price != null) BurntTerracotta else WarmSandSubtext
            )
            if (!offer.isNullOrBlank()) {
                Text(
                    text = offer,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                    color = StampApricot,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun formatWatchPrice(price: Double): String {
    return if (price % 1.0 == 0.0) {
        price.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
    }
}
