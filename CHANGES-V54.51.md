# CHANGES — v54.51 (versionCode 104)

Android only. GitHub only — **no AI Studio upload, no iOS yet** (Wong's instruction for v54.50 still stands).
9 UI changes on top of the v54.50 four-page redesign (Wong, 2026-12-11 22:36 HKT).

## 1. 共用頂頭標題加大加粗
- `HomePages.kt` `HomePagerHeader`：標題 20sp → **24sp**（已是 Bold），四頁共用頂頭一齊大咗。

## 2. 「+新增」掣搬入底部導覽列中間
- 底部導覽列變成 清單 / 價格 / **[+]** / 工具 / 我的：中間係 56dp 紅色圓底（`VividRedCTA`）＋白色「+」28dp，比其他導覽 icon 大，夠搶眼（`nav_add_item`）。
- 撳佢 = 以前第 1 頁右下角 FAB 嘅動作：冇清單就提示＋開新增清單；有清單就開新增商品。
- 舊嘅右下角 FAB（`fab_add_item`）已刪除。

## 3. 首頁語音欄加拍照 icon
- 語音欄（`InlineQuickAddBar`）喺條碼掣隔籬加咗相機掣（38dp 圓底、`StampRose` 色、白色相機 icon，`inline_camera_search_btn`），撳佢開拍照／圖片上傳搜尋，同現有拍照搜尋入口同一流程（`openImageSearchChooser()`）。
- 橫向＋直向兩邊都有；語音聆聽緊嗰陣唔顯示（同條碼掣一樣）。

## 4. 商品種類／商店篩選列改成「目前選擇 ＋ 更多」
- 種類列同商店列而家只顯示目前選擇 ＋ 一個「更多」掣：
  - **種類列**：顯示目前揀咗嘅種類（預設「全部種類」）＋「更多」；撳「更多」開新視窗列出全部商品種類，揀一個即篩選首頁去嗰個種類（同以前撳種類 chip 一樣嘅篩選行為）。視窗入面有「新增自訂分類」入口（以前「+」chip 嘅功能搬咗入嚟）。
  - **商店列**：顯示「全部商店」（未篩選嗰陣係選中狀態）＋已選商店（有篩選嗰陣顯示，撳佢清走篩選）＋「更多」；撳「更多」開新視窗列出全部商店，揀一個即篩選首頁去嗰間店（同以前撳商店 chip 一樣）。視窗入面有「管理店舖」入口（建立／編輯／刪除店舖搬咗入嚟）。
- **注意（同 Wong 講嘅字面有少少出入）**：種類 chip 顯示嘅唔係永遠寫死「全部種類」，而係顯示目前揀咗嘅種類名（預設「全部種類」；揀咗第二個種類就顯示嗰個種類名，撳佢就返去「全部」）。咁樣先睇到而家篩選緊咩；選擇視窗入面揀咗嘅種類有 ✓ 號。商店列同理（顯示「全部商店」或已選商店名）。
- 舊嘅種類 chips 列、商店 chips 列、建立／編輯／刪除店舖掣已由首頁移除。

## 5. 首頁清單區：只顯示清單，移除四個管理掣
- 橫向左欄＋直向清單列都只留返清單 pills（名＋顏色點＋多人協力 icon）；「新建清單」「編輯清單」「刪除清單」「多人協力」四個掣已由首頁移除，功能搬去第 6 項嘅「我的」頁，冇嘢唔見咗。
- 撳清單 pill 照舊切換清單。

## 6. 「我的」頁：管理／新增清單
- 「我的」頁「管理／新增自訂分類」下面加咗「管理／新增清單」（`管理／新增清單`，ShoppingBag icon，`my_row_manage_lists`）。
- 開新視窗 `ManageListsDialog`：列出全部清單（顏色點＋名＋多人協力 icon），撳清單名即開嗰個清單；每行有改名（鉛筆）、刪除（垃圾桶，紅色）、多人協力（Users，藍色）掣；底部「新增清單」掣＋「取消」。
- 改名／刪除／多人協力用返現有對話框（對話框本身操作嘅係 `currentList`，所以開之前會先切換去嗰個清單）。

## 7. 「今日特價」掣去盡闊度
- 第 2 頁「優惠與價格」入面嘅「今日特價」入口掣而家 `fillMaxWidth()`（56dp 高不變），橫向拉闊到成行。橫向版面嘅今日特價掣喺 Row 入面，保持原有闊度不變。
- `TodaySpecialsEntryButton` 加咗 `modifier` 參數。

## 8. 「關鍵字特價訂閱」icon 加圓底
- 關鍵字訂閱對話框頂頭嘅 Bell icon 而家有 34dp 圓底（`KeywordSubsBlue` 底＋白色 Bell 17dp），同隔籬其他有圓底嘅標題 icon 睇齊。第 2 頁嘅入口本身已經有圓底，今次改嘅係對話框頂頭嗰個（之前係裸 icon）。

## 9. 優惠券同會員卡分拆成兩個獨立視窗
- 錢包而家只係會員卡：`LoyaltyWalletDialog` 入面嘅「會員卡／優惠券」分頁列、優惠券 state 同邏輯已全部移除（`WalletTab` 刪除），淨返會員卡內容。
- 優惠券獨立新視窗 `CouponWalletDialog`：原有優惠券內容原封不動搬過去（新增／編輯／刪除優惠券、到期日、已使用剔號、到期提醒排程、刪除確認），由以下入口開：
  - 第 2 頁「優惠與價格」嘅優惠券入口（之前開錢包優惠券分頁）
  - 優惠券到期提醒通知（之前開錢包優惠券分頁）
  - ⋮ 選單嘅「優惠券到期提醒」（之前開錢包優惠券分頁）
- 動態二維碼 toggle、會員卡其他功能完全不受影響。

## 技術
- 新增：`ui/dialogs/FilterPickerDialogs.kt`（`CategoryPickerDialog`、`StorePickerDialog`，`StandardNavDialog`，行有 icon 圓底＋✓ 號，底部「取消」）、`ui/dialogs/ManageListsDialog.kt`、`ui/dialogs/CouponWalletDialog.kt`。
- 新增字串（`Localization.kt`，中／英）：`filterMore`（更多）、`categoryPickerTitle`（選擇商品種類）、`storePickerTitle`（選擇商店）、`allCategoriesLabel`（全部種類）、`allStoresLabel`（全部商店）、`manageListsTitle`（管理／新增清單）、`manageListsHint`。
- `StoreFilterRow` 加咗 `onShowStorePicker` 參數；`WalletTab` 已刪除；`LoyaltyWalletDialog` 嘅 `initialTab` 參數已刪除。
- 全部篩選／管理行為同以前一樣，只係換咗個揀嘅介面；冇改 Firestore schema／rules；優惠券／會員卡繼續只存本地。

## 未做／注意
- iOS 未做（等 Wong 指示；對應 iOS v94，見 `IOS-PARITY-QUEUE.md`）。
- 冇上 AI Studio（GitHub only）。
- UI 驗證要靠 Wong 喺手機實測：四頁頂頭、底部中間紅色「+」、語音欄相機掣、種類／商店「更多」視窗、清單區（淨係 pills）、「我的」頁管理清單、今日特價闊度、關鍵字訂閱圓底 icon、優惠券獨立視窗（由第 2 頁／通知／⋮ 選單入）。
