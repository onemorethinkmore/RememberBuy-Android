# CHANGES — v54.25 (2026-12-09)

「消委會歷史價回填」 (OPW price-history backfill), approved by Wong
2026-12-08 18:17 HKT and reaffirmed 2026-12-09 01:21 HKT. The price
trend chart (v54.20) previously only accumulated locally from the day
of install, so it showed 0–1 points. It now backfills the past 90
days from the Consumer Council Online Price Watch historical archive
(via DATA.GOV.HK), so the chart is useful immediately.

## How it works

- Trigger: opening the price-trend dialog for a tracked item whose
  `itemCode` is an OPW code (`P0…`) and which has fewer than 14 local
  data points. Never downloads at app start.
- First trigger asks first: a notice in the chart card discloses the
  one-time ~10 MB download (「下載回填」/「唔使住」). Declining is
  remembered — no repeated prompts; a small
  「載入消委會歷史價錢（約 10 MB）」 button remains in the dialog so
  the user can load it later. After consent, later watches backfill
  automatically in the background (chart shows as-is plus
  「正在載入消委會歷史價錢…」).
- Data: DATA.GOV.HK Historical Archive API — `list-file-versions`
  first (no hardcoded monthly packaging), then `get-file` for the
  monthly zips (past months) and daily zips (current month) of
  `pricewatch_zh-Hant.csv`, last 90 days, ~9.8 MB one time. Zips are
  cached in `cacheDir/opw_history`, so new tracked items re-extract
  from cache without re-downloading. CSVs are stream-parsed keeping
  only tracked `itemCode` rows (all watches in one pass); only
  PARKNSHOP/WELLCOME rows are used.
- Brand/product-name verification before adopting a code's history
  (guards against code reuse/mismatches). No interpolation for
  missing days — gaps stay gaps.
- Storage/merge: backfilled points live in a separate local file
  (`price_history/history_opw.json`); `PriceHistoryStore.loadAll()`
  merges them with local snapshots, local point wins on the same
  day, 120-day / 150-point caps unchanged. Local `history.json` is
  never overwritten by backfill. State file
  (`price_history/opw_state.json`) records consent, archives
  downloaded, and per-watch attempts; not-found watches retry after
  30 days. Removing a watch clears both files' entries.
- Failure: silent — existing chart stays, retry on next open;
  partial archive success still uses the successful files.
- Attribution line in the trend dialog:
  「歷史價錢來源：消費者委員會格價資訊通（經 DATA.GOV.HK）；本地記錄由查價當日起累積」
  (DATA.GOV.HK licence attribution + honesty about sources).

## Caveats (by design)

- Only OPW-covered products (~2,759 codes) can be backfilled.
  Watches without an OPW code (blank/`BARCODE_…`/not found) keep
  accumulating locally only.
- Price basis differs: OPW 「價格」 is the list price (offers are a
  separate text field, not parsed), while local snapshots use the
  effective offer price. During promotions the backfilled line can
  sit above the local line; same-day local points win in the merge.

## Code changes

- New: `data/repository/OpwHistoryBackfill.kt` (consent/state,
  archive listing/download/cache, stream CSV parse, identity check).
- `data/repository/PriceHistoryStore.kt`: merged `loadAll()`
  (local wins same-day), `loadLocal()`/`localPointCount()`,
  `saveOpwPoints()`; snapshot recording still writes local file only.
- `ui/viewmodel/ShoppingViewModel.kt`: backfill UI state,
  `onPriceTrendOpened`/`acceptOpwBackfill`/`declineOpwBackfill`.
- `ui/dialogs/PriceTrendDialog.kt`: consent/loading/declined/
  unavailable states + source attribution line.
- `ui/screens/ShoppingHomeScreen.kt`: wiring.
- `util/Localization.kt`: zh/en strings.
- versionCode 77 → 78, versionName 54.24 → 54.25.
- No Firestore schema/rules change, no new dependency (existing
  OkHttp/Moshi + java.util.zip), no Manifest change.
