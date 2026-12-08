# CHANGES — v54.21 (2026-12-08)

「今日特價」feature Wong asked for on 2026-12-08 evening: search ALL of
ParknShop / Wellcome's daily specials/offers. Demo approved the same
evening (home layout otherwise unchanged — Wong: 「跟這個，其它layout不變」).

## What it does

- Home: the 語音新增 (voice/quick-add) bar is shortened and an
  orange-red 「今日特價」 button sits beside it on the same row
  (portrait + landscape). Every other part of the home layout is
  unchanged (price-tracking card, expiry banner, filters, list).
- Tapping it opens the 今日特價 page:
  - Search box (matches brand / product name / category).
  - Chain filter pills with live counts: 全部 / 百佳 / 惠康.
  - Category chips from OPW cat1 (飲品, 糖果, 奶類及乳製品, …),
    ordered by offer count.
  - One row per offer: chain badge （百佳 red / 惠康 orange, same
    colours as the StoreTag defaults), product name, brand · category,
    price, offer badge (e.g. 「買2件$14.00」), green + button.
  - Same product on offer at both chains appears as two adjacent rows
    (sorted category → name → chain) for easy comparison.
  - Tapping + adds the item to the current shopping list with the
    offer price, a 「百佳特價：買2件慳$4.00」 note and the chain
    store tag; the button turns into a ✓ so it can't be double-added.
    With no list yet it prompts to create one first (same as quick-add).

## Data

- No new data source and no extra network request: the Consumer
  Council OPW dataset the app already downloads for price comparison
  (6-hour cache) carries per-product `offers` with supermarketCode +
  zh-Hant offer text. `SupermarketPriceRepository.loadTodaySpecials()`
  filters WELLCOME/PARKNSHOP offers out of the cached catalogue.
- Verified live 2026-12-08 21:58 HKT: 2,756 products in OPW,
  PARKNSHOP 864 offers, WELLCOME 682 offers.

## Code changes

- New: `ui/dialogs/TodaySpecialsDialog.kt` (page + home entry button).
- `data/model/SupermarketPriceModels.kt`: new `TodaySpecial` model.
- `data/repository/SupermarketPriceRepository.kt`: `loadTodaySpecials()`.
- `ui/screens/ShoppingHomeScreen.kt`: voice bar row gains the
  今日特價 button (portrait + landscape); dialog state + add-to-list
  handler with OPW-category → app-category mapping.
- `util/Localization.kt`: todaySpecials* strings (zh/en).
- versionCode 73 → 74, versionName 54.20 → 54.21.
- No Firestore schema/rules change, no new dependency, no Manifest
  permission change.
