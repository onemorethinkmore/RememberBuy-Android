# CHANGES — v54.52 (versionCode 105)

Android only. GitHub only — **no AI Studio upload, no iOS yet** (Wong's instruction for v54.50 still stands).
UI fixes Wong asked for after testing v54.51 (2026-12-12 00:46 HKT, 7 screenshots).

## 1. 首頁（圖1）
- **(a) 各頁頂頭標題加粉紅色底**：`HomePages.kt` `HomePagerHeader` 成行加咗 `LightPinkTopBar` 粉紅底（四頁共用頂頭一齊有；暗黑模式會按主題變深色 tint，唔會刺眼）。
- **(b) 「全部種類」同「全部商店」同一行**：直向首頁篩選區而家得一行（種類 chip＋「更多」＋分隔線＋商店 chip＋「更多」），成行可以橫向捲；橫向版面維持原樣（種類喺主欄、商店喺左欄）。
- **(c) 「全部商店」個底轉為標籤底**：唔再係實色藍 `OceanBlueSolid`；而家同「更多」一樣用標籤款（`DarkCardElevated` 底＋邊框＋深色字）。選中（未篩選）嗰陣用 1.5dp 藍邊框表示啟用；揀咗商店嗰陣變返 1dp 灰邊框＋X（撳佢清走篩選）。
- **(d) 灰色空白 bug（根因）**：揀咗商店之後，「全部商店」粒 chip 喺**淺色模式**下變成一粒灰色空白，原因係佢未選中嗰陣用 `DarkCardElevated` 底（淺色模式係接近白色嘅 0xFFF6F5F2）＋**寫死白色字同白色 X**——白字喺近白底上面完全睇唔到，淨返一粒灰色空白 pill 喺已選商店牌前面。修復：字同 X 改用 `WarmIvoryText` 深色，淺色／暗黑模式都睇到（今次 (c) 嘅標籤底改動一併解決埋）。

## 2. 自訂常備快捷商品（圖2）
- 標題前加返個 icon：34dp 圓底 `OceanBlueSolid`＋白色 `SlidersHorizontal` 17dp（同「我的」頁入口 icon 一樣）。

## 3. 管理／新增清單（圖3）
- 標題前加返個 icon：34dp 圓底 `OceanBlueSolid`＋白色 `ShoppingBag` 17dp（同「我的」頁入口 icon 一樣）。

## 4. 外觀設定（圖4）
- 標題前加返個 icon：34dp 圓底 `CoralCTA`＋白色 `Sparkles` 17dp（同「我的」頁入口 icon 一樣）。

## 5. 收據記錄（圖5）
- 對話框標題 icon 用返「我的」頁入口同款：`History`＋紫色 `PlumSolid` 圓底（之前係橙色 `CoralCTA`＋`Receipt`，同入口唔一致）。

## 6. 會員卡錢包（圖6）
- 標題 icon 加返紫色圓底＋白色圖：34dp `WalletPurple` 圓底＋白色 `Wallet` 17dp（之前係裸紫色 icon，冇底）。

## 7. 我的頁帳戶卡（圖7）
- 「登出 Google 帳號」掣改做「登出」（`Strings.signOutMenu`；英文 "Sign Out"）。

## 8. 底部導覽列
- 成條底部導覽列底色改為粉紅色 `LightPinkTopBar`（連手勢操作區一齊粉紅；中間紅色「＋」掣不變）。
