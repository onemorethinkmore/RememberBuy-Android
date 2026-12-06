# Android v54.7 (versionCode 60) — 協力清單解散流程改版（同 iOS v54 一致）

## 新流程
- 建立者解散協力清單（轉存為單人操作）時，唔再即刻刪雲端文件：
  標記 status=dissolved、dissolvedAt、dissolvedBy，移除自己成員身份，
  商品保留喺雲端俾其他成員儲存副本（得返自己一個成員時照舊即刻刪）。
- 成員下次開 App 會收到「協力清單已解除」提示（唔使當時在線）：
  可儲存為私人清單（由雲端複製完整內容，固定 ID 唔重複）或唔使；
  處理完自動退出；最後一位成員會順手清理雲端文件。
- 超過 30 日未處理嘅已解除清單會靜默清理，唔再彈提示。
- 成員退出協力清單時會寫一條退出通知，建立者下次開 App 會見到
  「XXX 已退出」提示（sharedLists/{id}/notices）。
- 舊流程（雲端已刪）嘅解散偵測保留做後備；快取副本儲存改用固定 ID。

## 需要配合
- firestore.rules 已更新（同 ZIP 內 firestore.rules）：isValidSharedList
  容許 dissolved 狀態、新增 Action 5（建立者標記解除）、已解除清單清理
  刪除權限、notices 子集合權限。**必須先喺 Firebase Console Publish
  新 rules，新解散流程先會成功**（未部署時解散會出錯，轉存副本唔受影響，
  重試唔會重複）。
- 未編譯：需要 Android Studio assembleDebug + 實機測試。
