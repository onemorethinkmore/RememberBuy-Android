# v54.39 — 「語音輸入」由主頁移入「惠康百佳格價」頁（位置更正）

## 更正（Wong 2026-12-10 指出）
- v54.38 錯放咗位置：「語音輸入」欄唔應該喺主頁導覽列下面。v54.39 將佢移走，主頁回復 v54.37 排版（舊語音新增 bar 不變）。
- 新位置：「惠康百佳格價」格價頁（SupermarketPriceDialog）入面，全闊 pill 直接放喺「拍照上傳」／「掃碼搜尋」下面，搜尋框上面。

## 格價頁語音輸入（同 v54.38 一樣嘅功能）
- 藍色咪圓掣 +「語音輸入」+ 目前語言牌（地球 icon + 粵語／國語／英語）。撳咪（或按鈕中間）即用上次揀嘅語言開始聆聽；聆聽中變紅色停止掣，實時顯示辨識緊嘅文字。
- 語言選擇：撳語言牌開同一個選擇對話框，揀 粵語 (zh-HK)／國語 (zh-TW)／英語 (en-US)，揀完即刻用該語言開始聆聽。上次語言存喺本地 app_settings（`voice_locale_tag`），重開 App 都記得。
- 辨識結果經主頁現有流程加入清單（VoiceGroceryParser 解析、同一加清單、同一成功提示）。

## 重用（冇新語音 pipeline）
- 格價頁用返主頁同一個 `rememberVoiceSpeechController` 實例（經參數傳入 SupermarketPriceDialog），唔係第二個 controller；冇改辨識邏輯。喺編輯商品對話框入面開格價頁時，唔傳 controller，語音 pill 唔顯示。

## 其他
- 中英文對照、暗黑模式用返現有 token（DarkCardSurface / WarmIvoryText / OceanBlueSolid / CrimsonSolid），格價頁其餘排版原封不動。
