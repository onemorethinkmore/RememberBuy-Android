# v54.68（versionCode 121）— 2026-12-19

## 全 App「取消」按鈕改名「關閉」

Wong 要求（2026-12-19 16:28 HKT）：「將全個 app 的『取消』按鈕，改為『關閉』」。

- 全 codebase 搜尋（Localization.kt 字串＋寫死文字）核實：全 App 只有 **1 粒**獨立「取消」掣，就係 v54.67 修改收據對話框底部嗰粒（當日 Wong 指定改名「取消」）。今次改返「關閉」（英文 Cancel → Close），位置（最右邊）同灰底白字不變；專用字串 `expenseEditReceiptCancelBtn` 已刪除，改用全 App 通用 `Strings.close`；testTag `edit_receipt_cancel` 改名 `edit_receipt_close`。
- 其餘頁面底部掣自 v54.54 起已經全部係「關閉」，今次冇需要改。
- 改完再 grep 核實：`app/src/main/java/` 已經冇任何獨立 `"取消"` / `"Cancel"` 字串。

### 保留不變（複合詞，唔係獨立 dismiss 掣，同 v54.54 規則）

- 「取消全選」（Deselect All）— 刪除清單對話框
- 「取消修改」（Cancel Edit）— 管理/新增商店頁
- 「取消已使用」（Mark as unused）— 優惠券
- Toast 訊息「已取消 Google Drive 授權」、「已取消追蹤『…』」（唔係按鈕）

## 驗證

- 本地 build 成功，APK 核實 versionCode 121 / versionName "54.68"。
- 單元測試：4 個已知 Robolectric 環境失敗（同之前版本一樣），其餘全過。
- Android only、GitHub only（冇上 AI Studio、冇做 iOS）；冇推 `.github/workflows/main.yml`。
