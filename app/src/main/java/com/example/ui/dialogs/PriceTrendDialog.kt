package com.example.ui.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.PriceHistoryPoint
import com.example.data.model.PriceWatchItem
import com.example.data.repository.OpwBackfillUiState
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.StationeryCard
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.TrendWash
import com.example.ui.theme.ChartGridColor
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.WarmMutedHint
import com.example.util.AppLanguage
import com.example.util.Strings
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * v54.20 價錢走勢詳情：3 個月走勢圖（惠康橙線／百佳紅線）、目前價格、
 * 加入追蹤按鈕。圖表只畫本地已記錄嘅價錢快照，絕對唔會補填假數據；
 * 歷史得 0–1 個點時，圖表顯示現有數據並加註明話記錄累積緊。
 */
@Composable
fun PriceTrendDialog(
    watch: PriceWatchItem,
    points: List<PriceHistoryPoint>,
    isAlreadyTracked: Boolean,
    lang: AppLanguage,
    backfillState: OpwBackfillUiState = OpwBackfillUiState.IDLE,
    onTrendOpened: () -> Unit = {},
    onAcceptBackfill: () -> Unit = {},
    onDeclineBackfill: () -> Unit = {},
    onAddWatch: () -> Unit,
    onViewDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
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

    val sortedPoints = remember(points) { points.sortedBy { it.atMillis } }
    // v54.25：開圖時檢查使唔使消委會歷史價回填（未同意會先問）
    LaunchedEffect(watch.id) { onTrendOpened() }
    val bestPrice = watch.lastLowestPrice
        ?: listOfNotNull(watch.lastWellcomePrice, watch.lastParknshopPrice).minOrNull()

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // v54.49：標題列跟「掃描收據」頁樣式——刪走返回箭嘴，右邊 X 改圓灰底
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.priceTrendTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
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
            // 內容區可捲；底部「取消」掣固定，唔跟住捲
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // 商品頭
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (watch.imageUrl != null) {
                    SubcomposeAsyncImage(
                        model = watch.imageUrl,
                        contentDescription = null,
                        imageLoader = imageLoader,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(TrendWash),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Tag,
                                    contentDescription = null,
                                    tint = WarmSandSubtext,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(TrendWash),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Tag,
                                    contentDescription = null,
                                    tint = WarmSandSubtext,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TrendWash),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Tag,
                            contentDescription = null,
                            tint = WarmSandSubtext,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = watch.productName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Strings.priceTrendSubtitle(lang),
                        fontSize = 12.sp,
                        color = WarmSandSubtext
                    )
                }
            }

            // 走勢圖卡
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkCardElevated, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = AmberSolid, label = "惠康")
                    LegendDot(color = CrimsonSolid, label = "百佳")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (sortedPoints.isEmpty()) "" else "${sortedPoints.size} 個數據點",
                        fontSize = 11.sp,
                        color = WarmSandSubtext
                    )
                }
                PriceTrendChart(
                    points = sortedPoints,
                    lang = lang,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
                when {
                    sortedPoints.isEmpty() -> {
                        Text(
                            text = Strings.priceTrendNoData(lang),
                            fontSize = 12.sp,
                            color = WarmSandSubtext
                        )
                    }
                    sortedPoints.size < 2 -> {
                        Text(
                            text = Strings.priceTrendAccumulatingNote(sortedPoints.size, lang),
                            fontSize = 12.sp,
                            color = WarmSandSubtext
                        )
                    }
                }
                // v54.25 消委會歷史價回填：同意／載入中／之後再載入
                when (backfillState) {
                    OpwBackfillUiState.NEEDS_CONSENT -> {
                        Text(
                            text = Strings.opwBackfillConsentText(lang),
                            fontSize = 12.sp,
                            color = WarmSandSubtext
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDeclineBackfill) {
                                Text(
                                    text = Strings.opwBackfillDeclineBtn(lang),
                                    fontSize = 13.sp,
                                    color = WarmSandSubtext
                                )
                            }
                            Button(
                                onClick = onAcceptBackfill,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralCTA,
                                    contentColor = OnCoralCTA
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = Strings.opwBackfillDownloadBtn(lang),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    OpwBackfillUiState.LOADING -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = CoralCTA,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = Strings.opwBackfillLoading(lang),
                                fontSize = 12.sp,
                                color = WarmSandSubtext
                            )
                        }
                    }
                    OpwBackfillUiState.DECLINED -> {
                        TextButton(onClick = onAcceptBackfill) {
                            Text(
                                text = Strings.opwBackfillLoadBtn(lang),
                                fontSize = 12.sp,
                                color = CoralCTA
                            )
                        }
                    }
                    OpwBackfillUiState.UNAVAILABLE -> {
                        Text(
                            text = Strings.opwBackfillUnavailable(lang),
                            fontSize = 12.sp,
                            color = WarmSandSubtext
                        )
                    }
                    else -> Unit
                }
                Text(
                    text = Strings.opwBackfillSourceNote(lang),
                    fontSize = 10.sp,
                    color = WarmSandSubtext
                )
            }

            // 目前價格
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkCardElevated, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = Strings.currentPricesTitle(lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
                PriceRow(
                    color = AmberSolid,
                    storeName = "惠康",
                    priceText = formatTrendPrice(watch.lastWellcomePrice),
                    isBest = bestPrice != null && watch.lastWellcomePrice != null &&
                        watch.lastWellcomePrice <= bestPrice + 0.001
                )
                PriceRow(
                    color = CrimsonSolid,
                    storeName = "百佳",
                    priceText = formatTrendPrice(watch.lastParknshopPrice),
                    isBest = bestPrice != null && watch.lastParknshopPrice != null &&
                        watch.lastParknshopPrice <= bestPrice + 0.001
                )
                if (bestPrice != null) {
                    Text(
                        text = Strings.lowestPrice30d(formatTrendPrice(bestPrice), lang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonSolid
                    )
                }
            }

            // 加入追蹤
            Button(
                onClick = onAddWatch,
                enabled = !isAlreadyTracked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA,
                    disabledContainerColor = DarkWarmBorder,
                    disabledContentColor = WarmSandSubtext
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (isAlreadyTracked) Strings.alreadyTrackedBtn(lang)
                    else Strings.addPriceWatchBtn(lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = onViewDetails,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
            ) {
                Text(
                    text = Strings.viewTrendDetailsBtn(lang),
                    fontSize = 13.sp,
                    color = WarmSandSubtext
                )
            }
            }
            // v54.49：底部「取消」掣（跟「掃描收據」頁底部掣同款：分隔線＋圓角 50、深灰底白字、最右）
            HorizontalDivider(
                thickness = 1.dp,
                color = DarkWarmBorder.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 12.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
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
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, fontSize = 12.sp, color = WarmIvoryText)
    }
}

@Composable
private fun PriceRow(
    color: Color,
    storeName: String,
    priceText: String,
    isBest: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = storeName,
            fontSize = 14.sp,
            color = WarmIvoryText,
            modifier = Modifier.weight(1f)
        )
        if (isBest) {
            Text(
                text = "最平",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .background(EmeraldSolid, RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = priceText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = WarmIvoryText
        )
    }
}

private fun formatTrendPrice(price: Double?): String {
    if (price == null) return "—"
    return if (price % 1.0 == 0.0) "$${price.toInt()}" else "$${"%.2f".format(price)}"
}

/**
 * 3 個月走勢圖（Compose Canvas 手畫，唔使新依賴）。
 * 惠康橙線、百佳紅線；斷線代表嗰日冇嗰間店嘅價錢；最低點有標記。
 */
@Composable
private fun PriceTrendChart(
    points: List<PriceHistoryPoint>,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val monthFormat = remember { SimpleDateFormat("M月", Locale.getDefault()) }
    val axisColor = WarmMutedHint
    val gridColor = ChartGridColor

    Canvas(modifier = modifier) {
        val labelHeight = 22.dp.toPx()
        val chartHeight = size.height - labelHeight
        val chartWidth = size.width
        if (points.isEmpty() || chartWidth <= 0f || chartHeight <= 0f) {
            // 冇數據：畫一個淺色底框 + 提示
            drawRoundRect(
                color = DarkCardElevated,
                topLeft = Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(chartWidth, chartHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            val hint = if (lang == AppLanguage.EN) "No data yet" else "暫時未有數據"
            val layout = textMeasurer.measure(
                text = AnnotatedString(hint),
                style = TextStyle(fontSize = 13.sp, color = WarmSandSubtext)
            )
            drawText(
                textMeasurer = textMeasurer,
                text = AnnotatedString(hint),
                topLeft = Offset(
                    (chartWidth - layout.size.width) / 2f,
                    (chartHeight - layout.size.height) / 2f
                ),
                style = TextStyle(fontSize = 13.sp, color = WarmSandSubtext)
            )
            return@Canvas
        }

        val now = System.currentTimeMillis()
        val windowStart = now - 90L * 24 * 60 * 60 * 1000
        val windowEnd = now
        val windowSpan = (windowEnd - windowStart).toFloat()

        val allValues = points.flatMap {
            listOfNotNull(it.wellcomePrice, it.parknshopPrice)
        }
        if (allValues.isEmpty()) return@Canvas
        var minV = allValues.minOrNull() ?: return@Canvas
        var maxV = allValues.maxOrNull() ?: return@Canvas
        if (abs(maxV - minV) < 0.001) {
            minV -= maxV * 0.05 + 0.5
            maxV += maxV * 0.05 + 0.5
        }
        val pad = (maxV - minV) * 0.12
        minV -= pad
        maxV += pad
        val range = maxV - minV

        fun xFor(millis: Long): Float =
            ((millis - windowStart).toFloat() / windowSpan).coerceIn(0f, 1f) * chartWidth
        fun yFor(value: Double): Float {
            val frac = ((value - minV) / range).toFloat()
            return chartHeight - (frac * (chartHeight - 16.dp.toPx()) + 8.dp.toPx())
        }

        // 格線
        val gridYs = listOf(0.25f, 0.5f, 0.75f).map { it * chartHeight }
        gridYs.forEach { y ->
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 兩條線（斷線：嗰日冇價就斷開）
        val series = listOf(
            points.map { it.wellcomePrice } to AmberSolid,
            points.map { it.parknshopPrice } to CrimsonSolid
        )
        series.forEach { (values, color) ->
            var segment = mutableListOf<Offset>()
            fun flush() {
                for (i in 0 until segment.size - 1) {
                    drawLine(
                        color = color,
                        start = segment[i],
                        end = segment[i + 1],
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                segment.clear()
            }
            values.forEachIndexed { idx, value ->
                if (value == null) {
                    flush()
                } else {
                    segment.add(Offset(xFor(points[idx].atMillis), yFor(value)))
                }
            }
            flush()
            values.forEachIndexed { idx, value ->
                if (value != null) {
                    drawCircle(
                        color = color,
                        radius = 3.dp.toPx(),
                        center = Offset(xFor(points[idx].atMillis), yFor(value))
                    )
                }
            }
        }

        // 最低價標記
        val lowestPoint = points.mapNotNull { p ->
            p.effectiveLowest()?.let { p to it }
        }.minByOrNull { it.second }
        if (lowestPoint != null) {
            val (point, lowestValue) = lowestPoint
            val cx = xFor(point.atMillis)
            val cy = yFor(lowestValue)
            drawCircle(color = CrimsonSolid, radius = 5.5.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
            val label = "最低 ${formatTrendPrice(lowestValue)}"
            val labelStyle = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            val layout = textMeasurer.measure(
                text = AnnotatedString(label),
                style = labelStyle
            )
            val pillW = layout.size.width + 14.dp.toPx()
            val pillH = layout.size.height + 8.dp.toPx()
            val pillX = (cx - pillW / 2f).coerceIn(0f, (chartWidth - pillW).coerceAtLeast(0f))
            val pillY = (cy - pillH - 8.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = CrimsonSolid,
                topLeft = Offset(pillX, pillY),
                size = androidx.compose.ui.geometry.Size(pillW, pillH),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
            drawText(
                textMeasurer = textMeasurer,
                text = AnnotatedString(label),
                topLeft = Offset(pillX + 7.dp.toPx(), pillY + 4.dp.toPx()),
                style = labelStyle
            )
        }

        // 月份標籤（最多 4 個，均勻取點）
        val labelIndices = when {
            points.size <= 4 -> points.indices.toList()
            else -> (0 until 4).map { it * (points.size - 1) / 3 }
        }
        labelIndices.distinct().forEach { idx ->
            val point = points[idx]
            val label = monthFormat.format(java.util.Date(point.atMillis))
            val layout = textMeasurer.measure(
                text = AnnotatedString(label),
                style = TextStyle(fontSize = 11.sp, color = axisColor)
            )
            val x = (xFor(point.atMillis) - layout.size.width / 2f)
                .coerceIn(0f, (chartWidth - layout.size.width).coerceAtLeast(0f))
            drawText(
                textMeasurer = textMeasurer,
                text = AnnotatedString(label),
                topLeft = Offset(x, chartHeight + 4.dp.toPx()),
                style = TextStyle(fontSize = 11.sp, color = axisColor)
            )
        }
    }
}
