# RememberBuy Android v54.3 — 協力清單解除通知＋儲存副本

## 修改內容
- 成員偵測協力清單被建立者解除：ShoppingViewModel 監聽 listsState，協力清單消失且唔係自己退出／刪除／轉存時，彈出「協力清單已解除」通知。
- 通知可選擇「儲存為私人清單」：用快取嘅商品建立全新私人清單（新 id），同原清單完全獨立，唔會同步返轉頭。
- 商品快取：成員睇過嘅協力清單商品會快取喺 ViewModel，解除嗰刻用嚟做副本。
- 自己退出、刪除或轉存協力清單時唔會彈通知（selfRemovedSharedIds）。
- versionCode 更新為 56，versionName 更新為 54.3。

## 限制
- 成員部機要開緊 App、而且睇過該清單，先有商品副本可存；閂咗 App 期間被解除，雲端資料已被建立者刪除，冇得存。
- iOS 版 v39 有相同功能，兩邊行為一致。

## 尚待環境驗證
- 本環境沒有 Gradle，無法完成編譯。請在 Android Studio 執行 assembleDebug 並實機測試：建立者解除協力清單時，成員部機（開緊 App）應即時彈出通知。
