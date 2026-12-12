package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.PriceTrendSummary
import com.example.data.model.PriceWatchItem
import com.example.data.model.ScannedReceipt
import com.example.data.model.StorageItem
import com.example.ui.components.ExpiryReminderBanner
import com.example.ui.components.PriceMonitorBanner
import com.example.ui.dialogs.LowStockBanner
import com.example.ui.dialogs.TodaySpecialsEntryButton
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CatOtherColors
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.dialogs.KeywordSubsBlue
import com.example.ui.dialogs.WalletPurple
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnVividPinkBar
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.VividBarBrush
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

// v54.50：四頁式 UI——共用頂部標題區（頁面標題＋頁面指示點）。

@Composable
fun HomePagerHeader(
    currentPage: Int,
    lang: AppLanguage,
    onSelectPage: (Int) -> Unit
) {
    val titles = listOf(
        Strings.pageListTitle(lang),
        Strings.pageDealsTitle(lang),
        Strings.pageToolsTitle(lang),
        Strings.pageMyTitle(lang)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // v54.52：頂頭標題加條粉紅色底色（四頁共用）
            // v54.54：底色轉鮮粉紅，標題／指示點／頁數轉白色
            // v54.55：底色上到頂——background 之後先 statusBarsPadding，
            // 狀態列嗰截都係同一底色，標題內容就留喺狀態列下面唔會重疊。
            // v54.60：底色改 Instagram 幻彩漸變（左上紫→洋紅粉紅→右下橙黃）。
            .background(VividBarBrush)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = titles.getOrElse(currentPage) { titles[0] },
            style = MaterialTheme.typography.titleLarge.copy(
                // v54.51：共用頂部標題字體加大加粗
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            ),
            color = OnVividPinkBar,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until 4) {
                val selected = i == currentPage
                Box(
                    modifier = Modifier
                        .size(if (selected) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (selected) OnVividPinkBar else OnVividPinkBar.copy(alpha = 0.55f))
                        .clickable { onSelectPage(i) }
                        .testTag("page_dot_$i")
                )
            }
        }
        Text(
            text = "${currentPage + 1}/4",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = OnVividPinkBar.copy(alpha = 0.9f)
        )
    }
}

// v54.50：第 1 頁價格追蹤只佔一行摘要（完整追蹤卡搬去第 2 頁）。
@Composable
fun PriceTrackingSummaryRow(
    watches: List<PriceWatchItem>,
    isChecking: Boolean,
    lang: AppLanguage,
    onOpenDealsPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dealCount = remember(watches) { watches.count { it.hasDealAlert } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkCardSurface)
            .clickable { onOpenDealsPage() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("price_tracking_summary_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(StampApricot),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LucideIcons.Bell,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = Strings.priceSummaryTracking(lang),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = WarmIvoryText,
            maxLines = 1
        )
        Text(
            text = if (watches.isEmpty()) {
                Strings.priceSummaryNoWatches(lang)
            } else if (dealCount > 0) {
                if (lang == AppLanguage.EN) "${watches.size} tracked · $dealCount deal(s)"
                else "${watches.size} 項追蹤 · $dealCount 個特價"
            } else {
                if (lang == AppLanguage.EN) "${watches.size} tracked"
                else "${watches.size} 項追蹤"
            },
            style = MaterialTheme.typography.bodySmall,
            color = WarmSandSubtext,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isChecking) {
            Text(
                text = if (lang == AppLanguage.EN) "Checking…" else "檢查緊…",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSandSubtext
            )
        } else {
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WarmSandSubtext
            )
        }
    }
}

@Composable
private fun PageSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        ),
        color = WarmIvoryText,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
    )
}

@Composable
private fun NavMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    label: String,
    subLabel: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkCardSurface)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = WarmIvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandSubtext,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = WarmSandSubtext
        )
    }
}

// v54.50：第 2 頁——優惠與價格。
@Composable
fun DealsPage(
    lang: AppLanguage,
    watches: List<PriceWatchItem>,
    isChecking: Boolean,
    trendSummaries: Map<String, PriceTrendSummary>,
    onOpenMonitor: () -> Unit,
    onRefreshNow: () -> Unit,
    onSelectWatch: (PriceWatchItem) -> Unit,
    onOpenTodaySpecials: () -> Unit,
    onOpenKeywordSubs: () -> Unit,
    onOpenCoupons: () -> Unit,
    onOpenCheapestNearby: () -> Unit,
    onOpenPriceCheck: () -> Unit,
    onOpenStoreBrowse: () -> Unit
) {
    val bestDeal = remember(watches) {
        watches.filter { it.hasDealAlert }.maxByOrNull { watch ->
            val base = watch.baselinePrice ?: return@maxByOrNull 0.0
            val low = watch.lastLowestPrice ?: base
            if (base > 0) (base - low) / base else 0.0
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 今日優惠重點卡：降價幅度＋30 日最低價
        if (bestDeal != null) {
            val base = bestDeal.baselinePrice ?: bestDeal.lastLowestPrice
            val low = bestDeal.lastLowestPrice
            val pct = if (base != null && low != null && base > 0 && base > low) {
                (((base - low) / base) * 100).toInt()
            } else 0
            val lowest30d = trendSummaries[bestDeal.id]?.lowest30d
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CrimsonSolid,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onSelectWatch(bestDeal) }
                    .testTag("deals_highlight_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Tag,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = Strings.dealsHighlightTitle(lang),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = bestDeal.productName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (pct > 0) {
                            Text(
                                text = Strings.dealsDropPercent(pct, lang),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        if (base != null && low != null) {
                            Text(
                                text = "HK$$base → HK$$low",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    if (lowest30d != null) {
                        val lowestText = "HK$" + if (lowest30d % 1.0 == 0.0) {
                            lowest30d.toInt().toString()
                        } else {
                            lowest30d.toString()
                        }
                        Text(
                            text = Strings.lowestPrice30d(lowestText, lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onOpenMonitor() }
                    .testTag("deals_highlight_empty")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Tag,
                        contentDescription = null,
                        tint = CoralCTA,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = Strings.dealsNoDealHint(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmIvoryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 價格追蹤清單（附迷你走勢）——沿用主頁追蹤卡
        PriceMonitorBanner(
            watches = watches,
            isChecking = isChecking,
            lang = lang,
            onOpenMonitor = onOpenMonitor,
            onRefreshNow = onRefreshNow,
            onSelectWatch = onSelectWatch,
            modifier = Modifier.padding(horizontal = 16.dp),
            trendSummaries = trendSummaries
        )

        PageSectionTitle(Strings.todaySpecialsTitle(lang))
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            // v54.51：「今日特價」掣長度去盡
            TodaySpecialsEntryButton(lang = lang, modifier = Modifier.fillMaxWidth()) { onOpenTodaySpecials() }
        }

        PageSectionTitle(Strings.priceSummaryTracking(lang))
        NavMenuRow(
            icon = LucideIcons.Store,
            iconBg = OceanBlueSolid,
            label = Strings.supermarketPriceCheck(lang),
            onClick = onOpenPriceCheck,
            testTag = "deals_row_price_check"
        )
        NavMenuRow(
            icon = LucideIcons.MapPin,
            iconBg = EmeraldSolid,
            label = Strings.cheapestNearbyFullTitle(lang),
            subLabel = Strings.storeMapMenu(lang),
            onClick = onOpenCheapestNearby,
            testTag = "deals_row_cheapest_nearby"
        )
        NavMenuRow(
            icon = LucideIcons.Tag,
            iconBg = CrimsonSolid,
            label = Strings.itemsByStoreTitle(lang),
            onClick = onOpenStoreBrowse,
            testTag = "deals_row_store_browse"
        )
        NavMenuRow(
            icon = LucideIcons.Bell,
            iconBg = KeywordSubsBlue,
            label = Strings.keywordSubsTitle(lang),
            onClick = onOpenKeywordSubs,
            testTag = "deals_row_keyword_subs"
        )
        NavMenuRow(
            icon = LucideIcons.Tag,
            iconBg = WalletPurple,
            label = Strings.couponTitle(lang),
            onClick = onOpenCoupons,
            testTag = "deals_row_coupons"
        )
        Spacer(modifier = Modifier.height(80.dp))
    }
}

// v54.50：第 3 頁——掃描與工具。
@Composable
fun ToolsPage(
    lang: AppLanguage,
    expiredCount: Int,
    expiringSoonCount: Int,
    expiringSampleNames: List<String>,
    lowStockItems: List<StorageItem>,
    recentReceipts: List<ScannedReceipt>,
    onScanBarcode: () -> Unit,
    onScanReceipt: () -> Unit,
    onImageSearch: () -> Unit,
    onVoiceAdd: () -> Unit,
    onQuickPresets: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenExpiry: () -> Unit,
    onOpenLowStock: () -> Unit,
    onOpenReceiptHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PageSectionTitle(Strings.toolsSectionTitle(lang))
        // 常用工具（2 列；v54.58 加「清單範本」做第 7 格）
        val tools = listOf(
            Triple(LucideIcons.ScanBarcode, StampIndigo, Strings.barcodeScanMenu(lang)) to onScanBarcode,
            Triple(LucideIcons.Receipt, Color(0xFFE64980), Strings.receiptScanMenu(lang)) to onScanReceipt,
            Triple(LucideIcons.ImageUp, StampRose, Strings.imagePriceScanMenu(lang)) to onImageSearch,
            // v54.54：語音輸入 icon 圓底轉紫色（全 app 一致）
            Triple(LucideIcons.Mic, PlumSolid, Strings.voiceInputTitle(lang)) to onVoiceAdd,
            Triple(LucideIcons.Zap, CatOtherColors.accent, Strings.quickPresetsMenu(lang)) to onQuickPresets,
            Triple(LucideIcons.Clock, AmberSolid, Strings.expiryListTitle(lang)) to onOpenExpiry,
            Triple(LucideIcons.Bookmark, EmeraldSolid, Strings.templatesTitle(lang)) to onOpenTemplates
        )
        for (row in 0 until (tools.size + 1) / 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (col in 0 until 2) {
                    val index = row * 2 + col
                    if (index >= tools.size) {
                        Spacer(modifier = Modifier.weight(1f))
                        continue
                    }
                    val (tool, onClick) = tools[index]
                    val (icon, bg, label) = tool
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DarkCardSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onClick() }
                            .testTag("tool_tile_${row}_${col}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        PageSectionTitle(Strings.toolsRemindersTitle(lang))
        if (expiredCount > 0 || expiringSoonCount > 0) {
            ExpiryReminderBanner(
                expiredCount = expiredCount,
                expiringSoonCount = expiringSoonCount,
                sampleNames = expiringSampleNames,
                lang = lang,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onOpenExpiry
            )
        }
        if (lowStockItems.isNotEmpty()) {
            LowStockBanner(
                lowItems = lowStockItems,
                lang = lang,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onOpenLowStock
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkCardSurface)
                    .clickable { onOpenLowStock() }
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .testTag("tools_row_low_stock"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Package,
                    contentDescription = null,
                    tint = EmeraldSolid,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = Strings.lowStockTitle(lang),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = Strings.lowStockOkHint(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandSubtext
                )
            }
        }

        PageSectionTitle(Strings.recentUsageTitle(lang))
        if (recentReceipts.isEmpty()) {
            Text(
                text = Strings.recentUsageEmpty(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSandSubtext,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            for (receipt in recentReceipts) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkCardSurface)
                        .clickable { onOpenReceiptHistory() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("recent_receipt_${receipt.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE64980)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Receipt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = receipt.storeName.ifBlank {
                                if (lang == AppLanguage.EN) "Receipt" else "收據"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmIvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = receipt.dateText,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext
                        )
                    }
                    if (receipt.total != null) {
                        Text(
                            text = "HK$${receipt.total}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmIvoryText
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenReceiptHistory() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = Strings.recentUsageMore(lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CoralCTA
                )
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

// v54.50：第 4 頁——我的資料。
@Composable
fun MyPage(
    lang: AppLanguage,
    accountName: String?,
    accountEmail: String?,
    accountPhotoUrl: String? = null,
    isSignedIn: Boolean,
    listCount: Int,
    trackedCount: Int,
    savedAmountText: String,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenExpenseStats: () -> Unit,
    onOpenReceiptHistory: () -> Unit,
    onOpenCollaboration: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAppearance: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenManageLists: () -> Unit,
    onOpenManagePresets: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 帳戶與同步狀態
        PageSectionTitle(Strings.myAccountTitle(lang))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DarkCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // v54.61：成功登入 Google 帳號就顯示返帳號頭像（Firebase photoUrl，圓形裁剪）；
                // 冇頭像／載入失敗／訪客模式就用返原本藍底人像 icon。
                val avatarFallback: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(OceanBlueSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Users,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (isSignedIn && !accountPhotoUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = accountPhotoUrl,
                        contentDescription = accountName,
                        contentScale = ContentScale.Crop,
                        loading = { avatarFallback() },
                        error = { avatarFallback() },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .testTag("my_account_avatar")
                    )
                } else {
                    avatarFallback()
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = accountName?.takeIf { it.isNotBlank() }
                            ?: accountEmail
                            ?: Strings.guestMode(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!accountEmail.isNullOrBlank() && accountName?.isNotBlank() == true) {
                        Text(
                            text = accountEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isSignedIn) {
                            if (lang == AppLanguage.EN) "Signed in · lists sync across devices"
                            else "已登入 · 清單會跨裝置同步"
                        } else {
                            if (lang == AppLanguage.EN) "Guest mode · lists stay on this device"
                            else "訪客模式 · 清單只留喺呢部機"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandSubtext
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CoralCTA,
                    modifier = Modifier
                        .clickable { if (isSignedIn) onSignOut() else onSignIn() }
                        .testTag("my_account_sign_btn")
                ) {
                    Text(
                        text = if (isSignedIn) Strings.signOutMenu(lang) else Strings.signInShort(lang),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // 清單數、追蹤數、本月慳到金額
        PageSectionTitle(Strings.myStatsTitle(lang))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val stats = listOf(
                Triple(Strings.myListsCount(lang), listCount.toString(), OceanBlueSolid),
                Triple(Strings.myTrackedCount(lang), trackedCount.toString(), StampApricot),
                Triple(Strings.mySavedThisMonth(lang), savedAmountText, EmeraldSolid)
            )
            for ((label, value, accent) in stats) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkCardSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmSandSubtext,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        PageSectionTitle(Strings.myMenuTitle(lang))
        NavMenuRow(
            icon = LucideIcons.Package,
            iconBg = EmeraldSolid,
            label = Strings.storageInventoryTitle(lang),
            onClick = onOpenStorage,
            testTag = "my_row_storage"
        )
        NavMenuRow(
            icon = LucideIcons.Wallet,
            iconBg = WalletPurple,
            label = Strings.walletTitle(lang),
            onClick = onOpenWallet,
            testTag = "my_row_wallet"
        )
        NavMenuRow(
            icon = LucideIcons.ChartColumn,
            iconBg = CrimsonSolid,
            label = Strings.expenseTitle(lang),
            onClick = onOpenExpenseStats,
            testTag = "my_row_expense"
        )
        NavMenuRow(
            // v54.54：收據記錄 icon 轉收據圖案（鋸齒邊＋幾行字），紫色圓底不變
            icon = LucideIcons.Receipt,
            iconBg = PlumSolid,
            label = Strings.receiptHistoryTitle(lang),
            onClick = onOpenReceiptHistory,
            testTag = "my_row_receipt_history"
        )
        NavMenuRow(
            icon = LucideIcons.Users,
            // v54.54：多人協力 icon 圓底轉藍色（白色圖案不變）
            iconBg = OceanBlueSolid,
            label = Strings.collaborateMenu(lang),
            onClick = onOpenCollaboration,
            testTag = "my_row_collaborate"
        )
        NavMenuRow(
            icon = LucideIcons.Cloud,
            iconBg = EmeraldSolid,
            label = Strings.driveBackup(lang),
            onClick = onOpenBackup,
            testTag = "my_row_backup"
        )

        PageSectionTitle(Strings.mySettingsTitle(lang))
        NavMenuRow(
            icon = LucideIcons.Sparkles,
            iconBg = CoralCTA,
            label = Strings.appearanceTitle(lang),
            onClick = onOpenAppearance,
            testTag = "my_row_appearance"
        )
        NavMenuRow(
            icon = LucideIcons.Globe,
            iconBg = OceanBlueSolid,
            label = Strings.currentLanguageLabel(lang),
            onClick = onToggleLanguage,
            testTag = "my_row_language"
        )
        NavMenuRow(
            icon = LucideIcons.Bookmark,
            iconBg = PlumSolid,
            label = Strings.manageCategoriesTitle(lang),
            onClick = onOpenCategories,
            testTag = "my_row_categories"
        )
        // v54.51：清單管理由首頁搬入「我的」頁（管理／新增自訂分類下面）
        NavMenuRow(
            icon = LucideIcons.ShoppingBag,
            iconBg = OceanBlueSolid,
            label = Strings.manageListsTitle(lang),
            onClick = onOpenManageLists,
            testTag = "my_row_manage_lists"
        )
        NavMenuRow(
            icon = LucideIcons.SlidersHorizontal,
            iconBg = OceanBlueSolid,
            label = Strings.managePresetsTitle(lang),
            onClick = onOpenManagePresets,
            testTag = "my_row_presets"
        )
        NavMenuRow(
            icon = LucideIcons.Info,
            iconBg = CoralCTA,
            label = Strings.aboutMenu(lang),
            onClick = onOpenAbout,
            testTag = "my_row_about"
        )
        Spacer(modifier = Modifier.height(80.dp))
    }
}
