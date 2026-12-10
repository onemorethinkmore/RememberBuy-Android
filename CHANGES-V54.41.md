# v54.41 — 格價頁語音改做搜尋 + 首頁橫幅置頂 + 今日特價牌色 + 開支統計獨立全屏 + 地圖加三間藥房

## 1. 格價頁語音 = 搜尋，唔係加入清單（Wong 2026-12-10 要求）

- 之前問題：喺「惠康百佳格價」頁撳語音咪，辨識結果經主頁 `rememberVoiceSpeechController` 嘅 `onResult` 一律解析並加入購物清單——喺格價頁講「鮮奶」，會無啦啦加件「鮮奶」入清單。
- 而家：`ShoppingHomeScreen` 嘅 `onResult` 開頭先檢查 `priceCheckItemName != null`（即係格價頁開緊）：有結果就寫入新 state `priceVoiceQuery`，即刻 return，絕對唔行加入清單嗰段路。主頁語音新增流程（清單未建立提示、解析加入、成功 Toast）原封不動。
- `SupermarketPriceDialog` 加咗兩個參數：`voiceSearchQuery: String?` 同 `onVoiceSearchConsumed: () -> Unit`。`LaunchedEffect(voiceSearchQuery)` 收到非空字串就填入 `searchInput` 並即刻 `doSearch(q)`（用返現有嘅格價搜尋，連 fallback 建議詞邏輯不變），然後通知主頁清走，唔會重複搜尋。
- 格價頁嘅語音 pill、語言選擇（粵語／國語／英語）、聆聽中 UI 全部不變；同一句講兩次都會再搜（每次用完主頁會 reset 做 null）。

## 2. 首頁橫幅置頂（Wong 2026-12-10 要求）

- 「價格追蹤」`PriceMonitorBanner` 同「到期提醒」`ExpiryReminderBanner` 移到首頁最頂，直式同橫式都一樣：價格追蹤第一、到期提醒第二。
- 直式：兩個橫幅由語音新增 bar 下面移上佢上面；語音新增 bar＋「今日特價」掣排第三，之後先係篩選同商品卡。
- 橫式：兩個橫幅由右欄 `LazyColumn` 嘅分類 chips 後面，移上 `land_category_chips` 之前（即係右欄捲動區最頂，置頂嘅狀態 pills 下面）。
- 存貨低水位橫幅位置不變（直式喺語音新增 bar 下面、篩選上面；橫式喺分類 chips 下面）。其他內容次序不變。

## 3. 今日特價連鎖 pill 永遠全色（Wong 2026-12-10 要求）

- 之前問題：`TodaySpecialsDialog` 嘅 `ChainFilterPill` 將未選中嘅連鎖 pill 減淡到 alpha 0.55，所以 Wong 見到淺藍／淺粉紅。
- 而家：百佳 pill 永遠深藍 `#005EB8`、惠康 pill 永遠深紅 `#E31837`，選中定未選中填充色都一樣。「全部」pill 完全不變。
- 選中／未選中改用邊框區分：選中係 2dp 白色粗邊，未選中係 1dp 同色邊。文字繼續白色粗體。

## 4. 每月開支統計係真正獨立全屏頁（Wong 2026-12-10 要求）

- 之前問題：`ExpenseStatsPage` 雖然本身係全屏內容，但佢喺 `SupermarketAisleBackdrop` 入面、緊貼 `Scaffold` 後面；v54.40 將導覽列移到底部之後，開住開支統計嗰陣底部導覽列（同 `新增` FAB 嘅區域）仍然會出現。
- 而家：
  - `ExpenseStatsPage` 由 `Backdrop` 入面搬出嚟，放喺包住成個主頁嘅最頂層 `Box(Modifier.fillMaxSize())` 入面，喺 `Scaffold` 之上，冚住晒成個畫面包括底部導覽列同 FAB 嘅位置；
  - `Scaffold` 嘅 `bottomBar` 加咗 `if (!showExpenseStats)` 條件，開住開支統計嗰陣根本唔畫條 bar（FAB 本身 v54.40 已有同樣條件）。
- 開支統計頁本身不變：自己嘅頂欄（返回＋標題＋關閉）、`BackHandler` 返回、內容同掃收據入口全部原封不動。

## 5. 格價藥房：冇加任何連鎖（Wong 2026-12-10 問過；研究結論係加唔到）

以下係研究結果——格價比較維持只有惠康／百佳兩間，冇加任何藥房，亦冇虛構價錢、冇爬蟲：

- **消委會 OPW（Consumer Council pricewatch JSON）**：只覆蓋超級市場，冇藥房價錢數據。
- **萬寧 Mannings**：官網係 Adobe Commerce（GraphQL），即使帶瀏覽器 User-Agent 都被 Varnish 回 403，攞唔到價錢。
- **屈臣氏 Watsons**：官網有機械人防護，回 403；亦冇公開 API，只有收費嘅第三方爬蟲服務。
- **龍豐 Lung Fung**：`eshop.lungfung.hk` 冇公開搜尋 API；而且佢賣嘅係自家品牌／平行進口貨，同 OPW 嘅商品對唔上，價錢唔可以直接比較。
- **技術限制**：`ProductPriceResult` 寫死咗兩間連鎖，加一間要重構，唔係加個來源就得。
- 所以呢版格價 UI 完全冇改（刻意唔加任何藥房提示／佔位），只係喺呢份 CHANGES 記錄原因。

## 6. 地圖加三間藥房：萬寧、屈臣氏、龍豐（Wong 2026-12-10 要求）

- 地圖連鎖由 7 間變 10 間：`SupermarketChain` 加咗 `MANNINGS`、`WATSONS`、`LUNGFUNG`，`chainTitleOf` 係萬寧／Mannings、屈臣氏／Watsons、龍豐／Lung Fung。
- 品牌色：萬寧橙 `#FF8300`（官網 `theme-color` 確認）、屈臣氏青 `#00A0B0`、龍豐深紅 `#C8102E`（同惠康 `#E31837` 分得開）。地圖 pin 字母：萬寧 `M`／`萬`、屈臣氏 `屈`（英文 `W` 已經係惠康，所以用 `屈` 字避免混淆）、龍豐 `L`／`龍`。
- 即時查詢：`OVERPASS_PHARMACY_QUERY`，同 `OVERPASS_759_KAIBO_QUERY` 一樣模式（`shop` 任意類型，`name`／`brand` 配對 萬寧|Mannings／屈臣氏|Watsons／龍豐|Lung Fung，全港 bbox），同另外兩個 Overpass 查詢平行跑，用返現有嘅 mirror 列表（`overpass-api.de` 喺呢部 VM 嘅 IP 被 ban，但喺電話上面用到）。`classifyChain()` 加咗三間藥房嘅配對（萬寧／屈臣氏／龍豐名夠明確，喺通用規則之前檢查）。
- 內置快照：`app/src/main/assets/osm_fallback_pharmacy.json` 已經有（185 間，2026-12-10，OSM／ODbL，經 Overpass maps.mail.ru mirror；格式同 `osm_fallback_759_kaibo.json` 一樣）：萬寧 102、屈臣氏 66、龍豐 17。龍豐已過濾到淨係真舖（停車場、住宅大廈、餐廳已剔走）。**注意：OSM 覆蓋唔完整**——實際分店數目多過呢個快照（尤其萬寧／屈臣氏全港有幾百間），快照只係喺即時查詢攞唔到／攞得太少嗰陣頂住先，唔係完整分店名單。
- 補底邏輯同 759／佳宝一樣：`parseBundledFallbackJson` 同 `mergeBundledFallback` 擴展到三間藥房，即時數量低過門檻就用快照頂上（萬寧 20、屈臣氏 10、龍豐 5），`deduplicateStores` 處理即時同快照重疊。`loadBundledFallback()` 而家一次過讀兩個快照檔（759／佳宝＋藥房），共用同一個 parser。
- 地圖對話框：`MAP_CHAINS` 加咗三間，所以連鎖篩選、件數、`LegendDot` 圖例同 markers 自動包括佢哋；marker 撳落去一樣顯示名／地址／距離。`isCompleteStoreSet`／`missingChains` 由 7 間改為 10 間（要 10 間齊先算完整，唔完整嘅 live set 唔會寫入 7 日檔案快取）。
- 冇掂嘅嘢：格價比較（上面第 5 項，維持惠康／百佳兩間）；「附近邊間最平」推薦維持百佳／惠康（`buildNearbyOptions` 只用兩間連鎖嘅價錢，`findNearestByChain` 嘅 `nearestParknshop`／`nearestWellcome` 唔變）。

## 其他

- 版本：versionCode 93 → 94，versionName 54.40 → 54.41。
- 測試：`SupermarketStoreRepositoryTest` 嘅 `isCompleteStoreSet_requiresAllSevenChains` 改名做 `requiresAllTenChains`（9 間唔完整、10 間先完整）；新增 `parseBundledFallbackJson_parsesPharmacies`（萬寧／屈臣氏／龍豐解析＋未知連鎖照舊跳過）同兩個 `mergeBundledFallback` 藥房測試（即時太少會頂上、即時夠數 25 間萬寧唔會加）。
