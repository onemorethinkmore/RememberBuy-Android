# CHANGES — v54.16 (2026-12-07)

Wong's Android change (2026-12-07 14:44 HKT): implement the 「附近邊間最平」
(cheapest nearby store) feature from the approved mockup — 「先保留舊檔，再跟這個做」
(the pre-change v54.15 working copy is preserved at
`~/workspace/rememberbuy-android-v542-backup-v54.15`).

## What it does
- Each item card gains a green line under the item (MapPin icon):
  「附近最平：百佳 $32 · 0.8km」 — only when OPW price data exists for that
  item; items with no price data get no line. Purchased items hide the line
  (same as the promo badge).
- Tapping the line opens a bottom sheet titled 「附近邊間最平 — <item name>」
  listing nearby branches cheapest first, each row showing branch name, price
  and distance; the cheapest row is highlighted with a 「最平」 badge.
- Chains with no price for the item are skipped (no fake prices).

## Design decisions (no Firestore schema / rules change — reuse existing data only)
- **Price source**: the Consumer Council OPW index only, via a new
  `SupermarketPriceRepository.findBestOpwMatch()` (reuses the private
  `searchOpwSafe` matching). Unlike `searchPrices()` it never touches the
  live Wellcome / PARKnSHOP sites (no WebView), so it is cheap enough to call
  once per visible item: the OPW JSON is loaded once, then searched in
  memory, and results are cached per normalised item name for the session.
  Effective price = promo unit price when there is one, else current price
  (same rule as `finalizeProductResult`).
- **Prices are per-CHAIN, not per-branch** (online prices). A row shows the
  branch name + that chain's price + the branch's distance, and the sheet
  carries the note 「價錢為連鎖店網上價，個別分店或有差異」 — the UI never
  implies a branch has its own price.
- **Location**: reuses `LocationHelper.fetchCurrentDeviceLocation()` (the map
  feature's helper, incl. its FusedLocation + lastLocation + LocationManager
  fallbacks) and the existing `distanceMetersBetween` haversine helper.
  Distances are formatted in km with 1 decimal (e.g. "0.8km").
- **No-location fallback**: if permission is not granted or no location is
  available, the card line still shows the chain price without a distance,
  and the sheet shows chain names + prices only (no branch, no distance),
  with an 「開啟定位，顯示最近分店及距離」 button. The home screen itself
  never prompts for location permission — the prompt only happens when the
  user taps that button in the sheet.
- **Branch data**: reuses `SupermarketStoreRepository.getHongKongStores()`
  (cached HK branch list, same source as the map); nearest branch per chain
  is picked by haversine distance.
- **New strings** in `Localization.kt` (Traditional Chinese + English):
  `cheapestNearbyPrefix/Title/Badge/PriceNote/EnableLocation/NoLocationHint/NoPriceData`.

## Files changed
- NEW `app/src/main/java/com/example/data/model/CheapestNearbykt` — `ChainPrice`,
  `NearbyBranchOption`, `CheapestNearbyLine`, `normalizeCheapestName`,
  `chainTitle`, `effectiveChainPrice`, `formatShortPrice`,
  `formatKmDistance`, `buildNearbyOptions`, `cheapestLineFor`.
- `app/src/main/java/com/example/data/repository/SupermarketPriceRepository.kt` —
  new public `findBestOpwMatch(query)` (OPW-only).
- `app/src/main/java/com/example/ui/viewmodel/ShoppingViewModel.kt` —
  session cache (`cheapestNearbyPrices` / `cheapestNearbyLocation` /
  `cheapestNearbyStores` / `cheapestNearbyLines`), `ensureCheapestNearbyData()`,
  `refreshCheapestNearbyLocation()`, `cheapestNearbyOptionsFor()`.
- `app/src/main/java/com/example/ui/components/GroceryUiComponents.kt` —
  `CategoryAisleCard` / `GroceryAisleItemRow` gain the cheapest-nearby line
  (green, clickable, testTag `cheapest_nearby_<itemId>`).
- `app/src/main/java/com/example/ui/screens/ShoppingHomeScreen.kt` — collects
  the lines, triggers `ensureCheapestNearbyData` for displayed items, location
  permission launcher (sheet only), renders the bottom sheet.
- NEW `app/src/main/java/com/example/ui/dialogs/CheapestNearbyDialog.kt` —
  `CheapestNearbyBottomSheet`.
- `app/src/main/java/com/example/util/Localization.kt` — 7 new strings.
- `app/build.gradle.kts`: versionCode 68 → 69, versionName "54.15" → "54.16".

## Static checks (this machine has no Android SDK build; AI Studio / CI build is the compile check)
- Brace/paren balance on every changed file, verified against the v54.15
  backup (the two files that look "off" by the naive counter —
  `SupermarketPriceRepository.kt` parens 192/191 and
  `GroceryUiComponents.kt` braces 123/125, parens 355/357 — are byte-identical
  counts to the known-good v54.15 files, i.e. pre-existing stripper artefacts
  from parens/braces inside string literals; my deltas are exactly balanced:
  VM +28/+28 braces, +62/+62 parens; Home +12/+12, +15/+15; Localization
  +14/+14 parens; new files CheapestNearbykt 12/12, CheapestNearbyDialog.kt 24/24).
- Full changed files / regions read back; every new symbol verified defined +
  referenced (cross-check counts in the delivery report); no TODOs left.
- No Firestore schema or rules change; `debug.keystore`, `.aistudio/`, `public/` untouched.

## Fix — filename typo (2026-12-07 evening, same versionCode 69)
- The new model file was created as `CheapestNearbykt` (missing the `.` before
  `kt`), so kotlinc never compiled it: every symbol it defines
  (CheapestNearbyLine, ChainPrice, NearbyBranchOption, buildNearbyOptions,
  cheapestLineFor, effectiveChainPrice, normalizeCheapestName, chainTitle,
  formatKmDistance, formatShortPrice) was "Unresolved reference" in both the
  AI Studio build and GitHub Actions (run #9 + re-run job 146603684390).
  The file's own content was always correct; only the name was wrong. This
  also explains the AI Studio symptoms (file showed "Created" with no "Open"
  button and its symbols were unsearchable — it was not a Kotlin source).
- Fix: rename to `CheapestNearby.kt` (no code change). Verified by a local
  `gradle assembleDebug` build (see TOOLS.md for the local-build setup).
