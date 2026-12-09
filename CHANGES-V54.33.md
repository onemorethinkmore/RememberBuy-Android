# CHANGES — v54.33 (2026-12-09)

Feature 6 of Wong's picks （做1、2、3、6): 主頁小工具
(home-screen widget). AppWidgetProvider + RemoteViews, no Glance,
no new dependency. Manifest gains the widget receiver (required).

## How to add the widget

Long-press the phone home screen → Widgets （小工具） → find
「記住買」 → drag it out. Small (2x2) shows the current list's
unpurchased count; drag wider (4x2) to also see today's specials
count and watched/keyword matches. Tap the widget to open the app.

## What it shows / data honesty

- The app writes a small snapshot (SharedPreferences
  `widget_snapshot`) whenever the numbers change; the widget only
  reads that snapshot — no sign-in, no network, no invented numbers.
- Unpurchased count = current selected list (list name shown),
  written by ShoppingViewModel whenever list items change
  (add / purchased / delete / switch list), guest and signed-in.
- Today's specials count + 關注中/訂閱配對 counts are written when
  the specials page loads and after each background price-monitor
  run (shared OPW cache). Until first written, those lines are
  hidden rather than showing a fake zero.
- Widget text follows the app language setting （中/EN) from the
  snapshot; widget picker description is zh/en via resources.
- Background follows system light/dark; resizeMode
  horizontal|vertical, min 2x2, preview image + preview layout.

## Updates

- On list item changes (snapshot write + broadcast).
- After specials page load / price-monitor worker run.
- On app resume, and system periodic update every 30 minutes
  (updatePeriodMillis) re-rendering the last snapshot.

- No Firestore schema/rules change.
- versionCode 85 → 86, versionName 54.32 → 54.33.
- On-device widget test pending (add widget, resize, tap, counts).
