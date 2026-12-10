# v54.42 — 每月開支統計改為獨立新視窗（唔係全屏 overlay）

## 更正（Wong 2026-12-10 要求）

- 之前問題：v54.41 將「每月開支統計」做成冚住主頁 Scaffold 嘅全屏 overlay，開住嗰陣底欄同 `新增` FAB 全部唔見。Wong 話唔要全屏，要開新視窗。
- 而家：
  - 新增獨立 Activity `ExpenseStatsActivity`（`com.example.ExpenseStatsActivity`，已喺 `AndroidManifest.xml` 註冊，唔對外開放）：自己一個新視窗，自己嘅頂欄（紅色柱圖 icon＋標題＋返回／關閉，`ExpenseStatsPage` 本身已有）；撳返回、關閉或者系統返回掣就 `finish()` 返主頁。
  - 主頁 v54.41 嗰個全屏 overlay 已拆走：`showExpenseStats` 狀態、`LaunchedEffect`、最頂層 Box 入面嗰段 `ExpenseStatsPage` 全部刪除；bottom bar 同 `新增` FAB 唔再有 `!showExpenseStats` 條件，恆常顯示。
  - 入口不變：底欄紅色柱圖 icon 同 ⋮ 選單入面「每月開支統計」都係開 `ExpenseStatsActivity`（`Intent`）。主頁其他內容、導覽列位置、FAB 全部原封不動。
  - 開支內容不變：今個月總額、同上月比較 %、最近 6 個月柱圖、超市比例、空狀態，數據一樣嚟自本地 `ReceiptStore`（`filesDir/receipts/`），唔經 Firestore，冇分類拆分。新視窗每次開／返嚟都會重讀收據，數字係最新嘅；外觀（暗黑模式＋主色）同語言同主頁一樣，由本地設定讀返。
  - 空狀態「掃收據」掣：新視窗入面冇掃描流程，所以撳佢會返主頁並即刻開收據掃描來源選擇（`ExpenseStatsActivity.EXTRA_OPEN_RECEIPT_SCAN` → `MainActivity` → `ShoppingHomeScreen` 嘅 `openReceiptScanSignal`，同現有價錢追蹤通知開主頁嗰個機制一樣）。

## 其他

- 版本：versionCode 94 → 95，versionName 54.41 → 54.42。
- 測試：本地 `assembleDebug`＋單元測試（見 build log）。
