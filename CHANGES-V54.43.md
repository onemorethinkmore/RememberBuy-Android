# v54.43 — 每月開支統計改為浮動細視窗（後面主頁見得到）

## 澄清（Wong 2026-12-10 要求）

- 之前問題：v54.42 將「每月開支統計」搬去獨立 Activity，但嗰個 Activity 仲係全屏，開住嗰陣成個主頁都睇唔到。Wong 澄清：要浮動細視窗，後面主頁見得到 — 唔係全屏頁，唔係標準全屏 Activity。
- 而家：
  - `ExpenseStatsActivity` 改用浮動主題 `Theme.MyApplication.ExpenseStatsFloating`（`app/src/main/res/values/themes.xml` 新增；`AndroidManifest.xml` 已改用）：`windowIsFloating`＋視窗背景透明＋後面變暗半透明（dim 0.55），視窗細過全屏、置中，四邊留空位，後面主頁見得到。
  - 視窗大細由 `ExpenseStatsActivity.applyFloatingWindowSize()` 計：直向闊 92%／高 84%，橫向闊 72%／高 88%（闊上限 600dp，平板／大屏唔會拉得太闊）；直／橫向切換會重新計大細（`onConfigurationChanged`）。視窗四角 20dp 圓角（Compose `Surface` 形狀＋`ExpenseStatsPage` 圓角裁剪，等頁面底色唔會畫出圓角外面）。
  - 關閉方法：頂欄返回掣、關閉掣、系統返回掣，或者撳視窗外面（`setFinishOnTouchOutside(true)`），全部 `finish()` 返主頁。
  - 浮動視窗唔用 `enableEdgeToEdge`：視窗唔會畫到系統列下面，狀態列／導覽列維持系統預設，喺變暗咗嘅主頁上面先睇得清楚。
  - 入口不變：底欄紅色柱圖 icon 同 ⋮ 選單入面「每月開支統計」都係開 `ExpenseStatsActivity`（`Intent`），而家開出嚟係浮動細視窗。
  - 開支內容不變：今個月總額、同上月比較 %、最近 6 個月柱圖、超市比例、空狀態，數據一樣嚟自本地 `ReceiptStore`（`filesDir/receipts/`），唔經 Firestore，冇分類拆分。內容本身可以捲動，橫向矮屏都睇得晒；外觀（暗黑模式＋主色）同語言同主頁一樣，由本地設定讀返。
  - 空狀態「掃收據」掣：行為同 v54.42 一樣 — 返主頁並即刻開收據掃描來源選擇（`ExpenseStatsActivity.EXTRA_OPEN_RECEIPT_SCAN` → `MainActivity`）。

## 其他

- 版本：versionCode 95 → 96，versionName 54.42 → 54.43。
- 測試：本地 `assembleDebug`＋單元測試（見 build log）。
