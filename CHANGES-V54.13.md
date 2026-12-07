# CHANGES — v54.13 (2026-12-07)

Wong's Android change (2026-12-07 09:41 HKT):

1. **首頁三行完全貼埋**：狀態 pills（全部／待購買／已購買）、商品種類 chips、商店種類 chips 之間嘅行距由 4.dp 改為 0.dp（直向版 `filters_section` Column `spacedBy(0.dp)`），三行之間再無空隙。橫向版維持 6.dp 不變。

## Static checks (this machine has no Android SDK build; AI Studio build is the compile check)
- `ShoppingHomeScreen.kt`：只改咗一個數值（4.dp → 0.dp），大括號平衡不變。
- `app/build.gradle.kts`：versionCode 65 → 66，versionName "54.12" → "54.13"。
