# CHANGES — v54.32 (2026-12-09)

Feature 3 of Wong's picks （做1、2、3、6): 會員卡錢包.
Entry is a new purple wallet icon in the EXISTING top icon row
（導覽列）, next to the v54.31 keyword-subscription bell, plus a
⋮ menu mirror item. No new navigation bar; existing icons and
order preserved.

## What it does

- Card list: colour blocks with card name + number; tap a card to
  show it full-screen, pencil to edit, trash to delete (confirm
  dialog, 關閉 rightmost).
- Add/edit: preset chips （易賞錢 blue / 屈臣氏 teal / 萬寧 red /
  百佳 / 惠康 / 759 / 優品360 / 真好城 / 大生 / 佳宝） fill name +
  colour; custom name, colour palette (10 colours), card number
  typed manually or scanned with the existing barcode scanner
  (new raw-scan mode: camera/gallery/manual, value + format
  returned, no product lookup). Format auto-detected
  (12–13 digits → EAN-13, otherwise Code 128; QR from scan),
  manually changeable (Code 128 / EAN-13 / QR chips).
- Show card: full-screen large barcode on white with quiet zones,
  card name header in card colour, number below, screen
  brightness forced to max while shown and restored on close.
- Barcode rendering is hand-written (project has no ZXing):
  Code 128 (Code B ASCII; digit strings compressed with Code C)
  and EAN-13 (12 digits get check digit appended, wrong check
  digit corrected). Unit-tested against known vectors.
- QR limitation (honest): QR generation needs a full QR encoder
  (Reed-Solomon + mask evaluation); an unverified hand-written
  one risks unscannable codes, so QR cards store the content and
  show the number large for the cashier to type in, with an
  explanatory note. No new dependency added.
- Privacy: cards stored only on the phone
  (filesDir/loyalty_cards/cards.json). Never written to
  Firestore, never synced, card numbers never logged.
- zh/en strings, dark-mode tokens (barcode itself always
  black-on-white for scanning), portrait/landscape.
- versionCode 84 → 85, versionName 54.31 → 54.32.
- No Firestore schema/rules change, no new dependency, no
  Manifest change.

## New / changed files

- New: `LoyaltyWalletDialog.kt`, `LoyaltyCardStore.kt`,
  `BarcodeEncoder.kt`, `BarcodeEncoderTest.kt`.
- Changed: `ShoppingHomeScreen` (top-row wallet icon + menu
  mirror + dialog), `BarcodeScannerDialog` (optional raw-scan
  callback), `LucideIcons` (Wallet), `Localization`,
  `app/build.gradle.kts`.
