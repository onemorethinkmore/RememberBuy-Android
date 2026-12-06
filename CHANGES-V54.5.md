# RememberBuy Android v54.5 (versionCode 58)

## 修正 1：解除協力通知嘅副本冇商品
- 之前只會快取「睇緊嗰份」協力清單嘅商品；成員冇開過該清單就冇快取，儲存副本會變成空清單。
- 而家每份協力清單都會持續快取商品（observeSharedItemsForList per list），並持久化。
- 解除通知產生時如果快取仍然係空，會即時拉一次（清單文件已刪但商品文件可能仲喺度）。

## 修正 2：firestore.rules 加入 storeName（重要，必須部署）
- v54.4 開始商品會寫入 storeName，但 rules 嘅 hasOnly/affectedKeys 冇 storeName，
  導致帶店舖名嘅新增／更新被 Firestore 拒絕（iOS 新增商品閃一下就消失就係呢個原因）。
- rules 已更新：私人＋協力商品嘅 create hasOnly、update affectedKeys 加入 storeName，
  驗證函數加入 storeName（string，<= 50）。
- **必須將更新後嘅 firestore.rules 部署去 remember-buy 先有效**：
  Firebase Console → remember-buy → Firestore Database → Rules → 貼上成份 → Publish。

## v54.6 追加修正（versionCode 59）
- 解散競態：建立者解散時先刪商品、後刪清單，成員部機收到空 snapshot 會覆蓋商品快取，
  之後清單消失產生通知時快取已經係空，副本冇商品（iOS 同 Android 都有呢個問題）。
- 修正：空 snapshot 唔再覆蓋非空快取，保留最後一份非空快照做副本來源。
  （取捨：如果成員正常刪晒所有商品之後建立者先解散，副本會保留刪除前嘅內容。）
- iOS 同步修正出 v50。
