package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.ExpiryStatus
import com.example.data.model.CheapestNearbyLine
import com.example.data.model.PriceTrendSummary
import com.example.data.model.PriceWatchItem
import com.example.data.model.ShoppingItem
import com.example.data.model.chainTitle
import com.example.data.model.formatKmDistance
import com.example.data.model.formatShortPrice
import com.example.data.model.normalizeCheapestName
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CatDrinksColors
import com.example.ui.theme.CatHouseholdColors
import com.example.ui.theme.CatMeatColors
import com.example.ui.theme.CatProduceColors
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.TechoDotColor
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WarmShadowColor
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.util.AppLanguage
import com.example.util.Strings

@Composable
fun ExpiryReminderBanner(
    expiredCount: Int,
    expiringSoonCount: Int,
    sampleNames: List<String>,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    // v54.20：撳橫幅開到期清單；冇傳 onClick 時維持舊樣（唔可以撳）
    onClick: (() -> Unit)? = null
) {
    if (expiredCount <= 0 && expiringSoonCount <= 0) return

    val hasExpired = expiredCount > 0
    val accentColor = if (hasExpired) CrimsonSolid else AmberSolid
    val headline = when {
        hasExpired && expiringSoonCount > 0 -> if (lang == AppLanguage.EN) {
            "Expiry Alert: $expiredCount expired, $expiringSoonCount expiring soon"
        } else {
            "到期提醒：$expiredCount 項已過期、$expiringSoonCount 項即將到期"
        }
        hasExpired -> if (lang == AppLanguage.EN) {
            "Expiry Alert: $expiredCount item(s) expired"
        } else {
            "到期提醒：$expiredCount 項商品已過期"
        }
        else -> if (lang == AppLanguage.EN) {
            "Expiry Reminder: $expiringSoonCount item(s) expiring within 3 days"
        } else {
            "即將到期提醒：$expiringSoonCount 項商品將於 3 天內到期"
        }
    }

    // v54.37：實色卡底，同價格追蹤卡一致（14dp 圓角、0dp 陰影、DarkCardSurface
    // token：淺色白色、暗黑深色卡面）。之前 12% 透明底壓住超市相，橙色字睇唔清。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 14.dp,
                elevation = 0.dp,
                containerColor = DarkCardSurface,
                borderColor = accentColor,
                borderWidth = 1.4.dp
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .testTag("expiry_reminder_banner")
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
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Clock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                if (sampleNames.isNotEmpty()) {
                    Text(
                        // v54.20：用「 · 」分隔樣本（配合 demo：牛奶 2日後 · 雞蛋 3日後）
                        text = sampleNames.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = WarmIvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onClick != null) {
                Text(
                    text = "›",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
fun PriceMonitorBanner(
    watches: List<PriceWatchItem>,
    isChecking: Boolean,
    lang: AppLanguage,
    onOpenMonitor: () -> Unit,
    onRefreshNow: () -> Unit,
    onSelectWatch: (PriceWatchItem) -> Unit = { onOpenMonitor() },
    modifier: Modifier = Modifier,
    // v54.20：每件追蹤商品嘅走勢摘要（watchId → 過去 30 日最低＋sparkline 點）
    trendSummaries: Map<String, PriceTrendSummary> = emptyMap()
) {
    val dealWatches = remember(watches) { watches.filter { it.hasDealAlert } }
    val carouselItems = remember(watches) {
        watches.filter { it.hasDealAlert } + watches.filterNot { it.hasDealAlert }
    }
    val unreadCount = remember(dealWatches) { dealWatches.count { it.isUnreadAlert } }
    val hasDeals = dealWatches.isNotEmpty()

    if (carouselItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .techoCardStyle(
                    cornerRadius = 14.dp,
                    elevation = 0.dp,
                    containerColor = CrimsonSolid.copy(alpha = 0.50f),
                    borderColor = CrimsonSolid,
                    borderWidth = 1.4.dp
                )
                .clickable { onOpenMonitor() }
                .testTag("price_monitor_banner")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrimsonSolid)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Bell,
                            contentDescription = Strings.priceMonitorShort(lang),
                            tint = CrimsonSolid,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = Strings.priceMonitorShort(lang),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.24f)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .size(13.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = DarkCardSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CrimsonSolid.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = Strings.watchZeroBanner(lang),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = WarmIvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { carouselItems.size })

    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient {
                OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .build()
            }
            .crossfade(true)
            .build()
    }
    DisposableEffect(imageLoader) {
        onDispose { imageLoader.shutdown() }
    }

    // Auto-advance carousel without cancelling mid-animation when isScrollInProgress changes
    LaunchedEffect(carouselItems.size) {
        if (carouselItems.size <= 1) return@LaunchedEffect
        while (true) {
            delay(3200L)
            if (pagerState.isScrollInProgress) {
                snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                delay(1500L)
            }
            if (carouselItems.size > 1) {
                val nextPage = (pagerState.currentPage + 1) % carouselItems.size
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 420)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 14.dp,
                elevation = 0.dp,
                containerColor = CrimsonSolid.copy(alpha = 0.50f),
                borderColor = CrimsonSolid,
                borderWidth = 1.4.dp
            )
            .testTag("price_monitor_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Solid Red Top Header Bar (matching CategoryAisleCard header style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrimsonSolid)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.85f))
                )

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Bell,
                        contentDescription = Strings.priceMonitorShort(lang),
                        tint = CrimsonSolid,
                        modifier = Modifier.size(13.dp)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = Strings.priceMonitorShort(lang),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasDeals) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.EN) "${dealWatches.size} deals" else "${dealWatches.size} 特價",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White
                        ) {
                            Text(
                                text = if (lang == AppLanguage.EN) "$unreadCount NEW" else "$unreadCount 新",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CrimsonSolid,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenMonitor() }
                        .testTag("price_monitor_banner_manage")
                ) {
                    Text(
                        text = "${Strings.manageWatchesShort(lang)} (${carouselItems.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(enabled = !isChecking) { onRefreshNow() }
                        .testTag("price_monitor_banner_refresh"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = Color.White,
                            strokeWidth = 1.8.dp
                        )
                    } else {
                        Icon(
                            imageVector = LucideIcons.RefreshCw,
                            contentDescription = Strings.checkAllDealsNowBtn(lang),
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Compact Single-Item Carousel Pager (1 item per slide)
                HorizontalPager(
                    state = pagerState,
                    key = { idx -> carouselItems[idx].id },
                    pageSpacing = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("price_monitor_carousel_pager")
                ) { pageIndex ->
                val item = carouselItems[pageIndex]
                val itemAccent = when {
                    item.hasActivePromo -> StampApricot
                    item.hasPriceDrop -> EmeraldSolid
                    else -> OceanBlueSolid
                }
                val itemStatusLabel = when {
                    item.hasActivePromo -> Strings.promoDealTag(lang)
                    item.hasPriceDrop -> Strings.priceDropTag(lang)
                    else -> Strings.trackingActiveBtn(lang)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkCardSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, CrimsonSolid.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectWatch(item) }
                        .testTag("price_monitor_carousel_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val imgUrl = item.imageUrl?.trim()?.takeIf { it.startsWith("http") }
                        if (imgUrl != null) {
                            val referer = remember(imgUrl) { bannerImageRefererFor(imgUrl) }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, DarkWarmBorder, RoundedCornerShape(8.dp)),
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
                                    contentDescription = item.productName,
                                    contentScale = ContentScale.Fit,
                                    error = {
                                        Icon(
                                            imageVector = LucideIcons.Store,
                                            contentDescription = null,
                                            tint = itemAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .padding(1.5.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(itemAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (item.hasDealAlert) LucideIcons.Tag else LucideIcons.Store,
                                    contentDescription = null,
                                    tint = itemAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = item.productName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = WarmIvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = itemAccent
                                ) {
                                    Text(
                                        text = itemStatusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            val storeBreakdown = buildList {
                                item.lastWellcomePrice?.let {
                                    add((if (lang == AppLanguage.EN) "Wellcome" else "惠康") + " HK$${formatBannerPrice(it)}")
                                }
                                item.lastParknshopPrice?.let {
                                    add((if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳") + " HK$${formatBannerPrice(it)}")
                                }
                            }.joinToString(" • ")

                            val detailLine = when {
                                !item.alertSummary.isNullOrBlank() && storeBreakdown.isNotBlank() ->
                                    "${item.alertSummary} · $storeBreakdown"
                                !item.alertSummary.isNullOrBlank() -> item.alertSummary
                                storeBreakdown.isNotBlank() -> storeBreakdown
                                else -> Strings.tapForDealDetailsHint(lang)
                            }
                            Text(
                                text = detailLine,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (item.hasDealAlert) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (item.hasDealAlert) BurntTerracotta else WarmSandSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // v54.20 價錢走勢：有足夠本地歷史先顯示迷你走勢線＋過去 30 日最低
                            val trend = trendSummaries[item.id]
                            if (trend != null && trend.lowest30d != null && trend.sparkPoints.size >= 2) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PriceSparkline(
                                        points = trend.sparkPoints,
                                        color = CrimsonSolid,
                                        modifier = Modifier
                                            .width(110.dp)
                                            .height(18.dp)
                                    )
                                    Text(
                                        text = Strings.lowestPrice30d(formatBannerPrice(trend.lowest30d), lang),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = CrimsonSolid,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = Strings.tapForDealDetailsHint(lang),
                            tint = WarmSandSubtext,
                            modifier = Modifier
                                .size(14.dp)
                                .rotate(-90f)
                        )
                    }
                }
            }

            // Slim Carousel Step Controls & Page Indicator Dots
            if (carouselItems.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.90f))
                            .clickable {
                                val prev = if (pagerState.currentPage == 0) {
                                    carouselItems.lastIndex
                                } else {
                                    pagerState.currentPage - 1
                                }
                                coroutineScope.launch { pagerState.animateScrollToPage(prev) }
                            }
                            .testTag("price_monitor_carousel_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = if (lang == AppLanguage.EN) "Previous" else "上一個",
                            tint = CrimsonSolid,
                            modifier = Modifier
                                .size(12.dp)
                                .rotate(90f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val visibleDotLimit = minOf(carouselItems.size, 8)
                        for (idx in 0 until visibleDotLimit) {
                            val selected = pagerState.currentPage % visibleDotLimit == idx
                            Box(
                                modifier = Modifier
                                    .height(4.dp)
                                    .width(if (selected) 12.dp else 4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.45f))
                                    .clickable {
                                        if (idx < carouselItems.size) {
                                            coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CrimsonSolid.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${carouselItems.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.90f))
                            .clickable {
                                val next = (pagerState.currentPage + 1) % carouselItems.size
                                coroutineScope.launch { pagerState.animateScrollToPage(next) }
                            }
                            .testTag("price_monitor_carousel_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = if (lang == AppLanguage.EN) "Next" else "下一個",
                            tint = CrimsonSolid,
                            modifier = Modifier
                                .size(12.dp)
                                .rotate(-90f)
                        )
                    }
                }
            }
            }
        }
    }
}

private fun formatBannerPrice(price: Double): String {
    return if (price % 1.0 == 0.0) {
        price.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
    }
}

/** v54.20 價錢走勢：價格追蹤卡上面嘅迷你走勢線（紅色折線＋尾點）。 */
@Composable
fun PriceSparkline(
    points: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val min = points.minOrNull() ?: return@Canvas
        val max = points.maxOrNull() ?: return@Canvas
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val topPad = 3.dp.toPx()
        val bottomPad = 3.dp.toPx()
        val stepX = size.width / (points.size - 1)
        val pts = points.mapIndexed { index, value ->
            Offset(
                x = index * stepX,
                y = size.height - bottomPad - (((value - min) / range).toFloat() * (size.height - topPad - bottomPad))
            )
        }
        for (i in 0 until pts.size - 1) {
            drawLine(
                color = color,
                start = pts[i],
                end = pts[i + 1],
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = color, radius = 3.dp.toPx(), center = pts.last())
    }
}

private fun bannerImageRefererFor(imageUrl: String): String? {
    val lower = imageUrl.lowercase(Locale.US)
    return when {
        lower.contains("pns.hk") -> "https://www.pns.hk/"
        lower.contains("wellcome.com.hk") || lower.contains("rtacdn") -> "https://www.wellcome.com.hk/"
        lower.contains("consumer.org.hk") -> "https://online-price-watch.consumer.org.hk/"
        else -> null
    }
}

@Composable
fun GroceryProgressHeroCard(
    completedCount: Int,
    totalCount: Int,
    completedCost: Double,
    totalEstCost: Double,
    budget: Double?,
    accentColor: Color,
    lang: AppLanguage,
    isSharedList: Boolean = false,
    collaboratorCount: Int = 0,
    onCollaborateClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_progress"
    )
    val isAllDone = totalCount > 0 && completedCount == totalCount

    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 16.dp,
                elevation = 5.dp,
                containerColor = DarkCardSurface.copy(alpha = 0.96f),
                borderColor = if (isAllDone) CatProduceColors.accent else DarkWarmBorder
            )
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Colorful Circular Progress Ring
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val sweepBrush = remember(isAllDone, accentColor) {
                        if (isAllDone) {
                            Brush.sweepGradient(
                                listOf(CatProduceColors.accent, Color(0xFF47D994), CatProduceColors.accent)
                            )
                        } else {
                            Brush.sweepGradient(
                                listOf(
                                    CatDrinksColors.accent,
                                    CatMeatColors.accent,
                                    CatHouseholdColors.accent,
                                    CatProduceColors.accent,
                                    CatDrinksColors.accent
                                )
                            )
                        }
                    }
                    Canvas(modifier = Modifier.size(46.dp)) {
                        val strokePx = 4.5.dp.toPx()
                        val diameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        drawArc(
                            color = DarkCardElevated,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = sweepBrush,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = if (isAllDone) CatProduceColors.solidDeep else WarmIvoryText
                    )
                }

                // Compact Progress Header & Stat Pills
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = Strings.shoppingProgress(lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                color = WarmSandSubtext
                            )
                            if (isSharedList) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = OceanBlueSolid,
                                    modifier = Modifier
                                        .clickable { onCollaborateClick() }
                                        .testTag("hero_collaborating_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Users,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(9.dp)
                                        )
                                        Text(
                                            text = Strings.collaboratingBadge(collaboratorCount.coerceAtLeast(1), lang),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        if (isAllDone) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CatProduceColors.accent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Sparkles,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = Strings.allDoneBadge(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = Strings.itemsCount(completedCount, totalCount, lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                                color = WarmIvoryText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CatProduceColors.solidDeep,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = Strings.spentAmountLabel(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "HK$${completedCost.toInt()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        if (budget != null) {
                            val remaining = budget - totalEstCost
                            val isOver = remaining < 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isOver) CatMeatColors.solidDeep else BurntTerracotta,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isOver) Strings.overBudgetLabel(lang) else Strings.remainingBudgetLabel(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "HK$${kotlin.math.abs(remaining).toInt()}/${budget.toInt()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CatHouseholdColors.solidDeep,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = Strings.estTotal(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "HK$${totalEstCost.toInt()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val hasBudget = budget != null && budget > 0
            val targetBarRatio = if (hasBudget) {
                (totalEstCost / budget!!).toFloat().coerceIn(0f, 1f)
            } else {
                progress.coerceIn(0f, 1f)
            }
            val animatedBarRatio by animateFloatAsState(
                targetValue = targetBarRatio,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "hero_bottom_bar_ratio"
            )
            val isOverBudget = hasBudget && totalEstCost > budget!!
            val barFillColor = when {
                isOverBudget -> CatMeatColors.accent
                hasBudget -> CoralCTA
                isAllDone -> CatProduceColors.accent
                else -> accentColor
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(TechoDotColor)
                    .testTag("hero_bottom_progress_bar")
            ) {
                if (animatedBarRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedBarRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(barFillColor)
                    )
                }
            }
        }
    }
}

@Composable
fun InlineQuickAddBar(
    lang: AppLanguage,
    isVoiceListening: Boolean = false,
    voicePartialText: String = "",
    voiceRmsLevel: Float = 0f,
    voiceLocaleTag: String = "zh-HK",
    onVoiceLocaleChange: (String) -> Unit = {},
    onMicClick: () -> Unit = {},
    onBarcodeClick: (() -> Unit)? = null,
    // v54.51：語音欄加拍照 icon（連去拍照／圖片上傳搜尋）
    onCameraClick: (() -> Unit)? = null,
    onQuickAdd: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf("") }

    fun submit() {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            onQuickAdd(trimmed)
            text = ""
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse_scale"
    )
    val effectiveScale = if (isVoiceListening) (pulseScale + voiceRmsLevel * 0.14f) else 1f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 18.dp,
                elevation = if (isVoiceListening) 10.dp else 7.dp,
                containerColor = if (isVoiceListening) CrimsonSolid else DarkCardSurface.copy(alpha = 0.96f),
                borderColor = if (isVoiceListening) CrimsonSolid else DarkWarmBorder
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bright Vibrant Microphone Voice-to-Text Button (48dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onMicClick() }
                    .testTag("inline_voice_add_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .scale(effectiveScale)
                        .clip(CircleShape)
                        // v54.54：語音輸入 icon 圓底轉紫色（全 app 一致；聆聽中保持白底紅圖）
                        .background(if (isVoiceListening) Color.White else PlumSolid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVoiceListening) LucideIcons.SquareStop else LucideIcons.Mic,
                        contentDescription = if (isVoiceListening) Strings.voiceStopDesc(lang) else Strings.voiceInputDesc(lang),
                        tint = if (isVoiceListening) CrimsonSolid else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 語音語言切換：粵語 → 國語 → 英語（撳一下轉下一種）；同 v54.38 語音輸入按鈕共用同一語言設定
            if (!isVoiceListening) {
                val voiceLangLabel = Strings.voiceLocaleLabel(voiceLocaleTag, lang)
                Surface(
                    shape = RoundedCornerShape(50),
                    // v54.54：語音語言牌跟語音 icon 一齊轉紫色底
                    color = PlumSolid,
                    modifier = Modifier
                        .clickable {
                            onVoiceLocaleChange(
                                when (voiceLocaleTag) {
                                    "zh-HK" -> "zh-TW"
                                    "zh-TW" -> "en-US"
                                    else -> "zh-HK"
                                }
                            )
                        }
                        .testTag("voice_language_toggle")
                ) {
                    Text(
                        text = voiceLangLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (onBarcodeClick != null && !isVoiceListening) {
                // Quick Barcode Scan Button (48dp touch target)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onBarcodeClick() }
                        .testTag("inline_barcode_scan_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(StampIndigo),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.ScanBarcode,
                            contentDescription = Strings.barcodeScanMenu(lang),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (onCameraClick != null && !isVoiceListening) {
                // v54.51：拍照／圖片上傳搜尋掣（同掃碼掣一樣大細）
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onCameraClick() }
                        .testTag("inline_camera_search_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(StampRose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Camera,
                            contentDescription = Strings.imagePriceScanMenu(lang),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isVoiceListening) {
                    Text(
                        text = voicePartialText.ifBlank { Strings.voiceListening(lang) },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    if (text.isEmpty()) {
                        Text(
                            text = Strings.inlineQuickAddPlaceholder(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandSubtext.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = WarmIvoryText
                        ),
                        cursorBrush = SolidColor(CoralCTA),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inline_quick_add_input")
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (!isVoiceListening) {
                // v54.28: circular quick-add button, same size as the
                // barcode-scan circle (48dp touch target, 38dp circle)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = text.isNotBlank()) { submit() }
                        .testTag("inline_quick_add_submit"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (text.isNotBlank()) CatProduceColors.accent else CoralCTA),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Strings.quickAddShort(lang),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusSegmentedPillBar(
    filterPurchased: Boolean?,
    allCount: Int,
    toBuyCount: Int,
    purchasedCount: Int,
    lang: AppLanguage,
    onSelect: (Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = DarkCardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, DarkWarmBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SegmentPill(
                label = Strings.filterAll(allCount, lang),
                selected = filterPurchased == null,
                accentColor = CoralCTA,
                selectedTextColor = Color.White,
                onClick = { onSelect(null) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_filter_all")
            )
            SegmentPill(
                label = Strings.filterToBuy(toBuyCount, lang),
                selected = filterPurchased == false,
                accentColor = CatDrinksColors.accent,
                selectedTextColor = Color.White,
                onClick = { onSelect(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_filter_to_buy")
            )
            SegmentPill(
                label = Strings.filterPurchased(purchasedCount, lang),
                selected = filterPurchased == true,
                accentColor = CatProduceColors.accent,
                selectedTextColor = Color.White,
                onClick = { onSelect(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_filter_purchased")
            )
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor else DarkButtonNeutral,
        label = "segment_bg"
    )
    Box(
        modifier = modifier
            .then(
                if (selected) Modifier.shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = WarmShadowColor.copy(alpha = 0.4f),
                    spotColor = WarmShadowColor.copy(alpha = 0.3f)
                ) else Modifier
            )
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = if (selected) selectedTextColor else WarmIvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CategoryAisleCard(
    category: String,
    items: List<ShoppingItem>,
    lang: AppLanguage,
    onTogglePurchased: (ShoppingItem) -> Unit,
    onIncrement: (ShoppingItem) -> Unit,
    onDecrement: (ShoppingItem) -> Unit,
    onEdit: (ShoppingItem) -> Unit,
    onCheckPrice: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    priceWatches: List<PriceWatchItem> = emptyList(),
    onDealBadgeClick: ((PriceWatchItem) -> Unit)? = null,
    storeTags: List<com.example.data.model.StoreTag> = emptyList(),
    cheapestNearbyLines: Map<String, CheapestNearbyLine> = emptyMap(),
    onCheapestNearbyClick: ((ShoppingItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember(category) { mutableStateOf(true) }
    val doneInAisle = items.count { it.isPurchased }
    val allAisleDone = items.isNotEmpty() && doneInAisle == items.size
    val catColors = categoryColorScheme(category)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 20.dp,
                elevation = 7.dp,
                containerColor = DarkCardSurface.copy(alpha = 0.96f),
                borderColor = if (allAisleDone) Color(0xFF868E96).copy(alpha = 0.75f) else catColors.border.copy(alpha = 0.75f),
                borderWidth = 1.2.dp
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Bright Vivid Solid Category Aisle Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        // v54.56：成個分類都買晒，標題列轉灰色（之前係綠色，Wong 話已購卡要成張灰）
                        if (allAisleDone) Color(0xFF868E96)
                        else catColors.solidDeep
                    )
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                    )

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.95f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Strings.categoryIcon(category),
                            contentDescription = Strings.category(category, lang),
                            tint = if (allAisleDone) Color(0xFF868E96) else catColors.solidDeep,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Text(
                        text = Strings.category(category, lang),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = "$doneInAisle / ${items.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = if (allAisleDone) Color(0xFF868E96).copy(alpha = 0.35f) else catColors.border.copy(alpha = 0.35f))
                    items.forEachIndexed { index, item ->
                        val matchedDeal = remember(item.name, item.isPurchased, priceWatches) {
                            if (item.isPurchased) null
                            else priceWatches.firstOrNull { it.hasDealAlert && it.matchesListItemName(item.name) }
                        }
                        GroceryAisleItemRow(
                            item = item,
                            storeTags = storeTags,
                            categoryAccent = catColors.accent,
                            categoryDeep = catColors.solidDeep,
                            categoryBorder = catColors.border,
                            lang = lang,
                            matchedDeal = matchedDeal,
                            onDealBadgeClick = onDealBadgeClick,
                            cheapestNearbyLine = cheapestNearbyLines[normalizeCheapestName(item.name)],
                            onCheapestNearbyClick = { onCheapestNearbyClick?.invoke(item) },
                            onTogglePurchased = { onTogglePurchased(item) },
                            onIncrement = { onIncrement(item) },
                            onDecrement = { onDecrement(item) },
                            onEdit = { onEdit(item) },
                            onCheckPrice = { onCheckPrice(item) },
                            onDelete = { onDelete(item) }
                        )
                        if (index < items.lastIndex) {
                            HorizontalDivider(
                                color = DarkWarmBorder,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroceryAisleItemRow(
    item: ShoppingItem,
    storeTags: List<com.example.data.model.StoreTag> = emptyList(),
    categoryAccent: Color,
    categoryDeep: Color,
    categoryBorder: Color,
    lang: AppLanguage,
    matchedDeal: PriceWatchItem? = null,
    onDealBadgeClick: ((PriceWatchItem) -> Unit)? = null,
    cheapestNearbyLine: CheapestNearbyLine? = null,
    onCheapestNearbyClick: (() -> Unit)? = null,
    onTogglePurchased: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onCheckPrice: () -> Unit,
    onDelete: () -> Unit
) {
    val rowBg by animateColorAsState(
        targetValue = if (item.isPurchased) DarkCardElevated.copy(alpha = 0.55f) else Color.Transparent,
        label = "item_row_bg"
    )

    // v54.37 portrait redesign: name gets the full width (2 lines), chips/price
    // on their own wrapping row, offer pill full-width below, and stepper +
    // actions share one tidy bottom row with the date. Nothing removed.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable { onTogglePurchased() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("item_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Tactile circular check target
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { onTogglePurchased() }
                    .testTag("checkbox_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(CircleShape)
                        .background(
                            // v54.56：已購剔號圈轉灰（唔再綠色），成行去色
                            if (item.isPurchased) Color(0xFF868E96)
                            else Color.White
                        )
                        .border(
                            width = 1.8.dp,
                            color = if (item.isPurchased) Color(0xFF868E96) else categoryAccent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isPurchased) {
                        Icon(
                            imageVector = LucideIcons.Check,
                            contentDescription = Strings.purchasedTag(lang),
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Name: full remaining width, up to 2 lines (was 1 line, truncated)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (item.isPurchased) FontWeight.Normal else FontWeight.Bold,
                        textDecoration = if (item.isPurchased) TextDecoration.LineThrough else null,
                        fontSize = 16.sp
                    ),
                    color = if (item.isPurchased) WarmSandSubtext.copy(alpha = 0.65f) else WarmIvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.isPurchased) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF868E96)
                    ) {
                        Text(
                            text = Strings.purchasedTag(lang),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        // Chips + price: wraps instead of squeezing the name (was one crowded row)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (item.isPurchased) Color(0xFF868E96).copy(alpha = 0.14f) else categoryAccent.copy(alpha = 0.14f),
                border = BorderStroke(
                    0.8.dp,
                    if (item.isPurchased) Color(0xFF868E96).copy(alpha = 0.45f) else categoryAccent.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Strings.categoryIcon(item.category),
                        contentDescription = Strings.category(item.category, lang),
                        tint = if (item.isPurchased) Color(0xFF868E96) else categoryDeep,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = Strings.category(item.category, lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = if (item.isPurchased) Color(0xFF868E96) else categoryDeep
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (item.isPurchased) Color(0xFF868E96) else categoryAccent
            ) {
                Text(
                    text = "${item.quantity} ${Strings.unit(item.unit, lang)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            if (item.storeName.isNotBlank()) {
                val storeColorHex = storeTags.firstOrNull { it.name == item.storeName }?.displayColorHex() ?: "#868E96"
                StoreTagBadge(
                    text = item.storeName,
                    backgroundColor = if (item.isPurchased) Color(0xFF868E96)
                        else Color(android.graphics.Color.parseColor(storeColorHex)),
                    fontSize = 11.sp,
                    height = 24.dp
                )
            }

            if (item.notes.isNotBlank()) {
                Text(
                    text = "• ${item.notes}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = WarmSandSubtext,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.price != null && item.price > 0) {
                val total = (item.price * item.quantity).toInt()
                Text(
                    text = "HK$$total",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = if (item.isPurchased) WarmSandSubtext.copy(alpha = 0.65f) else categoryDeep
                )
            }

            // v54.50：三層卡片——特價、附近最平、到期日都收埋入第二層（chips 行），唔再各佔一行。
            if (matchedDeal != null && !item.isPurchased) {
                val dealText = matchedDeal.alertSummary?.takeIf { it.isNotBlank() }
                    ?: Strings.promoDealTag(lang)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StampApricot,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onDealBadgeClick?.invoke(matchedDeal) }
                        .testTag("item_promo_badge_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Tag,
                            contentDescription = Strings.promoDealTag(lang),
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = dealText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (cheapestNearbyLine != null && !item.isPurchased) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onCheapestNearbyClick?.invoke() }
                        .testTag("cheapest_nearby_${item.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.MapPin,
                        contentDescription = Strings.cheapestNearbyPrefix(lang),
                        tint = EmeraldSolid,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = buildString {
                            append(Strings.cheapestNearbyPrefix(lang))
                            append("：")
                            append(chainTitle(cheapestNearbyLine.chain, lang))
                            append(" ")
                            append(formatShortPrice(cheapestNearbyLine.price))
                            cheapestNearbyLine.distanceMeters?.let {
                                append(" · ")
                                append(formatKmDistance(it))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldSolid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val expiryLabel = item.formatExpiryLabel(isEnglish = lang == AppLanguage.EN)
            if (expiryLabel != null) {
                val expiryStatus = item.expiryStatus()
                val isUrgent = !item.isPurchased && (expiryStatus == ExpiryStatus.EXPIRED || expiryStatus == ExpiryStatus.EXPIRING_SOON)
                val badgeBg = when {
                    !item.isPurchased && expiryStatus == ExpiryStatus.EXPIRED -> CrimsonSolid
                    !item.isPurchased && expiryStatus == ExpiryStatus.EXPIRING_SOON -> AmberSolid
                    else -> DarkCardElevated
                }
                val badgeContentColor = if (isUrgent) Color.White else WarmSandSubtext
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                    border = if (!isUrgent) BorderStroke(0.8.dp, DarkWarmBorder) else null,
                    modifier = Modifier.testTag("item_expiry_badge_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Clock,
                            contentDescription = null,
                            tint = badgeContentColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = expiryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = badgeContentColor
                        )
                    }
                }
            }
        }

        // Bottom row: date (left) + stepper + store/edit/delete (right), one line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Calendar,
                    contentDescription = Strings.createdDate(lang),
                    tint = WarmSandSubtext.copy(alpha = 0.7f),
                    modifier = Modifier.size(10.5.dp)
                )
                Text(
                    text = item.formatCreatedDate(isEnglish = lang == AppLanguage.EN),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = WarmSandSubtext.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.updatedByName.isNotBlank()) {
                    Text(
                        text = "• ${Strings.updatedByLabel(item.updatedByName, lang)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        color = if (item.isPurchased) Color(0xFF868E96) else OceanBlueSolid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(DarkCardElevated, RoundedCornerShape(50))
                    .border(0.8.dp, DarkWarmBorder, RoundedCornerShape(50))
                    .padding(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (item.isPurchased) Color(0xFFADB5BD) else DarkButtonNeutral)
                        .clickable { onDecrement() }
                        .testTag("stepper_dec_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Minus,
                        contentDescription = Strings.decrease(lang),
                        tint = if (item.isPurchased) Color.White else OnDarkButtonNeutral,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "${item.quantity}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (item.isPurchased) Color(0xFF868E96) else WarmIvoryText,
                    modifier = Modifier.padding(horizontal = 7.dp)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (item.isPurchased) Color(0xFF868E96) else categoryAccent)
                        .clickable { onIncrement() }
                        .testTag("stepper_inc_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Plus,
                        contentDescription = Strings.increase(lang),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (item.isPurchased) Color(0xFF868E96) else OceanBlueSolid)
                        .clickable { onCheckPrice() }
                        .testTag("check_price_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Store,
                        contentDescription = Strings.checkSupermarket(lang),
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (item.isPurchased) Color(0xFF868E96) else categoryAccent)
                        .clickable { onEdit() }
                        .testTag("edit_item_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Pencil,
                        contentDescription = Strings.editItem(lang),
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (item.isPurchased) Color(0xFF868E96) else CrimsonSolid)
                        .clickable { onDelete() }
                        .testTag("delete_item_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Trash2,
                        contentDescription = Strings.deleteItem(lang),
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                }
            }
        }
    }
}
