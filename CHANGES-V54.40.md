# v54.40 — 格價頁套用即設店舖牌 + 頂部導覽列移到底部

## 1. 格價頁「套用」即設店舖牌（Wong 2026-12-10 要求）

- 之前問題：喺「惠康百佳格價」頁撳惠康／百佳嘅「套用並加入清單」，只係寫入價錢，冇寫 `storeName`，所以主頁商品卡唔會顯示店舖牌。
- 而家：`SupermarketPriceDialog` 嘅 `onApplyPrice` 由 `(價錢, 名稱)` 加多一個參數 `(價錢, 名稱, 店舖名)`。惠康嗰行傳 `"惠康"`，百佳嗰行傳 `"百佳"`（`ProductPriceComparisonCard` 嘅 `onSelectPrice` 同樣加多店舖名參數，直式／橫式兩個 call 位都改埋）。
- 主頁 `ShoppingHomeScreen` 收到之後：
  - 已有商品：`updateItem(target.copy(price = price, storeName = storeName))`；
  - 新加商品：`addItem(..., storeName = storeName)`。
  - 如果件商品之前已經有另一個店舖牌，新套用嗰間會取代佢（價錢嚟自嗰間店）。
- 價錢＋優惠顯示本身唔變。`storeName` 本身係已同步欄位（`ShoppingItem.toMap` 有寫入，`updateItem`／`addItem` 經 Firestore／本地儲存），所以個牌重開 App／同步後都留得住。
- 主頁商品卡本身已經識顯示：`storeName` 有值就出 `StoreTagBadge`，顏色跟返預設店舖牌——惠康紅 `#E31837`、百佳藍 `#005EB8`（`StoreTag.DEFAULTS`，已購就變灰）。
- 順帶：喺新增／編輯商品對話框入面開格價頁套用價錢，表單嘅店舖牌都會跟埋同一間店（`AddEditItemDialog`）。

## 2. 頂部導覽列移到底部（Wong 2026-12-10 要求）

- 成行頂部 icon 列（連埋 ⋮ 選單）由 `Scaffold` 嘅 `topBar` 改做 `bottomBar`，其餘原封不動：
  - 全部 icon、順序、顏色、badge（特價提示紅點、搜尋／開支統計狀態色）、撳掣行為同 `testTag` 完全一樣；
  - 橫式先有嘅 App 名＋logo 標題都跟住條 bar 落去底部；
  - 分隔線改放喺條 bar 頂上面（分隔內容同條 bar）。
- 唔會遮住內容：`Scaffold` 嘅 `innerPadding` 會自動包埋 bottom bar 高度，直式列表本身再有 96dp 底部 `contentPadding`；`新增` FAB 由 `Scaffold` 自動放喺 bottom bar 上面，唔會重疊。語音新增 bar／特價橫幅／其他內容位置不變。
- 底部安全區：bottom bar 加咗 `navigationBarsPadding()`（`Scaffold` 本身唔會幫 bottom bar 避開手勢操作列，呢個要 slot 內容自己處理；已用 Material 3 1.3.0 嘅 `ScaffoldLayout` bytecode 核實過）。`TopAppBar` 嘅 `windowInsets` 改為 `WindowInsets(0, 0, 0, 0)`，唔再留頂部狀態列空間。
- ⋮ 選單跟住條 bar：對話框由 `Alignment.TopEnd` 改為 `Alignment.BottomEnd`，喺 bottom bar 上面彈出（底部留位：直式 72dp／橫式 56dp，即係 bar 高＋少少空隙）。選單內容、順序、登入／登出不變。
- 中英文對照、暗黑模式、橫式雙欄排版不變。

## 其他

- 版本：versionCode 92 → 93，versionName 54.39 → 54.40。
