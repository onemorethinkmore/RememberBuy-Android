# CHANGES — v54.22 (2026-12-09)

「存貨低水位提醒」feature Wong picked on 2026-12-08 evening (demo
approved 20:44 HKT) and asked to build on 2026-12-09 00:44 HKT:
when a storage item's quantity drops to a user-set level (e.g. 1 bag
of rice left), remind to restock or add it to the shopping list
automatically; the level is editable per item.

## What it does

- Home: a slim light-blue 「存貨低水位」 banner under the price card
  (below the expiry banner when both show), only when at least one
  storage item is at/below its reminder level. Shows count + samples
  (e.g. 米 剩1包). All other home layout unchanged.
- Tapping the banner opens the low-stock page:
  - 「自動加入購物清單」 toggle at the top.
  - All storage items, low ones first and highlighted light blue,
    each showing remaining quantity and an editable reminder-level
    stepper (default 1, range 0–99).
  - Low items get a green 「加入清單」 button (adds with a
    「存貨低水位（剩 X）」 note; turns into ✓ after adding).
- Auto-add (when the toggle is on): a storage item dropping to its
  reminder level is added to the current shopping list automatically,
  once per low episode; skipped if an unpurchased item with the same
  name is already on the list. When quantity rises back above the
  level the episode resets, so the next drop adds again.

## Data

- Reminder levels, the auto-add toggle and auto-added tracking are
  local-only (`filesDir/low_stock/settings.json` via `LowStockStore`),
  same as storage expiry dates — Firestore `storageItems` rules are a
  strict allowlist and reject new fields, so nothing here syncs to
  other devices. Storage items themselves still sync as before.
- No Firestore schema/rules change, no new dependency, no Manifest
  permission change.

## Code changes

- New: `data/repository/LowStockStore.kt` (settings + local store).
- New: `ui/dialogs/LowStockDialog.kt` (banner + low-stock page).
- `ui/viewmodel/ShoppingViewModel.kt`: lowStockSettings flow, load in
  warmUpLocalTrendData, threshold/auto-add setters,
  checkLowStockAutoAdd.
- `ui/screens/ShoppingHomeScreen.kt`: banner (portrait + landscape),
  dialog state/handler, auto-add effect.
- `util/Localization.kt`: lowStock* strings (zh/en).
- versionCode 74 → 75, versionName 54.21 → 54.22.
