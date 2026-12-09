# CHANGES — v54.29 (2026-12-09)

Monthly expense stats, entered from a new icon in the existing top icon
row. First of four features Wong picked 2026-12-09 (1 expense stats,
2 keyword specials subscription, 3 loyalty card wallet, 6 home-screen
widget). Wong clarified 2026-12-09 09:57: the app already has a top
導覽列 (icon row) — add new icons into it, do NOT add a new nav bar.

## What it does

- ONE new icon in the existing top icon row, right after 收據掃描 (the
  expense data comes from receipts): red circle + white chart icon, same
  25×48dp button / 23dp circle / 12dp glyph as neighbours, content
  description 每月開支統計 / Monthly Spending. A matching ⋮ menu item sits
  after 收據記錄， mirroring the icon row as the other entries do. Later
  versions add 訂閱 / 會員卡 icons into the same row.
- Tapping the icon replaces the content area with the expense page
  (white ring on the icon while active); tapping again returns home.
  Home state is preserved, and the 新增項目 FAB hides on the expense page.
  All existing icons and their order are untouched.
- 開支統計 page, from local receipt records (ReceiptStore,
  filesDir/receipts/, never Firestore):
  - This-month total (red) + vs-last-month percentage.
  - Bar chart of the last 6 months incl. current (current month red,
    earlier months ParknShop blue, value labels, month labels).
  - This-month store share: 惠康 red / 百佳 blue / 其他商店 grey, share bar
    + amount + percentage per store.
  - Source note: counted receipts, and receipts without a total that were
    not counted.
  - Empty state when no countable receipts: explains scanning a receipt
    starts the stats, with a 掃描收據 button into the existing scan flow.
- Honest data only: receipt month comes from the receipt date
  (YYYY-MM-DD), falling back to save time; total is the receipt total or
  the sum of priced lines. Receipt lines carry no category, so there is
  deliberately NO category breakdown. Store is derived from the receipt
  store name （惠康/Wellcome, 百佳/PARKnSHOP/TASTE/FUSION, else other).

## Implementation

- New `ui/screens/ExpenseStatsScreen.kt`: `ExpenseStatsContent`, pure
  `summarizeExpenses()` / `receiptYearMonth()` / `expenseStoreOf()`
  aggregation. Chart drawn with Compose boxes, no new dependency.
- New `LucideIcons.ChartColumn` bar-chart icon in the existing icon style.
- `ShoppingHomeScreen`: expense icon in the top icon row + ⋮ menu mirror,
  page state, receipt history refreshed on entry, content-area branch,
  FAB hidden on the expense page.
- Strings zh/en in Localization.kt.
- Unit test `ExpenseStatsTest`: month bucketing, store share, skipped and
  out-of-range receipts, store classification.
- No Firestore schema/rules change, no Manifest change.
- versionCode 81 → 82, versionName 54.28 → 54.29.
