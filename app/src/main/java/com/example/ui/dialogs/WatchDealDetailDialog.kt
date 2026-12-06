package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.PriceWatchItem
import com.example.data.model.ShoppingList
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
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
import com.example.util.AppLanguage
import com.example.util.Strings
import okhttp3.OkHttpClient
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun WatchDealDetailDialog(
    watch: PriceWatchItem,
    availableLists: List<ShoppingList>,
    selectedListId: String?,
    isChecking: Boolean,
    lang: AppLanguage,
    onRefreshWatch: () -> Unit,
    onCompareWatch: () -> Unit,
    onAddToShoppingList: (List<String>) -> Unit,
    onOpenFullMonitor: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showListPicker by remember { mutableStateOf(false) }

    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient {
                OkHttpClient.Builder()
                    .connectTimeout(12, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .build()
            }
            .crossfade(true)
            .build()
    }
    DisposableEffect(imageLoader) {
        onDispose { imageLoader.shutdown() }
    }

    val statusColor = when {
        watch.hasActivePromo -> StampApricot
        watch.hasPriceDrop -> EmeraldSolid
        else -> OceanBlueSolid
    }
    val statusLabel = when {
        watch.hasActivePromo -> Strings.promoDealTag(lang)
        watch.hasPriceDrop -> Strings.priceDropTag(lang)
        else -> Strings.trackingActiveBtn(lang)
    }

    val bestPrice = watch.lastLowestPrice ?: listOfNotNull(watch.lastWellcomePrice, watch.lastParknshopPrice).minOrNull()
    val wellcomeIsBest = watch.lastWellcomePrice != null && bestPrice != null &&
        watch.lastWellcomePrice <= bestPrice + 0.001
    val pnsIsBest = watch.lastParknshopPrice != null && bestPrice != null &&
        watch.lastParknshopPrice <= bestPrice + 0.001

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("watch_deal_detail_dialog")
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
                    .background(statusColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (watch.hasDealAlert) LucideIcons.Tag else LucideIcons.Bell,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Strings.dealDetailTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                if (watch.lastCheckedAtMillis > 0L) {
                    val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                    Text(
                        text = if (lang == AppLanguage.EN) {
                            "Last checked: ${fmt.format(Date(watch.lastCheckedAtMillis))}"
                        } else {
                            "上次更新：${fmt.format(Date(watch.lastCheckedAtMillis))}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandSubtext
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                        contentDescription = if (lang == AppLanguage.EN) "Close" else "關閉",
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = WashiRuleLine)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                // Product Identity & Photo Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkCardElevated,
                    border = BorderStroke(1.dp, DarkWarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val imgUrl = watch.imageUrl?.trim()?.takeIf { it.startsWith("http") }
                        if (imgUrl != null) {
                            val referer = remember(imgUrl) { detailImageRefererFor(imgUrl) }
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, DarkWarmBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imgUrl)
                                        .addHeader(
                                            "User-Agent",
                                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                        )
                                        .addHeader("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                                        .apply {
                                            if (referer != null) addHeader("Referer", referer)
                                        }
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = imageLoader,
                                    contentDescription = watch.productName,
                                    contentScale = ContentScale.Fit,
                                    loading = {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    },
                                    error = {
                                        Icon(
                                            imageVector = LucideIcons.Store,
                                            contentDescription = null,
                                            tint = statusColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(statusColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Store,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = watch.productName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                                color = WarmIvoryText
                            )
                            if (watch.searchKeyword.isNotBlank() &&
                                !watch.searchKeyword.equals(watch.productName, ignoreCase = true)
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) {
                                        "Keyword: ${watch.searchKeyword}"
                                    } else {
                                        "搜尋字：${watch.searchKeyword}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandSubtext,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (bestPrice != null) {
                                Text(
                                    text = buildString {
                                        append(if (lang == AppLanguage.EN) "Best now: " else "現低見：")
                                        append("HK$${formatWatchPrice(bestPrice)}")
                                        if (!watch.lastBestStore.isNullOrBlank()) {
                                            append(" (${watch.lastBestStore})")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BurntTerracotta
                                )
                            }
                        }
                    }
                }

                // Active Deal / Promo Alert Banner
                if (!watch.alertSummary.isNullOrBlank() || watch.hasDealAlert || watch.targetPrice != null || watch.baselinePrice != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (watch.hasDealAlert) StampApricot.copy(alpha = 0.14f) else DarkCardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (watch.hasDealAlert) StampApricot.copy(alpha = 0.7f) else DarkWarmBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!watch.alertSummary.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Tag,
                                        contentDescription = null,
                                        tint = StampApricot,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp)
                                    )
                                    Text(
                                        text = watch.alertSummary,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BurntTerracotta
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (watch.baselinePrice != null && bestPrice != null && bestPrice + 0.01 < watch.baselinePrice) {
                                    val saved = watch.baselinePrice - bestPrice
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldSolid.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.EN) {
                                                "Save HK$${formatWatchPrice(saved)} vs baseline HK$${formatWatchPrice(watch.baselinePrice)}"
                                            } else {
                                                "較原參考價 HK$${formatWatchPrice(watch.baselinePrice)} 平 HK$${formatWatchPrice(saved)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldSolid,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (watch.targetPrice != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AmberSolid.copy(alpha = 0.15f),
                                        border = BorderStroke(0.8.dp, AmberSolid.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.EN) {
                                                "Target ≤ HK$${formatWatchPrice(watch.targetPrice)}"
                                            } else {
                                                "目標價 ≤ HK$${formatWatchPrice(watch.targetPrice)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AmberSolid,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detailed Store Breakdown Cards (Wellcome & PARKnSHOP)
                val queryEncoded = remember(watch.searchKeyword, watch.productName) {
                    val q = watch.searchKeyword.ifBlank { watch.productName }
                    URLEncoder.encode(q, "UTF-8").replace("+", "%20")
                }

                StoreDealDetailCard(
                    storeName = if (lang == AppLanguage.EN) "Wellcome 惠康" else "惠康 Wellcome",
                    accentColor = StampRose,
                    price = watch.lastWellcomePrice,
                    offer = watch.lastWellcomeOffer,
                    isBest = wellcomeIsBest,
                    lang = lang,
                    onOpenStore = {
                        runCatching {
                            uriHandler.openUri("https://www.wellcome.com.hk/zh-hant/search?keyword=$queryEncoded")
                        }
                    }
                )

                StoreDealDetailCard(
                    storeName = if (lang == AppLanguage.EN) "PARKnSHOP 百佳" else "百佳 PARKnSHOP",
                    accentColor = StampIndigo,
                    price = watch.lastParknshopPrice,
                    offer = watch.lastParknshopOffer,
                    isBest = pnsIsBest,
                    lang = lang,
                    onOpenStore = {
                        runCatching {
                            uriHandler.openUri("https://www.pns.hk/zh-hk/search?text=$queryEncoded")
                        }
                    }
                )

                HorizontalDivider(color = WashiRuleLine)

                // Primary Actions: Refresh Single Deal + Add to List
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRefreshWatch,
                        enabled = !isChecking,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralCTA,
                            contentColor = OnCoralCTA,
                            disabledContainerColor = DarkButtonNeutral.copy(alpha = 0.45f),
                            disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("watch_detail_refresh_btn")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                color = OnCoralCTA,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isChecking) Strings.checkingDealsBtn(lang) else Strings.refreshSingleDealBtn(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            if (availableLists.isEmpty()) {
                                onAddToShoppingList(emptyList())
                            } else {
                                showListPicker = true
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSolid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("watch_detail_add_list_btn")
                    ) {
                        Icon(LucideIcons.ShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.addToListFromWatchBtn(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Secondary Actions: Full Supermarket Compare + Manage All Tracked Items
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCompareWatch,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBlueSolid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("watch_detail_compare_btn")
                    ) {
                        Icon(LucideIcons.Store, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.viewCompareBtn(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenFullMonitor,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.2.dp, DarkWarmBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvoryText),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("watch_detail_manage_all_btn")
                    ) {
                        Icon(LucideIcons.SlidersHorizontal, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.manageAllWatchesBtn(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
        }

        HorizontalDivider(color = WashiRuleLine)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (lang == AppLanguage.EN) "Close" else "關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showListPicker) {
        WatchTargetListPickerDialog(
            watch = watch,
            availableLists = availableLists,
            defaultListId = selectedListId,
            lang = lang,
            onDismiss = { showListPicker = false },
            onConfirm = { chosenIds ->
                showListPicker = false
                onAddToShoppingList(chosenIds)
            }
        )
    }
}

@Composable
private fun StoreDealDetailCard(
    storeName: String,
    accentColor: Color,
    price: Double?,
    offer: String?,
    isBest: Boolean,
    lang: AppLanguage,
    onOpenStore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkCardElevated,
        border = BorderStroke(
            width = if (isBest) 1.4.dp else 1.dp,
            color = if (isBest) accentColor else DarkWarmBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = storeName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    if (isBest) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSolid
                        ) {
                            Text(
                                text = if (lang == AppLanguage.EN) "LOWEST" else "最抵",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenStore() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = Strings.openStorePageBtn(lang),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Icon(
                            imageVector = LucideIcons.ExternalLink,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Text(
                text = price?.let { "HK$${formatWatchPrice(it)}" }
                    ?: if (lang == AppLanguage.EN) "No price quote available" else "暫無此超市報價",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (price != null) BurntTerracotta else WarmSandSubtext
            )

            Text(
                text = offer?.takeIf { it.isNotBlank() }
                    ?: if (lang == AppLanguage.EN) "No active multi-buy/discount tag reported" else "暫無額外特價／優惠標籤",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (!offer.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (!offer.isNullOrBlank()) StampApricot else WarmSandSubtext
            )
        }
    }
}

private fun detailImageRefererFor(imageUrl: String): String? {
    val lower = imageUrl.lowercase(Locale.US)
    return when {
        lower.contains("pns.hk") -> "https://www.pns.hk/"
        lower.contains("wellcome.com.hk") || lower.contains("rtacdn") -> "https://www.wellcome.com.hk/"
        lower.contains("consumer.org.hk") -> "https://online-price-watch.consumer.org.hk/"
        else -> null
    }
}
