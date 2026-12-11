# v54.45 — 影相權限拒絕修正 ＋ App Check「Too many attempts」修正

## 1. 影相嗰陣「Permission Denial」toast（拍照搜尋／收據掃描）

- 問題：撳「拍照搜尋」或「影收據相」嗰陣彈出 `Permission Denial: starting Intent { act=android.media.action.IMAGE_CAPTURE ...`，影唔到相。
- 根因：`launchCameraForPriceSearch()` 同 `launchCameraForReceiptScan()` 直接用 `ActivityResultContracts.TakePicture()` 啟動相機 intent，但從來冇檢查／申請過 `CAMERA` 權限。`TakePicture` 合約本身唔會申請權限；Android 12+／OPPO ColorOS 會喺呼叫方未持有 CAMERA 權限嗰陣直接擲 `SecurityException`，而舊 code 嘅 `catch (e: Exception)` 將系統原文原封不動 toast 出嚟。Manifest 雖然有申報 `CAMERA`，但 runtime 權限從來冇問過（掃碼對話框 `BarcodeScannerDialog` 本來就有正確做法，呢兩個流程漏咗）。
- 修正：
  - 影相之前先檢查 CAMERA 權限：已授權就直接影；未授權就彈系統權限對話框問一次；批咗就即刻影返原本嗰個流程（拍照搜尋／收據掃描分開記住，唔會撈亂）。
  - 拒絕權限唔會死路一條：提示「未允許相機權限，請改用『從相簿上載圖片』」後，自動改用相簿上載同一流程（拍照搜尋→揀圖辨識；收據掃描→揀收據圖）。
  - 萬一權限喺檢查同啟動之間被收回（`SecurityException`），同樣行相簿後備，唔再將系統原文 toast 出嚟；其他例外一律顯示友善嘅「此裝置暫未偵測到相機應用程式」。
- 入口不變：圖片搜尋選擇器「拍照搜尋」掣、收據選擇器「影收據相」掣，兩個都行同一套權限流程。

## 2. App Check「Too many attempts」（拍照搜尋／上載收據／收據掃描全部受影響）

- 問題：圖片辨識同收據辨識之前做 App Check，顯示「測試版 App Check 驗證未通過（FirebaseException: Too many attempts.）」，並顯示 Debug Token 要求加入 Firebase Console。
- 根因（code 層面已核實）：
  - AI Studio build 係 DEBUG 版，`configureAppCheck` 正確安裝咗 `DebugAppCheckProviderFactory`；Debug Token 係每個新安裝隨機產生一次、之後存喺 SharedPreferences（`com.google.firebase.appcheck.debug.store.*`）固定不變——呢個 token 未加入 Firebase Console 嘅 allowlist 之前，每次換取都會失敗。
  - 雪上加霜：每次開相機／上載選擇器（`warmUpImageSearch`／`warmUpReceiptScan` 嘅 prewarm）同每次辨識都會再試換取，短時間內重複失敗就撞正 Firebase 嘅「Too many attempts」限流。
  - **治本要喺 Firebase Console → App Check → Manage debug tokens 加入呢個 token**（parent 另外處理）；code 層面唔會、亦唔應該將 token 寫死入 source。
- Code 修正：
  - `ensureValidAppCheckToken` 加咗 30 秒冷卻節流：上次換取失敗後 30 秒內，唔再打去 Firebase，直接回傳上次失敗（純邏輯 `shouldSkipAppCheckRetry`，有單元測試）。冷卻過後先再試一次——登記咗 token 之後，下一次重試就會成功。成功一次就清走失敗記錄。
  - 失敗對話框本身已經有「手動輸入搜尋」後備，今次再修好一個相關 bug：收據掃描失敗嗰陣，對話框標題同「再試」掣之前一律當圖片搜尋（撳「再試」會錯開圖片搜尋選擇器）。而家會按出錯來源分流——收據失敗就開返收據來源選擇器，標題改做「掃描收據」，關閉掣改做「關閉」；圖片搜尋失敗維持原有「手動輸入搜尋」後備。
- 限制：冷卻節流只係唔再惡化限流；未登記 token 之前辨識仍然唔會成功。登記後約 30 秒內再試就會通。

## 其他

- 版本：versionCode 97 → 98，versionName 54.44 → 54.45。
- 測試：本地 `assembleDebug`＋單元測試（見 build log）— 新增 `AppCheckCooldownTest`（無失敗唔跳過、近期失敗跳過、冷卻過後再試、自訂冷卻期）。
- 注意：Debug Token 只會喺測試版畫面顯示（方便登記用），正式版唔會顯示；今次冇將 token 寫入任何檔案或記錄。
