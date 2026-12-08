# CHANGES — v54.20 (2026-12-08)

Two features Wong picked from the 6 suggestions (2026-12-08 ~12:16 HKT):
「價錢走勢圖」 + 「存貨到期提醒」. Demo v8/v9 approved ~13:53 HKT
(v54.19 home layout; price card gains a sparkline + 過去30日最低 $XX;
slim orange 就快到期 banner directly under the price card; tapping a
tracked item opens a 價錢走勢 detail page). 單位價比較 + 一鍵補貨 were
dropped by Wong (2026-12-08 12:27 HKT) and are NOT in this version.

## What it does

### 1. 價錢走勢 (price trend) — honest local history only
- The app fetches CURRENT prices only; there is no historical price
  feed anywhere (OPW / Wellcome / ParknShop are all live lookups).
  This version therefore records a price snapshot whenever prices are
  successfully fetched for a tracked item, and charts ONLY recorded
  data. Nothing is invented or backfilled: with 0–1 points the chart
  shows what exists plus a note that history accumulates over time.
- Price card (`PriceMonitorBanner`): each tracked item now shows a
  small red sparkline + 「過去30日最低 $XX」 under its detail line —
  only once at least 2 daily points exist and a 30-day low is known.
  The card itself is otherwise unchanged (same red header, bell,
  特價 badge, 管理 / refresh buttons).
- Tapping a tracked item opens the new 價錢走勢 detail page
  (`PriceTrendDialog`): 3-month line chart drawn with Compose Canvas
  (no new dependency) — Wellcome orange line, ParknShop red line,
  a lowest-price marker with a 「最低 $XX」 pill, month labels, and a
  gap wherever a store had no price that day; 目前價格 section
  (current Wellcome vs ParknShop, 「—」 when unknown, 最平 badge);
  加入追蹤 button (disabled 「已加入追蹤」 when already tracked);
  「查看詳情」 opens the existing deal-detail dialog, so nothing
  that used to be reachable from the card is lost.
- History is local-only: `PriceHistoryStore` keeps one JSON file
  (`filesDir/price_history/history.json`, watchId → points). One
  point per watch per calendar day (same-day re-check updates the
  day's point if prices changed, otherwise does nothing); points
  with no price at all are not recorded; history older than 120
  days is pruned, max 150 points per watch. Removing a tracked
  item also removes its history. `PriceTrendSummary.from()` computes
  the 30-day low + sparkline points (last 30 days, lowest per day).
- Snapshots are recorded from every price-check path: manual
  add (`addManualPriceWatch`), edit (`updatePriceWatch`), single
  refresh (`refreshSinglePriceWatch`), bulk check
  (`checkAllPriceWatchesNow`), and the 6-hourly background worker
  (`PriceMonitorWorker`). The ViewModel exposes `priceHistories`
  (StateFlow); the home screen warms it up on launch
  (`warmUpLocalTrendData`).

### 2. 存貨到期提醒 (storage expiry)
- Storage items (`StorageItem`) previously had NO expiry field, and
  the Firestore rules for `storageItems` use a strict allowlist
  that does NOT allow an expiry field — so storage expiry is
  implemented LOCAL-ONLY, with no rules / schema / Firebase change:
  `StorageExpiryStore` keeps one JSON file
  (`filesDir/storage_expiry/expiries.json`, storageItemId →
  expiry millis). Expiry does NOT sync to other devices; deleting
  a storage item clears its local expiry too.
- Add / edit storage item dialog (`AddEditStorageItemDialog`) now
  has an expiry card (same pattern as the shopping-item dialog:
  Clock icon, date + status, 設定/變更 pill, +3天 / +7天 / +14天 /
  清除提醒 chips, shared `DarkCalendarDatePickerDialog`). The expiry
  is passed through `onConfirm` as `expiryDateMillis` and saved
  separately via `saveStorageExpiry` — NOT through
  `updateStorageItem`, so quantity +/- adjustments never clear it.
- Storage rows (`StorageItemRow`) show the expiry under the meta
  line when set: 「已過期 N 天 (MM/dd)」 red / 「剩 N 天 (MM/dd)」
  amber / 「(MM/dd)」 grey otherwise.
- Home: a slim orange 就快到期 banner sits DIRECTLY under the
  價格追蹤 card (demo v8 order), shown ONLY when something expires
  within ≤3 days (expired items counted separately as 已過期）.
  Portrait layout moved the banner from the very top to after the
  price card; landscape already had it there. Samples are joined
  with 「 · 」 (e.g. 「牛奶 2日後 · 雞蛋 3日後」) and show the days
  left / 今日到期 / 已過期. Tapping the banner opens the new
  到期清單 (`ExpiryListDialog`): 已過期 and 即將到期 sections,
  each row shows name, days label, date and a 清單/存貨 source chip;
  tapping a row opens that item's edit dialog (shopping item → home
  edit dialog; storage item → storage inventory with that item's
  edit dialog open). No banner at all when nothing is expiring soon.
- Shopping-list items already had Firestore-backed `expiryDate` and
  their own banner; this version only ADDS storage items to the
  same banner/list (counts + samples now combine both sources).

## Files changed
- `app/src/main/java/com/example/data/model/PriceHistoryModels.kt` — new:
  `PriceHistoryPoint` (Moshi), `PriceTrendSummary` + `from()`.
- `app/src/main/java/com/example/data/repository/PriceHistoryStore.kt` — new:
  local price-history JSON store (recordSnapshot / loadAll / removeWatch).
- `app/src/main/java/com/example/data/repository/StorageExpiryStore.kt` — new:
  local storage-expiry JSON store + `daysUntilExpiryMillis` /
  `expiryStatusForMillis` (same day-counting as `ShoppingItem`).
- `app/src/main/java/com/example/notifications/PriceMonitorWorker.kt` —
  records a history snapshot after the 6-hourly background check.
- `app/src/main/java/com/example/util/Localization.kt` — price-trend +
  expiry-list strings (ZH + EN).
- `app/src/main/java/com/example/ui/viewmodel/ShoppingViewModel.kt` —
  `priceHistories` / `storageExpiries` StateFlows,
  `warmUpLocalTrendData`, `recordPriceHistorySnapshots`,
  `saveStorageExpiry`; snapshot hooks in `addManualPriceWatch`,
  `updatePriceWatch`, `removePriceWatch`, `checkAllPriceWatchesNow`,
  `refreshSinglePriceWatch`; `addStorageItem(..., expiryDateMillis,
  context)` and `deleteStorageItem(itemId, context)` (expiry cleared
  on delete).
- `app/src/main/java/com/example/ui/components/GroceryUiComponents.kt` —
  `ExpiryReminderBanner` gains optional `onClick` + 「 · 」 samples +
  trailing ›; `PriceMonitorBanner` gains `trendSummaries` + sparkline
  row; new `PriceSparkline` composable.
- `app/src/main/java/com/example/ui/dialogs/PriceTrendDialog.kt` — new:
  3-month Canvas chart (Wellcome orange / ParknShop red, lowest
  marker, month labels), 目前價格， 加入追蹤 / 查看詳情.
- `app/src/main/java/com/example/ui/dialogs/ExpiryListDialog.kt` — new:
  已過期 / 即將到期 sections, `ExpiryListEntry` / `ExpirySource`,
  `formatStorageExpiryLabel` / `storageExpiryColor`.
- `app/src/main/java/com/example/ui/dialogs/AddEditItemDialog.kt` —
  `DarkCalendarDatePickerDialog` no longer `private` so the storage
  dialog can reuse it (same package).
- `app/src/main/java/com/example/ui/dialogs/AddEditStorageItemDialog.kt` —
  `initialExpiryDateMillis` param, expiry card UI, `onConfirm` gains
  `expiryDateMillis`, date picker.
- `app/src/main/java/com/example/ui/dialogs/StorageInventoryDialog.kt` —
  collects `storageExpiries`, expiry label in `StorageItemRow`,
  `initialEditingItemId` param (opens an item's edit dialog when
  launched from the expiry list), add/edit wire expiry through,
  delete passes context (clears local expiry).
- `app/src/main/java/com/example/ui/screens/ShoppingHomeScreen.kt` —
  collects `priceHistories` / `storageItemsState` / `storageExpiries`,
  `warmUpLocalTrendData` on launch, combined shopping + storage
  expiry counts/samples/list entries, portrait banner moved to
  directly after the price card, banner `onClick` opens the expiry
  list, card tap opens the trend dialog (with 「查看詳情」 back to
  the deal-detail dialog), `PriceTrendDialog` + `ExpiryListDialog`
  rendering, storage dialog gets `initialEditingItemId`.
- `app/build.gradle.kts`: versionCode 72 → 73, versionName "54.19" → "54.20".

## Not changed on purpose
- Firestore rules / schema / Firebase settings — untouched; price
  history and storage expiry are local-only precisely because the
  `storageItems` rules allowlist forbids an expiry field and the
  `priceWatches` rules have no history field. No rules deployment.
- `ProductPriceResult` / `SupermarketPriceRepository` — untouched;
  price fetching is unchanged, only the recording of fetched prices
  is new. No new Gradle dependency (Canvas chart, Moshi JSON).
- `WatchDealDetailDialog` — untouched; still reachable from the
  trend dialog's 「查看詳情」.
- `ShoppingItem.expiryDate` / shopping-list expiry flow — untouched;
  only the storage side is new, and the banner now combines both.
- `updateStorageItem` signature — untouched; expiry is saved via
  the separate `saveStorageExpiry` so quantity adjustments don't
  touch it. `adjustStorageQuantity` behaviour unchanged.
- 單位價比較 / 一鍵補貨 — NOT implemented (dropped by Wong).
- signingConfigs, `isMinifyEnabled=false` — untouched.
- `CHANGES-V54.19.md` — untouched.

## Static checks
- Changed files read back in full; brace/paren/bracket balance checked.
- Every new symbol verified at its call sites: `PriceHistoryPoint`,
  `PriceTrendSummary`, `PriceHistoryStore`, `StorageExpiryStore`,
  `daysUntilExpiryMillis`, `expiryStatusForMillis`, `PriceSparkline`,
  `PriceTrendDialog`, `ExpiryListDialog`, `ExpiryListEntry`,
  `ExpirySource`, `formatStorageExpiryLabel`, `storageExpiryColor`,
  `Strings.priceTrend*` / `Strings.expiry*` (all defined, ZH + EN),
  `DarkCalendarDatePickerDialog` (now shared), `warmUpLocalTrendData`,
  `recordPriceHistorySnapshots`, `saveStorageExpiry`.
- No new Gradle dependency; Moshi / Canvas / `PdfDocument` are
  already in the project or framework APIs.
- No Firestore schema or rules change; `debug.keystore`, `.aistudio/`,
  `public/` untouched (stale files cleaned before zipping).

## On-device tests (Wong)
- Price card: after a price check runs, the tracked item shows a red
  sparkline + 「過去30日最低 $XX」. On first install it shows
  nothing until price checks run (history is recorded from real
  checks only — never backfilled).
- Tap a tracked item: 價錢走勢 page opens — 3-month chart with
  orange/red lines + lowest marker, 目前價格 (Wellcome vs ParknShop),
  加入追蹤 button (disabled 已加入追蹤 when already tracked),
  查看詳情 opens the old deal-detail dialog.
- Expiry banner: appears ONLY when an item expires within 3 days,
  directly under the 價格追蹤 card; samples show days left
  (e.g. 牛奶 2日後 · 雞蛋 3日後）; no banner when nothing is
  expiring soon.
- Tap the banner: 到期清單 opens with 已過期 / 即將到期 sections;
  tap a row opens that item's edit dialog.
- Storage add/edit: expiry card present with +3天/+7天/+14天/
  清除提醒; set an expiry → the storage row shows it; quantity +/-
  does not clear it; delete the storage item → its expiry is gone.
- About shows v54.20.
