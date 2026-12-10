# v54.44 — 價錢跌咗即刻通知 ＋ 優惠券到期提醒

## 1. 價錢跌咗即刻通知（價格追蹤）

- 對象：已經加入「價格追蹤」嘅商品（現有 watch list）。
- 觸發：任何一次新鮮查價發現價錢**低過上次記錄嘅最低價**（跌超過 $0.05 先計，沿用現有引擎門檻），即刻發本地通知，唔使等 6 小時 worker 嗰輪。
  - 手動查價（「立即檢查」／單件重新查價）嗰陣即刻通知；6 小時背景 worker 查價嗰陣亦一樣通知。
  - 新加入追蹤嗰陣唔計（新 watch 未有「上次價錢」）。
- 通知內容：每件貨獨立一個通知 — 標題「價錢跌咗：〈商品名〉」，內容「〈邊間平〉 HK$舊價 → HK$新價」（例如「惠康 Wellcome HK$23 → HK$20」）。撳通知開價格追蹤對話框。
- 去重（唔會洗版）：同一件貨同一個新價，同一日最多通知一次；同一日再跌低啲（唔同新價）先會再通知一次。去重記錄存本地 `app_settings`（`price_drop_notified`，90 日清理，上限 200 條），唔同步。
- 限制：只計「相對上次記錄價錢下跌」；跌到目標價／低過 baseline 但唔低過上次價錢，唔會觸發呢個通知（現有特價／目標價通知不變）。通知本身照舊受「價格追蹤通知」總開關同系統通知權限控制。
- 技術：`PriceMonitorEngine.evaluateWatchAgainstResult` 新增 `priceDrop`（舊價／新價／邊間平），`checkAllWatches` 收集 `priceDrops`；`PriceAlertNotifier.notifyPriceDropsIfNew`（`PriceDropDedup` 純邏輯去重）由 `PriceMonitorWorker`、`checkAllPriceWatchesNow`、`refreshSinglePriceWatch` 三處共用。
- 注意：呢個獨立通知係**額外**嘅 — 同一次下跌，現有嘅特價摘要通知（`notifyDeals`）一樣會照發。

## 2. 優惠券到期提醒（會員卡錢包）

- 入口：會員卡錢包新增「優惠券」分頁；⋮ 選單新增「優惠券到期提醒」鏡像入口（同錢包 icon 一樣紫色，Tag icon）；撳到期提醒通知會直接開錢包優惠券分頁。
- 加入優惠券（手動，v1 唔使條碼／QR）：商戶／品牌（快選：百佳、惠康、萬寧、屈臣氏、759阿信屋、易賞錢、yuu，或者手打）、名稱（必填）、到期日（撳開共用嘅深色日曆選擇器，必填）、備註（可唔填）。
- 提醒：到期前 **3 日**同到期**當日**各發一次本地通知（通知列出最多 5 張券，撳入去開優惠券分頁）；同一張券同一種提醒唔重複發。觸發途徑有兩個：每日一次背景 Worker（`CouponReminderWorker`，有有效券先排程）＋開 app 時即刻檢查一次。
- 列表：有效券按到期日由近到遠排，顯示商戶、名稱、到期日同「仲有 N 日到期」／「今日到期」／「聽日到期」；已過期嘅券灰色顯示「已過期」，可以刪除；用咗嘅券可以撳剔標示「已使用」（再撳取消），已使用嘅券唔會再提醒。
- 儲存：本地 only — `filesDir/loyalty_cards/coupons.json`（同會員卡 `cards.json` 同一個目錄、同一模式），永遠唔寫 Firestore、唔同步、唔 log。去重記錄存本地 `app_settings`（`coupon_notified_reminders`，60 日清理，上限 500 條）。
- 限制：提醒只係本地通知，唔係鬧鐘 — 如果部機殺咗 app 又冇開過，Worker 嗰輪先會發；刪除／用咗嘅券唔會再提醒；未設到期日唔可以儲存。

## 其他

- 版本：versionCode 96 → 97，versionName 54.43 → 54.44。
- 外觀／語言：沿用現有設計語言（錢包紫、頂欄 icon 圓底、⋮ 選單鏡像、深色日曆），暗黑模式＋自訂主色同繁體中文／英文一樣跟返主頁設定。
- 測試：本地 `assembleDebug`＋單元測試（見 build log）— 新增 `PriceDropDedupTest`（去重：同價同日唔重複、隔日／再跌先再通知）、`CouponReminderTest`（到期日計數、3 日前／當日先提醒、已用唔提醒）、`PriceMonitorEngineTest` 價錢下跌事件（舊價／新價／邊間平＋再查唔重複）。
