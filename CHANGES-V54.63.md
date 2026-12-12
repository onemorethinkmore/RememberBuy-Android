# v54.63 改動（2026-12-12）

Wong 要求三樣細 UI 改動，全部 Android、淨推 GitHub（唔上 AI Studio、唔做 iOS）。

## 1. 首頁「全部種類」按鈕唔要白邊

- 首頁篩選行粒種類 chip（顯示「全部種類」或者已選種類名嗰粒）原本
  選中狀態有 1.5dp 白邊（`selectedBorderColor` 白色 0.85 alpha），
  而家拎走：邊框改透明、闊度 0。底色同白字不變。
- 直向（`category_filter_current`）同橫向（`category_filter_current_land`）
  兩處一齊改。
- 「全部商店」chip 冇共用呢個白邊樣式（佢用自己 Surface 邊框，顏色跟
  chip 底色），所以冇郁佢。

## 2. 「管理店舖」改名「管理/新增商店」

- 商店選擇視窗底行（鉛筆 icon 嗰行）由「管理店舖」改做
  「管理/新增商店」，英文 "Manage stores" 改做 "Manage/Add Stores"。
- 同一個入口／同一個視窗嘅其他位置一齊改，保持一致：
  「各店舖的商品」視窗個掣、新增／編輯商品視窗「店舖（選填）」
  旁邊個掣、商店管理視窗本身個標題，全部改做
  「管理/新增商店」／"Manage/Add Stores"。
- 行為不變，照舊開商店管理（入面本身可以新增店舖）。

## 3. 「自訂分類」改名「管理/新增分類」，icon 轉一支筆

- 種類選擇視窗底行由「＋ 自訂分類」改做鉛筆 icon ＋「管理/新增分類」，
  英文 "Custom" 改做 "Manage/Add Categories"，跟管理商店行一樣用鉛筆。
- 新加字串 `Strings.manageAddCategoriesLabel`，唔改舊
  `addCustomCategoryShort`——存貨視窗嗰粒「＋ 自訂分類」chip
  照舊用舊字串同「＋」icon，冇受影響。
- 行為不變，照舊開分類管理。

## 版本

- versionCode 115 → 116，versionName "54.62" → "54.63"。
