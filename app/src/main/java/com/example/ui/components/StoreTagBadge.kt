package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.min

/**
 * v54.24 店舖牌新款（Wong 批准 demo v5）：橫向價格牌形 —
 * 左邊尖角、右邊直邊、冇穿孔、角位只係少少圓感（唔係藥丸形）。
 * 幾何跟 demo：尖角闊 = 高 × 0.55，角位圓角半徑約高 × 0.2（上限約 6dp）。
 */
class PriceTagShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val tip = h * 0.55f
        val radius = min(h * 0.2f, with(density) { 6.dp.toPx() })
        val points = listOf(
            Offset(0f, h / 2f),
            Offset(tip, 0f),
            Offset(w, 0f),
            Offset(w, h),
            Offset(tip, h)
        )
        val path = Path()
        val n = points.size
        for (i in 0 until n) {
            val point = points[i]
            val prev = points[(i - 1 + n) % n]
            val next = points[(i + 1) % n]
            fun trim(towards: Offset): Offset {
                val dx = towards.x - point.x
                val dy = towards.y - point.y
                val length = hypot(dx, dy)
                if (length == 0f) return point
                val t = min(radius, length / 2f) / length
                return Offset(point.x + dx * t, point.y + dy * t)
            }
            val start = trim(prev)
            val end = trim(next)
            if (i == 0) path.moveTo(start.x, start.y) else path.lineTo(start.x, start.y)
            path.quadraticBezierTo(point.x, point.y, end.x, end.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * 店舖牌：白色粗體店名置中喺牌身（尖角右邊嘅長方形部分）。
 * 字體大細固定，長店名（優品360、759阿信屋）唔縮字、唔省略；
 * 靠短尖角＋貼身左右 padding 保持細巧，
 * 闊度 = 尖角 + 文字闊 + 貼身 padding。
 */
@Composable
fun StoreTagBadge(
    text: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    fontSize: TextUnit = 13.sp,
    height: Dp = 30.dp,
    selected: Boolean = false,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null
) {
    val shape = PriceTagShape()
    val tipWidth = height * 0.55f
    var boxModifier = modifier
        .height(height)
        .clip(shape)
        .background(backgroundColor)
    val effectiveBorderColor = borderColor ?: if (selected) Color.White else null
    if (effectiveBorderColor != null) {
        boxModifier = boxModifier.border(
            if (selected && borderColor == null) 2.dp else borderWidth,
            effectiveBorderColor,
            shape
        )
    }
    if (onClick != null) {
        boxModifier = boxModifier.clickable { onClick() }
    }
    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(start = tipWidth + 5.dp, end = 8.dp)
        )
    }
}
