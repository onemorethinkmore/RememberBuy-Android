# CHANGES — v54.12 (2026-12-07)

Wong's 7 Android changes (2026-12-07 08:34 HKT):

1. **首頁對調**：語音搜尋欄（快速新增列）同「價格追蹤」卡片對調位置 — 而家搜尋欄喺上面，價格追蹤卡片喺下面（直向版；橫向版係左右兩欄，唔適用）。
2. **刪除底部按鈕**：零清單空狀態嗰個「+ 建立新清單」按鈕已刪除（直向 + 橫向）。建立第一份清單仲可以用「+ 新增」懸浮按鈕、上面嘅「+ 建立新清單」條狀按鈕，或者喺搜尋欄輸入商品名。
3. **地圖店舖數目**：百佳 + 惠康全港應有 500 幾間，之前得 400 幾間。兩個可能原因一齊修：
   - 百佳官方 API `pageSize=400` → `1000`（費事俾分頁截斷）。
   - 去重邏輯之前將 35 米內同品牌分店無條件合併 — 同一個商場可以有兩間同品牌分店（例如 TASTE + PARKnSHOP、惠康 + Market Place），而家要名相似先合併。
   - 店舖快取檔名 v2 → v3，升級後會重新拉一次最新數據（唔使等 7 日快取過期）。
   - 注意：iOS 版地圖用同一套數據源（pageSize 400 + 同款去重），iOS 嗰邊都要跟住改先會顯示 500+。
4. **建立清單對話框**：標題「建立新採購清單」→「建立新清單」（英文 Create Shopping List → Create New List）；底部按鈕「取消」→「關閉」並同「建立清單」換位（而家左：建立清單，右：關閉）。編輯現有清單嘅標題同「儲存」按鈕唔變。
5. **協作邀請碼改為 4 位隨機數字**：新建立／重設嘅邀請碼係 4 位數字（0000–9999），產生時會查 `listInvites` 確保唔重複（試 20 次，全部撞晒會報錯而唔係靜靜覆蓋人哋個碼）。舊嘅 6–12 位英數字碼仍然有效，加入嗰陣兩種格式都接受。**Firestore 規則 `isValidInviteCode` 都要同步改**（接受 4 位數字或 6–12 位英數字），否則新碼寫入會俾規則擋住 — 規則檔已更新，需要部署。
   - iOS 嗰邊加入時無長度檢查，4 位碼喺 iOS 加入無問題；iOS 自己建立嗰陣仲係出 8 位碼（仍然有效），提示文字仲寫緊 6-12 位（純文字，未改）。
6. **⋮ 更多選單加帳戶列**：選單最頂（固定位置，捲動都唔會走）加咗帳戶列 — 已登入顯示 Google 名稱（無名就顯示 email），未登入顯示「訪客模式」。
7. **首頁三行收窄**：狀態 pills（全部／待購買／已購買）、商品種類 chips、商店種類 chips 之間嘅行距由 8.dp 收窄到 4.dp（將商店列併入同一個 Column）。

## Static checks (this machine has no Android SDK build; AI Studio build is the compile check)
- `ShoppingHomeScreen.kt`：大括號平衡（改動前後一致），`header_stores` item 已刪除無殘留引用。
- `ShoppingRepository.kt`：`INVITE_ALPHABET` / `randomInviteCode` 已刪除（無其他引用）；新 regex `^([0-9]{4}|[A-Z0-9]{6,12})$`。
- `SupermarketStoreRepository.kt`：`sameBranchLikely` 新 helper；`subDistrict` 空字串已防呆。
- Firestore 規則：`isValidInviteCode` 接受 `(4 位數字) OR (6–12 位英數字)`。
