package com.example.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Top-hero-photo-to-pure-white-fade backdrop:
 * Vivid front-facing supermarket shelf photo across the top ~46%, dissolving seamlessly via vertical
 * gradient into crisp pure white (#FFFFFF) below.
 */
@Composable
fun SupermarketAisleBackdrop(
    modifier: Modifier = Modifier,
    // v54.55：貨品架底圖可以整體移落少少（主頁用；登入頁維持貼頂）。
    imageTopOffset: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkEspressoBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.46f)
                .align(Alignment.TopCenter)
                .offset(y = imageTopOffset)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_supermarket_aisle_bg_1794651555634),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // v54.26：暗黑模式壓暗相片，漸變融去主底色（淺色維持白漸變）
            if (IsDarkTheme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            0.0f to DarkEspressoBg.copy(alpha = 0.78f),
                            0.24f to DarkEspressoBg.copy(alpha = 0.14f),
                            0.52f to DarkEspressoBg.copy(alpha = 0.22f),
                            0.78f to DarkEspressoBg.copy(alpha = 0.84f),
                            1.0f to DarkEspressoBg
                        )
                    )
            )
        }

        content()
    }
}

/**
 * Draws a subtle paper dot-grid texture when used directly.
 */
fun Modifier.techoDotGridBackground(
    paperColor: Color = DarkCardSurface,
    dotColor: Color = TechoDotColor,
    gridStep: Dp = 20.dp
): Modifier = this
    .background(paperColor)
    .drawBehind {
        val stepPx = gridStep.toPx()
        val dotRadius = 1.0.dp.toPx()
        val tint = dotColor.copy(alpha = 0.35f)
        var x = stepPx * 0.5f
        while (x < size.width) {
            var y = stepPx * 0.5f
            while (y < size.height) {
                drawCircle(
                    color = tint,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
                y += stepPx
            }
            x += stepPx
        }
    }

/**
 * Applies rounded corners, soft shadow, pure white fill, and delicate border.
 */
fun Modifier.techoCardStyle(
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 6.dp,
    containerColor: Color = DarkCardSurface.copy(alpha = 0.96f),
    borderColor: Color = DarkWarmBorder,
    borderWidth: Dp = 1.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = WarmShadowColor.copy(alpha = 0.14f),
            spotColor = WarmShadowColor.copy(alpha = 0.11f)
        )
        .clip(shape)
        .background(containerColor, shape)
        .border(borderWidth, borderColor, shape)
}
