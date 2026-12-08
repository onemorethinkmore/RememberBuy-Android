# CHANGES — v54.24 (2026-12-09)

「關注貨品有特價即通知」 feature Wong picked on 2026-12-09 01:21 HKT
and approved the demo at 01:22 HKT (「好，照 demo 整」), plus a small
store-colour consistency fix, a store badge shape redesign
(Wong approved demo v5 on 2026-12-09 01:36 HKT), and a wording
change (Wong, 2026-12-09 01:40 HKT), a dismiss-button change
(Wong, 2026-12-09 01:42 HKT: 「所有“取消”按鈕，改為“關閉”，
並放在最右邊」) and a barcode-button colour change (Wong,
2026-12-09 01:43 HKT).

Existing price tracking already checked watched items every 6 hours
and notified on promos/price drops. This version connects watches to
the 今日特價 (OPW daily specials) list — exact specials matching,
in-dialog pinning/highlight, and a notification naming the chain,
price and offer. All other layout unchanged.

## Watch ↔ 今日特價 matching

- A special matches a watch when the `itemCode` is equal (non-blank),
  or the product name / search keyword mutually contain each other
  (same logic as `PriceWatchItem.matchesListItemName`, min length 2),
  or the keyword/product name appears in the special's search text.
- Only watches with `notifyOnPromo = true` take part.
- One special row matches at most one watch (first suitable), so a
  row is never pinned or notified twice.
- New shared matcher: `data/repository/WatchSpecialsMatcher.kt`.

## 今日特價 dialog

- Current watches are passed in from the home screen state.
- When filtered specials match watches, an amber banner under the
  chain pills reads 「🔔 你關注嘅 N 件今日有特價，已置頂」
  (EN: "🔔 N watched item(s) on special today, pinned to top").
  No banner when there are no matches.
- Matched rows are pinned to the top (stable order otherwise) with
  an amber border, light amber background and an orange
  「🔔 關注中」 badge under the brand/category line.

## Notification

- In the existing 6-hour `PriceMonitorWorker` run (respecting the
  notifications toggle and POST_NOTIFICATIONS permission), today's
  specials are loaded via `SupermarketPriceRepository.loadTodaySpecials`
  (shared 6-hour OPW cache) and matched against watches.
- New matches post a notification titled 「你關注嘅貨品今日有特價！」
  with lines like 「維他奶豆奶 惠康 $18.90 買1件送1件」 (chain, price,
  offer). Tapping opens the app (existing price-monitor intent).
- Dedup: same watch + chain + offer + price is notified once only.
  Signatures are stored locally only (SharedPreferences), pruned
  after ~14 days, capped at 500. A changed price or offer is a new
  signature and notifies again. Watches already notified by the
  existing promo/price-drop path in the same run are not notified
  again. If notification permission is missing, nothing is marked
  as notified, so the alert can still fire once permission is granted.

## Store colours (百佳藍底／惠康紅底 consistency)

Wong's home screenshot showed the store chips still 百佳 red /
惠康 orange after v54.23 changed the 今日特價 dialog.

- `StoreTag.DEFAULTS`: 百佳 `#E31837` → `#005EB8` (blue),
  惠康 `#FF7A00` → `#E31837` (red). Other defaults unchanged.
- Existing stored tags keep their old hexes, so a display override
  `StoreTag.displayColorHex()` maps 百佳 + old `#E31837` → `#005EB8`
  and 惠康 + old `#FF7A00` → `#E31837` (case-insensitive); any other
  user-chosen colour is respected. Stored/Firestore data is not
  rewritten.
- Used at render sites: home store filter row, item-card store
  badges, store manager, store browse, item editor store picker,
  and the ViewModel `storeColorHex` helper.

## Store badge shape (價格牌形)

- Store badges are now a horizontal price-tag shape: pointed left
  end, straight right end, no hole/dot, corners only slightly
  rounded (~4–6dp at badge scale, not pill-like). White bold store
  name centred on the tag body, right of the tip.
- Smaller and more compact than the old pill badges (~30–32dp high
  in the filter row / specials rows, 24dp on item cards). Font size
  is the same for every store name — long names （優品360, 759阿信屋）
  are not shrunk or ellipsised; compactness comes from a short tip
  (tip width = height × 0.55, as in the demo) and tight padding, so
  width = tip + measured text + tight padding.
- One shared composable `StoreTagBadge` with a custom `PriceTagShape`
  (quadratic-curve rounded corners), so clip, background, border
  and click ripple all follow the tag outline. Applied to: home
  store filter row (selected state keeps its white border, now
  following the tag outline), 今日特價 row chain badge, item-card
  store badge, item-editor store picker, store manager and store
  browse rows. Colours unchanged （百佳 blue, 惠康 red, other stores
  keep their tag colours).

## Wording: 物品 → 商品

- Every 「物品」 in the app is now 「商品」 (68 occurrences across
  14 files: Localization zh strings, hardcoded UI text, toasts,
  dialog titles, banners, error messages and comments — e.g.
  新增商品， 商品存放數量， 存貨商品， 「N 項商品將於 3 天內到期」).
  English strings unchanged.
- Audit first: none of the occurrences was a data key/value,
  category name, preset identifier or parsing/matching literal, so
  no stored/Firestore data is affected. The only stored-value
  touchpoint is the blank-name fallback 「未命名物品」 →
  「未命名商品」 for newly created unnamed storage items; nothing
  matches against that string, and existing items keep their names.
- After the change, grep shows zero 「物品」 left in
  `app/src/main/java` and `app/src/main/res`.

## Dismiss buttons: 取消 → 關閉， rightmost

- Every dialog dismiss button labelled 「取消」/"Cancel" is now
  「關閉」/"Close" (via `Strings.close(lang)` where language is
  available; the backup dialogs are hardcoded-zh and use 「關閉」),
  and sits at the far right of its button row. Other buttons keep
  their relative order and styling; `CloseCancelButtonBg` remains
  the 關閉 button colour.
- AlertDialogs (14): Material puts `dismissButton` left of
  `confirmButton`, so the 關閉 button now occupies the
  `confirmButton` slot (rightmost) and the original confirm action
  the `dismissButton` slot, with an explanatory comment at each
  site. Affected: clear-purchased confirm (home), inline
  custom-category dialogs (item + storage editors), item editor,
  storage item editor, local/Drive restore confirms (backup),
  Drive restore confirm, convert-to-private confirm
  (collaboration), reset-presets confirm + preset editor
  (manage presets), add-to-list picker + edit-watch (price
  monitor), delete-receipt confirm (receipt history).
- Storage search dialog: order is now [清除] [搜尋] [關閉].
- Custom button rows reordered: delete-lists [確定刪除 … 關閉],
  receipt scan result [全部加入清單] [關閉], calendar date picker
  [確定] [關閉], share list [複製] [分享] … [關閉] (its 關閉 was
  previously leftmost).
- Existing 關閉 rows audited: all others already had 關閉 rightmost
  (Arrangement.End rows, add-item/storage footers, search dialog
  [清除] [關閉], store browse [管理店舖] [關閉], barcode scanner,
  etc.). Single-button dialogs unchanged.
- Functional actions keep their labels/positions: 「取消全選」
  (Deselect All) and 「取消修改」 (Cancel Edit); toasts like
  已取消追蹤／已取消授權 unchanged. `Strings.cancel` had no
  remaining callers and was removed.

## Barcode scanner gallery button

- 「相簿圖片掃條碼」 is now a solid blue filled button
  (`StampIndigo` #1F8FEB container, white content, no border),
  replacing the outlined style. Shape, size, icon, text, testTag
  and onClick unchanged; the dialog's 關閉 button stays bottom-right.

## Data

- No Firestore schema/rules change (dedup signatures are local-only),
  no new dependency, no Manifest permission change.

## Code changes

- New: `data/repository/WatchSpecialsMatcher.kt` (matching + signature).
- New: `ui/components/StoreTagBadge.kt` (`PriceTagShape` + badge).
- `ui/dialogs/TodaySpecialsDialog.kt`: `watches` parameter, matched
  pinning, amber banner, watched row styling + badge.
- `ui/screens/ShoppingHomeScreen.kt`: passes `priceWatches` to the
  dialog; store filter row uses `displayColorHex()`.
- `notifications/PriceMonitorWorker.kt`: watch-specials check in the
  6-hour run.
- `notifications/PriceAlertNotifier.kt`: `notifyWatchSpecials`
  (own notification id 4202).
- `data/repository/LocalShoppingStorage.kt`: notified-signature
  load/save with 14-day prune + 500 cap.
- `data/model/StoreTag.kt`: new defaults + `displayColorHex()`.
- `ui/components/GroceryUiComponents.kt`,
  `ui/dialogs/StoreManagerDialog.kt`,
  `ui/dialogs/StoreBrowseDialog.kt`,
  `ui/dialogs/AddEditItemDialog.kt`,
  `ui/viewmodel/ShoppingViewModel.kt`: display-colour override.
- `util/Localization.kt`: `watchSpecialsBanner`,
  `watchSpecialsBadge`, `watchSpecialsNotifyTitle` (zh/en).
- versionCode 76 → 77, versionName 54.23 → 54.24.
