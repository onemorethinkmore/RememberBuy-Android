package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// v54.26 暗黑模式 + 自訂主色：
// 語意色 token 改為 delegated mutableState，MyApplicationTheme 按模式/主色
// 呼叫 applyAppColors() 更新；所有讀取 token 嘅 composable 會自動 recompose，
// 唔使改幾百處引用。品牌/分類/店舖色保持固定，唔跟主題變。
var DarkEspressoBg by mutableStateOf(Color(0xFFFFFFFF))        // 主底色
var DarkCardSurface by mutableStateOf(Color(0xFFFFFFFF))       // 卡片與彈窗底面
var DarkCardElevated by mutableStateOf(Color(0xFFF6F5F2))      // 次層卡片／輸入框底
val DarkButtonNeutral = Color(0xFF1BCBF2)     // 鮮明電光天藍實色按鈕 (#1bcbf2)
val OnDarkButtonNeutral = Color(0xFF1E242B)   // 電光天藍按鈕高對比深墨字
val CloseCancelButtonBg = Color(0xFF4B5563)   // 深灰色底（全 App「關閉」按鈕）
val OnCloseCancelButton = Color.White         // 純白字（「關閉」按鈕）
var DarkWarmBorder by mutableStateOf(Color(0xFFE5E0D8))        // 卡片邊線

var WarmIvoryText by mutableStateOf(Color(0xFF1E242B))         // 主標題／正文
var WarmSandSubtext by mutableStateOf(Color(0xFF5D6672))       // 次要說明字
var WarmMutedHint by mutableStateOf(Color(0xFF8B94A1))         // 淡提示字

var IsDarkTheme by mutableStateOf(false)
var CoralCTA by mutableStateOf(Color(0xFFFF6B4A))              // 主色（自訂顏色，預設珊瑚橘）
val OnCoralCTA = Color.White                  // 主按鈕純白文字
val VividRedCTA = Color(0xFFEF2B2B)           // 鮮紅色主行動按鈕（「新增項目」）
var LightPinkTopBar by mutableStateOf(Color(0xFFFFDFE9))       // 頂 Bar（主色淡色版）
// v54.54：四頁共用頂頭＋底部導覽列底色轉鮮粉紅（唔再跟主色變淡粉紅）。
// v54.56：Wong 指定轉用「記住買」App icon 個粉紅底 #EC759F（暗黑 #BE557E）。
// v54.60：Wong 指定頂頭 Bar＋底部導覽列底色改為 Instagram 幻彩漸變
// （左上紫 → 洋紅／粉紅 → 右下橙黃，對角 linear gradient）。
// 淺色 stops：#833AB4（紫）→ #C13584（洋紅）→ #E1306C（粉紅）
//   → #FD1D1D（紅）→ #F77737（橙）→ #FCB045（橙黃）。
// 暗黑 stops（同色系深色版）：#5E2B97 → #8E245E → #B02A52
//   → #C1272D → #C25E1E → #C77D0A。
// 上面嘅字同 icon 保持白色（標題粗體大字、導覽列粗體）；
// 未選中指示點／導覽列字 alpha 已調高少少補對比，選中底紋半透明白。
// VividPinkBar 保留做代表色（洋紅），俾需要單色嘅位置用；
// 真正畫頂頭／導覽列底用 VividBarBrush。
val IgGradientStopsLight: List<Color> = listOf(
    Color(0xFF833AB4), Color(0xFFC13584), Color(0xFFE1306C),
    Color(0xFFFD1D1D), Color(0xFFF77737), Color(0xFFFCB045)
)
val IgGradientStopsDark: List<Color> = listOf(
    Color(0xFF5E2B97), Color(0xFF8E245E), Color(0xFFB02A52),
    Color(0xFFC1272D), Color(0xFFC25E1E), Color(0xFFC77D0A)
)
fun igBarBrush(dark: Boolean): Brush =
    Brush.linearGradient(if (dark) IgGradientStopsDark else IgGradientStopsLight)
var VividPinkBar by mutableStateOf(Color(0xFFE1306C))
var VividBarBrush by mutableStateOf(igBarBrush(false))
val OnVividPinkBar = Color.White              // 幻彩底上面嘅字／icon
var InputLightGrayBorder by mutableStateOf(Color(0xFFB8C0CC))  // 輸入框框線
val BurntTerracotta = Color(0xFFE55B34)       // 鮮明暖橘紅實色（今日特價等固定色）

val EmeraldSolid = Color(0xFF18B26B)          // 鮮明翡翠綠實色
val OceanBlueSolid = Color(0xFF1F8FEB)        // 鮮明晴空藍實色
val CrimsonSolid = Color(0xFFEF4A43)          // 鮮明亮紅實色
val PlumSolid = Color(0xFF8B5CF6)             // 鮮明紫羅蘭實色
val AmberSolid = Color(0xFFF08A17)            // 鮮明琥珀橘實色

// v54.26：淺色底紋 token（暗黑模式換深色版，避免白卡黑字/黑底黑字）
var AmberWash by mutableStateOf(Color(0xFFFFF3E0))        // 琥珀提示底（關注/待覆核）
var AmberWashText by mutableStateOf(Color(0xFFB45A00))    // 琥珀提示字
var RedWash by mutableStateOf(Color(0xFFFFEBEE))          // 優惠牌淡紅底
var TrendWash by mutableStateOf(Color(0xFFF0EDE6))        // 走勢圖/到期行底
var ChartGridColor by mutableStateOf(Color(0xFFE8E4DC))   // 走勢圖格線
var EmptyIconBg by mutableStateOf(Color(0xFFE5E7EB))      // 空狀態圖示底
var LowStockWash by mutableStateOf(Color(0xFFE3F2FD))     // 低水位淡藍底
var WatchedRowBg by mutableStateOf(Color(0xFFFFFBF0))     // 關注中特價行底

/** 外觀設定可揀嘅主色（第一個係預設珊瑚橘）。 */
val AccentColorChoices: List<Color> = listOf(
    Color(0xFFFF6B4A), // 珊瑚橘
    Color(0xFFE31837), // 紅
    Color(0xFFE84C8E), // 粉紅
    Color(0xFF8B5CF6), // 紫
    Color(0xFF005EB8), // 藍
    Color(0xFF12B26B), // 綠
    Color(0xFFF08A17), // 橙
    Color(0xFF12B5BC)  // 青
)

/** 按暗黑/淺色 + 主色更新所有語意 token（由 MyApplicationTheme 呼叫）。 */
fun applyAppColors(dark: Boolean, accent: Color) {
    IsDarkTheme = dark
    CoralCTA = accent
    if (dark) {
        DarkEspressoBg = Color(0xFF12141A)
        DarkCardSurface = Color(0xFF1E222C)
        DarkCardElevated = Color(0xFF262A34)
        DarkWarmBorder = Color(0xFF343A46)
        WarmIvoryText = Color(0xFFF5F5F5)
        WarmSandSubtext = Color(0xFFA5AAB4)
        WarmMutedHint = Color(0xFF7C828E)
        LightPinkTopBar = lerp(Color(0xFF12141A), accent, 0.28f)
        VividPinkBar = Color(0xFFB02A52)
        VividBarBrush = igBarBrush(true)
        InputLightGrayBorder = Color(0xFF454C5A)
        AlmondBeigeDeep = Color(0xFF2C313D)
        WarmShadowColor = Color(0xFF000000)
        TechoDotColor = Color(0xFF343A46)
        AmberWash = Color(0xFF3A2E1A)
        AmberWashText = Color(0xFFFFB74D)
        RedWash = Color(0xFF3A2226)
        TrendWash = Color(0xFF262A34)
        ChartGridColor = Color(0xFF343A46)
        EmptyIconBg = Color(0xFF2C313D)
        LowStockWash = Color(0xFF1C2E42)
        WatchedRowBg = Color(0xFF2E2A1E)
    } else {
        DarkEspressoBg = Color(0xFFFFFFFF)
        DarkCardSurface = Color(0xFFFFFFFF)
        DarkCardElevated = Color(0xFFF6F5F2)
        DarkWarmBorder = Color(0xFFE5E0D8)
        WarmIvoryText = Color(0xFF1E242B)
        WarmSandSubtext = Color(0xFF5D6672)
        WarmMutedHint = Color(0xFF8B94A1)
        LightPinkTopBar = lerp(Color.White, accent, 0.16f)
        VividPinkBar = Color(0xFFE1306C)
        VividBarBrush = igBarBrush(false)
        InputLightGrayBorder = Color(0xFFB8C0CC)
        AlmondBeigeDeep = Color(0xFFECEAE4)
        WarmShadowColor = Color(0xFF28323F)
        TechoDotColor = Color(0xFFD5DCE4)
        AmberWash = Color(0xFFFFF3E0)
        AmberWashText = Color(0xFFB45A00)
        RedWash = Color(0xFFFFEBEE)
        TrendWash = Color(0xFFF0EDE6)
        ChartGridColor = Color(0xFFE8E4DC)
        EmptyIconBg = Color(0xFFE5E7EB)
        LowStockWash = Color(0xFFE3F2FD)
        WatchedRowBg = Color(0xFFFFFBF0)
    }
}

// Compatibility aliases（getter，永遠跟 token 現值）
val MilkPaper: Color get() = DarkEspressoBg
val StationeryCard: Color get() = DarkCardSurface
val AlmondBeige: Color get() = DarkCardElevated
val AlmondBeigeLight: Color get() = DarkCardElevated
var AlmondBeigeDeep by mutableStateOf(Color(0xFFECEAE4))

val WarmApricot: Color get() = CoralCTA
val OnWarmApricot = OnCoralCTA
val SoftApricotWash = BurntTerracotta
val DeepApricotInk: Color get() = WarmIvoryText

val MatchaSage = EmeraldSolid
val OnMatchaSage = Color.White
val SoftSageWash = Color(0xFF18B26B)
val DeepSageInk: Color get() = WarmIvoryText

val OchreWheat = AmberSolid
val OnOchreWheat = Color.White
val SoftWheatWash = Color(0xFFF08A17)
val DeepWheatInk: Color get() = WarmIvoryText

val EspressoInk: Color get() = WarmIvoryText
val GraphiteBeige: Color get() = WarmSandSubtext
val WashiRuleLine: Color get() = DarkWarmBorder

val SoftBrickError = CrimsonSolid
val OnSoftBrickError = Color.White
val SoftBrickWash = Color(0xFFEF4A43)
val DeepBrickInk: Color get() = WarmIvoryText

// Semantic & Shadow Tokens
var WarmShadowColor by mutableStateOf(Color(0xFF28323F))
var TechoDotColor by mutableStateOf(Color(0xFFD5DCE4))
val StampRose = Color(0xFFEB4D46)             // 惠康鮮明實色紅
val StampIndigo = Color(0xFF1F8FEB)           // 百佳鮮明實色藍
val StampMatcha = Color(0xFF16A35E)           // 已購買/省錢鮮明綠
val StampApricot = Color(0xFFEC7A12)          // 優惠標籤鮮明橘

// Bright Vivid Category Palette — 100% Solid Bright Colors (No dark muddy shades)
data class CategoryColorPalette(
    val accent: Color,     // Vivid bright solid color for selected state / badges / buttons
    val solidDeep: Color,  // Saturated medium-bright solid color for headers & chips
    val border: Color,
    val ink: Color,
    val wash: Color = solidDeep
)

val CatProduceColors = CategoryColorPalette(
    accent = Color(0xFF16BA6D),
    solidDeep = Color(0xFF20A165),
    border = Color(0xFF47D994),
    ink = Color.White
)

val CatVegetableColors = CatProduceColors

val CatFruitColors = CategoryColorPalette(
    accent = Color(0xFF74C217),
    solidDeep = Color(0xFF61A612),
    border = Color(0xFF9BE048),
    ink = Color.White
)

val CatMeatColors = CategoryColorPalette(
    accent = Color(0xFFF44E45),
    solidDeep = Color(0xFFE0524A),
    border = Color(0xFFFF7D75),
    ink = Color.White
)

val CatSeafoodColors = CategoryColorPalette(
    accent = Color(0xFF0099CC),
    solidDeep = Color(0xFF0284B2),
    border = Color(0xFF3EC4F0),
    ink = Color.White
)

val CatDrinksColors = CategoryColorPalette(
    accent = Color(0xFFFF8A1F),
    solidDeep = Color(0xFFEB7D1C),
    border = Color(0xFFFFA854),
    ink = Color.White
)

val CatSnacksColors = CategoryColorPalette(
    accent = Color(0xFFD946EF),
    solidDeep = Color(0xFFC026D3),
    border = Color(0xFFEC7DFC),
    ink = Color.White
)

val CatPantryColors = CategoryColorPalette(
    accent = Color(0xFFE59E12),
    solidDeep = Color(0xFFD18E14),
    border = Color(0xFFF7BC45),
    ink = Color.White
)

val CatCondimentColors = CategoryColorPalette(
    accent = Color(0xFF8B5CF6),
    solidDeep = Color(0xFF7A4CE0),
    border = Color(0xFFA782FA),
    ink = Color.White
)

val CatHouseholdColors = CategoryColorPalette(
    accent = Color(0xFF1F8FEB),
    solidDeep = Color(0xFF247FD1),
    border = Color(0xFF57AFF7),
    ink = Color.White
)

val CatFrozenColors = CategoryColorPalette(
    accent = Color(0xFF12B5BC),
    solidDeep = Color(0xFF169EA3),
    border = Color(0xFF45D4DB),
    ink = Color.White
)

val CatOtherColors = CategoryColorPalette(
    accent = Color(0xFFE84C8E),
    solidDeep = Color(0xFFD1417E),
    border = Color(0xFFF577AC),
    ink = Color.White
)

val CatAllColors: CategoryColorPalette
    get() = CategoryColorPalette(
        accent = CoralCTA,
        solidDeep = BurntTerracotta,
        border = Color(0xFFFF937A),
        ink = Color.White
    )

private val customCategoryPalettes = listOf(
    CatDrinksColors,
    CatSnacksColors,
    CatPantryColors,
    CatCondimentColors,
    CatFrozenColors,
    CatSeafoodColors,
    CatFruitColors
)

fun categoryColorScheme(category: String): CategoryColorPalette = when (category) {
    "全部" -> CatAllColors
    "蔬菜", "蔬果生鮮", "生鮮" -> CatProduceColors
    "生果" -> CatFruitColors
    "肉品", "肉品海鮮" -> CatMeatColors
    "海鮮" -> CatSeafoodColors
    "飲料", "飲料零食" -> CatDrinksColors
    "零食" -> CatSnacksColors
    "乾貨", "糧食乾貨" -> CatPantryColors
    "調味料" -> CatCondimentColors
    "日常用品", "日用品" -> CatHouseholdColors
    "冷凍", "冷凍食品" -> CatFrozenColors
    "其他", "其它" -> CatOtherColors
    else -> {
        val idx = (category.hashCode() and 0x7fffffff) % customCategoryPalettes.size
        customCategoryPalettes[idx]
    }
}
