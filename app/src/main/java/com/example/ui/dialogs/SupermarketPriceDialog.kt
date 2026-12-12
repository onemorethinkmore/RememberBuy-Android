package com.example.ui.dialogs

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.ProductImageInfo
import com.example.data.model.ProductPriceResult
import com.example.data.model.SupermarketComparison
import com.example.data.repository.RecognizedProductResult
import com.example.data.repository.SupermarketPriceRepository
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampMatcha
import com.example.ui.theme.StampRose
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkCardSurface
import com.example.util.AppLanguage
import com.example.util.Strings
import com.example.util.VoiceSpeechController
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

@Composable
fun SupermarketPriceDialog(
    initialQuery: String,
    lang: AppLanguage = AppLanguage.ZH,
    recognizedProduct: RecognizedProductResult? = null,
    watchedCount: Int = 0,
    isProductWatched: (ProductPriceResult) -> Boolean = { false },
    onToggleWatch: ((ProductPriceResult, String) -> Unit)? = null,
    onOpenPriceMonitor: (() -> Unit)? = null,
    onTriggerImageScan: (() -> Unit)? = null,
    onTriggerBarcodeScan: (() -> Unit)? = null,
    adoptButtonLabel: String? = null,
    // v54.40：第三個參數係價錢所屬超市嘅店舖名（「惠康」/「百佳」），套用時一併寫入商品 storeName，咁主頁商品卡先會顯示返對應店舖牌
    onApplyPrice: ((Double, String, String) -> Unit)? = null,
    // v54.39：語音輸入（由主頁移過嚟；用返主頁同一個 voiceController + 語言設定，冇新 pipeline）
    voiceController: VoiceSpeechController? = null,
    voiceLocaleTag: String? = null,
    onShowVoiceLanguagePicker: (() -> Unit)? = null,
    // v54.41：格價頁語音辨識結果（主頁傳入）：填入搜尋框並即刻做格價搜尋，唔加入清單。
    voiceSearchQuery: String? = null,
    onVoiceSearchConsumed: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val coroutineScope = rememberCoroutineScope()
    val repo = remember { SupermarketPriceRepository(context) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val resultsListState = rememberLazyListState()

    fun dismissKeyboard() {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    LaunchedEffect(resultsListState.isScrollInProgress) {
        if (resultsListState.isScrollInProgress) {
            dismissKeyboard()
        }
    }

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

    var searchInput by remember { mutableStateOf(initialQuery) }
    var isLoading by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<ProductPriceResult>>(emptyList()) }
    // v54.57：類似商品（搜尋結果下面一欄；冇就成欄唔顯示）
    var similarProducts by remember { mutableStateOf<List<ProductPriceResult>>(emptyList()) }
    var searchGeneration by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    var fallbackMatchedNotice by remember { mutableStateOf<String?>(null) }
    var previewImageTarget by remember { mutableStateOf<Pair<ProductPriceResult, ProductImageInfo>?>(null) }

    val suggestedKeywords = remember(recognizedProduct, initialQuery) {
        if (recognizedProduct != null) {
            (listOf(recognizedProduct.searchKeyword) + recognizedProduct.fallbackKeywords)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        } else {
            emptyList()
        }
    }

    fun doSearch(query: String, fallbackList: List<String> = emptyList()) {
        if (query.isBlank()) return
        dismissKeyboard()
        isLoading = true
        errorMessage = null
        fallbackMatchedNotice = null
        hasSearched = true
        similarProducts = emptyList()
        val generation = ++searchGeneration
        coroutineScope.launch {
            val res = repo.searchPricesWithFallbacks(query, fallbackList)
            isLoading = false
            res.onSuccess { outcome ->
                results = outcome.results
                // v54.57：結果出咗之後先載入類似商品（OPW 快取，唔阻搜尋顯示）；
                // generation 對唔上即係已經做咗新搜尋，唔好俾舊結果覆蓋。
                if (outcome.results.isNotEmpty()) {
                    launch {
                        val similar = runCatching {
                            repo.findSimilarProducts(outcome.results)
                        }.getOrDefault(emptyList())
                        if (generation == searchGeneration) {
                            similarProducts = similar
                        }
                    }
                }
                if (outcome.usedFallback && outcome.matchedQuery.isNotBlank()) {
                    fallbackMatchedNotice = Strings.autoFallbackSearchBanner(outcome.matchedQuery, lang)
                    searchInput = outcome.matchedQuery
                }
                if (outcome.results.isEmpty()) {
                    val triedText = outcome.attemptedQueries.joinToString("、")
                    errorMessage = "找不到與「$triedText」相符的超市比價商品，請點選上方推薦詞或輸入更簡短通用的關鍵字（如：檸檬茶、鮮奶、紙巾）"
                }
            }.onFailure { e ->
                errorMessage = "查詢失敗: ${e.localizedMessage ?: "網絡連線逾時"}"
            }
        }
    }

    LaunchedEffect(initialQuery, recognizedProduct) {
        searchInput = initialQuery
        if (initialQuery.isNotBlank()) {
            val fallbacks = if (recognizedProduct != null && initialQuery == recognizedProduct.searchKeyword) {
                recognizedProduct.fallbackKeywords
            } else {
                emptyList()
            }
            doSearch(initialQuery, fallbacks)
        }
    }

    // v54.41：格價頁語音 = 搜尋。主頁喺格價頁開住嗰陣將辨識結果經 voiceSearchQuery 傳入，
    // 呢度填入搜尋框並即刻搜尋；用完即刻通知主頁清走，唔會重複搜尋，亦唔會加入清單。
    LaunchedEffect(voiceSearchQuery) {
        val q = voiceSearchQuery?.trim().orEmpty()
        if (q.isNotBlank()) {
            searchInput = q
            doSearch(q)
            onVoiceSearchConsumed()
        }
    }

    val controlsContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (recognizedProduct != null) {
                val catColors = categoryColorScheme(recognizedProduct.suggestedCategory)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSolid.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldSolid.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_recognized_product_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(EmeraldSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.ImageUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${Strings.aiDetectedProductPrefix(lang)}：${recognizedProduct.productName}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = catColors.solidDeep
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Strings.categoryIcon(recognizedProduct.suggestedCategory),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = Strings.category(recognizedProduct.suggestedCategory, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                if (suggestedKeywords.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = Strings.suggestedKeywordsLabel(lang),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestedKeywords.forEach { kw ->
                                val isCurrent = searchInput.equals(kw, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isCurrent) OceanBlueSolid else DarkCardElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrent) OceanBlueSolid else DarkWarmBorder
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboard()
                                            searchInput = kw
                                            doSearch(kw, suggestedKeywords.filterNot { it.equals(kw, ignoreCase = true) })
                                        }
                                        .testTag("suggested_kw_$kw")
                                ) {
                                    Text(
                                        text = kw,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (onTriggerImageScan != null || onTriggerBarcodeScan != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onTriggerImageScan != null) {
                        Button(
                            onClick = {
                                dismissKeyboard()
                                onTriggerImageScan()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSolid,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (isLandscape) 42.dp else 48.dp)
                                .testTag("supermarket_image_scan_btn")
                        ) {
                            Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = Strings.imagePriceScanDesc(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isLandscape) 11.5.sp else 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onTriggerBarcodeScan != null) {
                        Button(
                            onClick = {
                                dismissKeyboard()
                                onTriggerBarcodeScan()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StampIndigo,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (isLandscape) 42.dp else 48.dp)
                                .testTag("supermarket_barcode_scan_btn")
                        ) {
                            Icon(LucideIcons.ScanBarcode, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = Strings.barcodeScanShort(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isLandscape) 11.5.sp else 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // v54.39：語音輸入 pill（全闊），放喺「拍照上傳」／「掃碼搜尋」下面；
            // 撳咪即用上次語言開始聆聽，撳語言牌開選擇。辨識結果填入搜尋框做格價搜尋（v54.41），唔會加入清單。
            if (voiceController != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (voiceController.isListening) CrimsonSolid.copy(alpha = 0.92f) else DarkCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (voiceController.isListening) CrimsonSolid else DarkWarmBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_input_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { voiceController.toggleListening() }
                                .testTag("voice_input_start_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    // v54.54：語音輸入 icon 圓底轉紫色（全 app 一致；聆聽中保持白底紅圖）
                                    .background(if (voiceController.isListening) Color.White else PlumSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (voiceController.isListening) LucideIcons.SquareStop else LucideIcons.Mic,
                                    contentDescription = if (voiceController.isListening) Strings.voiceStopDesc(lang) else Strings.voiceInputTitle(lang),
                                    tint = if (voiceController.isListening) CrimsonSolid else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { voiceController.toggleListening() }
                                .padding(start = 4.dp, end = 4.dp)
                        ) {
                            Text(
                                text = Strings.voiceInputTitle(lang),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (voiceController.isListening) {
                                    voiceController.partialText.ifBlank { Strings.voiceListening(lang) }
                                } else {
                                    Strings.voiceInputHint(lang)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = if (voiceController.isListening) Color.White.copy(alpha = 0.9f) else WarmSandSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (voiceLocaleTag != null && onShowVoiceLanguagePicker != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                // v54.54：語音語言牌跟語音 icon 一齊轉紫色底
                                color = PlumSolid,
                                modifier = Modifier
                                    .clickable { onShowVoiceLanguagePicker() }
                                    .testTag("voice_input_language_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Globe,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = Strings.voiceLocaleLabel(voiceLocaleTag, lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = LucideIcons.ChevronDown,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = { Text("輸入想查詢的商品（例如：鮮奶、白米、可樂）", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = DarkCardElevated,
                    focusedContainerColor = DarkCardElevated,
                    unfocusedBorderColor = DarkWarmBorder
                ),
                trailingIcon = {
                    if (searchInput.isNotBlank()) {
                        IconButton(onClick = { searchInput = "" }) {
                            Icon(LucideIcons.X, contentDescription = "清除", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        dismissKeyboard()
                        doSearch(searchInput, suggestedKeywords.filterNot { it.equals(searchInput.trim(), ignoreCase = true) })
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supermarket_search_input")
            )

            Button(
                onClick = {
                    dismissKeyboard()
                    doSearch(searchInput, suggestedKeywords.filterNot { it.equals(searchInput.trim(), ignoreCase = true) })
                },
                enabled = !isLoading && searchInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA,
                    disabledContainerColor = DarkButtonNeutral,
                    disabledContentColor = OnDarkButtonNeutral.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (isLandscape) 42.dp else 46.dp)
                    .testTag("supermarket_search_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = OnCoralCTA,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("連線查詢惠康與百佳價格中...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    Icon(LucideIcons.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("查詢兩大超市即時現價與特價", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val encodedQuery = java.net.URLEncoder.encode(searchInput.ifBlank { "特價" }, "UTF-8").replace("+", "%20")
                Button(
                    onClick = {
                        dismissKeyboard()
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://www.wellcome.com.hk/zh-hant/search?keyword=$encodedQuery")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StampRose,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Icon(LucideIcons.ExternalLink, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("惠康官網搜尋", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        dismissKeyboard()
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://www.pns.hk/zh-hk/search?text=$encodedQuery")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StampIndigo,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Icon(LucideIcons.ExternalLink, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("百佳官網搜尋", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // v54.57：類似商品欄（直向／橫向共用；冇類似商品就成欄唔顯示，唔留空盒）
    val similarSection: LazyListScope.() -> Unit = {
        if (similarProducts.isNotEmpty()) {
            item(key = "similar_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("similar_products_header"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(OceanBlueSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Sparkles,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "類似商品",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = WarmIvoryText
                        )
                        Text(
                            text = "同類替代選擇 · 消委會格價數據",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandSubtext
                        )
                    }
                }
            }
            items(
                items = similarProducts,
                key = { "similar_" + it.itemCode.ifBlank { "${it.brandName}_${it.productName}" } }
            ) { item ->
                SimilarProductCard(
                    item = item,
                    adoptLabel = adoptButtonLabel ?: "套用此價",
                    onSelectPrice = { price, name, storeName ->
                        dismissKeyboard()
                        onApplyPrice?.invoke(price, name, storeName)
                        onDismiss()
                    }
                )
            }
        }
    }

    StandardNavDialog(
        onDismissRequest = {
            dismissKeyboard()
            onDismiss()
        },
        surfaceModifier = Modifier.testTag("supermarket_price_dialog")
    ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 14.dp,
                                end = 8.dp,
                                top = if (isLandscape) 6.dp else 12.dp,
                                bottom = if (isLandscape) 6.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isLandscape) 34.dp else 40.dp)
                                .clip(CircleShape)
                                .background(OceanBlueSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Store,
                                contentDescription = "超市比價",
                                tint = Color.White,
                                modifier = Modifier.size(if (isLandscape) 18.dp else 20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "惠康 vs 百佳 超巿即時價錢",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isLandscape) 15.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isLandscape) {
                                Text(
                                    text = "查詢惠康與百佳即時現價、特價、優惠及商品圖片",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandSubtext,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (onOpenPriceMonitor != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = StampApricot,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        dismissKeyboard()
                                        onOpenPriceMonitor()
                                    }
                                    .testTag("supermarket_open_price_monitor_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Bell,
                                        contentDescription = Strings.priceMonitorShort(lang),
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${Strings.priceMonitorShort(lang)} ($watchedCount)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                dismissKeyboard()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("supermarket_price_close_btn")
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
                                    contentDescription = "關閉",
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
                            // Left Pane: Search + Quick Actions + Official Links
                            Column(
                                modifier = Modifier
                                    .weight(0.43f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                controlsContent()
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(WashiRuleLine)
                            )

                            // Right Pane: Scrollable Results Canvas
                            LazyColumn(
                                state = resultsListState,
                                modifier = Modifier
                                    .weight(0.57f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                fallbackMatchedNotice?.let { notice ->
                                    item(key = "fallback_banner") {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = EmeraldSolid.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, EmeraldSolid.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auto_fallback_search_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = LucideIcons.Sparkles,
                                                    contentDescription = null,
                                                    tint = EmeraldSolid,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = notice,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = EmeraldSolid
                                                )
                                            }
                                        }
                                    }
                                }

                                if (errorMessage != null) {
                                    item(key = "error_banner") {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = errorMessage ?: "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }

                                if (isLoading && results.isEmpty()) {
                                    item(key = "loading_state") {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = DarkCardElevated,
                                            border = BorderStroke(1.dp, DarkWarmBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(18.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    color = OceanBlueSolid,
                                                    strokeWidth = 2.2.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "正在連線查詢惠康與百佳即時格價...",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = WarmIvoryText
                                                )
                                            }
                                        }
                                    }
                                } else if (!hasSearched && results.isEmpty()) {
                                    item(key = "empty_prompt") {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = DarkCardElevated,
                                            border = BorderStroke(1.dp, DarkWarmBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = LucideIcons.Search,
                                                    contentDescription = null,
                                                    tint = OceanBlueSolid,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = "於左側輸入商品關鍵字或拍照／掃條碼，即可查看兩大超市最新價格及優惠。",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = WarmSandSubtext
                                                )
                                            }
                                        }
                                    }
                                }

                                items(
                                    items = results,
                                    key = { it.itemCode.ifBlank { "${it.brandName}_${it.productName}" } }
                                ) { item ->
                                    ProductPriceComparisonCard(
                                        item = item,
                                        repo = repo,
                                        imageLoader = imageLoader,
                                        lang = lang,
                                        adoptLabel = adoptButtonLabel ?: "套用此價",
                                        isWatched = isProductWatched(item),
                                        onToggleWatch = onToggleWatch?.let { cb ->
                                            {
                                                dismissKeyboard()
                                                cb(item, searchInput.trim())
                                            }
                                        },
                                        onPreviewImage = { info ->
                                            dismissKeyboard()
                                            previewImageTarget = item to info
                                        },
                                        onSelectPrice = { price, name, storeName ->
                                            dismissKeyboard()
                                            onApplyPrice?.invoke(price, name, storeName)
                                            onDismiss()
                                        }
                                    )
                                }

                                // v54.57：類似商品（結果下面；冇就唔顯示）
                                similarSection()
                            }
                        }
                    } else {
                        // Portrait: Single unified LazyColumn so controls + results always scroll together smoothly
                        LazyColumn(
                            state = resultsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 14.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "portrait_controls") {
                                controlsContent()
                            }

                            fallbackMatchedNotice?.let { notice ->
                                item(key = "fallback_banner") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = EmeraldSolid.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, EmeraldSolid.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auto_fallback_search_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.Sparkles,
                                                contentDescription = null,
                                                tint = EmeraldSolid,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = notice,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldSolid
                                            )
                                        }
                                    }
                                }
                            }

                            if (errorMessage != null) {
                                item(key = "error_banner") {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = errorMessage ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            items(
                                items = results,
                                key = { it.itemCode.ifBlank { "${it.brandName}_${it.productName}" } }
                            ) { item ->
                                ProductPriceComparisonCard(
                                    item = item,
                                    repo = repo,
                                    imageLoader = imageLoader,
                                    lang = lang,
                                    adoptLabel = adoptButtonLabel ?: "套用此價",
                                    isWatched = isProductWatched(item),
                                    onToggleWatch = onToggleWatch?.let { cb ->
                                        {
                                            dismissKeyboard()
                                            cb(item, searchInput.trim())
                                        }
                                    },
                                    onPreviewImage = { info ->
                                        dismissKeyboard()
                                        previewImageTarget = item to info
                                    },
                                    onSelectPrice = { price, name, storeName ->
                                        dismissKeyboard()
                                        onApplyPrice?.invoke(price, name, storeName)
                                        onDismiss()
                                    }
                                )
                            }

                            // v54.57：類似商品（結果下面；冇就唔顯示）
                            similarSection()
                        }

                        HorizontalDivider(color = WashiRuleLine)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    dismissKeyboard()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CloseCancelButtonBg,
                                    contentColor = OnCloseCancelButton
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("關閉", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
    }

    previewImageTarget?.let { (previewItem, info) ->
        ProductImagePreviewDialog(
            productName = previewItem.productName,
            imageInfo = info,
            imageLoader = imageLoader,
            onDismiss = { previewImageTarget = null }
        )
    }
}

@Composable
private fun ProductImagePreviewDialog(
    productName: String,
    imageInfo: ProductImageInfo,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StationeryCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = productName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "圖片來源：${imageInfo.sourceName}官網",
                    style = MaterialTheme.typography.labelSmall,
                    color = when (imageInfo.sourceCode) {
                        "WELLCOME" -> StampRose
                        "PARKNSHOP" -> StampIndigo
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .techoCardStyle(cornerRadius = 16.dp, elevation = 6.dp, containerColor = DarkCardSurface),
                contentAlignment = Alignment.Center
            ) {
                val previewReferer = remember(imageInfo.imageUrl, imageInfo.sourceCode) {
                    imageRefererFor(imageInfo.imageUrl, imageInfo.sourceCode)
                }
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageInfo.imageUrl)
                        .addHeader(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .addHeader("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                        .apply {
                            if (previewReferer != null) {
                                addHeader("Referer", previewReferer)
                            }
                        }
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = productName,
                    contentScale = ContentScale.Fit,
                    loading = {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                    },
                    error = {
                        Icon(
                            imageVector = LucideIcons.Store,
                            contentDescription = "無法載入圖片",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(44.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .padding(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun ProductPriceComparisonCard(
    item: ProductPriceResult,
    repo: SupermarketPriceRepository,
    imageLoader: ImageLoader,
    lang: AppLanguage = AppLanguage.ZH,
    adoptLabel: String = "套用此價",
    isWatched: Boolean = false,
    onToggleWatch: (() -> Unit)? = null,
    onPreviewImage: (ProductImageInfo) -> Unit,
    onSelectPrice: ((Double, String, String) -> Unit)? = null
) {
    val context = LocalContext.current
    var imageInfo by remember(item.itemCode, item.productName) { mutableStateOf(item.imageInfo) }
    var isImageLoading by remember(item.itemCode, item.productName) { mutableStateOf(item.imageInfo == null) }
    var failedUrls by remember(item.itemCode, item.productName) { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(item.itemCode, item.productName, failedUrls) {
        val inlineMatch = (listOfNotNull(item.imageInfo) + item.fallbackImages)
            .firstOrNull { it.imageUrl !in failedUrls }
        if (inlineMatch != null) {
            imageInfo = inlineMatch
            isImageLoading = false
        } else {
            isImageLoading = true
            imageInfo = repo.fetchProductImageExcluding(item, failedUrls)
            isImageLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 16.dp,
                elevation = 5.dp,
                containerColor = DarkCardElevated,
                borderColor = DarkWarmBorder
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val currentImage = imageInfo
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (currentImage != null) Color.White else StationeryCard)
                        .border(1.dp, WashiRuleLine, RoundedCornerShape(12.dp))
                        .then(
                            if (currentImage != null) {
                                Modifier.clickable { onPreviewImage(currentImage) }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("product_image_${item.itemCode}"),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isImageLoading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        currentImage != null -> {
                            val referer = remember(currentImage.imageUrl, currentImage.sourceCode) {
                                imageRefererFor(currentImage.imageUrl, currentImage.sourceCode)
                            }
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(currentImage.imageUrl)
                                    .addHeader(
                                        "User-Agent",
                                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                    )
                                    .addHeader("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                                    .apply {
                                        if (referer != null) {
                                            addHeader("Referer", referer)
                                        }
                                    }
                                    .crossfade(true)
                                    .build(),
                                imageLoader = imageLoader,
                                contentDescription = item.productName,
                                contentScale = ContentScale.Fit,
                                onError = {
                                    if (currentImage.imageUrl !in failedUrls) {
                                        failedUrls = failedUrls + currentImage.imageUrl
                                    }
                                },
                                loading = {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    }
                                },
                                error = {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = LucideIcons.Store,
                                            contentDescription = item.productName,
                                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .padding(4.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(topStart = 6.dp),
                                color = when (currentImage.sourceCode) {
                                    "WELLCOME" -> StampRose.copy(alpha = 0.92f)
                                    "PARKNSHOP" -> StampIndigo.copy(alpha = 0.92f)
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                                },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text(
                                    text = currentImage.sourceName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        else -> {
                            Icon(
                                imageVector = LucideIcons.Store,
                                contentDescription = item.productName,
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.brandName.isNotBlank() || item.categoryName.isNotBlank()) {
                        Text(
                            text = listOf(item.brandName, item.categoryName).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    item.bestSupermarket?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (badge.contains("惠康")) StampRose else if (badge.contains("百佳")) StampIndigo else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (onToggleWatch != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isWatched) EmeraldSolid else StampApricot.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (isWatched) EmeraldSolid else StampApricot
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleWatch() }
                                .testTag("toggle_watch_${item.itemCode}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Bell,
                                    contentDescription = if (isWatched) Strings.trackingActiveBtn(lang) else Strings.trackPromoBtn(lang),
                                    tint = if (isWatched) Color.White else StampApricot,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isWatched) Strings.trackingActiveBtn(lang) else Strings.trackPromoBtn(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isWatched) Color.White else StampApricot
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = WashiRuleLine.copy(alpha = 0.8f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SupermarketRow(
                    name = "惠康 Wellcome",
                    tagColor = StampRose,
                    data = item.wellcome,
                    adoptLabel = adoptLabel,
                    onAdopt = onSelectPrice?.let { cb ->
                        item.wellcome?.let { w ->
                            {
                                val p = w.promoPricePerUnit ?: w.currentPrice ?: 0.0
                                cb(p, item.productName, "惠康")
                            }
                        }
                    }
                )

                SupermarketRow(
                    name = "百佳 PARKnSHOP",
                    tagColor = StampIndigo,
                    data = item.parknshop,
                    adoptLabel = adoptLabel,
                    onAdopt = onSelectPrice?.let { cb ->
                        item.parknshop?.let { p ->
                            {
                                val price = p.promoPricePerUnit ?: p.currentPrice ?: 0.0
                                cb(price, item.productName, "百佳")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SupermarketRow(
    name: String,
    tagColor: Color,
    data: SupermarketComparison?,
    adoptLabel: String = "套用此價",
    onAdopt: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StationeryCard,
        border = BorderStroke(1.dp, WashiRuleLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 第一行：超市名稱 + 官網按鈕（或無報價提示）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(tagColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (data != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DarkButtonNeutral,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clickable {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(data.officialWebUrl)
                                )
                                context.startActivity(intent)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "官網",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = OnDarkButtonNeutral
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = LucideIcons.ExternalLink,
                                contentDescription = "前往官網",
                                modifier = Modifier.size(10.dp),
                                tint = OnDarkButtonNeutral
                            )
                        }
                    }
                } else {
                    Text(
                        text = "暫無此店報價",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            // 第二行（如有特價/優惠）：全寬顯示優惠內容
            if (data != null && !data.offerDescription.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.Tag,
                        contentDescription = null,
                        tint = StampApricot,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "特價優惠：${data.offerDescription}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = StampApricot
                    )
                }
            }

            // 第三行：價錢（連同均價）+ 套用按鈕
            if (data != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = data.formattedCurrentPrice,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BurntTerracotta
                        )
                        if (data.promoPricePerUnit != null &&
                            data.currentPrice != null &&
                            data.promoPricePerUnit < data.currentPrice
                        ) {
                            Text(
                                text = "均價約 HK$ ${String.format("%.2f", data.promoPricePerUnit)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = StampMatcha
                            )
                        }
                    }

                    if (onAdopt != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CoralCTA,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { onAdopt() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = adoptLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = OnCoralCTA
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = OnCoralCTA
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * v54.57 類似商品一列：全寬貨名（跟今日特價行款）、品牌・分類副行、
 * 惠康紅／百佳藍價錢牌。撳價錢牌 = 同正常結果一樣套用
 * （價錢＋貨名＋店舖名一併傳出，主頁寫入 storeName 牌，v54.40 行為）。
 * 唔載入商品圖，十件都唔會多十個網絡請求。
 */
@Composable
private fun SimilarProductCard(
    item: ProductPriceResult,
    adoptLabel: String = "套用此價",
    onSelectPrice: ((Double, String, String) -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 16.dp,
                elevation = 5.dp,
                containerColor = DarkCardElevated,
                borderColor = DarkWarmBorder
            )
            .testTag("similar_product_${item.itemCode}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.productName,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (item.brandName.isNotBlank() || item.categoryName.isNotBlank()) {
                Text(
                    text = listOf(item.brandName, item.categoryName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SimilarChainPriceTag(
                    chainName = "惠康",
                    tagColor = Color(0xFFE31837),
                    data = item.wellcome,
                    adoptLabel = adoptLabel,
                    modifier = Modifier.weight(1f),
                    onAdopt = onSelectPrice?.let { cb ->
                        item.wellcome?.let { w ->
                            {
                                val price = w.promoPricePerUnit ?: w.currentPrice ?: 0.0
                                cb(price, item.productName, "惠康")
                            }
                        }
                    }
                )
                SimilarChainPriceTag(
                    chainName = "百佳",
                    tagColor = Color(0xFF005EB8),
                    data = item.parknshop,
                    adoptLabel = adoptLabel,
                    modifier = Modifier.weight(1f),
                    onAdopt = onSelectPrice?.let { cb ->
                        item.parknshop?.let { p ->
                            {
                                val price = p.promoPricePerUnit ?: p.currentPrice ?: 0.0
                                cb(price, item.productName, "百佳")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SimilarChainPriceTag(
    chainName: String,
    tagColor: Color,
    data: SupermarketComparison?,
    adoptLabel: String,
    modifier: Modifier = Modifier,
    onAdopt: (() -> Unit)? = null
) {
    val hasPrice = data != null && (data.currentPrice != null || data.promoPricePerUnit != null)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (data != null) tagColor else DarkCardElevated,
        border = if (data != null) null else BorderStroke(1.dp, WashiRuleLine),
        modifier = modifier.then(
            if (data != null && hasPrice && onAdopt != null) {
                Modifier.clickable { onAdopt() }
            } else {
                Modifier
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = chainName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (data != null) Color.White else MaterialTheme.colorScheme.outline
            )
            if (data != null) {
                Text(
                    text = data.formattedCurrentPrice,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (data.promoPricePerUnit != null &&
                    data.currentPrice != null &&
                    data.promoPricePerUnit < data.currentPrice
                ) {
                    Text(
                        text = "均價約 HK$ ${String.format("%.2f", data.promoPricePerUnit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (!data.offerDescription.isNullOrBlank()) {
                    Text(
                        text = data.offerDescription,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasPrice && onAdopt != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = adoptLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Icon(
                            imageVector = LucideIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = Color.White
                        )
                    }
                }
            } else {
                Text(
                    text = "暫無報價",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

private fun imageRefererFor(imageUrl: String, sourceCode: String): String? {
    val lower = imageUrl.lowercase()
    return when {
        lower.contains("pns.hk") || sourceCode == "PARKNSHOP" -> "https://www.pns.hk/"
        lower.contains("wellcome.com.hk") || lower.contains("rtacdn") || sourceCode == "WELLCOME" ->
            "https://www.wellcome.com.hk/"
        lower.contains("consumer.org.hk") -> "https://online-price-watch.consumer.org.hk/"
        else -> null
    }
}
