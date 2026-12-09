# CHANGES — v54.31 (2026-12-09)

Feature 2 of Wong's picks （做1、2、3、6): 關鍵字特價訂閱.
Entry is a new bell icon in the EXISTING top icon row （導覽列）,
next to the v54.29 expense icon, plus a ⋮ menu mirror item.
No new navigation bar; existing icons and order preserved.

## What it does

- Subscription dialog: add/remove keywords as chips (e.g. 奶粉 /
  尿片 / 咖啡）, minimum 2 characters, duplicates rejected,
  empty state explains the feature. Each chip shows today's
  matching-special count when > 0. Keywords stored locally only
  (SharedPreferences), no Firestore change.
- 今日特價： specials matching a subscribed keyword (keyword in
  product name / search text, case-insensitive) are pinned below
  watched-item matches and above the rest, with a blue
  「🔔 訂閱：<關鍵字>」 badge, blue border and light-blue row —
  visually distinct from the amber watched treatment. A blue
  count banner shows when any match; no banner when none.
- Notification: the existing 6-hour PriceMonitorWorker run also
  checks today's specials against subscribed keywords (shared OPW
  cache) and notifies 「你訂閱嘅關鍵字今日有特價！」 with lines
  like 「咖啡：雀巢咖啡 惠康 $42.90 買2件$80」 (notification id
  4203). Dedup signature keyword+chain+itemCode+offer+price,
  14-day prune, cap 500; price/offer change re-notifies.
  Respects the price-monitor notification toggle and permission;
  nothing is marked notified without permission. A product
  already watch-notified in the same run is not keyword-notified
  again that run.
- Worker/scheduler: keyword-only users (no price watches) still
  get the 6-hour check — the worker no longer early-returns when
  watches are empty but keywords exist, and schedule sync counts
  keywords as work.
- zh/en strings, dark-mode tokens, portrait/landscape.
- versionCode 83 → 84, versionName 54.30 → 54.31.
- No Firestore schema/rules change, no new dependency, no
  Manifest change.

## New / changed files

- New: `KeywordSpecialsMatcher.kt`, `KeywordSubscriptionsDialog.kt`,
  `KeywordSpecialsMatcherTest.kt`.
- Changed: `LocalShoppingStorage` (keywords + dedup signatures),
  `TodaySpecialsDialog` (pinning/banner/badge), `PriceMonitorWorker`,
  `PriceAlertNotifier` (shared specials-notification builder),
  `ShoppingViewModel` (schedule counts keywords),
  `ShoppingHomeScreen` (top-row bell icon + menu mirror + dialog),
  `Localization`, `app/build.gradle.kts`.
