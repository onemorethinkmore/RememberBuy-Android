# CHANGES — v54.55 (versionCode 108)

Android only. GitHub only — **no AI Studio upload, no iOS yet** (Wong's instruction for v54.50 still stands).
Five small UI changes Wong asked for (2026-12-12 08:38–08:39 HKT).

## 1. 頂頭鮮粉紅底上到頂（連狀態列）

- 四頁共用頂頭（`HomePagerHeader`）嘅鮮粉紅底（`VividPinkBar`，淺色 #FF3A44／暗黑 #D92B36）而家填到屏幕最頂邊，連狀態列嗰截都係鮮粉紅，唔再好似之前咁狀態列位置見到貨品架底圖。
- 做法：Scaffold 內容唔再用 `innerPadding` 嘅頂部 inset（左右／底部照用，內容唔會俾底部導覽列遮住）；頂頭改為先畫鮮粉紅底、之後先 `statusBarsPadding()`，標題／指示點／「n/4」留喺狀態列下面，唔會同狀態列 icon 重疊。
- 狀態列 icon 轉白色：`enableEdgeToEdge` 改用 dark style（透明底＋淺色 icon），主題入面 `isAppearanceLightStatusBars` 固定 false（唔再跟淺色／暗黑模式），舊版 Android 嘅 `statusBarColor` 亦 set 做鮮粉紅。白色 icon 喺鮮粉紅底上面睇得清，淺色／暗黑模式都一樣。

## 2. 貨品架底圖移落少少

- 主頁背景嗰張超市貨品架相（`SupermarketAisleBackdrop`）整體移落 40dp，唔再貼住鮮粉紅頂頭下面即刻開始，頂頭同貨架相之間留返少少呼吸位；相片本身嘅漸變淡出、高度（屏幕高 46%）同其餘頁面排版不變。
- 做法：`SupermarketAisleBackdrop` 新增 `imageTopOffset` 參數（預設 0），主頁傳入 40dp；登入頁（本身冇用緊）維持貼頂不變。

## 3. 底部導覽列貼住最底

- 底部鮮粉紅導覽列而家貼住屏幕最底邊，鮮粉紅填埋手勢／導覽列嗰截，唔再好似之前咁條 bar 下面留一截非粉紅空位。
- 根因：之前 Column 係先 `navigationBarsPadding()` 後畫底色，padding 嗰截（手勢區）喺底色外面，所以唔係粉紅；而且 `NavigationBar` 自己又再計一次導覽列 inset，空位重複咗。修正：先畫鮮粉紅底、之後先 `navigationBarsPadding()`，`NavigationBar` 嘅 `windowInsets` 歸零避免重複計；icon／字／中間「＋」掣留喺手勢區上面，唔會俾手勢條遮住。
- 導覽列 icon（手勢條）轉白色：主題入面 `isAppearanceLightNavigationBars` 固定 false，舊版 Android 嘅 `navigationBarColor` set 做鮮粉紅，同條 bar 同色。

## 4. 中間「＋」掣底色轉綠色

- 底部導覽列中間嗰粒圓底「＋」新增掣，底色由紅色（`VividRedCTA` #EF2B2B）轉做綠色（`EmeraldSolid` #18B26B）；白色「＋」、3dp 白邊、56dp 大細同撳掣行為（冇清單提示＋開新增清單，有清單開新增商品）全部不變，喺鮮粉紅導覽列上面一樣突出。

## 5. 掃描收據結果對話框底部按鈕見唔到——修好

- Wong 截圖（「掃描結果 — fusion」）：最底「全部加入清單」同「關閉」兩粒掣俾人切咗一半，貼住屏幕最底，手勢條壓住啲掣，撳唔到。即係 v54.48 修過嗰個問題喺佢部機仲未解決。
- 根因：v54.48 將兩粒掣搬去固定底部列，本身冇錯；問題係成個對話框係用 `Dialog`（`decorFitsSystemWindows = false`）自製 bottom sheet——入面 `Box` 貼底對齊，喺 Wong 部機（ColorOS）對話框視窗嘅底邊去咗屏幕底邊下面，而 dialog 入面嘅 `navigationBarsPadding()` 又預留唔到足夠安全距離（v54.48 已經發現外層 Box 嗰個唔生效，改放喺掣行自己身上，但一樣唔夠），結果固定底部列成行俾人推出屏幕一半。其他對話框（`StandardNavDialog`）因為置中＋最高 90% 屏幕高＋四邊留邊距，先至冇事。
- 修正：改用系統嘅 `ModalBottomSheet`（`skipPartiallyExpanded = true`），由系統正確將 sheet 錨定喺導覽列／手勢區上面，安全距離一齊處理，底部兩粒掣完整顯示喺手勢條上面，撳得到。高度上限 640dp 不變，收據行照舊喺中間自己捲，合計／四個動作掣／提示不變；拖曳把手改用系統嗰個（刪走自製嗰條），向下滑可以關閉，同一般 bottom sheet 一樣；sheet 底色由寫死白色改做 `DarkCardSurface`，暗黑模式唔會白底淺字。
