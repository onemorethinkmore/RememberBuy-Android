# v54.38 — 語音輸入按鈕（粵語／國語／英語）

## 新功能
- 主頁頂部加咗「語音輸入」按鈕（直屏）：放喺導覽列 icon 行下面，即係「拍照上傳」「掃碼搜尋」嗰行下面，唔收喺 ⋮ 選單。橫屏唔顯示（左欄已有語音新增 bar）。
- 按鈕：藍色咪圓掣 +「語音輸入」+ 目前語言牌（地球 icon + 粵語／國語／英語）。撳咪（或按鈕中間）即用上次揀嘅語言開始聆聽；聆聽中變紅色停止掣，實時顯示辨識緊嘅文字。
- 語言選擇：撳語言牌開對話框，揀 粵語 (zh-HK)／國語 (zh-TW)／英語 (en-US)，揀完即刻用該語言開始聆聽。對話框有提示：如裝置唔支援所選語言，辨識可能會用返預設語言或提示未能辨識。
- 記住語言：上次揀嘅語言存喺本地 app_settings（`voice_locale_tag`），重開 App 都記得；同語音新增 bar 嘅語言切換共用同一設定（bar 嘅循環切換由 zh-HK → zh-CN → en-US 改為 zh-HK → zh-TW → en-US，標籤統一）。

## 重用（冇新語音 pipeline）
- 辨識同新增流程完全重用現有 `rememberVoiceSpeechController` + `VoiceGroceryParser`：辨識到嘅文字經同一解析、同一加到清單、同一成功提示。冇改辨識邏輯。

## 其他
- 中英文對照、暗黑模式用返現有 token（DarkCardSurface / WarmIvoryText / OceanBlueSolid / CrimsonSolid），頂欄 icon 同清單區原封不動。
