# CHANGES — v54.19 (2026-12-08)

New feature Wong picked from the 6 suggestions (2026-12-08 ~00:36 HKT):
「收據掃描入單」. Demo v3 approved ~00:59 HKT (same RememberBuy home
layout; result bottom sheet with 儲存到手機 / 雲端備份 / 輸出 PDF /
分享 + 取消 / 全部加入清單）. Implemented exactly as demoed.

## What it does
- Home top icon row: new 「掃描收據」 icon at the START of the row
  (pink receipt icon), also in the ⋮ menu (plus a 「收據記錄」 entry).
- Tap opens a source picker: 影收據相 (camera, reuses the existing
  TakePicture + FileProvider flow) or 由相簿揀收據相 (photo picker).
- Recognition reuses the existing Gemini pipeline (Firebase AI Logic +
  App Check, gemini-3.5-flash-lite primary + gemini-3.8-flash fallback,
  same timeouts as product search). No new dependency — no ML Kit.
  New `ReceiptRecognizer` asks Gemini for store, date, every line
  (name, quantity, unit price, line total, raw text) and the total as
  structured JSON. Prices travel as strings and are parsed with
  `toDoubleOrNull` (avoids Schema number-type differences).
- Lines that cannot be parsed are NOT dropped: they appear as editable
  rows marked 「待覆核」 (name = raw receipt text, price empty for the
  user to fill in). Nothing is invented — a missing price stays empty.
- Result bottom sheet (`ReceiptScanResultDialog`, same sheet style as
  `CheapestNearbyBottomSheet`): title 掃描結果 — {store}; each row has a
  checkbox + editable name / quantity / price + delete; total counts
  checked rows only; note 價錢已記錄為實付價錢； bottom buttons
  取消 / 全部加入清單.
- 全部加入清單： checked items are added to the current list with the
  receipt price recorded as the paid price and `storeName` set to the
  receipt store. Duplicate handling: an unpurchased item with the same
  name already on the list is NOT duplicated — its price is updated
  instead (merge); same-name lines inside one receipt are merged first
  (quantities summed). If there is no list yet, the usual error toast
  appears and nothing is added.
- 儲存到手機： receipt record (JSON) is saved locally and the receipt
  photo is saved to Downloads (MediaStore on Android 10+; SAF file
  picker on older versions).
- 雲端備份： receipt JSON + photo are uploaded to Google Drive as new
  files (`Receipt_<store>_<timestamp>.json/.jpg`) via the existing
  `GoogleDriveService` multipart upload (new generic `uploadFile`
  method; the main backup file is untouched). Needs Google sign-in,
  same as manual Drive backup. If Drive upload fails, the receipt
  stays saved on the phone and the toast says so.
- 輸出 PDF： `ReceiptPdfExporter` (Android `PdfDocument`, no new
  dependency) builds a PDF — page 1: store, date, items table, total;
  page 2: the receipt photo — saved via the system file picker (SAF).
- 分享： the same PDF is generated into cache and shared through the
  Android share sheet via FileProvider (new `receipt_share` cache-path
  + `receipts` files-path in `file_paths.xml`).
- 收據記錄 (⋮ menu): lists locally saved receipts (store, date, item
  count, total). Tap reopens the result sheet (can re-export / share /
  re-add). Delete removes the record AND the photo (with a confirm
  dialog). Dismissing the result sheet without saving deletes the
  temporary photo, so cancelled scans leave no orphan files.
- Receipt records are local-first (`filesDir/receipts/`, one JSON + one
  JPG per receipt). This version adds NO Firestore collection and
  needs NO rules / schema change.

## Files changed
- `app/src/main/java/com/example/data/model/ReceiptModels.kt` — new:
  `ReceiptLineItem`, `ScannedReceipt` (Moshi).
- `app/src/main/java/com/example/data/repository/ReceiptRecognizer.kt` — new:
  Gemini receipt recognition (same models/timeouts/App Check pre-check
  as `ProductVisionRecognizer`).
- `app/src/main/java/com/example/data/repository/ReceiptStore.kt` — new:
  local receipts storage (save/load/list/delete, image copy).
- `app/src/main/java/com/example/util/ReceiptPdfExporter.kt` — new:
  PdfDocument export (summary page + photo page).
- `app/src/main/java/com/example/ui/dialogs/ReceiptScanResultDialog.kt` — new:
  result bottom sheet with editable rows + 4 action buttons.
- `app/src/main/java/com/example/ui/dialogs/ReceiptHistoryDialog.kt` — new:
  saved-receipts list + delete confirm.
- `app/src/main/java/com/example/ui/theme/LucideIcons.kt` — added
  `Receipt` + `FileText` icons (same stroke DSL as the other icons).
- `app/src/main/java/com/example/util/Localization.kt` — receipt
  strings (ZH + EN).
- `app/src/main/java/com/example/backup/GoogleDriveService.kt` — added
  generic `uploadFile(accessToken, fileName, bytes, mimeType,
  description)`; `uploadBackup`/`downloadBackup` untouched.
- `app/src/main/java/com/example/ui/viewmodel/ShoppingViewModel.kt` —
  `ReceiptScanUiState`, `analyzeReceiptUri`, `warmUpReceiptScan`,
  `addReceiptItemsToCurrentList` (merge), `saveReceiptRecord`,
  `refreshReceiptHistory`, `deleteReceiptRecord`,
  `discardUnsavedReceipt`, `saveReceiptImageToDownloads`,
  `receiptImageBytes`, `uploadReceiptToDrive`.
- `app/src/main/java/com/example/ui/screens/ShoppingHomeScreen.kt` —
  receipt icon at the start of the top icon row, ⋮ menu entries
  (掃描收據 / 收據記錄）, receipt camera/picker/PDF/image-save
  launchers, receipt source picker dialog, progress dialog shared
  with receipt scanning, result + history dialog rendering.
- `app/src/main/res/xml/file_paths.xml` — added `receipt_share`
  cache-path and `receipts` files-path for FileProvider sharing.
- `app/build.gradle.kts`: versionCode 71 → 72, versionName "54.18" → "54.19".

## Not changed on purpose
- `ProductVisionRecognizer.kt` — untouched; receipt recognition is a
  separate class reusing the same Firebase AI pattern.
- `ShoppingRepository.kt` / Firestore rules / schema — untouched; no
  new collection. `addItem`/`addItemToLists` behaviour unchanged;
  the receipt merge lives in `addReceiptItemsToCurrentList`.
- `GoogleDriveService.uploadBackup` / `downloadBackup` and the main
  backup JSON (`ShoppingList_Backup.json`) — untouched; receipts upload
  as separate Drive files.
- signingConfigs, `isMinifyEnabled=false` — untouched.
- `CHANGES-V54.18.md` — untouched.

## Static checks (this machine has no Android SDK build; AI Studio / CI build is the compile check)
- Changed files read back in full; brace/paren/bracket balance checked.
- Every new symbol verified at its call sites: `ReceiptRecognizer`,
  `ReceiptStore`, `ReceiptPdfExporter`, `ReceiptScanResultDialog`,
  `ReceiptHistoryDialog`, `LucideIcons.Receipt` / `FileText`,
  `Strings.receipt*` (all 30 defined, ZH + EN), `ReceiptScanUiState`,
  `GoogleDriveService.uploadFile`.
- No new Gradle dependency; `PdfDocument` / `MediaStore` /
  `FileProvider` are framework APIs already available to the app.
- No Firestore schema or rules change; `debug.keystore`, `.aistudio/`,
  `public/` untouched.

## On-device tests (Wong)
- Real Wellcome / ParknShop receipt photo: items, quantities, prices
  and total recognised; store name in the sheet title.
- Unrecognised line: appears as 「待覆核」 row, price editable, not
  dropped; delete a row before adding.
- 全部加入清單： items land on the current list with paid prices;
  adding the same receipt twice updates prices instead of duplicating.
- 儲存到手機： record appears in 收據記錄； photo in Downloads.
- 雲端備份： JSON + JPG appear in Google Drive (needs Google sign-in).
- 輸出 PDF： PDF has the items table + total + receipt photo.
- 分享： share sheet opens with the PDF attached.
- About shows v54.19.
