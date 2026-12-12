# v54.62 改動（2026-12-12）

Wong 同意用 base64 方法，令 GitHub/CI build 出嚟嘅 APK 都有 IG 幻彩 icon
（v54.61 因為 GitHub snapshot push 只收 UTF-8 文字檔，13 個 icon PNG
推唔到，GitHub 版 icon 維持舊粉紅底）。

## 做法：icon PNG 存做 base64 文字，build 時自動還原

- 13 個幻彩 icon PNG（drawable-nodpi 三張：adaptive 背景漸變圖、前景籃圖、
  512 合成圖；mipmap 五個密度 × ic_launcher／ic_launcher_round）
  逐個 base64 編碼做文字檔，存喺 `app/icon-src/`，路徑同
  `app/src/main/res/` 入面嘅目的地一模一樣（例如
  `app/icon-src/mipmap-xxxhdpi/ic_launcher.png.b64`）。
  `app/icon-src/README.md` 有說明點更新 icon。
- `app/build.gradle.kts` 新增 `decodeLauncherIcons` Gradle task：
  build 時將 `.b64` 解碼返做 PNG 寫入 `src/main/res/` 對應位置，
  內容一樣就唔重寫。Task 駁咗去 `preBuild` 同所有
  `merge*Resources` 之前，確保 AAPT 處理資源之前啲圖已經還原好。
- v54.61 扣起冇推嘅 adaptive icon XML
  （`mipmap-anydpi-v26/ic_launcher.xml`、`ic_launcher_round.xml`
  改指新漸變圖）今次一齊推，全部係文字檔，snapshot push 收得到。
- 「關於」對話框 icon 由舊粉紅底 JPG 改用幻彩合成圖
  `app_icon_gradient_basket`（之前驚 GitHub 缺資源先維持舊圖，
  而家解碼機制保證有圖）。舊粉紅 JPG 留喺專案入面冇刪
  （snapshot push 刪唔到檔案），冇再引用。

## 乾淨 checkout 驗證

- 模擬 GitHub 乾淨 checkout：刪走本地 13 個 icon PNG 之後 build，
  `decodeLauncherIcons` 全部還原（md5 同刪之前逐一相同），
  build 成功，APK 入面係幻彩 icon。
- 即係話：GitHub 上面冇呢 13 個 PNG 都冇問題（mipmap 舊粉紅版
  會俾解碼出嚟嘅幻彩版覆蓋，drawable-nodpi 三張會自動生成），
  CI build 出嚟嘅 APK 同本地／ZIP 版一樣係幻彩 icon。

## 版本

- versionCode 114 → 115，versionName "54.61" → "54.62"。
