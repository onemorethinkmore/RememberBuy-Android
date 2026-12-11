# CHANGES — v54.53 (versionCode 106)

Android only. GitHub only — **no AI Studio upload, no iOS yet** (Wong's instruction for v54.50 still stands).
One small UI change Wong asked for (2026-12-12 07:22 HKT).

## 取消首頁「全部商店」chip

- 直向首頁篩選行：刪走「全部商店」粒 chip（未篩選嗰陣顯示嗰粒）同已選商店牌（揀咗商店嗰陣顯示嗰粒，撳佢清走篩選）。呢行而家係：種類 chip＋「更多」＋商店「更多」。
- 種類＋商店中間嗰條分隔線一齊刪走（佢只係分隔兩組，chip 取消之後唔再需要，行內用返劃一 8dp 間距，睇落乾淨）。
- 橫向版面左欄嘅商店列同樣只留「更多」掣（直向＋橫向共用同一個 `StoreFilterChips`，一次改晒）。
- 商店篩選功能完全保留：「更多」開商店選擇視窗，入面有「全部商店」（撳佢清走篩選，未篩選嗰陣有 ✓ 號）＋全部商店（揀咗嗰間有 ✓ 號）＋管理店舖入口。清走篩選同揀商店嘅做法不變，只係由首頁 chip 搬入選擇視窗。
- 其餘全部不變：種類 chip、兩個「更多」掣、粉紅色頂頭、粉紅色底部導覽列、v54.52 各項修正。
- 程式碼整理：`StoreFilterChips`／`StoreFilterRow` 刪走唔再用嘅參數（storeTags、selectedStoreFilter、onSelectStore、onManageStores）；`StoreTagBadge` 喺 `ShoppingHomeScreen.kt` 唔再用，import 已刪（`Strings.allStoresLabel` 繼續用喺商店選擇視窗，保留）。
