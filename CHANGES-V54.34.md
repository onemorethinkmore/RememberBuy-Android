# CHANGES — v54.34 (2026-12-09)

會員卡錢包加 QR 碼生成（Wong 問易賞錢可否加生成二維碼儲分）。
之前 QR 卡只大字顯示卡號；而家生成真 QR 俾收銀掃。

## What changed

- QR generation via new dependency ZXing core
  (`com.google.zxing:core:3.5.3`, mavenCentral — already in
  settings.gradle.kts repositories). Byte mode, UTF-8,
  error-correction level M, no built-in margin (UI draws the
  4-module quiet zone). Code 128 / EAN-13 keep the existing
  hand-written encoders.
- QR-format cards now render a real QR in the add/edit preview
  and full-screen show view (white background, quiet zone,
  max brightness as before), with the stored number below.
- 易賞錢 / MoneyBack preset now defaults the format to QR,
  and a new yuu preset (brand purple #5B2D8E) also defaults
  to QR (other presets keep the current format, so a scanned
  barcode is not clobbered).
- Honest hints (zh/en): scan the QR in the MoneyBack app or
  enter the 11-digit member ID; if the app QR is dynamic it
  may expire — earning points also works by giving the cashier
  the member number/phone, while redeeming points needs the
  MoneyBack app QR. yuu gets the same treatment: scan the
  yuu app QR or enter member/mobile number; its QR may also
  refresh dynamically, number fallback for earning, redemption
  needs the yuu app. Generic QR cards get a shorter
  "if it doesn't scan, give them the number" hint.
- Save validation: QR content that is blank or too long for
  QR capacity is rejected instead of saving an unrenderable card.

## Notes / limits

- The QR is generated from the stored content exactly as
  entered/scanned. A static copy of a dynamic/rotating
  MoneyBack QR may stop working; the member number under the
  QR is the fallback for earning points.
- Cards remain local-only (filesDir/loyalty_cards/cards.json),
  never synced, never logged. No Firestore schema/rules change.
- iOS already draws QR (CoreImage); MoneyBack preset/hint
  parity there is a possible follow-up.
- versionCode 86 → 87, versionName 54.33 → 54.34.
- On-device test pending: add 易賞錢 / yuu cards (scan app QR / enter
  ID), show full-screen, cashier scan for points.
