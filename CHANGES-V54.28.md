# CHANGES — v54.28 (2026-12-09)

Home voice/quick-add bar: 「加入」 button background changed from pill
to a circle, same size as the barcode-scan button circle (Wong
2026-12-09 06:51 HKT: 「同掃碼個圓底一樣大小」).

- `InlineQuickAddBar` (GroceryUiComponents.kt): 48dp touch target,
  38dp CircleShape background — identical structure to the mic and
  barcode buttons in the same bar.
- Colour logic unchanged: CoralCTA when input is blank,
  CatProduceColors.accent (green) when text is present; white bold
  「加入」/「Add」 centred at 13sp to fit the 38dp circle.
- Behaviour unchanged: tap submits only when text is not blank,
  hidden while voice listening, testTag `inline_quick_add_submit`
  preserved. Applies to portrait and landscape (shared component).
- Nothing else changed. No Firestore/dependency/Manifest change.
- versionCode 80 → 81, versionName 54.27 → 54.28.
