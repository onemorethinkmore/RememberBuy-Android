package com.example.ui.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.ProductPriceResult
import com.example.data.model.ShoppingList
import com.example.data.repository.BarcodeLookupSource
import com.example.data.repository.BarcodeProductLookupRepository
import com.example.data.repository.BarcodeProductMatch
import com.example.data.repository.RecognizedProductResult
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
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WashiRuleLine
import com.example.ui.theme.categoryColorScheme
import com.example.util.AppLanguage
import com.example.util.Strings
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val BARCODE_DIALOG_TAG = "BarcodeScannerDialog"

@Composable
fun BarcodeScannerDialog(
    lang: AppLanguage = AppLanguage.ZH,
    availableLists: List<ShoppingList> = emptyList(),
    selectedListId: String? = null,
    onAddToLists: ((
        targetListIds: List<String>,
        name: String,
        category: String,
        unit: String,
        price: Double?,
        barcode: String
    ) -> Unit)? = null,
    onApplyToForm: ((
        name: String,
        category: String,
        unit: String,
        price: Double?,
        barcode: String
    ) -> Unit)? = null,
    onCompareSupermarket: ((RecognizedProductResult, String) -> Unit)? = null,
    onTrackDeal: ((keyword: String, targetPrice: Double?) -> Unit)? = null,
    onSwitchToPhotoAi: (() -> Unit)? = null,
    // v54.32 會員卡錢包：原始掃描模式，掃到即回傳（值 + 格式標籤），唔做商品查詢
    onRawBarcodeScanned: ((value: String, formatLabel: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    val lookupRepo = remember(context) { BarcodeProductLookupRepository(context.applicationContext) }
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

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraErrorText by remember { mutableStateOf<String?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var manualBarcodeInput by remember { mutableStateOf("") }
    var isLookingUp by remember { mutableStateOf(false) }
    var activeScannedCode by remember { mutableStateOf<String?>(null) }
    var productMatch by remember { mutableStateOf<BarcodeProductMatch?>(null) }
    var editableProductName by remember { mutableStateOf("") }

    val initialListSelection = remember(availableLists, selectedListId) {
        val preferred = selectedListId?.takeIf { id -> availableLists.any { it.id == id } }
            ?: availableLists.firstOrNull()?.id
        setOfNotNull(preferred)
    }
    var selectedTargetListIds by remember(initialListSelection) { mutableStateOf(initialListSelection) }

    val scanLock = remember { AtomicBoolean(false) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(barcodeScanner) {
        onDispose {
            runCatching { barcodeScanner.close() }
        }
    }

    LaunchedEffect(isTorchOn, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(isTorchOn) }
        }
    }

    fun triggerBarcodeLookup(rawCode: String, formatLabel: String) {
        // v54.32 原始模式（會員卡）：唔 normalize、唔查商品，掃到乜就回傳乜
        if (onRawBarcodeScanned != null) {
            val raw = rawCode.trim()
            if (raw.isBlank()) return
            scanLock.set(true)
            isTorchOn = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onRawBarcodeScanned(raw, formatLabel)
            return
        }
        val cleaned = BarcodeProductLookupRepository.normalizeBarcode(rawCode)
        if (cleaned.isBlank()) return
        scanLock.set(true)
        isTorchOn = false
        activeScannedCode = cleaned
        manualBarcodeInput = cleaned
        isLookingUp = true
        productMatch = null
        editableProductName = ""
        keyboardController?.hide()
        focusManager.clearFocus()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        coroutineScope.launch {
            val resolved = lookupRepo.lookupBarcode(cleaned, formatLabel)
            isLookingUp = false
            productMatch = resolved
            editableProductName = resolved.productName
        }
    }

    fun resetScanner() {
        productMatch = null
        activeScannedCode = null
        editableProductName = ""
        isLookingUp = false
        scanLock.set(false)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, Strings.barcodePermissionTitle(lang), Toast.LENGTH_SHORT).show()
        }
    }

    val galleryBarcodeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val image = InputImage.fromFilePath(context, uri)
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val detected = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    val raw = detected?.rawValue
                    if (!raw.isNullOrBlank()) {
                        val fmt = BarcodeProductLookupRepository.formatLabelForMlKit(detected.format)
                        triggerBarcodeLookup(raw, fmt)
                    } else {
                        Toast.makeText(context, Strings.barcodeNoBarcodeInPhoto(lang), Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(BARCODE_DIALOG_TAG, "Gallery barcode scan failed", e)
                    Toast.makeText(context, Strings.barcodeNoBarcodeInPhoto(lang), Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Log.w(BARCODE_DIALOG_TAG, "Failed reading image for barcode", e)
            Toast.makeText(context, Strings.barcodeNoBarcodeInPhoto(lang), Toast.LENGTH_SHORT).show()
        }
    }

    val showCameraViewport = !isLookingUp && productMatch == null

    val cameraOrPermissionPane: @Composable (Modifier) -> Unit = { cameraModifier ->
        if (hasCameraPermission && cameraErrorText == null) {
            BarcodeCameraViewport(
                lifecycleOwner = lifecycleOwner,
                barcodeScanner = barcodeScanner,
                isTorchOn = isTorchOn,
                canToggleTorch = boundCamera?.cameraInfo?.hasFlashUnit() == true,
                lang = lang,
                onCameraBound = { cam -> boundCamera = cam },
                onToggleTorch = { isTorchOn = !isTorchOn },
                onCameraError = { err -> cameraErrorText = err },
                onBarcodeDetected = { raw, format ->
                    if (scanLock.compareAndSet(false, true)) {
                        triggerBarcodeLookup(raw, format)
                    }
                },
                modifier = cameraModifier
            )
        } else {
            CameraPermissionFallbackCard(
                lang = lang,
                errorDetail = cameraErrorText,
                onRequestPermission = {
                    cameraErrorText = null
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            )
        }
    }

    val manualAndGalleryControlsPane: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    galleryBarcodeLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StampIndigo,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("barcode_gallery_scan_btn")
            ) {
                Icon(
                    imageVector = LucideIcons.ImageUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.scanFromGalleryBtn(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            HorizontalDivider(color = WashiRuleLine)

            Text(
                text = Strings.manualBarcodeLabel(lang),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = manualBarcodeInput,
                    onValueChange = { manualBarcodeInput = it },
                    placeholder = {
                        Text(Strings.manualBarcodePlaceholder(lang), fontSize = 13.sp)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = DarkWarmBorder
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (manualBarcodeInput.isNotBlank()) {
                                triggerBarcodeLookup(manualBarcodeInput, "手動輸入")
                            } else {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_barcode_input")
                )
                Button(
                    onClick = {
                        if (manualBarcodeInput.isNotBlank()) {
                            triggerBarcodeLookup(manualBarcodeInput, "手動輸入")
                        }
                    },
                    enabled = manualBarcodeInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StampIndigo,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manual_barcode_lookup_btn")
                ) {
                    Icon(
                        imageVector = LucideIcons.Search,
                        contentDescription = Strings.lookupBarcodeBtn(lang),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.lookupBarcodeBtn(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("barcode_scanner_dialog")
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
                                .background(StampIndigo),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.ScanBarcode,
                                contentDescription = Strings.barcodeScanMenu(lang),
                                tint = Color.White,
                                modifier = Modifier.size(if (isLandscape) 18.dp else 20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.barcodeScanMenu(lang),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isLandscape) 15.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = Strings.barcodeScannerSubtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext,
                                maxLines = if (isLandscape) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("barcode_close_icon_btn")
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

                    if (isLandscape && showCameraViewport) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            // Left Pane: Camera Viewport
                            Box(
                                modifier = Modifier
                                    .weight(0.50f)
                                    .fillMaxHeight()
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                cameraOrPermissionPane(Modifier.fillMaxSize())
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(WashiRuleLine)
                            )

                            // Right Pane: Scrollable Gallery Picker + Manual Barcode Entry
                            Column(
                                modifier = Modifier
                                    .weight(0.50f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                manualAndGalleryControlsPane()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (showCameraViewport) {
                                cameraOrPermissionPane(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(230.dp)
                                )
                                manualAndGalleryControlsPane()
                            }

                            if (isLookingUp) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = DarkCardElevated,
                                    border = BorderStroke(1.dp, DarkWarmBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("barcode_loading_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 28.dp, horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = StampIndigo,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        activeScannedCode?.let { code ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = StampIndigo.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = code,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = StampIndigo,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = Strings.barcodeLookingUp(lang),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = WarmIvoryText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            productMatch?.let { match ->
                                BarcodeResultSection(
                                    match = match,
                                    imageLoader = imageLoader,
                                    editableName = editableProductName,
                                    onNameChange = { editableProductName = it },
                                    availableLists = availableLists,
                                    selectedListIds = selectedTargetListIds,
                                    onToggleList = { listId ->
                                        selectedTargetListIds = if (listId in selectedTargetListIds) {
                                            if (selectedTargetListIds.size > 1) selectedTargetListIds - listId else selectedTargetListIds
                                        } else {
                                            selectedTargetListIds + listId
                                        }
                                    },
                                    lang = lang,
                                    isFormFillMode = onApplyToForm != null,
                                    onApplyToForm = onApplyToForm?.let { callback ->
                                        {
                                            val resolvedName = editableProductName.trim().ifBlank { match.normalizedCode }
                                            callback(
                                                resolvedName,
                                                match.suggestedCategory,
                                                match.suggestedUnit,
                                                match.lowestSupermarketPrice,
                                                match.normalizedCode
                                            )
                                        }
                                    },
                                    onAddToLists = onAddToLists?.let { callback ->
                                        {
                                            val resolvedName = editableProductName.trim().ifBlank { match.normalizedCode }
                                            val targets = selectedTargetListIds.toList().ifEmpty {
                                                listOfNotNull(availableLists.firstOrNull()?.id)
                                            }
                                            callback(
                                                targets,
                                                resolvedName,
                                                match.suggestedCategory,
                                                match.suggestedUnit,
                                                match.lowestSupermarketPrice,
                                                match.normalizedCode
                                            )
                                        }
                                    },
                                    onCompareSupermarket = onCompareSupermarket?.let { callback ->
                                        {
                                            val resolvedName = editableProductName.trim().ifBlank { match.productName }
                                            val query = match.searchKeyword.ifBlank { resolvedName }
                                            val rec = RecognizedProductResult(
                                                isRecognizable = true,
                                                productName = resolvedName.ifBlank { match.normalizedCode },
                                                searchKeyword = query,
                                                fallbackKeywords = match.fallbackKeywords,
                                                suggestedCategory = match.suggestedCategory,
                                                suggestedUnit = match.suggestedUnit
                                            )
                                            callback(rec, query.ifBlank { match.normalizedCode })
                                        }
                                    },
                                    onTrackDeal = onTrackDeal?.let { callback ->
                                        {
                                            val resolvedName = editableProductName.trim().ifBlank { match.searchKeyword }
                                            val kw = match.searchKeyword.ifBlank { resolvedName }
                                            if (kw.isNotBlank()) {
                                                callback(kw, match.lowestSupermarketPrice)
                                            }
                                        }
                                    },
                                    onSwitchToPhotoAi = onSwitchToPhotoAi,
                                    onScanAgain = { resetScanner() }
                                )
                            }
                        }
                    }

                    if (!isLandscape) {
                        HorizontalDivider(color = WashiRuleLine)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CloseCancelButtonBg,
                                    contentColor = OnCloseCancelButton
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "Close" else "關閉",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun BarcodeCameraViewport(
    lifecycleOwner: LifecycleOwner,
    barcodeScanner: BarcodeScanner,
    isTorchOn: Boolean,
    canToggleTorch: Boolean,
    lang: AppLanguage,
    onCameraBound: (Camera?) -> Unit,
    onToggleTorch: () -> Unit,
    onCameraError: (String) -> Unit,
    onBarcodeDetected: (rawCode: String, formatLabel: String) -> Unit,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(230.dp)
) {
    val context = LocalContext.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                analyzeImageProxy(
                                    imageProxy = imageProxy,
                                    barcodeScanner = barcodeScanner,
                                    onDetected = { raw, format ->
                                        mainExecutor.execute {
                                            onBarcodeDetected(raw, format)
                                        }
                                    }
                                )
                            }
                        }

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraBound(camera)
                } catch (e: Exception) {
                    Log.e(BARCODE_DIALOG_TAG, "Failed to bind CameraX barcode scanner", e)
                    onCameraError(e.localizedMessage ?: "Camera unavailable")
                }
            },
            mainExecutor
        )

        onDispose {
            runCatching {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            }
            onCameraBound(null)
            cameraExecutor.shutdown()
        }
    }

    val laserTransition = rememberInfiniteTransition(label = "barcode_laser")
    val laserProgress by laserTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF12161C))
            .border(1.5.dp, StampIndigo.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .testTag("barcode_camera_viewport")
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Viewfinder target reticle
        val frameWidth = maxWidth * 0.78f
        val frameHeight = 122.dp
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(frameWidth)
                .height(frameHeight)
                .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .offset(y = 10.dp + (frameHeight - 22.dp) * laserProgress)
                    .height(2.5.dp)
                    .background(CoralCTA)
            )
        }

        // Flash / Torch button (accessible >= 48.dp touch target)
        if (canToggleTorch) {
            IconButton(
                onClick = onToggleTorch,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(48.dp)
                    .testTag("barcode_torch_toggle_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isTorchOn) StampApricot else Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Flashlight,
                        contentDescription = if (isTorchOn) {
                            Strings.barcodeFlashOffDesc(lang)
                        } else {
                            Strings.barcodeFlashOnDesc(lang)
                        },
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Aim hint badge
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = Strings.barcodeAimHint(lang),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeImageProxy(
    imageProxy: ImageProxy,
    barcodeScanner: BarcodeScanner,
    onDetected: (rawCode: String, formatLabel: String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    barcodeScanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
            val raw = first?.rawValue
            if (!raw.isNullOrBlank()) {
                val fmt = BarcodeProductLookupRepository.formatLabelForMlKit(first.format)
                onDetected(raw, fmt)
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

@Composable
private fun CameraPermissionFallbackCard(
    lang: AppLanguage,
    errorDetail: String?,
    onRequestPermission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkCardElevated,
        border = BorderStroke(1.dp, DarkWarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("barcode_camera_permission_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(StampIndigo.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Camera,
                    contentDescription = null,
                    tint = StampIndigo,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = errorDetail?.takeIf { it.isNotBlank() } ?: Strings.barcodePermissionTitle(lang),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText,
                textAlign = TextAlign.Center
            )
            Text(
                text = Strings.barcodePermissionDesc(lang),
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandSubtext,
                textAlign = TextAlign.Center
            )
            if (errorDetail == null) {
                Button(
                    onClick = onRequestPermission,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StampIndigo,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("barcode_grant_camera_btn")
                ) {
                    Icon(
                        imageVector = LucideIcons.Camera,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.grantCameraPermissionBtn(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BarcodeResultSection(
    match: BarcodeProductMatch,
    imageLoader: ImageLoader,
    editableName: String,
    onNameChange: (String) -> Unit,
    availableLists: List<ShoppingList>,
    selectedListIds: Set<String>,
    onToggleList: (String) -> Unit,
    lang: AppLanguage,
    isFormFillMode: Boolean,
    onApplyToForm: (() -> Unit)?,
    onAddToLists: (() -> Unit)?,
    onCompareSupermarket: (() -> Unit)?,
    onTrackDeal: (() -> Unit)?,
    onSwitchToPhotoAi: (() -> Unit)?,
    onScanAgain: () -> Unit
) {
    val context = LocalContext.current
    val found = match.hasProductMatch
    val accentColor = if (found) EmeraldSolid else StampApricot
    val catColors = categoryColorScheme(match.suggestedCategory)
    val candidateImageUrls = remember(match) {
        (listOfNotNull(match.imageUrl) + match.fallbackImageUrls)
            .map { it.trim() }
            .filter { it.startsWith("http") }
            .distinct()
    }
    var failedImageUrls by remember(match) { mutableStateOf(emptySet<String>()) }
    val activeImageUrl = candidateImageUrls.firstOrNull { it !in failedImageUrls }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Status & Scanned Barcode Summary Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = accentColor.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barcode_result_summary_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeImageUrl != null) {
                    val referer = remember(activeImageUrl) { barcodeImageRefererFor(activeImageUrl) }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, DarkWarmBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(activeImageUrl)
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
                            contentDescription = match.productName,
                            contentScale = ContentScale.Fit,
                            onError = {
                                if (activeImageUrl !in failedImageUrls) {
                                    failedImageUrls = failedImageUrls + activeImageUrl
                                }
                            },
                            loading = {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            },
                            error = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(accentColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (found) LucideIcons.CheckCircle else LucideIcons.ScanBarcode,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (found) LucideIcons.CheckCircle else LucideIcons.ScanBarcode,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (found) Strings.barcodeFoundTitle(lang) else Strings.barcodeNotFoundTitle(lang),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StampIndigo
                        ) {
                            Text(
                                text = "${match.formatLabel} • ${match.normalizedCode}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (!found) {
                        Text(
                            text = Strings.barcodeNotFoundHint(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = catColors.solidDeep
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Strings.categoryIcon(match.suggestedCategory),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = Strings.category(match.suggestedCategory, lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = DarkCardElevated,
                                border = BorderStroke(1.dp, DarkWarmBorder)
                            ) {
                                Text(
                                    text = match.suggestedUnit,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = WarmIvoryText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            match.lowestSupermarketPrice?.let { best ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BurntTerracotta
                                ) {
                                    Text(
                                        text = "HK$${formatBarcodePrice(best)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editable Product Name Field
        OutlinedTextField(
            value = editableName,
            onValueChange = onNameChange,
            label = { Text(Strings.barcodeItemNameFieldLabel(lang), fontSize = 12.sp) },
            placeholder = { Text(Strings.watchKeywordPlaceholder(lang), fontSize = 12.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = DarkCardElevated,
                focusedContainerColor = DarkCardElevated,
                unfocusedBorderColor = DarkWarmBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barcode_result_name_input")
        )

        // Live HK Supermarket Price Preview (if matches were returned)
        if (match.supermarketResults.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = Strings.barcodeLivePricesHeader(lang),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                match.supermarketResults.take(3).forEachIndexed { idx, result ->
                    BarcodeSupermarketMatchRow(
                        result = result,
                        modifier = Modifier.testTag("barcode_supermarket_hit_$idx")
                    )
                }
            }
        }

        // Inline Multi-List Selector when adding directly from Scanner
        if (!isFormFillMode && onAddToLists != null && availableLists.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Strings.selectTargetListsLabel(lang),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = WarmSandSubtext
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableLists.forEach { list ->
                        val isChosen = list.id in selectedListIds
                        val displayTitle = if (
                            list.name == "日常採買清單" || list.name == "日常採購清單" ||
                            list.name == "日常購物清單" || list.name == "日常記住買" ||
                            list.name == "日常清單"
                        ) {
                            Strings.defaultListName(lang)
                        } else {
                            list.name
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isChosen) EmeraldSolid else DarkCardElevated,
                            border = BorderStroke(1.dp, if (isChosen) EmeraldSolid else DarkWarmBorder),
                            modifier = Modifier
                                .clickable { onToggleList(list.id) }
                                .testTag("barcode_target_list_chip_${list.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isChosen) {
                                    Icon(
                                        imageVector = LucideIcons.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isChosen) Color.White else WarmIvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary CTA: Apply to Form or Add to Shopping List
        val canSubmitName = editableName.isNotBlank() || match.source != BarcodeLookupSource.NOT_FOUND
        if (isFormFillMode && onApplyToForm != null) {
            Button(
                onClick = onApplyToForm,
                enabled = canSubmitName,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSolid,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("barcode_apply_form_btn")
            ) {
                Icon(LucideIcons.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(Strings.barcodeApplyToFormBtn(lang), fontWeight = FontWeight.Bold)
            }
        } else if (onAddToLists != null) {
            Button(
                onClick = onAddToLists,
                enabled = canSubmitName,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSolid,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("barcode_add_to_list_btn")
            ) {
                Icon(LucideIcons.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(Strings.barcodeAddToListBtn(lang), fontWeight = FontWeight.Bold)
            }
        }

        // Secondary Actions Row: Compare Prices + Track Deals
        if (onCompareSupermarket != null || onTrackDeal != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onCompareSupermarket != null) {
                    Button(
                        onClick = onCompareSupermarket,
                        enabled = editableName.isNotBlank() || match.searchKeyword.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBlueSolid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("barcode_compare_btn")
                    ) {
                        Icon(LucideIcons.Store, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = Strings.barcodeComparePriceBtn(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onTrackDeal != null) {
                    Button(
                        onClick = onTrackDeal,
                        enabled = editableName.isNotBlank() || match.searchKeyword.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StampApricot,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("barcode_track_deal_btn")
                    ) {
                        Icon(LucideIcons.Bell, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = Strings.barcodeTrackDealBtn(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Photo AI fallback if unlisted in open barcode databases
        if (!found && onSwitchToPhotoAi != null) {
            Button(
                onClick = onSwitchToPhotoAi,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StampRose,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("barcode_photo_ai_fallback_btn")
            ) {
                Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Strings.barcodePhotoAiFallbackBtn(lang), fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = onScanAgain,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.2.dp, DarkWarmBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvoryText),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("barcode_scan_again_btn")
        ) {
            Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(Strings.barcodeScanAgainBtn(lang), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BarcodeSupermarketMatchRow(
    result: ProductPriceResult,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkCardElevated,
        border = BorderStroke(1.dp, DarkWarmBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = listOf(result.brandName, result.productName)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" "),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                result.wellcome?.let { w ->
                    val wPrice = w.promoPricePerUnit ?: w.currentPrice
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StampRose.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StampRose.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "惠康 " + (wPrice?.let { "HK$${formatBarcodePrice(it)}" } ?: w.formattedCurrentPrice),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StampRose,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                result.parknshop?.let { p ->
                    val pPrice = p.promoPricePerUnit ?: p.currentPrice
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StampIndigo.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StampIndigo.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "百佳 " + (pPrice?.let { "HK$${formatBarcodePrice(it)}" } ?: p.formattedCurrentPrice),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StampIndigo,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun barcodeImageRefererFor(imageUrl: String): String? {
    val lower = imageUrl.lowercase(Locale.US)
    return when {
        lower.contains("pns.hk") -> "https://www.pns.hk/"
        lower.contains("wellcome.com.hk") || lower.contains("rtacdn") -> "https://www.wellcome.com.hk/"
        lower.contains("consumer.org.hk") -> "https://online-price-watch.consumer.org.hk/"
        lower.contains("openfoodfacts.org") ||
            lower.contains("openproductsfacts.org") ||
            lower.contains("openbeautyfacts.org") -> "https://world.openfoodfacts.org/"
        else -> null
    }
}

private fun formatBarcodePrice(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
