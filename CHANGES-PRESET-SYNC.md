# RememberBuy Android v54.2 Fixed — Preset Sync

## 修正內容
- 本機快捷品項檔案存在且內容為 `[]` 時，保留空清單；只有首次尚未建立檔案時才使用預設快捷品項。
- 雲端已存在且 `items` 為空陣列時，正確套用空清單，不再回復預設值。
- 雲端快捷品項文件格式錯誤、欄位超長、價格非有限值／負數或 ID 重複時，回報失敗，不把損壞資料當成「尚無雲端備份」。
- 上傳前驗證筆數、欄位長度、價格及唯一 ID；不再靜默截斷或改寫無效資料。
- 初次同步加入最多 3 次重試；同步讀取期間若使用者已修改本機快捷品項，優先保留本機最新版本並上傳。
- 後續整份文件上傳透過 Mutex 序列化，並在失敗時最多重試 3 次；每次取得鎖後讀取最新狀態，避免舊快照覆蓋新修改。
- 新增本機首次啟動預設值及「使用者清空後仍保持空白」的 Robolectric 測試。
- Android versionCode 更新為 55，versionName 更新為 54.2。

## Firestore 相容性
- 保留共用路徑 `users/{uid}/presetSettings/quickPresets` 及 `items` 陣列格式，不更動 iOS 共用資料結構。
- Rules 仍限制登入者只能讀寫自己的 `quickPresets` 文件、欄位集合、陣列筆數及 `updatedAt`。Firestore Rules 無法對任意長度的 list 逐筆迭代驗證巢狀 map 欄位；逐筆欄位及重複 ID 驗證由 Android 客戶端執行。

## 尚待環境驗證
- 本 ZIP 原本未包含 `gradlew` 與 `gradle-wrapper.jar`，目前執行環境亦沒有系統 Gradle，因此無法在此完成編譯及測試。請在 Android Studio 使用已安裝的 Gradle 環境執行 `testDebugUnitTest`、`assembleDebug`。
- Firestore Rules 需部署到 `firebase.json` 指定的命名資料庫；尚未實際連線部署或執行 Emulator 整合測試。
