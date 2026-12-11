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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PriceWatchItem
import com.example.data.model.TodaySpecial
import com.example.data.repository.KeywordSpecialsMatcher
import com.example.data.repository.WatchSpecialsMatcher
import com.example.data.repository.SupermarketPriceRepository
import com.example.widget.WidgetSnapshotStore
import com.example.ui.components.StandardNavDialog
import com.example.ui.components.StoreTagBadge
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.AmberWash
import com.example.ui.theme.AmberWashText
import com.example.ui.theme.WatchedRowBg
import com.example.ui.theme.LowStockWash
import com.example.ui.theme.RedWash
import com.example.ui.theme.DarkCardElevated
import com.example.util.AppLanguage
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 百佳／惠康牌色（v54.23 Wong 指定：百佳藍底、惠康紅底）
private val ParknShopBlue = Color(0xFF005EB8)
private val WellcomeRed = Color(0xFFE31837)
private val SpecialsButtonOrangeRed = Color(0xFFFF5722)

/**
 * v54.21 主頁入口掣：放喺縮短咗嘅語音新增 bar 旁邊（同一行），橙紅色。
 */
@Composable
fun TodaySpecialsEntryButton(
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SpecialsButtonOrangeRed,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
    ) {
        Icon(
            imageVector = LucideIcons.Tag,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = Strings.todaySpecialsTitle(lang),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * v54.21 今日特價：搜尋百佳／惠康當日所有特價／優惠品。
 * 數據嚟自消委會 OPW（同查價共用 6 小時快取）；可按超市同大分類篩選，
 * 撳綠色 + 直接加入購物清單（連特價價錢、優惠內容同超市牌）。
 */
@Composable
fun TodaySpecialsDialog(
    lang: AppLanguage,
    watches: List<PriceWatchItem> = emptyList(),
    subscribedKeywords: List<String> = emptyList(),
    onAddToList: (TodaySpecial) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { SupermarketPriceRepository(context.applicationContext) }

    var specials by remember { mutableStateOf<List<TodaySpecial>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var chainFilter by remember { mutableStateOf<String?>(null) } // null = 全部
    var categoryFilter by remember { mutableStateOf<String?>(null) } // null = 全部
    var addedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) {
        val loaded = runCatching { repo.loadTodaySpecials() }.getOrNull()
        if (loaded == null) {
            loadFailed = true
        } else {
            specials = loaded
            loadFailed = loaded.isEmpty()
            // v54.33：寫小工具快照（特價總數 + 關注/訂閱配對）
            if (loaded.isNotEmpty()) {
                runCatching {
                    WidgetSnapshotStore.writeSpecialsState(
                        context = context.applicationContext,
                        specialsCount = loaded.size,
                        watchMatches = WatchSpecialsMatcher.matchAll(watches, loaded).size,
                        keywordMatches = KeywordSpecialsMatcher
                            .matchAll(subscribedKeywords, loaded).size
                    )
                }
            }
        }
        isLoading = false
    }

    val parknshopCount = remember(specials) { specials.count { it.chainCode == "PARKNSHOP" } }
    val wellcomeCount = remember(specials) { specials.count { it.chainCode == "WELLCOME" } }
    val categories = remember(specials) {
        specials.groupingBy { it.categoryTop }.eachCount()
            .entries.filter { it.key.isNotBlank() }
            .sortedByDescending { it.value }
            .map { it.key }
    }
    val filtered = remember(specials, query, chainFilter, categoryFilter) {
        val q = query.trim()
        specials.filter { special ->
            (chainFilter == null || special.chainCode == chainFilter) &&
                (categoryFilter == null || special.categoryTop == categoryFilter) &&
                (q.isEmpty() || special.searchText.contains(q, ignoreCase = true) ||
                    special.displayName.contains(q, ignoreCase = true))
        }
    }
    // v54.24：關注貨配對（只限 notifyOnPromo），配對行置頂（其餘次序不變）
    fun specialKey(special: TodaySpecial) =
        "${special.chainCode}_${special.itemCode}_${special.offerText}"
    val matchedKeys = remember(filtered, watches) {
        WatchSpecialsMatcher.matchAll(watches, filtered)
            .map { specialKey(it.special) }
            .toSet()
    }
    // v54.31：訂閱關鍵字配對（key -> 關鍵字），置頂次序：關注貨 > 訂閱 > 其餘
    val subscribedByKey = remember(filtered, subscribedKeywords) {
        KeywordSpecialsMatcher.matchAll(subscribedKeywords, filtered)
            .associate { specialKey(it.special) to it.keyword }
    }
    val orderedFiltered = remember(filtered, matchedKeys, subscribedByKey) {
        if (matchedKeys.isEmpty() && subscribedByKey.isEmpty()) filtered
        else filtered.sortedBy { special ->
            val key = specialKey(special)
            when {
                key in matchedKeys -> 0
                key in subscribedByKey -> 1
                else -> 2
            }
        }
    }
    val todayLabel = remember {
        SimpleDateFormat("M月d日", Locale.TAIWAN).format(Date())
    }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 標題行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = LucideIcons.Tag,
                    contentDescription = null,
                    tint = SpecialsButtonOrangeRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.todaySpecialsTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (lang == AppLanguage.EN) "Updated today" else "${todayLabel}更新",
                    fontSize = 12.sp,
                    color = WarmSandSubtext
                )
                // v54.49：右邊 X 改圓灰底（跟「掃描收據」頁同款）；呢頁本身冇粉紅底、冇返回箭嘴，唔使刪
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
                            contentDescription = Strings.close(lang),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 搜尋框
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(Strings.todaySpecialsSearchHint(lang), fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = LucideIcons.Search,
                        contentDescription = null,
                        tint = WarmSandSubtext,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = LucideIcons.X,
                                contentDescription = null,
                                tint = WarmSandSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            )

            // 超市篩選（全部／百佳／惠康，連件數）
            // v54.36：三粒 pill 平均分闊度，件數唔再俾人切走
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChainFilterPill(
                    label = "${Strings.todaySpecialsAll(lang)} ${specials.size}",
                    selected = chainFilter == null,
                    modifier = Modifier.weight(1f),
                    onClick = { chainFilter = null }
                )
                ChainFilterPill(
                    label = "百佳 $parknshopCount",
                    selected = chainFilter == "PARKNSHOP",
                    chainColor = ParknShopBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { chainFilter = "PARKNSHOP" }
                )
                ChainFilterPill(
                    label = "惠康 $wellcomeCount",
                    selected = chainFilter == "WELLCOME",
                    chainColor = WellcomeRed,
                    modifier = Modifier.weight(1f),
                    onClick = { chainFilter = "WELLCOME" }
                )
            }

            // v54.24：關注貨特價提示（冇配對就唔顯示）
            if (matchedKeys.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberWash)
                        .border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = Strings.watchSpecialsBanner(matchedKeys.size, lang),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberWashText
                    )
                }
            }

            // v54.31：訂閱關鍵字特價提示（藍色，同關注琥珀色分開；冇配對唔顯示）
            if (subscribedByKey.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LowStockWash)
                        .border(1.dp, KeywordSubsBlue, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = Strings.keywordSubsBanner(subscribedByKey.size, lang),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeywordSubsBlue
                    )
                }
            }

            // 大分類篩選
            if (categories.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CategoryFilterPill(
                            label = Strings.todaySpecialsAll(lang),
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null }
                        )
                    }
                    items(categories, key = { it }) { category ->
                        CategoryFilterPill(
                            label = category,
                            selected = categoryFilter == category,
                            onClick = { categoryFilter = category }
                        )
                    }
                }
            }

            // 特價清單
            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoading -> Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = SpecialsButtonOrangeRed)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = Strings.todaySpecialsLoading(lang),
                            fontSize = 14.sp,
                            color = WarmSandSubtext
                        )
                    }
                    loadFailed -> Text(
                        text = Strings.todaySpecialsLoadFailed(lang),
                        fontSize = 14.sp,
                        color = WarmSandSubtext,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp)
                    )
                    filtered.isEmpty() -> Text(
                        text = Strings.todaySpecialsEmpty(lang),
                        fontSize = 14.sp,
                        color = WarmSandSubtext,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp)
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        items(
                            orderedFiltered,
                            key = { "${it.chainCode}_${it.itemCode}_${it.offerText}" }
                        ) { special ->
                            val key = "${special.chainCode}_${special.itemCode}_${special.offerText}"
                            TodaySpecialRow(
                                lang = lang,
                                special = special,
                                watched = key in matchedKeys,
                                subscribedKeyword = subscribedByKey[key],
                                added = key in addedKeys,
                                onAdd = {
                                    if (onAddToList(special)) {
                                        addedKeys = addedKeys + key
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = Strings.todaySpecialsSourceNote(lang),
                fontSize = 11.sp,
                color = WarmSandSubtext
            )

            // v54.49：底部「取消」掣（跟「掃描收據」頁底部掣同款：分隔線＋圓角 50、深灰底白字、最右）
            HorizontalDivider(
                thickness = 1.dp,
                color = DarkWarmBorder.copy(alpha = 0.85f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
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
                    Text(Strings.cancel(lang), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ChainFilterPill(
    label: String,
    selected: Boolean,
    chainColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // v54.41：百佳／惠康 pill 永遠全色（百佳 #005EB8、惠康 #E31837），唔再因未選而變淡；
    // 選中／未選改用邊框區分（選中 2dp 白色粗邊，未選 1dp 同色邊）。全部 pill 維持原樣。
    val bg = when {
        chainColor != null -> chainColor
        selected -> CoralCTA
        else -> DarkCardSurface
    }
    val borderColor = when {
        chainColor != null -> if (selected) Color.White else chainColor
        selected -> CoralCTA
        else -> DarkWarmBorder
    }
    val borderWidth = if (chainColor != null && selected) 2.dp else 1.dp
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(borderWidth, borderColor, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (chainColor != null || selected) Color.White else WarmIvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CategoryFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AmberWash else DarkCardElevated)
            .border(1.dp, DarkWarmBorder, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = WarmIvoryText
        )
    }
}

@Composable
private fun TodaySpecialRow(
    lang: AppLanguage,
    special: TodaySpecial,
    watched: Boolean,
    subscribedKeyword: String? = null,
    added: Boolean,
    onAdd: () -> Unit
) {
    val chainColor = if (special.chainCode == "PARKNSHOP") ParknShopBlue else WellcomeRed
    // v54.36 重新設計：貨名佔全闊（最多兩行），店舖牌／價錢／優惠／加入掣放下行，
    // 唔再俾左右元素夾到得返「Fre…」咁嘅殘名。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    watched -> WatchedRowBg
                    subscribedKeyword != null -> LowStockWash
                    else -> DarkCardSurface
                }
            )
            .border(
                if (watched || subscribedKeyword != null) 2.dp else 1.dp,
                when {
                    watched -> Color(0xFFFFB74D)
                    subscribedKeyword != null -> KeywordSubsBlue
                    else -> DarkWarmBorder
                },
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // 貨名（全闊，最多兩行先省略）
        Text(
            text = special.productName,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = WarmIvoryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        // 品牌 · 分類
        val sub = listOf(special.brandName, special.categoryTop)
            .filter { it.isNotBlank() }.joinToString(" · ")
        if (sub.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                fontSize = 12.sp,
                color = WarmSandSubtext,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // 關注中／訂閱徽章
        if (watched || subscribedKeyword != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (watched) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFF9800))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = Strings.watchSpecialsBadge(lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                if (subscribedKeyword != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KeywordSubsBlue)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = Strings.keywordSubsBadge(subscribedKeyword, lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // 下行：超市牌 + 價錢 + 優惠牌 + 加入掣
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoreTagBadge(
                text = special.chainNameZh,
                backgroundColor = chainColor,
                fontSize = 13.sp,
                height = 28.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            if (special.price != null) {
                Text(
                    text = "$" + String.format(Locale.US, "%.2f", special.price),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonSolid,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            // v54.48：優惠牌拎走後面 Spacer(weight 1f)——之前佢同牌爭剩餘闊度，
            // 牌得返一半闊，maxLines=1 + Ellipsis 截到得「買…」；而家牌獨佔剩餘闊度，
            // 最多兩行，長優惠（例如「買2件$14.00」）完整顯示。
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RedWash)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = special.offerText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonSolid,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (added) EmeraldSolid.copy(alpha = 0.35f) else EmeraldSolid)
                    .clickable(enabled = !added) { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (added) LucideIcons.Check else LucideIcons.Plus,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
