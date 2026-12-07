# CHANGES — v54.14 (2026-12-07)

Wong's Android change (2026-12-07 14:09 HKT):

1. **⋮ 選單帳戶列加「登入」按鈕**：未登入（訪客模式）時，帳戶列最右邊加一個珊瑚色藥丸形「登入」按鈕（英文 "Sign in"，新 `Strings.signInShort`）。撳落去會先關閉選單，再用現有嘅 `performGoogleSignIn`（Google 帳號登入）流程；登入成功後帳戶列會顯示返 Google 名稱／email。已登入時唔顯示呢個按鈕。

## Static checks (this machine has no Android SDK build; AI Studio build is the compile check)
- `ShoppingHomeScreen.kt`：大括號平衡（改動前後一致）；新按鈕用現有 `performGoogleSignIn`、`showMenu`、`CoralCTA`／`OnCoralCTA`、`RoundedCornerShape`（全部已 import／在作用域內）；testTag `more_menu_sign_in_btn`。
- `Localization.kt`：新 `Strings.signInShort`（「登入」／"Sign in"），放喺 `guestMode` 隔籬。
- `app/build.gradle.kts`：versionCode 66 → 67，versionName "54.13" → "54.14"。
