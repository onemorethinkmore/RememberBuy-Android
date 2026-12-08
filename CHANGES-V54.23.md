# CHANGES — v54.23 (2026-12-09)

Two small UI changes Wong requested on 2026-12-09:

1. 01:14 HKT, with a screenshot of the 今日特價 dialog:
   「百佳用藍色底，惠康用紅色底」 — ParknShop gets a blue
   background, Wellcome gets a red background.
2. 01:19 HKT: 「首頁，“+建立新清單”右邊加入”編輯清單”，
   “多人協力”排最後」 — on the home page, add an 「編輯清單」 chip
   immediately to the right of 「+ 建立新清單」, with 「多人協力」 last.

No other layout or feature changes.

## 今日特價 colours

Only the 今日特價 dialog changes; StoreTag defaults, price-trend
colours and every other screen are untouched.

- Chain colours in `TodaySpecialsDialog.kt`: ParknShop blue
  `Color(0xFF005EB8)`, Wellcome red `Color(0xFFE31837)`
  (replacing the previous ParknShop red / Wellcome orange).
- Offer-row chain badge: solid blue background + white text for 百佳,
  solid red background + white text for 惠康.
- Chain filter pills: the 百佳 pill is always blue and the 惠康 pill
  always red, both with white text; when not selected the colour is
  shown at reduced alpha (0.55f) so the selected pill (full colour)
  still stands out. The 全部 pill keeps its previous behaviour
  (CoralCTA when selected, DarkCardSurface otherwise). Pill size,
  padding and shape are unchanged.
- Pill wrap fix: in Wong's screenshot the selected 惠康 pill wrapped
  「惠康 / 682」 onto two lines, making a tall oval. The pill text now
  has `maxLines = 1`, so pills stay on one line.

## Home list chips

- Portrait lists strip order is now: [list pills…] [+ 建立新清單]
  [編輯清單] [刪除清單] [多人協力 last]. 編輯清單 and 刪除清單 only
  show when a current list exists.
- New 編輯清單 chip: same pill style/size/padding as its neighbours,
  PlumSolid background, white Pencil icon + bold label
  (`Strings.editListShort`: EN "Edit List", ZH 「編輯清單」),
  testTag `chip_edit_list`. Tapping opens the existing edit-list
  dialog (`showEditListDialog`), same as the ⋮ menu's
  編輯清單名稱與預算 item, which is unchanged.
- Landscape left-pane header gets the same order in its small chips:
  [新增] [編輯] [刪除] [協作 last]. The 編輯 chip uses the same small
  style (padding 8/4, 12.sp), PlumSolid, Pencil icon 12.dp,
  label EN "Edit" / ZH 「編輯」, testTag `chip_edit_list_land`.

## Data

- No Firestore schema/rules change, no new dependency, no Manifest
  permission change. Purely colour/layout tweaks.

## Code changes

- `ui/dialogs/TodaySpecialsDialog.kt`: ParknShopBlue/WellcomeRed
  colour vals, optional `chainColor` parameter on `ChainFilterPill`,
  row badge colour, `maxLines = 1` on pill text.
- `ui/screens/ShoppingHomeScreen.kt`: 編輯清單 chip (portrait +
  landscape), 多人協力／協作 moved to last in both chip rows.
- `util/Localization.kt`: `editListShort` string.
- versionCode 75 → 76, versionName 54.22 → 54.23.
