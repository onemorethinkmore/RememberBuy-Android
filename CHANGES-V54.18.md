# CHANGES — v54.18 (2026-12-07)

Merge of two different v54.17 versions: the map nearby-branches list from
my v54.17 (commit 2769bc5, already LIVE in AI Studio) + the repo hygiene
and security fixes from Wong's hygiene v54.17 (made in AI Studio ~21:35
HKT, only existed in his ZIP after my v54.17 upload overwrote the project
at ~21:39 HKT). Wong approved the merge ~21:54 HKT.

## What it does
- Keeps the v54.17 map nearby-branches list unchanged
  (`SupermarketMapDialog.kt`: `nearbyBranches` + `NearbyBranchRow`, capped
  at 80 rows, sorted by distance, tap selects + centres map).
- `.gitignore`: now also ignores `debug.keystore.base64`, `*.keystore`,
  `*.jks`, `.aistudio/`, `public/assets/aistudio/` and
  `firebase-applet-config.json` (signing material and local artefacts
  must never be committed).
- Removed `firebase-applet-config.json`: stale AI Studio config for the
  discontinued `voltaic-inn-189016` project, unused by the app. It was
  also present in the public GitHub repo; this version deletes it there
  too (current main only — Git history still holds the old copy; no
  history rewrite attempted. The keystore files were never in the repo:
  `debug.keystore` / `debug.keystore.base64` both return 404).
- `backup_rules.xml` / `data_extraction_rules.xml`: replaced the empty
  templates; App Check debug secrets (`app_check_init_prefs` and
  `com.google.firebase.appcheck.debug.store.<persistenceKey>`) are now
  excluded from Auto Backup and device transfer. Other app data is still
  backed up. The persistenceKey was verified against the real SDK
  (firebase-common 22.2.0 `FirebaseApp.getPersistenceKey()`:
  base64url-no-padding of the app name + "+" + base64url-no-padding of
  the full application ID `1:768203542031:android:765b1d61fd16bf98eddd7a`
  from `google-services.json`).

## Files changed
- `.gitignore` — added the hygiene ignores above.
- `firebase-applet-config.json` — deleted.
- `app/src/main/res/xml/backup_rules.xml` — App Check debug-secret
  exclusions.
- `app/src/main/res/xml/data_extraction_rules.xml` — same exclusions for
  cloud backup + device transfer.
- `app/build.gradle.kts`: versionCode 70 → 71, versionName "54.17" → "54.18".

## Not changed on purpose
- `SupermarketMapDialog.kt` — untouched; the v54.17 nearby-list code is
  carried over exactly as pushed in commit 2769bc5.
- `CHANGES-V54.17.md` — untouched (kept as the record of the map version).
- signingConfigs (AI Studio requires them untouched),
  `isMinifyEnabled=false` (turning on R8 without a device test can break
  Moshi/Firebase).

## Static checks (this machine has no Android SDK build; AI Studio / CI build is the compile check)
- Full content diff between the two v54.17 versions enumerated exactly
  6 differences (`.gitignore`, `CHANGES-V54.17.md`,
  `SupermarketMapDialog.kt`, `backup_rules.xml`,
  `data_extraction_rules.xml`, `firebase-applet-config.json` only-in-mine);
  `.aistudio/` and `public/` were byte-identical. All hygiene items were
  merged; the map code and `CHANGES-V54.17.md` were kept from my v54.17.
- Changed files read back in full; brace/paren balance checked on the
  edited `build.gradle.kts`; no new Kotlin symbols were introduced, so
  no unresolved-reference risk.
- No Firestore schema or rules change; `debug.keystore`, `.aistudio/`,
  `public/` untouched.

## Note for the AI Studio upload
- AI Studio conflict resolution MERGES rather than overwriting, so
  uploading the v54.18 ZIP will NOT remove `firebase-applet-config.json`
  from the AI Studio project — it needs a separate browser deletion there
  after upload.
