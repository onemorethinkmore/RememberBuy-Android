package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Bright Vivid White-Background Palette (100% Solid Vibrant Buttons, Zero Dark Charcoal)
val DarkEspressoBg = Color(0xFFFFFFFF)        // 純白主底色（相片上下漸變融合色）
val DarkCardSurface = Color(0xFFFFFFFF)       // 卡片與彈窗純白底面
val DarkCardElevated = Color(0xFFF6F5F2)      // 次層卡片／輸入框微暖白底
val DarkButtonNeutral = Color(0xFF1BCBF2)     // 鮮明電光天藍實色按鈕 (#1bcbf2)
val OnDarkButtonNeutral = Color(0xFF1E242B)   // 電光天藍按鈕高對比深墨字
val CloseCancelButtonBg = Color(0xFF4B5563)   // 深灰色底（全 App「關閉」與「取消」按鈕）
val OnCloseCancelButton = Color.White         // 純白字（「關閉」與「取消」按鈕）
val DarkWarmBorder = Color(0xFFE5E0D8)        // 細緻卡片邊線

val WarmIvoryText = Color(0xFF1E242B)         // 主標題／正文清晰深靛墨字（白底高對比）
val WarmSandSubtext = Color(0xFF5D6672)       // 次要說明清晰灰字
val WarmMutedHint = Color(0xFF8B94A1)         // 淡提示字

val CoralCTA = Color(0xFFFF6B4A)              // 主行動按鈕實色（鮮明珊瑚橘）
val OnCoralCTA = Color.White                  // 主按鈕純白高對比文字
val VividRedCTA = Color(0xFFEF2B2B)           // 鮮紅色主行動按鈕（「新增項目」）
val LightPinkTopBar = Color(0xFFFFDFE9)       // 頂Bar淺粉紅色
val InputLightGrayBorder = Color(0xFFB8C0CC)  // 輸入框淺灰色框線
val BurntTerracotta = Color(0xFFE55B34)       // 鮮明暖橘紅實色

val EmeraldSolid = Color(0xFF18B26B)          // 鮮明翡翠綠實色
val OceanBlueSolid = Color(0xFF1F8FEB)        // 鮮明晴空藍實色
val CrimsonSolid = Color(0xFFEF4A43)          // 鮮明亮紅實色
val PlumSolid = Color(0xFF8B5CF6)             // 鮮明紫羅蘭實色
val AmberSolid = Color(0xFFF08A17)            // 鮮明琥珀橘實色

// Compatibility aliases mapped cleanly to white background theme tokens
val MilkPaper = DarkEspressoBg
val StationeryCard = DarkCardSurface
val AlmondBeige = DarkCardElevated
val AlmondBeigeLight = DarkCardElevated
val AlmondBeigeDeep = Color(0xFFECEAE4)

val WarmApricot = CoralCTA
val OnWarmApricot = OnCoralCTA
val SoftApricotWash = BurntTerracotta
val DeepApricotInk = WarmIvoryText

val MatchaSage = EmeraldSolid
val OnMatchaSage = Color.White
val SoftSageWash = Color(0xFF18B26B)
val DeepSageInk = WarmIvoryText

val OchreWheat = AmberSolid
val OnOchreWheat = Color.White
val SoftWheatWash = Color(0xFFF08A17)
val DeepWheatInk = WarmIvoryText

val EspressoInk = WarmIvoryText
val GraphiteBeige = WarmSandSubtext
val WashiRuleLine = DarkWarmBorder

val SoftBrickError = CrimsonSolid
val OnSoftBrickError = Color.White
val SoftBrickWash = Color(0xFFEF4A43)
val DeepBrickInk = WarmIvoryText

// Semantic & Shadow Tokens
val WarmShadowColor = Color(0xFF28323F)
val TechoDotColor = Color(0xFFD5DCE4)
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

val CatAllColors = CategoryColorPalette(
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
