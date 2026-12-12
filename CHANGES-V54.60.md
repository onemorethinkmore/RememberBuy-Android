# v54.60（versionCode 113）

Wong 要求（2026-12-12）：頂頭 Bar 同底下導覽列嘅底色改為像
Instagram 嘅幻彩色。冇上 AI Studio，冇做 iOS。

## 改動

- 四頁共用頂頭（`HomePagerHeader`）同底部導覽列底色，由平面
  App icon 粉紅 #EC759F（暗黑 #BE557E）改為 Instagram 式對角
  幻彩漸變（左上紫 → 洋紅／粉紅 → 右下橙黃，
  `Brush.linearGradient`）。
- 淺色 stops：#833AB4（紫）→ #C13584（洋紅）→ #E1306C（粉紅）
  → #FD1D1D（紅）→ #F77737（橙）→ #FCB045（橙黃）。
- 暗黑 stops（同色系深色版）：#5E2B97 → #8E245E → #B02A52
  → #C1272D → #C25E1E → #C77D0A。
- 新 token `VividBarBrush`（`Color.kt`，跟暗黑／淺色模式即時更新）；
  `VividPinkBar` 保留做代表色洋紅（淺 #E1306C／暗 #B02A52）。
- 頂頭漸變照舊上到頂連狀態列（v54.55：先畫底色後
  `statusBarsPadding()`）；標題／指示點／n/4 保持白色。
- 底部導覽列漸變照舊貼住最底連手勢區（v54.55：先畫底色後
  `navigationBarsPadding()`）；`NavigationBar` 本身改透明，
  透出外層漸變，成條 bar 連手勢區一幅漸變。icon／字保持白色
  （未選中 alpha 0.9），選中底紋半透明白 alpha 0.28 → 0.35，
  喺幻彩底上面保持可見。
- 中間綠色「＋」掣不變（綠底＋白邊＋白色「＋」）。
- 舊版系統列單色 fallback（`Theme.kt` statusBarColor /
  navigationBarColor）改用漸變起點紫色（淺 #833AB4／暗 #5E2B97）；
  狀態列／導覽列 icon 一律白色不變。
- 其他頁面內容、對話框、按鈕顏色全部不變（清單分享圖片嘅
  粉紅 header、開支分類個人護理粉紅等照舊 #EC759F）。

## 測試

- 本地 build 成功，單元測試同之前版本一樣（4 個已知
  Robolectric 環境失敗，SDK 36 要 Java 21、本地 Java 17）。
