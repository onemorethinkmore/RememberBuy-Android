# CHANGES — v54.26 (2026-12-09)

「暗黑模式 + 自訂顏色」 (dark mode + custom accent colour), demo
approved by Wong 2026-12-09 01:25 HKT.

## What it does

- ⋮ menu → 「外觀設定」 (Appearance):
  - Mode: 跟隨系統 / 淺色 / 暗黑 (System / Light / Dark). Follow-system
    uses the phone's dark-theme setting.
  - Accent colour: 8 swatches (coral default, red, pink, purple, blue,
    green, orange, teal) with a check ring on the selected one and a
    live preview （＋建立新清單 / 今日特價 chips).
  - Applies immediately, no restart; choice is remembered locally
    (SharedPreferences `app_settings`: `theme_mode`, `theme_accent_argb`).
- Accent applies to primary buttons and the top bar (tinted). Brand,
  category and store colours are unchanged （百佳 blue, 惠康 red, store-tag
  colours, category palettes, 今日特價 orange-red button).
- Dark palette: background #12141A, card #1E222C, elevated #262A34,
  border #343A46, text #F5F5F5, subtext #A5AAB4, hint #7C828E — deep
  grey-black, not pure black. Home hero photo is dimmed and fades into
  the dark background. Status/navigation bar icons follow the mode.

## Implementation

- Semantic colour tokens in `ui/theme/Color.kt` are now delegated
  `mutableStateOf` values updated by `applyAppColors(dark, accent)` from
  `MyApplicationTheme`; every screen reading a token recomposes on a
  theme change, so no call-site migration was needed. Aliases became
  getters; `CatAllColors` is a getter so the 「全部」 category follows
  the accent.
- New wash tokens for light tints that were hardcoded (amber/red/trend/
  low-stock/empty-icon/chart-grid/watched-row), each with a dark variant.
- Hardcoded-white audit: card/container surfaces, text-field containers,
  date-picker colours, map control surfaces, sign-in cards and the top
  bar now use theme tokens. White kept where intentional: text/icons on
  coloured buttons and headers, product-photo backgrounds, selected-chip
  borders, scanner overlays.
- `MaterialTheme` gets a mirroring `darkColorScheme`; accent overrides
  `primary` in both schemes.
- New: `ui/dialogs/AppearanceDialog.kt`; menu item in
  `ShoppingHomeScreen.kt`; theme load in `MainActivity`; prefs helpers in
  `LocalShoppingStorage`; zh/en strings in `Localization.kt`.
- No Firestore schema/rules change, no new dependency, no Manifest
  change. versionCode 78 → 79, versionName 54.25 → 54.26.
