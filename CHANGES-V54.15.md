# CHANGES — v54.15 (2026-12-07)

Wong's Android change (2026-12-07 14:22 HKT):

1. **語音搜尋欄同導覽列隔開**：直向首頁 LazyColumn 嘅 `contentPadding` 加咗 `top = 8.dp`（之前得 bottom 96.dp，頂部係 0），語音搜尋／快速新增欄而家同上面導覽列隔開 8.dp，同行與行之間嘅 8.dp 間距一致。橫向版左欄本身已有 8.dp 垂直 padding，唔使改。

（v54.14 嘅「登入」按鈕亦包含喺呢個版本入面——v54.14 未上傳去 AI Studio，v54.15 直接取代佢。）

## Static checks (this machine has no Android SDK build; AI Studio build is the compile check)
- `ShoppingHomeScreen.kt`：只改咗一個 `contentPadding` 數值，大括號平衡不變。
- `app/build.gradle.kts`：versionCode 67 → 68，versionName "54.14" → "54.15"。
