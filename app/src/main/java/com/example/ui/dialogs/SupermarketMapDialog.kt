package com.example.ui.dialogs

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration as AndroidConfiguration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.SupermarketChain
import com.example.data.model.SupermarketStore
import com.example.data.model.distanceMetersBetween
import com.example.data.model.formatDistanceLabel
import com.example.data.repository.SupermarketStoreRepository
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.DeviceLocation
import com.example.util.Strings
import com.example.util.copyStoreAddressToClipboard
import com.example.util.fetchCurrentDeviceLocation
import com.example.util.hasAnyLocationPermission
import com.example.util.openGoogleMapsNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

private enum class MapChainFilter {
    ALL, PARKNSHOP, WELLCOME
}

@Composable
fun SupermarketMapDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == AndroidConfiguration.ORIENTATION_LANDSCAPE
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val storeRepository = remember(context) { SupermarketStoreRepository(context.applicationContext) }

    var stores by remember { mutableStateOf<List<SupermarketStore>>(emptyList()) }
    var isLoadingStores by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var selectedChainFilter by remember { mutableStateOf(MapChainFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var geoFallbackCenter by remember { mutableStateOf<DeviceLocation?>(null) }
    var isGeocodingQuery by remember { mutableStateOf(false) }
    var selectedStore by remember { mutableStateOf<SupermarketStore?>(null) }
    var isEnrichingAddress by remember { mutableStateOf(false) }

    var hasLocationPermission by remember { mutableStateOf(hasAnyLocationPermission(context)) }
    var userLocation by remember { mutableStateOf<DeviceLocation?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<MapView?>(null) }
    var centeredOnUserOnce by remember { mutableStateOf(false) }

    val pinDrawables = remember(context, lang) {
        MapPinDrawables(
            parknshop = createStoreMarkerDrawable(
                context = context,
                fillColor = StampIndigo.toArgb(),
                badgeText = if (lang == AppLanguage.EN) "P" else "百",
                selected = false
            ),
            parknshopSelected = createStoreMarkerDrawable(
                context = context,
                fillColor = StampIndigo.toArgb(),
                badgeText = if (lang == AppLanguage.EN) "P" else "百",
                selected = true
            ),
            wellcome = createStoreMarkerDrawable(
                context = context,
                fillColor = StampRose.toArgb(),
                badgeText = if (lang == AppLanguage.EN) "W" else "惠",
                selected = false
            ),
            wellcomeSelected = createStoreMarkerDrawable(
                context = context,
                fillColor = StampRose.toArgb(),
                badgeText = if (lang == AppLanguage.EN) "W" else "惠",
                selected = true
            ),
            userLocation = createUserLocationDrawable(context)
        )
    }

    fun refreshStores(forceRefresh: Boolean) {
        coroutineScope.launch {
            isLoadingStores = true
            loadError = null
            val res = storeRepository.getHongKongStores(forceRefresh = forceRefresh)
            res.onSuccess { list ->
                stores = list
                isLoadingStores = false
            }.onFailure { err ->
                loadError = err.message ?: "Load failed"
                isLoadingStores = false
            }
        }
    }

    fun locateUser(centerMap: Boolean) {
        if (!hasAnyLocationPermission(context)) return
        coroutineScope.launch {
            isLocating = true
            val loc = fetchCurrentDeviceLocation(context)
            isLocating = false
            if (loc != null) {
                userLocation = loc
                if (centerMap || !centeredOnUserOnce) {
                    centeredOnUserOnce = true
                    mapRef?.controller?.let { ctrl ->
                        ctrl.setZoom(15.2)
                        ctrl.animateTo(GeoPoint(loc.latitude, loc.longitude))
                    }
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            hasAnyLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            locateUser(centerMap = true)
        }
    }

    LaunchedEffect(Unit) {
        refreshStores(forceRefresh = false)
        if (hasAnyLocationPermission(context)) {
            locateUser(centerMap = true)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Enrich selected store address asynchronously if OSM node omitted street tags
    LaunchedEffect(selectedStore?.id) {
        val current = selectedStore ?: run {
            isEnrichingAddress = false
            return@LaunchedEffect
        }
        if (!current.hasDetailedAddress) {
            isEnrichingAddress = true
            val enriched = storeRepository.enrichStoreAddressIfBlank(current)
            isEnrichingAddress = false
            if (enriched.address != current.address) {
                if (selectedStore?.id == enriched.id) {
                    selectedStore = enriched
                }
                stores = stores.map { if (it.id == enriched.id) enriched else it }
            }
        } else {
            isEnrichingAddress = false
        }
    }

    val pnsCount = remember(stores) { stores.count { it.chain == SupermarketChain.PARKNSHOP } }
    val wellcomeCount = remember(stores) { stores.count { it.chain == SupermarketChain.WELLCOME } }

    val chainFilterEnum = when (selectedChainFilter) {
        MapChainFilter.ALL -> null
        MapChainFilter.PARKNSHOP -> SupermarketChain.PARKNSHOP
        MapChainFilter.WELLCOME -> SupermarketChain.WELLCOME
    }

    val baseSearchResult = remember(stores, chainFilterEnum, searchQuery) {
        SupermarketStoreRepository.filterStores(stores, chainFilterEnum, searchQuery)
    }

    val filteredStores = remember(stores, chainFilterEnum, baseSearchResult, geoFallbackCenter) {
        if (baseSearchResult.stores.isNotEmpty() || geoFallbackCenter == null) {
            baseSearchResult.stores
        } else {
            val center = geoFallbackCenter!!
            val chainScoped = if (chainFilterEnum == null) stores else stores.filter { it.chain == chainFilterEnum }
            chainScoped
                .filter { distanceMetersBetween(center.latitude, center.longitude, it.latitude, it.longitude) <= 2800.0 }
                .sortedBy { distanceMetersBetween(center.latitude, center.longitude, it.latitude, it.longitude) }
        }
    }
    val matchedAreaAnchor = baseSearchResult.matchedAnchor

    // Debounced remote HK place geocode fallback when local search has 0 matches
    LaunchedEffect(searchQuery, baseSearchResult.stores.size, stores.size) {
        val q = searchQuery.trim()
        if (q.length < 2 || baseSearchResult.stores.isNotEmpty() || matchedAreaAnchor != null || stores.isEmpty()) {
            geoFallbackCenter = null
            isGeocodingQuery = false
            return@LaunchedEffect
        }
        delay(450L)
        isGeocodingQuery = true
        val resolved = storeRepository.geocodeHkPlace(q)
        isGeocodingQuery = false
        geoFallbackCenter = resolved
        if (resolved != null) {
            mapRef?.controller?.let { ctrl ->
                ctrl.setZoom(14.6)
                ctrl.animateTo(GeoPoint(resolved.latitude, resolved.longitude))
            }
        }
    }

    val nearestRecommendation = remember(stores, userLocation) {
        val loc = userLocation ?: return@remember null
        SupermarketStoreRepository.findNearestByChain(stores, loc.latitude, loc.longitude)
    }

    // Nearby branches list (v54.17, matches iOS map): the filtered stores
    // (chain filter + search) sorted by distance from the user. Without
    // location the store-table order is kept and no distances are shown.
    // Capped at 80 rows like iOS (filteredStores.prefix(80)).
    val nearbyBranches = remember(filteredStores, userLocation) {
        val loc = userLocation
        val sorted = if (loc != null) {
            filteredStores.sortedBy { distanceMetersBetween(loc.latitude, loc.longitude, it.latitude, it.longitude) }
        } else {
            filteredStores
        }
        sorted.take(80)
    }

    // Auto-select the closest store once when user location & stores are both ready
    LaunchedEffect(nearestRecommendation) {
        if (selectedStore == null && nearestRecommendation != null && searchQuery.isBlank()) {
            val pns = nearestRecommendation.nearestParknshop
            val wel = nearestRecommendation.nearestWellcome
            val closest = listOfNotNull(pns, wel).minByOrNull { it.second }?.first
            if (closest != null) {
                selectedStore = closest
            }
        }
    }

    // Focus map and update selection whenever user searches an area / store
    LaunchedEffect(searchQuery, matchedAreaAnchor, filteredStores, mapRef) {
        val q = searchQuery.trim()
        if (q.isEmpty()) return@LaunchedEffect
        val anchor = matchedAreaAnchor
        when {
            anchor != null -> {
                val targetLat = anchor.lat
                val targetLon = anchor.lon
                mapRef?.controller?.let { ctrl ->
                    ctrl.setZoom(14.4)
                    ctrl.animateTo(GeoPoint(targetLat, targetLon))
                }
                if (filteredStores.isNotEmpty() && filteredStores.none { it.id == selectedStore?.id }) {
                    selectedStore = filteredStores.minByOrNull {
                        distanceMetersBetween(targetLat, targetLon, it.latitude, it.longitude)
                    }
                }
            }
            filteredStores.isNotEmpty() -> {
                val target = userLocation?.let { loc ->
                    filteredStores.minByOrNull {
                        distanceMetersBetween(loc.latitude, loc.longitude, it.latitude, it.longitude)
                    }
                } ?: filteredStores.first()
                mapRef?.controller?.let { ctrl ->
                    ctrl.setZoom(14.8)
                    ctrl.animateTo(GeoPoint(target.latitude, target.longitude))
                }
                if (filteredStores.none { it.id == selectedStore?.id }) {
                    selectedStore = target
                }
            }
        }
    }

    val quickAreas = remember(lang) {
        if (lang == AppLanguage.EN) {
            listOf(
                "Sheung Shui", "Tin Shui Wai", "Yuen Long", "Tuen Mun", "Fanling",
                "Tai Po", "Sha Tin", "Tseung Kwan O", "Tsuen Wan", "Mong Kok",
                "Sham Shui Po", "Kwun Tong", "Causeway Bay", "Central", "Tung Chung"
            )
        } else {
            listOf(
                "上水", "天水圍", "元朗", "屯門", "粉嶺",
                "大埔", "沙田", "馬鞍山", "將軍澳", "荃灣",
                "旺角", "深水埗", "九龍灣", "觀塘", "銅鑼灣",
                "灣仔", "中環", "北角", "東涌"
            )
        }
    }

    val chainFilterRow: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoreFilterChip(
                label = Strings.storeMapAllFilter(stores.size, lang),
                selected = selectedChainFilter == MapChainFilter.ALL,
                accentColor = EmeraldSolid,
                onClick = { selectedChainFilter = MapChainFilter.ALL },
                modifier = Modifier
                    .weight(1f)
                    .testTag("store_filter_all")
            )
            StoreFilterChip(
                label = Strings.storeMapPnsFilter(pnsCount, lang),
                selected = selectedChainFilter == MapChainFilter.PARKNSHOP,
                accentColor = StampIndigo,
                onClick = { selectedChainFilter = MapChainFilter.PARKNSHOP },
                modifier = Modifier
                    .weight(1f)
                    .testTag("store_filter_pns")
            )
            StoreFilterChip(
                label = Strings.storeMapWellcomeFilter(wellcomeCount, lang),
                selected = selectedChainFilter == MapChainFilter.WELLCOME,
                accentColor = StampRose,
                onClick = { selectedChainFilter = MapChainFilter.WELLCOME },
                modifier = Modifier
                    .weight(1f)
                    .testTag("store_filter_wellcome")
            )
        }
    }

    val searchAndQuickAreaBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkCardElevated,
                border = BorderStroke(1.dp, DarkWarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Search,
                        contentDescription = null,
                        tint = WarmSandSubtext,
                        modifier = Modifier.size(15.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = Strings.storeSearchPlaceholder(lang),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = WarmSandSubtext.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                color = WarmIvoryText
                            ),
                            cursorBrush = SolidColor(OceanBlueSolid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_map_search_input")
                        )
                    }
                    if (searchQuery.trim().isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (filteredStores.isNotEmpty()) EmeraldSolid.copy(alpha = 0.14f) else CrimsonSolid.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (isGeocodingQuery) {
                                    "..."
                                } else {
                                    Strings.searchResultsCount(filteredStores.size, lang)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (filteredStores.isNotEmpty()) EmeraldSolid else CrimsonSolid,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.clearSearch(lang),
                            tint = WarmSandSubtext,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    searchQuery = ""
                                    geoFallbackCenter = null
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_quick_area_row")
            ) {
                items(quickAreas) { area ->
                    val isAreaActive = searchQuery.trim().equals(area, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isAreaActive) OceanBlueSolid else DarkCardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isAreaActive) OceanBlueSolid else DarkWarmBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                searchQuery = if (isAreaActive) "" else area
                            }
                    ) {
                        Text(
                            text = area,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isAreaActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isAreaActive) Color.White else WarmIvoryText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (searchQuery.trim().isNotEmpty() && filteredStores.isEmpty() && !isGeocodingQuery && !isLoadingStores) {
                Text(
                    text = Strings.noMatchingStoresHint(lang),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = CrimsonSolid
                )
            }
        }
    }

    val mapViewportBlock: @Composable (Modifier) -> Unit = { boxModifier ->
        Box(
            modifier = boxModifier.clip(RoundedCornerShape(16.dp))
        ) {
            val mapViewInstance = remember(context) {
                Configuration.getInstance().apply {
                    userAgentValue = context.packageName
                    osmdroidBasePath = File(context.cacheDir, "osmdroid")
                    osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
                }
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    controller.setZoom(12.2)
                    controller.setCenter(GeoPoint(22.3193, 114.1694))
                }
            }

            DisposableEffect(lifecycleOwner, mapViewInstance) {
                mapRef = mapViewInstance
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> mapViewInstance.onResume()
                        Lifecycle.Event.ON_PAUSE -> mapViewInstance.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    mapViewInstance.onDetach()
                    if (mapRef === mapViewInstance) mapRef = null
                }
            }

            AndroidView(
                factory = { mapViewInstance },
                update = { map ->
                    map.overlays.clear()
                    val selectedId = selectedStore?.id
                    filteredStores.forEach { store ->
                        val isSelected = store.id == selectedId
                        val marker = Marker(map).apply {
                            position = GeoPoint(store.latitude, store.longitude)
                            title = store.displayName(lang)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = when (store.chain) {
                                SupermarketChain.PARKNSHOP ->
                                    if (isSelected) pinDrawables.parknshopSelected else pinDrawables.parknshop
                                SupermarketChain.WELLCOME ->
                                    if (isSelected) pinDrawables.wellcomeSelected else pinDrawables.wellcome
                            }
                            setInfoWindow(null)
                            setOnMarkerClickListener { _, _ ->
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                selectedStore = store
                                map.controller.animateTo(GeoPoint(store.latitude, store.longitude))
                                true
                            }
                        }
                        map.overlays.add(marker)
                    }

                    userLocation?.let { loc ->
                        val userMarker = Marker(map).apply {
                            position = GeoPoint(loc.latitude, loc.longitude)
                            title = Strings.myLocationLabel(lang)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = pinDrawables.userLocation
                            setInfoWindow(null)
                        }
                        map.overlays.add(userMarker)
                    }

                    map.invalidate()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("store_map_view")
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, DarkWarmBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegendDot(color = StampIndigo, label = if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳")
                    LegendDot(color = StampRose, label = if (lang == AppLanguage.EN) "Wellcome" else "惠康")
                    if (userLocation != null) {
                        LegendDot(color = EmeraldSolid, label = if (lang == AppLanguage.EN) "Me" else "我")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, OceanBlueSolid.copy(alpha = 0.5f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        if (hasAnyLocationPermission(context)) {
                            locateUser(centerMap = true)
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                    .testTag("store_map_locate_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = OceanBlueSolid,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = LucideIcons.LocateFixed,
                            contentDescription = Strings.locateMeBtn(lang),
                            tint = OceanBlueSolid,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = if (isLocating) Strings.locatingStatus(lang) else Strings.locateMeBtn(lang),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = OceanBlueSolid
                    )
                }
            }

            if (isLoadingStores && stores.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = EmeraldSolid,
                            strokeWidth = 2.2.dp
                        )
                        Text(
                            text = Strings.storeMapLoading(lang),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmIvoryText
                        )
                    }
                }
            } else if (loadError != null && stores.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, CrimsonSolid.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = loadError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonSolid
                        )
                        Button(
                            onClick = { refreshStores(forceRefresh = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = OceanBlueSolid)
                        ) {
                            Text(Strings.retryLoadStoresBtn(lang), color = Color.White)
                        }
                    }
                }
            }
        }
    }

    val storeDetailsAndNearestBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (userLocation != null && nearestRecommendation != null) {
                Text(
                    text = Strings.nearestRecommendationsTitle(lang),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = WarmSandSubtext
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    nearestRecommendation.nearestParknshop?.let { (store, dist) ->
                        NearestStoreSuggestionCard(
                            store = store,
                            distanceMeters = dist,
                            accentColor = StampIndigo,
                            isSelected = selectedStore?.id == store.id,
                            lang = lang,
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                selectedStore = store
                                mapRef?.controller?.let { ctrl ->
                                    ctrl.setZoom(16.0)
                                    ctrl.animateTo(GeoPoint(store.latitude, store.longitude))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nearest_parknshop_card")
                        )
                    }
                    nearestRecommendation.nearestWellcome?.let { (store, dist) ->
                        NearestStoreSuggestionCard(
                            store = store,
                            distanceMeters = dist,
                            accentColor = StampRose,
                            isSelected = selectedStore?.id == store.id,
                            lang = lang,
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                selectedStore = store
                                mapRef?.controller?.let { ctrl ->
                                    ctrl.setZoom(16.0)
                                    ctrl.animateTo(GeoPoint(store.latitude, store.longitude))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nearest_wellcome_card")
                        )
                    }
                }
            } else if (!hasLocationPermission || userLocation == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OceanBlueSolid.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, OceanBlueSolid.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.LocateFixed,
                            contentDescription = null,
                            tint = OceanBlueSolid,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Strings.locationPermissionPrompt(lang),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = WarmIvoryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OceanBlueSolid,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (hasAnyLocationPermission(context)) {
                                        locateUser(centerMap = true)
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                        ) {
                            Text(
                                text = Strings.enableLocationBtn(lang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            val activeStore = selectedStore
            if (activeStore != null) {
                val chainColor = if (activeStore.chain == SupermarketChain.PARKNSHOP) StampIndigo else StampRose
                val distanceToStore = userLocation?.let { loc ->
                    distanceMetersBetween(loc.latitude, loc.longitude, activeStore.latitude, activeStore.longitude)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DarkCardElevated,
                    border = BorderStroke(1.2.dp, chainColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_store_detail_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = chainColor
                            ) {
                                Text(
                                    text = activeStore.chainTitle(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            val areaBadge = activeStore.areaLabel()
                            if (areaBadge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, DarkWarmBorder)
                                ) {
                                    Text(
                                        text = areaBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = WarmSandSubtext,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            if (distanceToStore != null) {
                                Text(
                                    text = formatDistanceLabel(distanceToStore, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldSolid
                                )
                            }
                        }

                        Text(
                            text = activeStore.displayName(lang),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = WarmIvoryText
                        )

                        val fullAddressDisplay = when {
                            activeStore.hasDetailedAddress -> activeStore.address
                            isEnrichingAddress -> Strings.resolvingAddressHint(lang)
                            else -> "${activeStore.areaLabel().ifBlank { activeStore.district }} (${String.format(java.util.Locale.US, "%.5f, %.5f", activeStore.latitude, activeStore.longitude)})"
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.MapPin,
                                contentDescription = null,
                                tint = chainColor,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(13.dp)
                            )
                            Text(
                                text = "${Strings.addressLabel(lang)}：$fullAddressDisplay",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = WarmIvoryText
                            )
                        }

                        if (activeStore.openingHours.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Clock,
                                    contentDescription = null,
                                    tint = WarmSandSubtext,
                                    modifier = Modifier.size(12.5.dp)
                                )
                                Text(
                                    text = "${Strings.openingHoursLabel(lang)}：${activeStore.openingHours}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = WarmSandSubtext
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.let { base ->
                                if (activeStore.phone.isNotBlank()) {
                                    base.clickable {
                                        val dialUri = Uri.parse("tel:${activeStore.phone.replace(" ", "")}")
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, dialUri))
                                        }
                                    }
                                } else {
                                    base
                                }
                            }
                        ) {
                            Icon(
                                imageVector = LucideIcons.Phone,
                                contentDescription = null,
                                tint = if (activeStore.phone.isNotBlank()) OceanBlueSolid else WarmSandSubtext,
                                modifier = Modifier.size(12.5.dp)
                            )
                            Text(
                                text = if (activeStore.phone.isNotBlank()) {
                                    "${Strings.phoneLabel(lang)}：${activeStore.phone}"
                                } else {
                                    "${Strings.phoneLabel(lang)}：${Strings.phoneUnavailable(lang)}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    textDecoration = if (activeStore.phone.isNotBlank()) TextDecoration.Underline else TextDecoration.None
                                ),
                                color = if (activeStore.phone.isNotBlank()) OceanBlueSolid else WarmSandSubtext
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyStoreAddressToClipboard(context, activeStore, lang)
                                    Toast.makeText(
                                        context,
                                        Strings.addressCopiedToast(lang),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, chainColor.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("store_copy_address_btn")
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Copy,
                                    contentDescription = null,
                                    tint = chainColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = Strings.copyAddressBtn(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = chainColor
                                )
                            }

                            Button(
                                onClick = { openGoogleMapsNavigation(context, activeStore, lang) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldSolid,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("store_navigate_gmaps_btn")
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Navigation,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = Strings.navigateGoogleMapsBtn(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DarkCardElevated,
                    border = BorderStroke(1.dp, DarkWarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.MapPin,
                            contentDescription = null,
                            tint = BurntTerracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Strings.tapMarkerHint(lang),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = WarmSandSubtext
                        )
                    }
                }
            }

            // Nearby branches list (v54.17, matches iOS map): filtered stores
            // sorted by distance; tap selects the branch and centres the map.
            // Shown only when more than one branch matches, like iOS.
            if (nearbyBranches.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    nearbyBranches.forEach { branch ->
                        val branchDistance = userLocation?.let { loc ->
                            distanceMetersBetween(loc.latitude, loc.longitude, branch.latitude, branch.longitude)
                        }
                        NearbyBranchRow(
                            store = branch,
                            distanceMeters = branchDistance,
                            isSelected = selectedStore?.id == branch.id,
                            lang = lang,
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                selectedStore = branch
                                mapRef?.controller?.let { ctrl ->
                                    ctrl.setZoom(16.0)
                                    ctrl.animateTo(GeoPoint(branch.latitude, branch.longitude))
                                }
                            },
                            modifier = Modifier.testTag("nearby_branch_row_${branch.id}")
                        )
                    }
                }
            }
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCardSurface,
        surfaceModifier = Modifier.testTag("supermarket_map_dialog")
    ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 14.dp,
                                end = 8.dp,
                                top = if (isLandscape) 6.dp else 10.dp,
                                bottom = if (isLandscape) 4.dp else 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isLandscape) 30.dp else 34.dp)
                                .clip(CircleShape)
                                .background(EmeraldSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.MapPin,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(if (isLandscape) 16.dp else 18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.storeMapTitle(lang),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isLandscape) 15.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (stores.isNotEmpty()) {
                                    if (lang == AppLanguage.EN) {
                                        "PARKnSHOP $pnsCount · Wellcome $wellcomeCount"
                                    } else {
                                        "全港百佳 $pnsCount 間 · 惠康 $wellcomeCount 間"
                                    }
                                } else {
                                    Strings.storeMapLoading(lang)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = WarmSandSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { refreshStores(forceRefresh = true) },
                            enabled = !isLoadingStores,
                            modifier = Modifier.testTag("store_map_refresh_btn")
                        ) {
                            if (isLoadingStores) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = OceanBlueSolid,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = LucideIcons.RefreshCw,
                                    contentDescription = Strings.retryLoadStoresBtn(lang),
                                    tint = OceanBlueSolid,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("store_map_close_btn")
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
                                    contentDescription = Strings.close(lang),
                                    tint = OnCloseCancelButton,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (isLandscape) {
                        HorizontalDivider(color = DarkWarmBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            // Left Pane (Scrollable): Search + Quick Areas + Nearest + Selected Store Details
                            Column(
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                searchAndQuickAreaBlock()
                                storeDetailsAndNearestBlock()
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(DarkWarmBorder)
                            )

                            // Right Pane: Filter Pills + Full-Height Interactive Map
                            Column(
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chainFilterRow(Modifier.fillMaxWidth())
                                mapViewportBlock(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }
                    } else {
                        // Portrait: Filter + Search above Map, Details below Map
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chainFilterRow(Modifier.fillMaxWidth())
                            searchAndQuickAreaBlock()
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        mapViewportBlock(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 210.dp)
                                .padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = DarkWarmBorder)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 275.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            storeDetailsAndNearestBlock()
                        }
                    }
    }
}

private fun Strings.myLocationLabel(lang: AppLanguage): String =
    if (lang == AppLanguage.EN) "My Location" else "我的位置"

@Composable
private fun StoreFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) accentColor else DarkCardElevated,
        border = BorderStroke(1.dp, if (selected) accentColor else DarkWarmBorder),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (selected) Color.White else WarmIvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = WarmIvoryText
        )
    }
}

@Composable
private fun NearestStoreSuggestionCard(
    store: SupermarketStore,
    distanceMeters: Double,
    accentColor: Color,
    isSelected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else DarkCardElevated,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, accentColor.copy(alpha = if (isSelected) 0.9f else 0.4f)),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (lang == AppLanguage.EN) "Nearest ${store.chainTitle(lang)}" else "最近${store.chainTitle(lang)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor
                )
                Text(
                    text = formatDistanceLabel(distanceMeters, lang),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = EmeraldSolid
                )
            }
            Text(
                text = store.displayName(lang),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = WarmIvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NearbyBranchRow(
    store: SupermarketStore,
    distanceMeters: Double?,
    isSelected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // v54.17, matches the iOS map nearby list: chain colour dot, branch name,
    // address, distance on the right; selected row highlighted in ocean blue.
    val chainColor = if (store.chain == SupermarketChain.PARKNSHOP) StampIndigo else StampRose
    val rowAddress = if (store.hasDetailedAddress) store.address else store.areaLabel()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) OceanBlueSolid.copy(alpha = 0.08f) else DarkCardElevated,
        border = BorderStroke(1.dp, if (isSelected) OceanBlueSolid else DarkWarmBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(chainColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = store.displayName(lang),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = WarmIvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (rowAddress.isNotBlank()) {
                    Text(
                        text = rowAddress,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = WarmSandSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (distanceMeters != null) {
                Text(
                    text = formatDistanceLabel(distanceMeters, lang),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = EmeraldSolid
                )
            }
        }
    }
}

private data class MapPinDrawables(
    val parknshop: Drawable,
    val parknshopSelected: Drawable,
    val wellcome: Drawable,
    val wellcomeSelected: Drawable,
    val userLocation: Drawable
)

private fun createStoreMarkerDrawable(
    context: Context,
    fillColor: Int,
    badgeText: String,
    selected: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val widthDp = if (selected) 36f else 28f
    val heightDp = if (selected) 44f else 34f
    val w = (widthDp * density).toInt().coerceAtLeast(24)
    val h = (heightDp * density).toInt().coerceAtLeast(30)

    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = w / 2f
    val radius = w * 0.40f
    val cy = radius + 3f * density

    // Selection glow ring
    if (selected) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AmberSolid.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius + 3.2f * density, ringPaint)
    }

    // Teardrop tail + circle
    val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val pointerPath = Path().apply {
        moveTo(cx - radius * 0.55f, cy + radius * 0.55f)
        lineTo(cx, h - 1.5f * density)
        lineTo(cx + radius * 0.55f, cy + radius * 0.55f)
        close()
    }
    canvas.drawPath(pointerPath, pinPaint)
    canvas.drawCircle(cx, cy, radius, pinPaint)

    // Crisp white border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = if (selected) 2.2f * density else 1.6f * density
    }
    canvas.drawCircle(cx, cy, radius, borderPaint)

    // Label ("百" or "惠")
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = if (selected) 13.5f * density else 10.5f * density
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(badgeText, cx, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserLocationDrawable(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (34f * density).toInt().coerceAtLeast(30)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = size / 2f

    // Translucent accuracy halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 24, 178, 107)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, size * 0.46f, haloPaint)

    // White ring
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, size * 0.27f, whitePaint)

    // Vivid emerald/blue center dot
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = EmeraldSolid.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, size * 0.20f, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}
