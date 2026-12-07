# CHANGES — v54.17 (2026-12-07)

Wong's Android change (2026-12-07 21:27 HKT): the store map dialog should
have the nearby-branches list below the selected-branch detail card, like
the iOS map — 「地圖頁：Android版，都想像iOS版一樣，有埋下面其它就近距離的
超巿資料」 (from his iOS screenshot showing the list under the detail card).

## What it does
- Below the selected-branch detail card, the map dialog now shows a list of
  nearby branches, each row with a chain colour dot (blue 百佳 / red 惠康),
  branch name, address, and distance on the right (e.g. 「距離 103m」).
- Rows are sorted by distance ascending when the user's location is known.
- Tapping a row selects that branch: the detail card updates and the map
  centres on it (zoom 16.0, same as tapping a nearest-recommendation card).
  The selected row is highlighted (ocean-blue tint + border).

## Design decisions (no Firestore schema / rules change — reuse existing data only)
- **Source**: the dialog's existing `filteredStores` (chain filter chip
  全部 / 百佳 / 惠康 + search query + geocode fallback), so the list
  respects the selected chain filter and the search, exactly like the map
  pins. It is sorted with the existing `distanceMetersBetween` haversine
  helper when `userLocation` is available.
- **Row cap**: 80 rows, matching the iOS list (`filteredStores.prefix(80)`).
  The list is only shown when more than one branch matches, like iOS.
- **No-location fallback**: without location the list keeps the store-table
  order and omits distances (never a fake distance) — same fallback spirit
  as the v54.16 cheapest-nearby feature. The list still works: tapping a row
  selects the branch and centres the map.
- **Address**: the row shows the detailed address when the store has one,
  otherwise the area label (`areaLabel()` — district / sub-district), the
  same fallback the detail card uses without coordinates.
- **Distance format**: reuses `formatDistanceLabel` (「距離 103m」 / 「距離
  1.2 公里」), the same label the detail card and the nearest-recommendation
  cards use. No new strings were needed (the iOS list has no section
  header, so neither does this one).

## Files changed
- `app/src/main/java/com/example/ui/dialogs/SupermarketMapDialog.kt` —
  new `nearbyBranches` (filtered stores sorted by distance, capped at 80),
  new `NearbyBranchRow` composable (chain dot + name + address + distance,
  testTag `nearby_branch_row_<storeId>`), list rendered inside
  `storeDetailsAndNearestBlock()` below the detail card (so it appears in
  both portrait and landscape layouts).
- `app/build.gradle.kts`: versionCode 69 → 70, versionName "54.16" → "54.17".

## Static checks (this machine has no Android SDK build; AI Studio / CI build is the compile check)
- Brace/paren balance on the changed file, verified against the v54.16
  working copy; full changed regions read back; every new symbol verified
  defined + referenced; no TODOs left.
- No Firestore schema or rules change; `debug.keystore`, `.aistudio/`, `public/` untouched.
