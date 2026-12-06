package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.StationeryCard

/**
 * Standardized centered modal window container for all top navigation bar dialogs.
 * Ensures every dialog opened from the top bar shares identical dimensions, safe-area
 * insets, and centered placement in both portrait and landscape orientations.
 */
@Composable
fun StandardNavDialog(
    onDismissRequest: () -> Unit,
    containerColor: Color = StationeryCard,
    shape: Shape = RoundedCornerShape(24.dp),
    surfaceModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .padding(
                    horizontal = 10.dp,
                    vertical = if (isLandscape) 6.dp else 12.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = surfaceModifier
                    .fillMaxWidth(if (isLandscape) 0.96f else 0.95f)
                    .widthIn(max = if (isLandscape) 980.dp else 580.dp)
                    .fillMaxHeight(if (isLandscape) 0.94f else 0.90f),
                shape = shape,
                color = containerColor,
                border = BorderStroke(1.dp, DarkWarmBorder),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    content = content
                )
            }
        }
    }
}
