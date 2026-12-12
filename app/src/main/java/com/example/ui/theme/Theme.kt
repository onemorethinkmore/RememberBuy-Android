package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** v54.26 外觀模式：跟隨系統／淺色／暗黑。 */
enum class AppThemeMode { SYSTEM, LIGHT, DARK }

/**
 * v54.26 外觀設定全域狀態（模式 + 主色）。
 * MainActivity 啟動時由 SharedPreferences 載入；外觀設定對話框即時改，
 * MyApplicationTheme 讀取後更新 token，成個 app 即刻轉色，唔使重啟。
 */
object ThemeSettings {
    var mode by mutableStateOf(AppThemeMode.SYSTEM)
    var accent by mutableStateOf(AccentColorChoices.first())
}

val StationeryShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (ThemeSettings.mode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val accent = ThemeSettings.accent

    // 更新語意 token（所有讀 token 嘅畫面自動 recompose）
    SideEffect { applyAppColors(dark, accent) }
    // 首次 composition 都要啱色，唔好等 SideEffect 先轉（避免閃白/閃黑）
    remember(dark, accent) { applyAppColors(dark, accent); true }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // v54.55：頂頭上到頂、底部導覽列貼到底；v54.60 底色改 Instagram 幻彩漸變。
        // 狀態列／導覽列 icon 一律白色（唔跟淺色／暗黑模式），喺幻彩底上面先睇得清。
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        // 舊版系統列單色 fallback：用漸變起點紫色（淺 #833AB4／暗 #5E2B97）
        val barColor = (if (dark) Color(0xFF5E2B97) else Color(0xFF833AB4)).toArgb()
        @Suppress("DEPRECATION")
        window.statusBarColor = barColor
        @Suppress("DEPRECATION")
        window.navigationBarColor = barColor
    }

    val colorScheme = remember(dark, accent) {
        if (dark) {
            darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = BurntTerracotta,
                onPrimaryContainer = Color.White,
                secondary = EmeraldSolid,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF14532D),
                onSecondaryContainer = Color(0xFFBBF7D0),
                tertiary = OceanBlueSolid,
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFF1E3A5F),
                onTertiaryContainer = Color(0xFFBFDBFE),
                background = Color(0xFF12141A),
                onBackground = Color(0xFFF5F5F5),
                surface = Color(0xFF1E222C),
                onSurface = Color(0xFFF5F5F5),
                surfaceVariant = Color(0xFF262A34),
                onSurfaceVariant = Color(0xFFA5AAB4),
                surfaceContainerLowest = Color(0xFF12141A),
                surfaceContainerLow = Color(0xFF1E222C),
                surfaceContainer = Color(0xFF262A34),
                surfaceContainerHigh = Color(0xFF2C313D),
                surfaceContainerHighest = Color(0xFF343A46),
                outline = Color(0xFF7C828E),
                outlineVariant = Color(0xFF343A46),
                error = CrimsonSolid,
                onError = Color.White,
                errorContainer = Color(0xFF5F2120),
                onErrorContainer = Color(0xFFFDECEA)
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = BurntTerracotta,
                onPrimaryContainer = Color.White,
                secondary = EmeraldSolid,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF18A360),
                onSecondaryContainer = Color.White,
                tertiary = OceanBlueSolid,
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFF1F8FEB),
                onTertiaryContainer = Color.White,
                background = Color(0xFFFFFFFF),
                onBackground = Color(0xFF1E242B),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1E242B),
                surfaceVariant = Color(0xFFF6F5F2),
                onSurfaceVariant = Color(0xFF5D6672),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFF6F5F2),
                surfaceContainerHigh = Color(0xFFEDE9E2),
                surfaceContainerHighest = Color(0xFFE4DFD7),
                outline = Color(0xFF8B94A1),
                outlineVariant = Color(0xFFE5E0D8),
                error = CrimsonSolid,
                onError = Color.White,
                errorContainer = Color(0xFFFDECEA),
                onErrorContainer = Color(0xFF7D2A22)
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StationeryShapes,
        content = content
    )
}
