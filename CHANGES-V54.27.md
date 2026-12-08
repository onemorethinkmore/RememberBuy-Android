# CHANGES — v54.27 (2026-12-09)

「地圖加入五間商店」 (five more chains on the store map), requested by
Wong 2026-12-09 01:46 HKT: 優品360、759阿信屋、真好城、大生、佳宝
join 百佳/惠康 on the map page, same treatment as the existing two.

## What it does

- Map page now covers seven chains: 百佳 (blue), 惠康 (red),
  優品360 (#00A651 green), 759阿信屋 (#005BAC blue), 真好城
  (#1F8FEB sky), 大生 (#8B5CF6 purple), 佳宝 (#E84C8E pink).
- Per chain: map pins in the chain colour with a one-glyph label
  （百/惠/優/7/真/大/佳）, a filter chip with branch count
  (horizontally scrollable chip row), legend entries, a
  nearest-branch card (scrollable row, distance-sorted), nearby
  branch rows with the price-tag store badge, and chain-name search
  (e.g. searching 優品360 or 759 finds those branches).
- Header/menu/loading text generalised from 「百佳・惠康分店地圖」
  to 「全港超市分店地圖」 with a total branch count.
- Dark mode (v54.26) applies to the new chips/cards/legend via the
  existing theme tokens; chain colours are solid in both modes.
- Map only: price comparison / cheapest-nearby / 今日特價 stay
  百佳+惠康 two-chain, unchanged.

## Data sources and coverage (checked 2026-12-09)

Official locator data is used where it cleanly provides coordinates;
OpenStreetMap (Overpass) supplements every chain and is cached with
the rest for 7 days (cache file bumped v3 → v4).

- 真好城 JHC — official JSON API (jhceshop.com GetShopList):
  257 Hong Kong branches with coordinates (sibling formats
  日記士多/生活提案/多來買 and Macau excluded).
- 大生 DS Groceries — official locator page (dsgroceries.com):
  82 branches with coordinates from the page's marker data joined
  to its listing cards (83 cards; the newest branch has no marker
  yet and is covered by OSM if mapped). Parser sanity-checks the
  count and falls back to OSM if the page shape changes.
- 優品360 Best Mart 360 — official locator JSON endpoint
  (bestmart360.com sale_address/getList, as used by the locator
  page itself; chain claims ~195 branches across HK+Macau incl.
  FoodVille, Macau filtered out by coordinates). If that endpoint
  fails, OSM pins (~24) still show.
- 759阿信屋 — OSM pins only (~47). The official locator lists 166
  branches but address-only with no coordinates, so pins cannot be
  placed from it without geocoding every address.
- 佳宝 Kai Bo — OSM pins only (~14). The official site geo-blocks
  Hong Kong IPs, so it cannot be fetched by the app's users.

Coverage for 759/佳宝 (and 優品360 if its endpoint fails) is
therefore partial — well below those chains' real branch counts.
Counts shown on the filter chips are the branches actually loaded.

## Implementation

- `SupermarketChain` gains BESTMART360, STORE759, JHC,
  DS_GROCERIES, KAIBO; `chainTitleOf` provides zh/en titles.
  Cheapest-nearby keeps its two-chain logic.
- Overpass query extended with the five chains (any `shop=*`, since
  e.g. 真好城 is not tagged supermarket/convenience);
  `classifyChain` matches precisely and excludes false positives
  （佳寶美容治療中心 beauty centre, bare 大生 such as 大生肉食公司）.
- New parsers/fetchers in `SupermarketStoreRepository`
  (`parseJhcApiJson`, `parseBestMartApiJson`,
  `parseDsGroceriesHtml`), official sources deduplicated ahead of
  OSM by proximity+chain as before; nearest-by-chain now returns
  the nearest branch of every chain.
- Map dialog: scrollable seven-chain filter chips and legend,
  per-chain pin drawables, nearest cards for all chains,
  price-tag badges in branch rows/detail.
- Unit tests: five-chain OSM parsing + false-positive exclusion,
  JHC/Best Mart/DS official parsers.
- No Firestore schema/rules change, no new dependency, no Manifest
  permission change.
- versionCode 79 → 80, versionName 54.26 → 54.27.
