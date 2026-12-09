# CHANGES — v54.30 (2026-12-09)

Fix: map showed no 759阿信屋 / 佳宝 stores on Wong's phone
(reported 2026-12-09 10:14 HKT). The other five chains use official
locator APIs and displayed fine; 759/佳宝 are OpenStreetMap-only.

## Root cause (verified live 2026-12-09 ~10:30 HKT)

- Overpass instances were failing/queueing: maps.mail.ru returned
  504 in 1.9s, overpass-api.de 502 "at capacity" in 1.1s,
  overpass.kumi.systems an error page, overpass.private.coffee timed
  out at 40s. On retry, overpass-api.de answered the small
  759/佳宝-only query in **44.5s** (200, 33.6KB, 63 elements:
  759×48, 佳宝×15).
- The app used one large 7-chain Overpass query with a 16s read
  timeout, so on device it effectively never completed.
- The incomplete result (five official chains, zero 759/佳宝） was
  then written to the 7-day file cache, so the map never retried.

## Fix

1. **Bundled fallback snapshot** — `assets/osm_fallback_759_kaibo.json`:
   759阿信屋 48 branches + 佳宝 15 branches with coordinates
   (31 with street address), fetched from OpenStreetMap via Overpass
   on 2026-12-09. Data © OpenStreetMap contributors, available under
   the ODbL (https://www.openstreetmap.org/copyright). At runtime, if
   live Overpass returns fewer than 10 759 / 5 佳宝 pins, the snapshot
   tops those chains up (live pins first, deduplicated by branch), so
   they always show. Healthy live data is used as-is.
2. **Split Overpass query** — small 759/佳宝 query in parallel with
   the main supplement query; read timeout 16s → 60s (server-side
   queueing), overall Overpass wait capped at 35s so a queued server
   cannot hang the map; endpoint order now overpass-api.de first
   (only instance that answered), then kumi, then mail.ru.
   private.coffee was tested and timed out, so it is not listed.
3. **Cache honesty** — completeness is judged on the live set before
   snapshot top-up. Only complete sets (all 7 chains present) earn
   the 7-day file cache; incomplete sets live in memory for 6h max
   and the next map open retries. Cache file bumped
   `hk_supermarket_stores_v4.json` → `v5`, discarding the poisoned
   cache on update. Address enrichment no longer persists incomplete
   sets either.
4. **優品360 verified** — live POST to bestmart360 getList returned
   200 in 1.6s, 188 listed / 182 in HK bounds, lat/lng as strings;
   existing parser handles string coords (anyDouble) — no change
   needed.

Unit tests: bundled snapshot parsing, fallback top-up + dedup,
healthy-live skip, 7-chain completeness. No Firestore schema/rules
change, no new dependency, no Manifest change.
versionCode 82 → 83, versionName 54.29 → 54.30.
