# v54.48（2026-12-11，Wong 17:16 截圖回饋＋收據結果頁問題）

## 1. 今日特價「買…」優惠牌截斷（修好）
- **根因**：特價行下行（超市牌＋價錢＋優惠牌＋綠色＋掣）入面，優惠牌 `Box(weight(1f, fill = false))` 後面仲有一個 `Spacer(weight(1f))`——兩個 weight 1f 平分剩餘闊度，優惠牌得返一半闊；`maxLines = 1` + Ellipsis 就將「買2件$14.00」呢類優惠截到得「買…」。
- **修正**（`TodaySpecialsDialog.kt`）：刪走後面嗰個 `Spacer(weight(1f))`，優惠牌獨佔成行剩餘闊度；`maxLines` 由 1 改為 2，長優惠可以換行顯示完整文字。商品名繼續全闊置頂（v54.36 設計不變），＋掣位置不變。
- **驗證**：本地 build 通過；長優惠字串（例如「買2件$14.00」）有完整闊度＋兩行空間，不會再截到得一個字。上機請對照之前同一頁出前一丁兩行確認。

## 2. 三頁頂部樣式跟「掃描收據」頁（每月開支／關鍵字特價／會員卡）
參考來源：收據掃描來源選擇器（`ShoppingHomeScreen.kt` 收據掃描頁）——頂欄冇粉紅底、冇返回箭嘴；右邊 X 係 `IconButton(48dp)` 入面一個 `Box(34dp, CircleShape, CloseCancelButtonBg)` + 白色 X 18dp；底部有分隔線＋最右一粒圓角 50 深灰底白字掣。
- **每月開支**（`ExpenseStatsScreen.kt`）：刪走頂欄粉紅底（`LightPinkTopBar`）同返回箭嘴（`ArrowLeft`）；右邊 X 改做上述圓灰底；內容下面新增底部「取消」掣（同款圓角 50、深灰底白字、最右）。浮動細視窗尺寸／dim／內容／入口不變。
- **關鍵字特價**（`KeywordSubscriptionsDialog.kt`）：呢頁本身已經冇粉紅底、冇返回箭嘴，唔使刪；右邊 X 改做圓灰底；底部原有「關閉」掣改做「取消」（位置／樣式不變）。
- **會員卡**（`LoyaltyWalletDialog.kt`）：同樣本身冇粉紅底、冇返回箭嘴，唔使刪；右邊 X 改做圓灰底；會員卡／優惠券兩個分頁底部原有「關閉」掣都改做「取消」。卡片展示／編輯內頁嘅返回／關閉掣唔喺今次範圍，冇改。
- 新增 `Strings.cancel`（「取消」／"Cancel"，`Localization.kt`），三頁共用。

## 3. 收據掃描結果頁底部掣俾畫面底邊截斷（修好）
- **根因**：結果頁係 bottom sheet，成頁內容（包括最底「全部加入清單／關閉」兩個掣）放喺同一個 `verticalScroll` Column 入面，高度上限 640dp。收據行數多嗰陣內容高過 640dp，開頭只見到一半掣，要捲到底先見到晒——Wong 截圖嗰陣就係咁，兩個掣只係見到一半。另外外層 Box 嘅 `navigationBarsPadding()` 喺 Dialog 入面唔生效，掣貼住屏幕底邊，俾手勢導覽列遮住。
- **修正**（`ReceiptScanResultDialog.kt`）：將「全部加入清單／關閉」由可捲內容搬出嚟，做固定底部掣（外層 Column `heightIn(max = 640.dp)`，內容區 `weight(1f, fill = false)` 可捲，掣行固定喺下面）；底部掣行自己加 `navigationBarsPadding()`，確保掣喺安全區上面。行項目、合計、四個動作掣、提示、掣本身嘅功能全部不變。
- **驗證**：本地 build 通過。請上機用一張多行收據（例如 6 行以上，好似截圖嗰張）測試：唔使捲，兩個掣一打開就完整可見、可撳；捲動列表嗰陣掣唔會跟住郁。

## 其他
- 版本：versionCode 101／"54.48"。
- 冇改 Firestore schema／rules；收據、卡片、關鍵字全部本地儲存不變。
