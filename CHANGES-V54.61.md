# v54.61 改動（2026-12-12）

Wong 要求四樣 UI 改動（附「我的資料」頁截圖）：

## 1. 首頁「全部商店」按鈕加返底色

- 「全部商店」未篩選狀態：之前係淺色標籤底（DarkCardElevated＋深色字），
  而家改做紫色實底 `PlumSolid` #8B5CF6＋白字白 X，同「全部種類」一樣係實色 chip。
  揀咗店舖照舊用返嗰間店品牌色（v54.56）；揀咗但冇品牌色定義嘅店舖用返紫色底。
- 「全部種類」chip 本身已經有珊瑚橘底，唔使改（Wong 2026-12-12 13:19 澄清）。
- 「更多」掣維持淺色標籤底，唔變。

## 2. 底部導覽列中間「＋」掣底色轉橙色

- 由綠色 EmeraldSolid #18B26B（v54.55）轉做橙色 `AmberSolid` #F08A17。
- 白色「＋」、3dp 白邊、56dp 大細、行為全部不變，喺 IG 幻彩導覽列上面一樣突出。

## 3. App icon 底色轉 IG 幻彩漸變

- 原本 icon 係購物籃圖焗死喺粉紅底 JPG（#FF6CA2）入面，adaptive icon 背景層
  只係一塊粉紅色 shape，前景層係嗰張 JPG。
- 做法：用邊界連通色鍵摳走粉紅底（只去同邊界連通嘅粉紅像素，籃入面嘅紅色
  食物唔受影響，邊緣做羽化＋去粉紅邊），籃圖案原封不動；
  再合成返同頂頭／導覽列一樣嘅 IG 漸變
  （#833AB4→#C13584→#E1306C→#FD1D1D→#F77737→#FCB045，對角左上紫→右下橙黃）。
- Adaptive icon：背景層改 `drawable-nodpi/ic_launcher_bg_gradient.png`（432×432 漸變圖），
  前景層改 `drawable-nodpi/ic_launcher_fg_basket.png`（432×432 透明底籃圖，
  大細位置跟返舊 66dp 擺法）；`mipmap-anydpi-v26/ic_launcher.xml` 同
  `ic_launcher_round.xml` 改指新圖。
- 舊版 launcher PNG（mdpi 48／hdpi 72／xhdpi 96／xxhdpi 144／xxxhdpi 192，
  連 round 圓形版）全部重新生成幻彩底版本。
- `drawable-nodpi/app_icon_gradient_basket.png`（512×512 幻彩底合成圖）已生成，
  但「關於」對話框暫時維持用返舊粉紅底 JPG，原因見下面 GitHub 推送限制。
- 舊粉紅底 JPG（app_icon_pink_basket_1794848062253.jpg）同舊 adaptive 背景／
  前景 XML 留喺專案入面冇刪（冇再引用），避免同 GitHub 嗰邊唔一致。
- Repo 入面冇 Play Store 上架圖（512 listing asset），所以冇嗰樣要改。

## 4. 成功登入顯示 Google 帳號頭像

- 「我的資料」帳戶卡：登入咗 Google 帳號就顯示返帳號頭像
  （Firebase `photoUrl`，Coil 載入、圓形裁剪、44dp，跟原本 icon 一樣大細）。
- 冇頭像／載入失敗／訪客模式：用返原本藍底人像 icon，行為不變。
- 冇加新依賴（Coil 本身已經喺專案入面用緊）。

## 版本

- versionCode 113 → 114，versionName "54.60" → "54.61"。

## GitHub 推送限制（icon 二進制檔案）

- GitHub snapshot push 只接受 UTF-8 文字檔，13 個 icon PNG
  （3 個 drawable-nodpi 新圖＋5 個密度 × ic_launcher／ic_launcher_round）
  推送時俾驗證拒絕（not UTF-8），一個都推唔到。
- 所以 GitHub 嗰邊：adaptive icon XML 改指新 PNG 嘅改動冇推
  （推咗會因為缺 PNG 而 build 失敗），launcher icon 維持舊粉紅底；
  本地工作副本同 ZIP 入面就係完整幻彩 icon（adaptive＋舊版 PNG 齊晒），
  經 AI Studio 上傳 ZIP 安裝就會見到幻彩 icon。
- 「關於」對話框 icon 同理維持舊 JPG，等 GitHub build 唔會缺資源。
