package com.example.util

enum class AppLanguage(val code: String, val displayName: String) {
    ZH("zh", "繁體中文"),
    EN("en", "English")
}

object Strings {
    fun appName(lang: AppLanguage) = if (lang == AppLanguage.EN) "Remember To Buy" else "記住買"
    fun shoppingListsTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Shopping Lists" else "採購清單"
    fun defaultListName(lang: AppLanguage) = if (lang == AppLanguage.EN) "Daily List" else "日常清單"
    fun createNewList(lang: AppLanguage) = if (lang == AppLanguage.EN) "New List" else "建立新清單"
    fun shoppingProgress(lang: AppLanguage) = if (lang == AppLanguage.EN) "Shopping Progress" else "採購進度"
    fun itemsCount(completed: Int, total: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$completed / $total items" else "$completed / $total 項"
    fun budgetPlanning(lang: AppLanguage) = if (lang == AppLanguage.EN) "Budget" else "預算規劃"
    fun estTotal(lang: AppLanguage) = if (lang == AppLanguage.EN) "Est. Total" else "預估金額"
    fun quickPresets(lang: AppLanguage) = if (lang == AppLanguage.EN) "Quick Presets (HKD):" else "一鍵常備快捷 (港元)："
    fun editPresets(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit Presets" else "自訂快捷"
    fun searchPlaceholder(lang: AppLanguage) = if (lang == AppLanguage.EN) "Search items or notes..." else "搜尋品項或備註..."
    fun clearSearch(lang: AppLanguage) = if (lang == AppLanguage.EN) "Clear search" else "清除搜尋"

    // Filter Tabs
    fun filterAll(count: Int, lang: AppLanguage) = if (lang == AppLanguage.EN) "All ($count)" else "全部 ($count)"
    fun filterToBuy(count: Int, lang: AppLanguage) = if (lang == AppLanguage.EN) "To Buy ($count)" else "待購買 ($count)"
    fun filterPurchased(count: Int, lang: AppLanguage) = if (lang == AppLanguage.EN) "Purchased ($count)" else "已購買 ($count)"

    // Categories (11 Built-in Categories + User Custom Categories with Icons)
    fun normalizeCategory(category: String, @Suppress("UNUSED_PARAMETER") itemName: String = ""): String {
        return CategoryCatalog.sanitizeCategory(category)
    }

    fun normalizeUnit(unit: String): String {
        val trimmed = unit.trim()
        return when {
            trimmed.equals("kg", ignoreCase = true) -> "公斤"
            trimmed.isEmpty() -> "個"
            else -> trimmed
        }
    }

    fun category(name: String, lang: AppLanguage): String {
        val resolved = CategoryCatalog.sanitizeCategory(name).let {
            if (name.trim() == "全部") "全部" else it
        }
        if (lang == AppLanguage.ZH) return resolved
        return when (resolved) {
            "全部" -> "All"
            "蔬菜" -> "Vegetables"
            "生果" -> "Fruits"
            "肉品" -> "Meat"
            "海鮮" -> "Seafood"
            "飲料" -> "Drinks"
            "零食" -> "Snacks"
            "乾貨" -> "Pantry"
            "調味料" -> "Condiments"
            "日常用品" -> "Household"
            "冷凍" -> "Frozen"
            "其他" -> "Others"
            "生鮮" -> "Fresh Food"
            "日用品" -> "Daily Needs"
            else -> resolved
        }
    }

    fun categoryIcon(
        name: String,
        customIcons: Map<String, String> = CategoryCatalog.customIconRegistry
    ): androidx.compose.ui.graphics.vector.ImageVector {
        return CategoryCatalog.iconForCategory(name, customIcons)
    }

    fun categoryEmoji(name: String): String {
        return when (name.trim()) {
            "全部" -> "🛒"
            "蔬菜", "生鮮" -> "🥬"
            "生果" -> "🍎"
            "肉品" -> "🥩"
            "海鮮" -> "🐟"
            "飲料" -> "☕"
            "零食" -> "🍪"
            "乾貨" -> "📦"
            "調味料" -> "🧂"
            "日常用品", "日用品" -> "🧴"
            "冷凍" -> "❄️"
            "其他", "其它" -> "🏷️"
            else -> "📌"
        }
    }

    fun inlineQuickAddPlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Quick add item (e.g. Milk, Eggs)..." else "快速新增品項（如：鮮奶、番茄）..."

    fun quickAddShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add" else "加入"
    fun spentAmountLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "In Cart" else "已購金額"
    fun remainingBudgetLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Remaining" else "剩餘預算"
    fun overBudgetLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Over Budget" else "超出預算"
    fun allDoneBadge(lang: AppLanguage) = if (lang == AppLanguage.EN) "All Collected!" else "已全數採購！"

    // Voice-to-Text
    fun voiceInputDesc(lang: AppLanguage) = if (lang == AppLanguage.EN) "Voice input" else "語音口述新增"
    fun voiceStopDesc(lang: AppLanguage) = if (lang == AppLanguage.EN) "Stop listening" else "停止聆聽"
    fun voiceListening(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Listening... say items (e.g. Milk, 2 eggs)" else "正在聆聽…請說出商品（如：鮮奶兩盒、蘋果）"
    fun voicePermissionNeeded(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Microphone permission is needed for voice input" else "需要麥克風權限才能使用語音口述新增"
    fun voiceUnavailable(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Speech recognition is not available on this device" else "此裝置暫不支援系統語音辨識服務"
    fun voiceNoSpeech(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Didn't catch that, please try again" else "未能辨識語音內容，請再說一次"
    fun voiceAddedSuccess(summary: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Added by voice: $summary" else "已語音新增：$summary"
    fun voiceDialogFilled(name: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Voice recognized: $name" else "語音已填入：$name"
    // v54.38 語音輸入按鈕 + 語言選擇（粵語 zh-HK／國語 zh-TW／英語 en-US）
    fun voiceInputTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Voice input" else "語音輸入"
    fun voiceInputHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap to speak" else "撳一下開始講嘢"
    fun voiceLanguageTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Choose voice language" else "選擇語音語言"
    fun voiceLanguageNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "If this device doesn't support the chosen language, recognition may fall back to the default language or report an error."
        else "如裝置唔支援所選語言，辨識可能會用返預設語言，或者提示未能辨識。"
    fun voiceLocaleLabel(tag: String, lang: AppLanguage): String = when (tag) {
        "zh-TW" -> if (lang == AppLanguage.EN) "Mandarin" else "國語"
        "en-US" -> if (lang == AppLanguage.EN) "English" else "英語"
        else -> if (lang == AppLanguage.EN) "Cantonese" else "粵語"
    }

    // Units
    fun unit(name: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ZH) {
            return if (name.equals("kg", ignoreCase = true)) "公斤" else name
        }
        return when (name.lowercase()) {
            "個" -> "pcs"
            "隻" -> "pcs"
            "排" -> "pack"
            "瓶" -> "btl"
            "盒" -> "box"
            "包" -> "pack"
            "份" -> "portion"
            "袋" -> "bag"
            "罐" -> "can"
            "條" -> "bar"
            "串" -> "bunch"
            "顆" -> "pcs"
            "克" -> "g"
            "斤" -> "catties"
            "公斤", "kg" -> "kg"
            "磅" -> "lbs"
            else -> name
        }
    }

    // Item card & Expiry
    fun purchasedTag(lang: AppLanguage) = if (lang == AppLanguage.EN) "Bought" else "已購"
    fun createdDate(lang: AppLanguage) = if (lang == AppLanguage.EN) "Created at" else "建立日期"
    fun expiryDateLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Expiry / Reminder Date (Optional)" else "到期 / 提醒日期（選填）"
    fun expiryNotSet(lang: AppLanguage) = if (lang == AppLanguage.EN) "Not set (tap to set reminder)" else "尚未設定（點擊選擇到期提醒）"
    fun selectExpiryDateTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Select Expiry Date" else "選擇到期 / 提醒日期"
    fun deleteListShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Delete List" else "刪除清單"
    fun editListShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit List" else "編輯清單"
    fun checkSupermarket(lang: AppLanguage) = if (lang == AppLanguage.EN) "Check supermarket prices" else "查詢超市價錢"

    // Cheapest nearby store (v54.16)
    fun cheapestNearbyPrefix(lang: AppLanguage) = if (lang == AppLanguage.EN) "Cheapest nearby" else "附近最平"
    fun cheapestNearbyTitle(itemName: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Cheapest nearby — $itemName" else "附近邊間最平 — $itemName"
    fun cheapestBadge(lang: AppLanguage) = if (lang == AppLanguage.EN) "Cheapest" else "最平"
    fun cheapestPriceNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Online chain prices; individual branches may vary slightly"
        else "價錢為連鎖店網上價，個別分店或有差異"
    fun cheapestEnableLocation(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enable location to show nearest branches"
        else "開啟定位，顯示最近分店及距離"
    fun cheapestNoLocationHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No location yet — showing chain prices only"
        else "未有定位，只顯示各連鎖店價錢"
    fun cheapestNoPriceData(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No price data for this item yet" else "呢件貨暫無格價資料"
    fun editItem(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit item" else "編輯項目"
    fun deleteItem(lang: AppLanguage) = if (lang == AppLanguage.EN) "Delete item" else "刪除項目"
    fun decrease(lang: AppLanguage) = if (lang == AppLanguage.EN) "Decrease" else "減少"
    fun increase(lang: AppLanguage) = if (lang == AppLanguage.EN) "Increase" else "增加"

    // Empty state
    fun emptyListTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Your list is empty" else "清單還沒有商品"
    fun emptyListHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap '+' below or use quick presets above to add items!" else "點擊右下角「新增」或上方語音／快捷快速加入！"
    fun noListsYetTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "No shopping lists yet" else "目前沒有任何清單"
    fun noListsYetHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap 'New List' above or 'Add' below to create your first list!" else "請點擊「建立新清單」或「新增」建立您的第一份清單！"
    fun noMatchTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "No matching items found" else "沒有符合條件的項目"
    fun addNewItem(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add" else "新增"

    // Menu and Actions
    fun languageToggle(lang: AppLanguage) = if (lang == AppLanguage.EN) "繁體中文" else "English"
    fun currentLanguageLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Language / 語言" else "語言切換 / Language"
    fun supermarketPriceCheck(lang: AppLanguage) = if (lang == AppLanguage.EN) "Wellcome & PARKnSHOP Prices" else "惠康百佳超市格價"
    fun driveBackup(lang: AppLanguage) = if (lang == AppLanguage.EN) "Google Drive Backup" else "Google Drive 雲端備份"
    fun quickPresetsMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Quick Presets" else "一鍵常備快捷"
    fun searchItemsMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Search Items" else "搜尋商品"
    fun shareList(lang: AppLanguage) = if (lang == AppLanguage.EN) "Share List" else "分享清單"
    fun createListBeforeSharePrompt(lang: AppLanguage) = if (lang == AppLanguage.EN) "Please create a list before sharing" else "請先建立至少一個清單，才能分享清單"
    fun moreOptions(lang: AppLanguage) = if (lang == AppLanguage.EN) "More Options" else "更多選項"
    fun backupRestoreMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Backup & Restore (Local / Cloud)" else "資料備份與還原（手機本機 / 雲端）"
    fun editListMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit List Name & Budget" else "編輯清單名稱與預算"
    fun clearPurchasedMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Clear Purchased Items" else "清除已購買項目"
    fun deleteListMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Delete List" else "刪除清單"
    fun aboutMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "About" else "關於"
    fun signOutMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Sign Out" else "登出"

    // About Dialog
    fun aboutTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "About Remember To Buy" else "關於本應用程式"
    fun aboutVersionLabel(version: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Version $version" else "版本 $version"
    fun aboutIntro(lang: AppLanguage) =
        if (lang == AppLanguage.EN)
            "A smart and practical shopping list app built to make daily grocery shopping faster, organized, and budget-friendly."
        else
            "這是一款專為日常採購設計的智慧「記住買」應用程式，協助您輕鬆規劃預算、追蹤購買進度與即時格價。"
    fun aboutFeaturesHeader(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Key Features" else "主要功能簡介"
    fun aboutFeatures(lang: AppLanguage): List<String> =
        if (lang == AppLanguage.EN) listOf(
            "Multiple lists, color-coded categories & budget tracking",
            "Voice-to-text grocery dictation for hands-free entry",
            "Barcode scanner & photo AI search with instant HK prices",
            "Customizable 1-tap quick presets for essentials",
            "Live HK Wellcome & PARKnSHOP price comparison",
            "Local device & Google Drive backup/restore",
            "Instant Traditional Chinese / English switching"
        ) else listOf(
            "多清單彩色分類管理、數量調節與採購進度追蹤",
            "支援麥克風語音轉文字，快速口述新增購物項目",
            "支援條碼掃描及拍照 AI 辨識，即時搜百佳及惠康價格",
            "自訂一鍵常備快捷鍵，快速加入常買品項",
            "香港惠康與百佳超市即時格價及單價套用",
            "預算上限提醒與預估總金額自動試算",
            "支援手機本機及 Google Drive 雲端備份還原",
            "繁體中文 / English 雙語介面即時切換"
        )
    fun aboutFeedbackHeader(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Feedback" else "意見反映"

    // Dialogs: Common
    fun confirm(lang: AppLanguage) = if (lang == AppLanguage.EN) "Confirm" else "確認"
    fun save(lang: AppLanguage) = if (lang == AppLanguage.EN) "Save" else "儲存"
    fun delete(lang: AppLanguage) = if (lang == AppLanguage.EN) "Delete" else "刪除"
    fun reset(lang: AppLanguage) = if (lang == AppLanguage.EN) "Reset" else "重設"
    fun close(lang: AppLanguage) = if (lang == AppLanguage.EN) "Close" else "關閉"
    // v54.54：全 App 底部獨立「取消」掣改名「關閉」（Strings.cancel 已刪除，全部改用 Strings.close；
    // 「取消全選」「取消修改」等複合詞不受影響）

    // Presets Management
    fun managePresetsTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Custom Quick Presets" else "自訂常備快捷商品"
    fun managePresetsSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap any item to add quickly, or customize your common groceries below."
        else "點擊上方快捷可直接加入購物單。您可在下方編輯、刪除或新增您常買的商品。"
    fun addPresetBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add Preset" else "新增快捷品項"
    fun resetToDefault(lang: AppLanguage) = if (lang == AppLanguage.EN) "Restore" else "恢復"
    fun editPresetTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit Preset Item" else "編輯快捷品項"
    fun newPresetTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "New Preset Item" else "新增快捷品項"
    fun itemName(lang: AppLanguage) = if (lang == AppLanguage.EN) "Item Name" else "商品名稱"
    fun itemCategory(lang: AppLanguage) = if (lang == AppLanguage.EN) "Category" else "分類標籤"
    fun itemUnit(lang: AppLanguage) = if (lang == AppLanguage.EN) "Default Unit" else "預設單位"
    fun estPrice(lang: AppLanguage) = if (lang == AppLanguage.EN) "Est. Price (HK$)" else "預估單價 (HK$)"
    fun selectEmoji(lang: AppLanguage) = if (lang == AppLanguage.EN) "Select Icon" else "選擇圖示"

    // Supermarket Comparison Dialog
    fun supermarketDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "HK Wellcome & PARKnSHOP Live Prices" else "香港惠康 & 百佳 實時比價"
    fun searchSupermarketPlaceholder(lang: AppLanguage) = if (lang == AppLanguage.EN) "Search item in Wellcome / PARKnSHOP..." else "搜尋惠康 / 百佳商品..."
    fun search(lang: AppLanguage) = if (lang == AppLanguage.EN) "Search" else "查詢"
    fun bestPrice(lang: AppLanguage) = if (lang == AppLanguage.EN) "Best Price" else "最抵價"
    fun wellcome(lang: AppLanguage) = if (lang == AppLanguage.EN) "Wellcome" else "惠康超級市場"
    fun parknshop(lang: AppLanguage) = if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳超級市場"
    fun applyPrice(lang: AppLanguage) = if (lang == AppLanguage.EN) "Apply Price" else "套用此價格"
    fun visitOfficial(lang: AppLanguage) = if (lang == AppLanguage.EN) "Visit Store" else "前往官網"
    fun searching(lang: AppLanguage) = if (lang == AppLanguage.EN) "Searching HK supermarkets..." else "正在向惠康與百佳搜尋最新價格..."
    fun noSupermarketResults(lang: AppLanguage) = if (lang == AppLanguage.EN) "No items found in supermarkets" else "未找到相關超市商品"

    // Dialogs: Add/Edit Item
    fun addItemDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add Shopping Item" else "新增購物項目"
    fun editItemDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit Shopping Item" else "編輯購物項目"
    fun itemQuantity(lang: AppLanguage) = if (lang == AppLanguage.EN) "Quantity" else "數量"
    fun unitPrice(lang: AppLanguage) = if (lang == AppLanguage.EN) "Unit Price (HK$)" else "單價 (港幣 HK$)"
    fun notes(lang: AppLanguage) = if (lang == AppLanguage.EN) "Notes (Optional)" else "備註 (選填)"
    fun quickPickFromSupermarket(lang: AppLanguage) = if (lang == AppLanguage.EN) "Compare Supermarkets" else "惠康/百佳比價"
    fun selectTargetListsLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add to Lists * (Multi-select)" else "加入清單 *（可多選）"
    fun selectAtLeastOneListError(lang: AppLanguage) = if (lang == AppLanguage.EN) "Please select at least one list" else "請至少選擇一個清單"
    fun createListFirstPrompt(lang: AppLanguage) = if (lang == AppLanguage.EN) "Please create at least one list before adding items" else "請先建立至少一個清單，才能新增商品項目"
    fun selectAllLists(lang: AppLanguage) = if (lang == AppLanguage.EN) "Select All" else "全選"

    // Storage Inventory
    fun storageInventoryTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Item Storage" else "商品存放數量"
    fun addStorageItemBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add Item" else "新增商品"
    fun addStorageDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add Stored Item" else "新增存放商品"
    fun editStorageDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Edit Stored Item" else "編輯存放商品"
    fun storageItemNameLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Item Name *" else "商品名稱 *"
    fun storageItemNamePlaceholder(lang: AppLanguage) = if (lang == AppLanguage.EN) "e.g. Milk, Rice, Tissue..." else "例如：鮮奶、白米、衛生紙"
    fun storageCategoryLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Category" else "所屬種類"
    fun storageQuantityLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Quantity" else "存放數量"
    fun storageNotesPlaceholder(lang: AppLanguage) = if (lang == AppLanguage.EN) "e.g. Fridge top shelf, Pantry..." else "例如：雪櫃上格、儲物櫃"
    fun storageEmptyTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "No stored items yet" else "尚未記錄任何存放商品"
    fun storageEmptyHint(lang: AppLanguage) = if (lang == AppLanguage.EN) "Tap '+' below to record home stock quantities!" else "點擊右下角「新增商品」開始記錄家中存貨數量！"
    fun storageOutOfStock(lang: AppLanguage) = if (lang == AppLanguage.EN) "Out of stock" else "已用完"
    fun storageAddToCart(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add to Remember To Buy" else "加入記住買"
    fun storageAddedToCartToast(name: String, lang: AppLanguage) = if (lang == AppLanguage.EN) "Added \"$name\" to Remember To Buy" else "已將「$name」加入記住買"

    // Real-time Collaboration
    fun collaborateShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Collaborate" else "多人協力"
    fun collaborateMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Real-Time Collaboration" else "多人協力"
    fun collaborateDialogTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "List Collaboration" else "多人共同協作"
    fun collaboratingBadge(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Shared ($count)" else "協作中 ($count 人)"
    fun joinByCodeTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Join with Invite Code" else "輸入邀請碼加入清單"
    fun inviteCodeHint(lang: AppLanguage) = if (lang == AppLanguage.EN) "Enter invite code" else "輸入邀請碼"
    fun joinNowBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Join List" else "加入協作"
    fun inviteCodeLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Invite Code" else "協作邀請碼"
    fun copyCodeBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Copy Code" else "複製邀請碼"
    fun shareInviteBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Share Invite" else "傳送邀請"
    fun regenerateCodeBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "New Code" else "重設邀請碼"
    fun convertToSharedBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Enable Collaboration on This List" else "將此清單升級為多人即時協作"
    fun createSharedListTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Or Create a New Collaborative List" else "或直接建立新協作清單"
    fun createSharedListBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Create Shared List" else "建立即時協作清單"
    fun membersHeader(count: Int, lang: AppLanguage) = if (lang == AppLanguage.EN) "Collaborators ($count/20)" else "協作成員 ($count/20)"
    fun ownerRoleBadge(lang: AppLanguage) = if (lang == AppLanguage.EN) "Owner" else "建立者"
    fun editorRoleBadge(lang: AppLanguage) = if (lang == AppLanguage.EN) "Editor" else "協作者"
    fun leaveSharedListBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Leave Shared List" else "退出此協作清單"
    fun convertToPrivateBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Switch to Personal Single-User List" else "改為單人操作清單"
    fun convertToPrivateCopyBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Save Copy as Personal List & Leave" else "轉存為單人操作清單並退出"
    fun guestCollabPrompt(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Sign in with Google to create, invite, and sync collaborative shopping lists in real time across devices."
        else "登入 Google 帳號後，即可建立即時協作清單、透過邀請碼邀請家人朋友一起勾選及編輯商品。"
    fun signInToCollabBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Sign in with Google" else "使用 Google 帳號登入並開啟協作"
    fun guestMode(lang: AppLanguage) = if (lang == AppLanguage.EN) "Guest Mode" else "訪客模式"
    fun signInShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Sign in" else "登入"
    fun updatedByLabel(name: String, lang: AppLanguage) = if (lang == AppLanguage.EN) "Edited by $name" else "$name 更新"

    // Photo or Upload Image AI Price Search
    fun imagePriceScanMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Photo / Upload AI Search" else "拍照或上載圖片搜尋"
    fun imagePriceScanDesc(lang: AppLanguage) = if (lang == AppLanguage.EN) "Photo / Upload image for AI price search" else "拍照／上載圖片 AI 辨識搜百佳惠康價"
    fun imageSourcePickerTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Photo or Upload Image AI Search" else "拍照或上載圖片搜尋 / AI 辨識"
    fun imageSourcePickerSubtitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Take a photo or choose an image from your gallery. AI will identify the item and search PARKnSHOP & Wellcome prices." else "選擇即時拍攝商品或從相簿上載圖片，AI 辨識商品後會自動搜尋百佳與惠康即時價錢。"
    fun takePhotoOption(lang: AppLanguage) = if (lang == AppLanguage.EN) "Take Photo" else "拍照搜尋"
    fun uploadImageOption(lang: AppLanguage) = if (lang == AppLanguage.EN) "Upload Image from Gallery" else "從相簿上載圖片"
    fun cameraUnavailableMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "No camera app available on this device" else "此裝置暫未偵測到相機應用程式"
    // v54.45：影相要先有 CAMERA 權限；拒絕就改用相簿上載
    fun cameraPermissionDeniedUseGalleryMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Camera permission denied — please pick an image from your gallery instead" else "未允許相機權限，請改用「從相簿上載圖片」"
    fun imageCompressingTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Optimizing Image..." else "正在最佳化圖片..."
    fun imageCompressingHint(lang: AppLanguage) = if (lang == AppLanguage.EN) "Scaling & compressing photo locally while warming up price search" else "正在本地壓縮圖片並預載超市報價資料"
    fun imageAnalyzingTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "AI Identifying Product..." else "AI 正在快速辨識商品..."
    fun imageAnalyzingHint(lang: AppLanguage) = if (lang == AppLanguage.EN) "Recognizing product & preparing PARKnSHOP/Wellcome price search" else "辨識完成後將即時呈現百佳及惠康價錢"
    fun imageUnrecognizedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Couldn't clearly recognize an item in the image. Please take/upload a clearer product image or enter a keyword manually." else "未能清晰辨識圖片中的商品，請重新拍攝或上載較清晰的貨品包裝／實物圖片，或直接輸入商品名稱搜尋。"
    fun imageRetryBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Retake / Re-upload" else "重新拍照／上載"
    fun imageManualSearchBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Manual Search" else "手動輸入搜尋"
    fun imagePickerUnavailableMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Unable to open image picker on this device" else "此裝置暫時無法開啟圖片選擇器"
    fun imageReadErrorMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Unable to read selected image, please try again" else "無法讀取圖片內容，請再試一次"
    fun applyAndAddToList(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add & Use Price" else "套用並加入清單"
    fun aiDetectedProductPrefix(lang: AppLanguage) = if (lang == AppLanguage.EN) "AI Detected" else "AI 辨識"
    fun debugAppCheckTokenLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Debug App Check Token (Dev Only)" else "測試版 App Check Debug Token"
    fun copyDebugTokenBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Copy Token" else "複製 Token"
    fun debugTokenCopiedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Debug token copied & logged to Logcat" else "已複製 Debug Token（同時已印出至 Logcat）"
    fun suggestedKeywordsLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Suggested keywords:" else "推薦搜尋詞："
    fun autoFallbackSearchBanner(query: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Auto-switched to \"$query\" and found matches" else "已自動改用較通用關鍵字「$query」找到超市商品"

    // Receipt Scan (v54.19 收據掃描入單）
    fun receiptScanMenu(lang: AppLanguage) = if (lang == AppLanguage.EN) "Scan Receipt" else "掃描收據"
    fun receiptSourcePickerTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Scan Receipt" else "掃描收據"
    fun receiptSourcePickerSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Take a photo of a supermarket receipt, or choose one from your gallery. AI will read the items and prices so you can add them to your list."
        else "影張超市收據相，或者由相簿揀一張，AI 會讀出上面嘅商品同價錢，畀你一次過加入清單。"
    fun receiptTakePhotoOption(lang: AppLanguage) = if (lang == AppLanguage.EN) "Take Photo of Receipt" else "影收據相"
    fun receiptUploadImageOption(lang: AppLanguage) = if (lang == AppLanguage.EN) "Choose Receipt from Gallery" else "由相簿揀收據相"
    fun receiptAnalyzingTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "AI Reading Receipt..." else "AI 正在讀取收據..."
    fun receiptAnalyzingHint(lang: AppLanguage) = if (lang == AppLanguage.EN) "Reading store, items and prices from the receipt" else "正在辨識店名、商品同價錢"
    fun receiptScanResultTitle(store: String, lang: AppLanguage) =
        if (store.isBlank()) {
            if (lang == AppLanguage.EN) "Scan Result" else "掃描結果"
        } else if (lang == AppLanguage.EN) "Scan Result — $store" else "掃描結果 — $store"
    fun receiptReviewHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Check the items below — you can edit name, quantity or price, or delete a row."
        else "請覆核以下項目，可以改名、數量、價錢，或者刪除唔要嘅行。"
    fun receiptNeedsReview(lang: AppLanguage) = if (lang == AppLanguage.EN) "Needs review — please fill in the price" else "待覆核 — 請補填價錢"
    fun receiptNoLines(lang: AppLanguage) = if (lang == AppLanguage.EN) "No items to show" else "冇可以顯示嘅項目"
    fun receiptTotalLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Total" else "合計"
    fun receiptSaveToPhone(lang: AppLanguage) = if (lang == AppLanguage.EN) "Save to Phone" else "儲存到手機"
    fun receiptCloudBackup(lang: AppLanguage) = if (lang == AppLanguage.EN) "Cloud Backup" else "雲端備份"
    fun receiptExportPdf(lang: AppLanguage) = if (lang == AppLanguage.EN) "Export PDF" else "輸出 PDF"
    fun receiptShare(lang: AppLanguage) = if (lang == AppLanguage.EN) "Share" else "分享"
    fun receiptPaidPriceNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Prices are recorded as actual paid prices"
        else "價錢已記錄為實付價錢"
    fun receiptAddAllToList(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add All to List" else "全部加入清單"
    // v54.66 掃描結果：加入收據紀錄（唔加清單，只計開支）
    fun receiptAddToRecords(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add to Receipt Records" else "加入收據紀錄"
    fun receiptAddedToRecordsMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Added to receipt records — counted in Monthly Spending"
        else "已加入收據紀錄，計入每月開支統計"
    fun receiptAddToRecordsFailedMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Could not save the receipt record, please try again"
        else "儲存收據紀錄失敗，請再試一次"
    fun receiptHistoryTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Receipt History" else "收據記錄"
    fun receiptNoRecords(lang: AppLanguage) = if (lang == AppLanguage.EN) "No saved receipts yet" else "未有儲存嘅收據"
    fun receiptUnknownStore(lang: AppLanguage) = if (lang == AppLanguage.EN) "Receipt" else "收據"
    fun receiptItemsCount(lang: AppLanguage) = if (lang == AppLanguage.EN) "items" else "項"
    fun receiptDeleteTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Delete this receipt?" else "刪除呢張收據？"
    fun receiptDeleteMessage(store: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This will delete the receipt record and its photo from this phone."
        else "會一併刪除手機入面呢張「${store.ifBlank { "收據" }}」嘅記錄同相片。"
    fun receiptSavedToPhoneMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Receipt saved to phone" else "收據已儲存到手機"
    fun receiptSavedToDownloadsMsg(fileName: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Receipt photo saved to Downloads ($fileName)" else "收據相片已儲存到 Downloads（$fileName）"
    fun receiptDriveUploadedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Receipt backed up to Google Drive" else "收據已備份到 Google Drive"
    fun receiptDriveFailedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Cloud backup failed — receipt is still saved on this phone" else "雲端備份失敗，收據仍然儲存喺手機"
    fun receiptPdfSavedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Choose where to save the PDF" else "請選擇 PDF 儲存位置"
    fun receiptPdfExportedMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "PDF exported" else "PDF 已輸出"
    fun receiptShareUnavailableMsg(lang: AppLanguage) = if (lang == AppLanguage.EN) "Nothing to share yet" else "暫時冇可以分享嘅內容"
    fun receiptAddedToListMsg(added: Int, updated: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Added $added item(s) to the list, updated $updated price(s)"
        else "已加入 $added 項，更新咗 $updated 項價錢"
    fun receiptAddedToListNoListMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please create a list first before adding receipt items" else "請先建立一個清單，先可以加入收據項目"
    fun receiptNoCheckedItemsMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please tick at least one item" else "請至少剔選一項"

    // Custom Categories
    fun addCustomCategoryShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "Custom" else "自訂分類"
    // v54.63：種類選擇視窗底行改名（存貨視窗嗰粒「＋ 自訂分類」chip 唔受影響，照用上面嗰個）
    fun manageAddCategoriesLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Manage/Add Categories" else "管理/新增分類"
    fun addCategoryInlineShort(lang: AppLanguage) = if (lang == AppLanguage.EN) "New" else "自訂"
    fun manageCategoriesTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Custom Categories" else "管理／新增自訂分類"
    // v54.51：篩選器「更多」選擇視窗、管理／新增清單
    fun filterMore(lang: AppLanguage) = if (lang == AppLanguage.EN) "More" else "更多"
    fun categoryPickerTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Choose Category" else "選擇商品種類"
    fun storePickerTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Choose Store" else "選擇商店"
    fun allCategoriesLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "All Categories" else "全部種類"
    fun allStoresLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "All Stores" else "全部商店"
    fun manageListsTitle(lang: AppLanguage) = if (lang == AppLanguage.EN) "Manage Lists" else "管理／新增清單"
    fun manageListsHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap a list to open it. Edit, delete or share it from here."
        else "撳清單名打開佢；喺呢度可以改名、刪除或者多人協力。"
    fun manageCategoriesSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Create custom categories with icons alongside built-in categories." else "除了系統預設分類外，可自訂專屬分類與圖示。"
    fun newCategoryInputLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "New category name" else "輸入新分類名稱"
    fun newCategoryPlaceholder(lang: AppLanguage) = if (lang == AppLanguage.EN) "e.g. Pets, Baby, Bakery" else "例如：寵物用品、母嬰、烘焙材料"
    fun selectCategoryIconLabel(lang: AppLanguage) = if (lang == AppLanguage.EN) "Select Category Icon" else "選擇分類圖示"
    fun addCategoryBtn(lang: AppLanguage) = if (lang == AppLanguage.EN) "Add" else "新增分類"
    fun builtInCategoriesHeader(lang: AppLanguage) = if (lang == AppLanguage.EN) "Built-in Categories" else "系統預設分類"
    fun customCategoriesHeader(lang: AppLanguage) = if (lang == AppLanguage.EN) "My Custom Categories (Tap icon to change)" else "我的自訂分類（點擊圖示可更換）"
    fun noCustomCategoriesHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No custom categories yet. Enter a name and pick an icon above." else "尚未建立任何自訂分類，請在上方輸入名稱並選擇圖示。"

    // Supermarket Price Tracker (PARKnSHOP & Wellcome Deal Tracker)
    fun priceMonitorMenu(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker (PARKnSHOP & Wellcome)" else "商品價格追蹤（百佳・惠康特價）"
    fun priceMonitorShort(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker" else "價格追蹤"
    fun priceMonitorSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Track PARKnSHOP & Wellcome promos and price drops with instant alerts." else "自動追蹤百佳及惠康特價優惠與減價動態，有平即通知並於清單標示。"
    fun trackPromoBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Track Deals" else "追蹤特價"
    fun trackingActiveBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tracking" else "追蹤中"
    fun checkAllDealsNowBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Check Deals Now" else "立即檢查所有特價"
    fun checkingDealsBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Checking..." else "正在檢查..."
    fun priceMonitorBgAlertsLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Background Deal Notifications" else "背景特價通知"
    fun priceMonitorBgAlertsHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Auto-check every 6h & push alert on promo" else "每 6 小時自動檢查並於特價／跌破目標價時發通知"
    fun watchKeywordLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Product or keyword to track" else "輸入追蹤商品或關鍵字"
    fun watchKeywordPlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "e.g. Vita Lemon Tea, Tempo, Milk" else "例如：維他檸檬茶、出前一丁、Tempo 紙巾"
    fun watchTargetPriceLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Target price HK$ (optional)" else "目標提醒價 HK$（可留空）"
    fun addPriceWatchBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Track Item" else "加入追蹤"
    fun quickWatchFromListLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Quick track from your lists:" else "從現有購物清單一鍵追蹤："
    fun emptyPriceWatchTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No tracked products yet" else "尚未設定任何價格追蹤商品"
    fun emptyPriceWatchHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enter a product above or tap 'Track Deals' in Supermarket Price Comparison." else "可在上方輸入商品名稱，或在「超市比價」搜尋商品後點擊「追蹤特價」。"
    fun promoDealTag(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "DEAL" else "特價優惠"
    fun priceDropTag(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "PRICE DROP" else "減價 / 達目標"
    fun viewCompareBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Compare" else "即時比價"
    fun addToListFromWatchBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add to List" else "加入清單"
    fun editWatchBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit" else "修改名稱"
    fun editWatchDialogTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit Tracked Product" else "修改追蹤商品設定"
    fun editWatchKeywordLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Search keyword (Wellcome / PARKnSHOP) *" else "商品搜尋名稱（百佳・惠康關鍵字）*"
    fun editWatchKeywordHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Saves the new keyword and immediately searches Wellcome & PARKnSHOP." else "儲存後會即時以新搜尋名稱查詢百佳及惠康最新價錢。"
    fun editWatchDisplayNameLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Display name (leave blank to auto-match)" else "顯示名稱（選填，留空依搜尋結果自動更新）"
    fun editWatchDisplayNamePlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Optional custom label" else "可留空自動套用超市商品名稱"
    fun saveAndRecheckBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Save & Search" else "儲存並搜尋"
    fun removeWatchBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Remove" else "移除"
    fun dealBannerHeadline(dealCount: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker: $dealCount item(s) on sale!" else "價格追蹤：$dealCount 項追蹤商品有特價／減價！"
    fun watchStatusBanner(watchCount: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker: Tracking $watchCount item(s) • Tap to check deals" else "百佳・惠康價格追蹤（追蹤中 $watchCount 項）• 點擊查看或設定"
    fun watchZeroBanner(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker: Track PARKnSHOP & Wellcome deals" else "百佳・惠康特價追蹤 • 點擊加入商品追蹤與降價通知"
    fun manageWatchesShort(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Manage" else "管理"
    fun tapForDealDetailsHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap for deal details" else "按此查看特價詳情"
    fun dealDetailTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tracked Product Deal Details" else "商品特價資料"
    fun refreshSingleDealBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Refresh Deal" else "更新此商品特價"
    fun openStorePageBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Open Store" else "前往超市"
    fun manageAllWatchesBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "All Tracked" else "管理全部追蹤"

    // Price trend (v54.20) — 價錢走勢：本地累積嘅歷史，只畫已記錄嘅價錢
    fun priceTrendTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Trend" else "價錢走勢"
    fun priceTrendSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price trend · Past 3 months" else "價格走勢 · 過去3個月"
    fun lowestPrice30d(priceText: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Lowest in 30 days: $priceText" else "過去30日最低 $priceText"
    fun currentPricesTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Current Prices" else "目前價格"
    fun alreadyTrackedBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Already Tracking" else "已加入追蹤"
    fun priceTrendNoData(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No price history yet — it starts accumulating after price checks."
        else "暫時未有走勢記錄，查價後會開始累積。"
    fun priceTrendAccumulatingNote(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Building price history: $count data point(s) so far; each price check adds one."
        else "走勢記錄累積中：暫時得 $count 個數據點，每次查價會自動記錄。"
    fun viewTrendDetailsBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "View details" else "查看詳情"

    // OPW history backfill (v54.25) — 消委會歷史價回填
    fun opwBackfillSourceNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN)
            "Historical prices: Consumer Council Online Price Watch (via DATA.GOV.HK); local records accumulate from your price checks."
        else "歷史價錢來源：消費者委員會格價資訊通（經 DATA.GOV.HK）；本地記錄由查價當日起累積"
    fun opwBackfillConsentText(lang: AppLanguage) =
        if (lang == AppLanguage.EN)
            "Download the past 90 days of Consumer Council prices (about 10 MB, one time) to fill in this chart?"
        else "下載消委會過去 90 日價錢（約 10 MB，一次性）嚟補齊走勢圖？"
    fun opwBackfillDownloadBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Download" else "下載回填"
    fun opwBackfillDeclineBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Not now" else "唔使住"
    fun opwBackfillLoading(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Loading Consumer Council price history…"
        else "正在載入消委會歷史價錢…"
    fun opwBackfillLoadBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Load Consumer Council history (about 10 MB)"
        else "載入消委會歷史價錢（約 10 MB）"
    fun opwBackfillUnavailable(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Couldn't load price history right now; will retry next time."
        else "暫時載入唔到歷史價錢，下次開圖再試。"

    // Expiry list (v54.20) — 到期清單
    fun todaySpecialsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Today's Specials" else "今日特價"
    fun todaySpecialsSearchHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Search specials…" else "搜尋特價品…（例如：牛奶）"
    fun todaySpecialsAll(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "All" else "全部"
    fun todaySpecialsLoading(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Loading today's specials…" else "載入緊今日特價…"
    fun todaySpecialsEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No matching specials" else "搵唔到符合嘅特價品"
    fun todaySpecialsLoadFailed(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Couldn't load specials. Check your connection and try again."
        else "載入唔到特價資料，請檢查網絡再試"
    fun todaySpecialsAdded(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Added to list: $name" else "已加入清單：$name"
    fun todaySpecialsSourceNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Source: Consumer Council OPW, updated daily"
        else "資料：消委會 OPW，每日更新"
    // v54.24 關注貨品有特價即通知
    fun watchSpecialsBanner(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "🔔 $count watched item(s) on special today, pinned to top"
        else "🔔 你關注嘅 $count 件今日有特價，已置頂"
    fun watchSpecialsBadge(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "🔔 Watching" else "🔔 關注中"
    fun watchSpecialsNotifyTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Your watched items are on special today!"
        else "你關注嘅貨品今日有特價！"
    // v54.31 關鍵字特價訂閱
    fun keywordSubsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Keyword Special Alerts" else "關鍵字特價訂閱"
    fun keywordSubsHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add a keyword (e.g. coffee, diapers). When today's specials match, they're pinned in the specials list and you get a notification."
        else "加入關鍵字（例如：奶粉、尿片、咖啡）。今日特價有符合嘅商品會置頂顯示，並通知你。"
    fun keywordSubsPlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enter keyword (min. 2 characters)" else "輸入關鍵字（最少 2 個字）"
    fun keywordSubsAdd(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Subscribe" else "訂閱"
    fun keywordSubsEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No keywords yet. Add one above to start getting special alerts."
        else "未有訂閱關鍵字。喺上面加入，之後有特價就會通知你。"
    fun keywordSubsTooShort(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Keyword needs at least 2 characters" else "關鍵字最少要 2 個字"
    fun keywordSubsDuplicate(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Already subscribed" else "已經訂閱咗呢個關鍵字"
    fun keywordSubsTodayCount(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$count today" else "今日 $count 件"
    fun keywordSubsBanner(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "🔔 $count special(s) match your keywords, pinned below"
        else "🔔 有 $count 件特價符合你訂閱嘅關鍵字，已置頂"
    fun keywordSubsBadge(keyword: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "🔔 Subscribed: $keyword" else "🔔 訂閱：$keyword"
    fun keywordSubsNotifyTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Specials match your subscribed keywords!"
        else "你訂閱嘅關鍵字今日有特價！"
    // v54.32 會員卡錢包
    fun walletTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Membership Card Wallet" else "會員卡錢包"
    fun walletHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Store your membership cards here. Tap a card to show its barcode full-screen for the cashier to scan. Cards are stored only on this phone."
        else "將會員卡存喺度，撳卡就會全屏顯示條碼俾收銀掃。卡資料只存喺呢部手機。"
    fun walletEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No cards yet. Add your first membership card below."
        else "未有會員卡，喺下面加入第一張啦。"
    fun walletAddCard(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Card" else "加入會員卡"
    fun walletEditCard(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit Card" else "編輯會員卡"
    fun walletCardName(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Card name (e.g. MoneyBack)" else "卡名（例如：易賞錢）"
    fun walletCardNumber(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Card number / barcode value" else "卡號／條碼內容"
    fun walletScanCard(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan card barcode" else "掃描卡上條碼"
    fun walletFormat(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Barcode format" else "條碼格式"
    fun walletColor(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Card colour" else "卡顏色"
    fun walletSave(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Save" else "儲存"
    fun walletDelete(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Delete" else "刪除"
    fun walletDeleteConfirm(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Delete \"$name\" from your wallet?" else "確定由錢包刪除「$name」？"
    fun walletNameRequired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please enter a card name" else "請輸入卡名"
    fun walletNumberRequired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please enter the card number" else "請輸入卡號"
    fun walletNumberInvalid(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This number doesn't fit the selected format (EAN-13 needs 12–13 digits; Code 128 needs letters/digits/symbols)"
        else "卡號唔符合所選格式（EAN-13 要 12–13 位數字；Code 128 要英文字母／數字／符號）"
    fun walletQrNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "A QR code is generated from the content above. Scan the QR in the membership app, or enter the member ID, then show the generated QR to the cashier."
        else "會按上面內容生成 QR 碼。可以掃描會員 app 入面嘅 QR，或者輸入會員編號，再俾收銀掃生成嘅 QR。"
    // v54.47 動態二維碼（加即時時間戳）
    fun walletDynamicQr(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Dynamic QR (with live timestamp)" else "動態二維碼（加即時時間戳）"
    fun walletDynamicQrNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "When on, the fullscreen QR is regenerated each time it is opened, as \"<number>;<current time in ms>\". Only for QR cards. Whether a shop's scanner accepts it needs testing at the shop."
        else "開咗之後，每次打開全屏二維碼都會重新生成，內容係「卡號;即時時間戳」。只適用於 QR 卡；間舖頭個掃碼器係咪接受，要喺舖頭實測。"
    fun walletRefreshQr(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Refresh QR code" else "刷新二維碼"
    fun walletDynamicQrLive(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This QR is dynamic and changes over time. If it doesn't scan, tap Refresh and try again."
        else "呢個二維碼係動態，會隨時間改變；掃唔到就撳「刷新二維碼」再試。"
    fun walletMoneyBackHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "MoneyBack: scan the QR in the MoneyBack app or enter your 11-digit member ID. If the app QR is dynamic it may expire — for earning points you can also give the cashier your member number/phone; redeeming points needs the MoneyBack app QR."
        else "易賞錢：掃描易賞錢 app 入面嘅 QR，或者輸入 11 位會員編號。如果 app 嘅 QR 係動態，可能會過期——儲分亦可以俾會員編號／電話收銀輸入；兌換積分要用返易賞錢 app 嘅 QR。"
    fun walletYuuHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "yuu: scan the QR in the yuu app or enter your member/mobile number. The yuu QR may refresh dynamically — if it doesn't scan, give the cashier your number to earn points; redeeming needs the yuu app."
        else "yuu：掃描 yuu app 入面嘅二維碼，或者輸入會員號碼／手機號碼。yuu 二維碼可能動態更新，掃唔到就俾號碼收銀儲分；兌換要用返 yuu app。"
    fun walletQrShowHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Show this QR to the cashier to scan. If it doesn't scan, give them the number below."
        else "俾收銀掃呢個 QR；掃唔到就俾下面個號碼佢輸入。"
    fun walletShowHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Show this to the cashier to scan" else "俾收銀掃呢個條碼"
    // v54.44 價錢跌咗即刻通知
    fun priceDropNotifyTitle(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Price dropped: $name" else "價錢跌咗：$name"
    fun priceDropNotifyBody(lang: AppLanguage, chain: String?, oldPrice: String, newPrice: String) =
        if (lang == AppLanguage.EN) {
            val chainText = chain?.takeIf { it.isNotBlank() }?.let { "$it " }.orEmpty()
            "${chainText}HK$$oldPrice → HK$$newPrice"
        } else {
            val chainText = chain?.takeIf { it.isNotBlank() }?.let { "$it " }.orEmpty()
            "${chainText}HK$$oldPrice → HK$$newPrice"
        }
    // v54.44 優惠券到期提醒
    fun couponTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Coupon Expiry Reminders" else "優惠券到期提醒"
    fun couponTabCards(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Cards" else "會員卡"
    fun couponTabCoupons(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Coupons" else "優惠券"
    fun couponHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add coupons manually. You'll be reminded 3 days before and on the expiry day. Coupons are stored only on this phone."
        else "手動加入優惠券，到期前 3 日同到期當日會提醒你。優惠券資料只存喺呢部手機。"
    fun couponEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No coupons yet. Add your first coupon below."
        else "未有優惠券，喺下面加入第一張啦。"
    fun couponAdd(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Coupon" else "加入優惠券"
    fun couponEdit(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit Coupon" else "編輯優惠券"
    fun couponStore(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Store / brand (e.g. PARKnSHOP)" else "商戶／品牌（例如：百佳）"
    fun couponTitleField(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Coupon title (e.g. $20 off $200)" else "優惠券名稱（例如：滿 $200 減 $20）"
    fun couponExpiry(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expiry date" else "到期日"
    fun couponSelectExpiry(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Select expiry date" else "選擇到期日"
    fun couponNotes(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Notes (optional)" else "備註（可唔填）"
    fun couponDeleteConfirm(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Delete coupon \"$name\"?" else "確定刪除優惠券「$name」？"
    fun couponTitleRequired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please enter the coupon title" else "請輸入優惠券名稱"
    fun couponExpiryRequired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please pick the expiry date" else "請選擇到期日"
    fun couponMarkUsed(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Mark as used" else "標示已使用"
    fun couponMarkUnused(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Mark as unused" else "取消已使用"
    fun couponUsed(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Used" else "已使用"
    fun couponExpired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expired" else "已過期"
    fun couponDueText(lang: AppLanguage, daysLeft: Int) =
        if (lang == AppLanguage.EN) {
            when (daysLeft) {
                0 -> "Expires today"
                1 -> "Expires tomorrow"
                else -> "$daysLeft days left"
            }
        } else {
            when (daysLeft) {
                0 -> "今日到期"
                1 -> "聽日到期"
                else -> "仲有 $daysLeft 日到期"
            }
        }
    fun couponNotifyTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Coupons expiring soon!" else "優惠券就快到期！"
    fun couponNotifyLine(lang: AppLanguage, store: String, title: String, kind: String) =
        if (lang == AppLanguage.EN) {
            val name = listOf(store, title).filter { it.isNotBlank() }.joinToString(" ")
            if (kind == "today") "\"$name\" expires today" else "\"$name\" expires in 3 days"
        } else {
            val name = listOf(store, title).filter { it.isNotBlank() }.joinToString(" ")
            if (kind == "today") "「$name」今日到期" else "「$name」3 日後到期"
        }
    fun lowStockTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Low Stock Reminder" else "存貨低水位提醒"
    fun lowStockBannerHeadline(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Low stock: $count item(s) running low"
        else "存貨低水位：$count 項就快用完"
    fun lowStockSample(name: String, quantity: Int, unit: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$name $quantity $unit left" else "$name 剩$quantity$unit"
    fun lowStockAutoAdd(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Auto-add to shopping list" else "自動加入購物清單"
    fun lowStockAutoAddHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "When stock drops to the reminder level, add it to your list automatically"
        else "存貨跌到提醒水平嗰陣，自動加入清單提你補貨"
    fun lowStockThresholdLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Remind at" else "提醒水平"
    fun lowStockRemaining(quantity: Int, unit: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$quantity $unit left" else "剩 $quantity $unit"
    fun lowStockAddToList(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add to list" else "加入清單"
    fun lowStockAdded(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Added to list: $name" else "已加入清單：$name"
    fun lowStockEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No storage items yet. Add some in Storage first."
        else "暫時冇存貨商品，先去「存貨」加啲啦。"
    fun expiryListTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expiry List" else "到期清單"
    fun expiryExpiredSection(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expired" else "已過期"
    fun expirySoonSection(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expiring soon" else "即將到期"
    fun expirySourceList(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "List" else "清單"
    fun expirySourceStorage(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Storage" else "存貨"
    fun expiryDaysLeftLabel(days: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "${days}d left" else "剩 $days 天"
    fun expiryOverdueLabel(days: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expired ${days}d ago" else "已過期 $days 天"
    fun expiryTodayLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Due today" else "今日到期"
    fun expirySampleSoon(name: String, days: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$name in ${days}d" else "$name ${days}日後"
    fun expirySampleToday(name: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$name due today" else "$name 今日到期"
    fun expirySampleExpired(name: String, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$name expired" else "$name 已過期"

    // Barcode Scanner
    fun barcodeScanMenu(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Product Barcode" else "掃描商品條碼"
    fun barcodeScanShort(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Barcode" else "掃描條碼"
    fun barcodeScannerSubtitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Point camera at EAN/UPC/QR barcode, pick a photo, or enter digits manually" else "將鏡頭對準商品條碼（EAN/UPC/QR）、從相簿選圖或手動輸入條碼"
    fun barcodeAimHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Align barcode inside the frame..." else "請將商品條碼對準掃描框內..."
    fun barcodePermissionTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Camera permission needed for live scanning" else "需要相機權限以開啟即時條碼掃描"
    fun barcodePermissionDesc(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Allow camera access to scan barcodes instantly, or choose a barcode photo / type digits below." else "允許相機權限即可即時掃描商品條碼；您亦可選擇從相簿選圖或直接手動輸入條碼。"
    fun grantCameraPermissionBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Allow Camera Scan" else "允許相機掃描"
    fun scanFromGalleryBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan from Photo" else "相簿圖片掃條碼"
    fun manualBarcodeLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Or enter barcode digits" else "或手動輸入條碼編號"
    fun manualBarcodePlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "e.g. 4890008100309" else "例如：4890008100309"
    fun lookupBarcodeBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Lookup" else "查詢"
    fun barcodeLookingUp(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Looking up product & HK supermarket prices..." else "正在查詢商品資料及百佳／惠康即時價錢..."
    fun barcodeFoundTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Product Identified" else "成功識別條碼商品"
    fun barcodeNotFoundTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No database match for this barcode" else "公開資料庫暫未收錄此條碼"
    fun barcodeNotFoundHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "You can type the item name below to add or compare prices, or snap the front package with AI." else "可直接輸入商品名稱加入清單／格價，或改用「拍照 AI 辨識」拍攝貨品正面。"
    fun barcodeItemNameFieldLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Product name (editable)" else "商品名稱（可自行修改）"
    fun barcodeAddToListBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add to List" else "加入購物清單"
    fun barcodeApplyToFormBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Fill Item Form" else "填入目前項目"
    fun barcodeComparePriceBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Compare Prices" else "惠康・百佳比價"
    fun barcodeTrackDealBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Track Deals" else "追蹤特價"
    fun barcodePhotoAiFallbackBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Try Photo AI Recognition" else "改用拍照 AI 辨識包裝"
    fun barcodeScanAgainBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Another" else "重新掃描"
    fun barcodeFlashOnDesc(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Turn on flash" else "開啟補光燈"
    fun barcodeFlashOffDesc(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Turn off flash" else "關閉補光燈"
    fun barcodeNoBarcodeInPhoto(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No barcode detected in the selected photo" else "圖片中未偵測到清晰條碼，請換一張較清晰的圖片"
    fun barcodeLivePricesHeader(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Live Wellcome / PARKnSHOP Matches" else "百佳・惠康即時格價參考"
    fun barcodeAddedToast(name: String, listCount: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Added \"$name\" to $listCount list(s)" else "已將掃描商品「$name」加入 $listCount 個清單"
    fun barcodeFillActionChip(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Barcode" else "掃描條碼填入"
    fun barcodeFillActionSub(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Auto-fill name & HK price" else "自動帶入名稱及格價"

    // Store Map (Hong Kong supermarket chains; v54.27 seven chains)
    fun storeMapMenu(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "HK Store Map" else "超市分店地圖"
    fun storeMapTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "HK Supermarket Map" else "全港超市分店地圖"
    fun storeMapLoading(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Loading HK supermarket branches..." else "正在載入全港超市分店位置..."
    fun storeMapChainFilter(chainTitle: String, count: Int, lang: AppLanguage) =
        "$chainTitle ($count)"
    fun storeMapCountsSummary(total: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$total branches · 7 chains" else "全港共 $total 間分店 · 7 間連鎖"
    fun storeMapAllFilter(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "All ($count)" else "全部 ($count)"
    fun storeMapPnsFilter(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "PARKnSHOP ($count)" else "百佳 ($count)"
    fun storeMapWellcomeFilter(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Wellcome ($count)" else "惠康 ($count)"
    fun storeSearchPlaceholder(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Search area, mall or branch (e.g. Sheung Shui, Tin Shui Wai)" else "搜尋地區、商場或分店（如：上水、天水圍、旺角）"
    fun nearestRecommendationsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Nearest Branches to You" else "根據你的位置推薦最近分店"
    fun locateMeBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "My Location" else "我的位置"
    fun locatingStatus(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Locating..." else "正在定位..."
    fun locationPermissionPrompt(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enable location to show your pin & nearest branches" else "開啟定位即可顯示你的位置及推薦最近分店"
    fun enableLocationBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Locate Now" else "立即定位"
    fun tapMarkerHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tap any map pin to view full address & navigate" else "點擊地圖上的分店標示，查看詳細地址及導航"
    fun navigateGoogleMapsBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Google Maps Navigate" else "Google 地圖導航"
    fun copyAddressBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Copy Address" else "複製地址"
    fun addressCopiedToast(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Branch address copied" else "已複製分店地址"
    fun addressLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Address" else "詳細地址"
    fun resolvingAddressHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Looking up street address..." else "正在查詢街道詳細地址..."
    fun openingHoursLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Hours" else "營業時間"
    fun phoneLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Phone" else "電話"
    fun phoneUnavailable(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Not listed for this branch" else "暫無分店直線資料"
    fun searchResultsCount(count: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$count matching branches" else "找到 $count 間分店"
    fun noMatchingStoresHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No matching stores. Try e.g. Sheung Shui, Tin Shui Wai, Mong Kok." else "找不到相關分店，可試試搜尋「上水」「天水圍」「旺角」等地區"
    fun retryLoadStoresBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Retry" else "重新載入"
    // v54.26 外觀設定（暗黑模式 + 自訂主色）
    fun appearanceTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Appearance" else "外觀設定"
    fun appearanceModeLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Mode" else "模式"
    fun appearanceModeSystem(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "System" else "跟隨系統"
    fun appearanceModeLight(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Light" else "淺色"
    fun appearanceModeDark(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Dark" else "暗黑"
    fun appearanceAccentLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Accent Colour" else "主色（自訂顏色）"
    fun appearancePreviewLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Preview" else "預覽"
    fun appearanceAccentNote(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "The accent colour applies to primary buttons and the top bar. Store and category colours stay unchanged."
        else "主色會用喺主要按鈕同頂欄，百佳藍／惠康紅等牌色唔受影響。"
    // v54.29 每月開支統計（入口：現有頂欄 icon 行新 icon）
    fun expenseTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Monthly Spending" else "每月開支統計"
    fun expenseEmptyTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No receipts yet" else "未有收據記錄"
    fun expenseEmptyHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan a supermarket receipt and your monthly spending will be worked out here automatically."
        else "掃描超市收據之後，每月買餸使咗幾多會喺呢度自動統計。"
    fun expenseScanReceiptBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Receipt" else "掃描收據"
    fun expenseThisMonthLabel(month: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Spent in ${expenseMonthLabel(month, lang)}" else "${month}月買餸已使"
    fun expenseMonthLabel(month: Int, lang: AppLanguage): String =
        if (lang == AppLanguage.EN) {
            listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                .getOrElse(month - 1) { "$month" }
        } else "${month}月"
    fun expenseVsLastMonthUp(pct: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$pct% more than last month" else "比上月多 $pct%"
    fun expenseVsLastMonthDown(pct: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "$pct% less than last month" else "比上月少 $pct%"
    fun expenseVsLastMonthSame(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Same as last month" else "同上月一樣"
    fun expenseNoLastMonth(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No receipts last month to compare" else "上月未有收據，冇得比較"
    fun expenseMonthlyChartTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Last 6 Months" else "最近 6 個月"
    fun expenseStoreShareTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This Month by Store" else "今個月超市比例"
    // v54.59 開支分類統計（圓餅圖＋圖例）
    fun expenseCategoryShareTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This Month by Category" else "今個月開支分類"
    // v54.59 清單分享做圖片
    fun shareListImage(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Share List as Image" else "分享清單圖片"
    fun shareListImageEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This list is empty — nothing to share yet" else "呢張清單係空嘅，暫時冇嘢分享"
    fun shareListImageFailed(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Could not create the share image" else "整唔到分享圖片，請再試一次"
    fun expenseStoreWellcome(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Wellcome" else "惠康"
    fun expenseStoreParknShop(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳"
    fun expenseStoreOther(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Other stores" else "其他商店"
    fun expenseSourceNote(counted: Int, skipped: Int, lang: AppLanguage, manualCounted: Int = 0): String =
        if (lang == AppLanguage.EN) {
            val base = if (manualCounted > 0)
                "Based on $counted scanned receipt(s) and $manualCounted manual entr${if (manualCounted == 1) "y" else "ies"} on this phone"
            else "Based on $counted scanned receipt(s) on this phone"
            if (skipped > 0) "$base; $skipped receipt(s) without a total are not counted."
            else "$base."
        } else {
            val base = if (manualCounted > 0)
                "按手機入面 $counted 張已掃描收據＋$manualCounted 筆手動開支統計"
            else "按手機入面 $counted 張已掃描收據統計"
            if (skipped > 0) "$base；$skipped 張冇總額嘅收據未計入。"
            else "$base。"
        }
    // v54.64 手動輸入開支（計入月結總數，同掃描收據一齊計）
    fun expenseAddManualBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Expense" else "新增開支"
    fun expenseAddManualTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Expense" else "新增開支"
    fun expenseEditManualTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit Expense" else "修改開支"
    fun expenseManualItemLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Item / Description" else "商品／項目名稱"
    fun expenseManualItemInvalid(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please enter an item name" else "請輸入商品／項目名稱"
    fun expenseManualPriceLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price" else "價錢"
    fun expenseManualMarker(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Manual" else "手動"
    fun expenseManualSplit(lang: AppLanguage, receiptText: String, manualText: String) =
        if (lang == AppLanguage.EN) "Receipts $$receiptText + Manual $$manualText"
        else "收據 $$receiptText ＋ 手動 $$manualText"
    fun expenseManualDeleteTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Delete this expense?" else "刪除呢筆開支？"
    fun expenseManualDeleteBody(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This manual entry will be deleted and will no longer count towards your spending."
        else "刪除之後，呢筆手動開支唔會再計入開支統計。"
    // v54.65 新增開支：商店／分類跟返 app 內清單，另有新增入口去管理頁
    fun expenseAddStoreBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Store" else "新增商店"
    fun expenseAddCategoryBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Category" else "新增分類"
    // v54.66 新增開支：分區標題改名＋開支統計加「掃描單據」掣
    fun expenseStoresSectionLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Stores" else "各商店"
    fun expenseCategoriesSectionLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Categories" else "各分類"
    // v54.67 修改收據：分區標題「商戶」改名「全部商店」、「分類」改名「全部分類」（Wong 要求）
    fun expenseAllStoresSectionLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "All Stores" else "全部商店"
    fun expenseAllCategoriesSectionLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "All Categories" else "全部分類"
    // v54.67 修改收據底部掣：「關閉」改名「取消」（Wong 2026-12-19 指定，只限呢個對話框；
    // 其他頁底部掣照舊「關閉」，v54.54 規則不變）
    fun expenseEditReceiptCancelBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Cancel" else "取消"
    fun expenseScanBillBtn(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan Bill" else "掃描單據"
    fun expenseRecordsCount(lang: AppLanguage, receiptCount: Int, manualCount: Int): String =
        if (lang == AppLanguage.EN) {
            when {
                receiptCount > 0 && manualCount > 0 -> "$receiptCount receipt(s) · $manualCount manual"
                manualCount > 0 -> "$manualCount manual entr${if (manualCount == 1) "y" else "ies"}"
                else -> "$receiptCount receipt(s)"
            }
        } else {
            when {
                receiptCount > 0 && manualCount > 0 -> "${receiptCount}張收據 · ${manualCount}筆手動"
                manualCount > 0 -> "${manualCount}筆手動"
                else -> "${receiptCount}張"
            }
        }
    // v54.46 開支統計修改收據（金額／日期／商戶／分類／刪除）
    fun expenseReceiptRecordsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Expense Records" else "開支記錄"
    fun expenseReceiptMonthTitle(year: Int, month: Int, lang: AppLanguage): String =
        if (lang == AppLanguage.EN) "${expenseMonthLabel(month, lang)} $year" else "${year}年${month}月"
    fun expenseEditReceiptTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit Receipt" else "修改收據"
    fun expenseReceiptAmountLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Total" else "總額"
    fun expenseReceiptDateLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Date" else "日期"
    fun expenseReceiptStoreLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Store" else "商戶"
    fun expenseReceiptCategoryLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Category" else "分類"
    fun expenseReceiptCustomLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Custom" else "自訂"
    fun expenseReceiptNoCategory(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Uncategorised" else "未分類"
    fun expenseReceiptNoTotal(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No total" else "冇總額"
    fun expenseReceiptAmountInvalid(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enter an amount greater than 0" else "請輸入大過 0 嘅金額"
    fun expenseReceiptDeleteTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Delete this receipt?" else "刪除呢張收據？"
    fun expenseReceiptDeleteBody(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "The receipt and its photo will be deleted, and it will no longer count towards your spending."
        else "刪除之後，呢張收據同收據相都會刪除，唔會再計入開支統計。"
    fun expenseReceiptCategoryPicks(lang: AppLanguage): List<String> =
        if (lang == AppLanguage.EN) listOf("Groceries", "Household", "Personal care", "Medicine", "Other")
        else listOf("食品雜貨", "日用品", "個人護理", "藥品", "其他")

    // v54.50：四頁式 UI——頁面標題＋底部四入口
    fun pageListTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Shopping List" else "購物清單"
    fun pageDealsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Deals & Prices" else "優惠與價格"
    fun pageToolsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan & Tools" else "掃描與工具"
    fun pageMyTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "My Profile" else "我的資料"
    fun navList(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "List" else "清單"
    fun navDeals(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Prices" else "價格"
    fun navTools(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tools" else "工具"
    fun navMy(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Mine" else "我的"
    fun dealsHighlightTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Today's Top Deal" else "今日優惠重點"
    fun dealsNoDealHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No price drops right now — tap to check all tracked items."
        else "暫時未有降價優惠，撳入去檢查全部追蹤商品。"
    fun dealsDropPercent(pct: Int, lang: AppLanguage) =
        if (lang == AppLanguage.EN) "-$pct%" else "減 $pct%"
    fun toolsSectionTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Common Tools" else "常用工具"
    fun toolsRemindersTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Reminders" else "提醒"
    fun recentUsageTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Recent Activity" else "最近使用紀錄"
    fun recentUsageEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No recent scans yet." else "暫時未有最近使用紀錄。"
    fun recentUsageMore(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "View all receipts" else "睇晒所有收據"
    fun lowStockOkHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Stock levels look fine." else "存貨數量正常。"
    fun myAccountTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Account & Sync" else "帳戶與同步"
    fun myStatsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "My Stats" else "我的數據"
    fun myListsCount(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Lists" else "清單數"
    fun myTrackedCount(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Tracking" else "追蹤數"
    fun mySavedThisMonth(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Saved (tracked)" else "本月慳到"
    fun myMenuTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "My Stuff" else "我的項目"
    fun mySettingsTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Settings" else "設定"
    fun priceSummaryTracking(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Price Tracker" else "價格追蹤"
    fun priceSummaryNoWatches(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No items tracked yet" else "未追蹤任何商品"
    fun searchItemsHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Search items…" else "搜尋商品…"
    fun cheapestNearbyFullTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Cheapest Nearby" else "附近邊間最平"
    fun itemsByStoreTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Items by Store" else "各店舖的商品"

    // v54.58 每月預算上限
    fun budgetTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Monthly Budget" else "每月預算"
    fun budgetSetEntry(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Set a monthly budget" else "設定每月預算"
    fun budgetSetHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Set a monthly cap and we'll warn you at 80% and when you go over."
        else "設定每月上限，去到 80% 同超支嗰陣會提醒你。"
    fun budgetUsedOf(lang: AppLanguage, spent: String, budget: String) =
        if (lang == AppLanguage.EN) "Spent HK$$spent of HK$$budget" else "已使 HK$$spent／預算 HK$$budget"
    fun budgetRemaining(lang: AppLanguage, remaining: String) =
        if (lang == AppLanguage.EN) "HK$$remaining left this month" else "今個月仲剩 HK$$remaining"
    fun budgetOverBy(lang: AppLanguage, over: String) =
        if (lang == AppLanguage.EN) "HK$$over over budget" else "已超支 HK$$over"
    fun budgetEdit(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit budget" else "修改預算"
    fun budgetClear(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Clear budget" else "清除預算"
    fun budgetAmountLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Monthly budget (HK$)" else "每月預算（HK$）"
    fun budgetAmountInvalid(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Enter an amount greater than 0" else "請輸入大過 0 嘅金額"
    fun budgetNotifyNearTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Budget 80% used" else "每月預算用咗 80%"
    fun budgetNotifyOverTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Over your monthly budget" else "已超出每月預算"
    fun budgetNotifyBody(lang: AppLanguage, spent: String, budget: String) =
        if (lang == AppLanguage.EN) "This month you've spent HK$$spent of your HK$$budget budget."
        else "今個月已使 HK$$spent，預算係 HK$$budget。"

    // v54.58 清單範本
    fun templatesTitle(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "List Templates" else "清單範本"
    fun templatesHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "One tap adds the whole set to a list. Items already on the list won't be duplicated."
        else "一撳成套加入清單；清單已經有嘅未買商品唔會重複加入。"
    fun templatesPresetSection(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Preset templates" else "預設範本"
    fun templatesCustomSection(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "My templates" else "我的範本"
    fun templatesCustomEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "No custom templates yet. Save your current list as one below."
        else "未有自訂範本，可以喺下面將目前清單儲存做範本。"
    fun templateItemCount(lang: AppLanguage, count: Int) =
        if (lang == AppLanguage.EN) "$count items" else "$count 項商品"
    fun templateApply(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add to list" else "加入清單"
    fun templateChooseList(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add to which list?" else "加入邊個清單？"
    fun templateAppliedMsg(lang: AppLanguage, added: Int, skipped: Int, listName: String) =
        if (lang == AppLanguage.EN) {
            if (skipped > 0) "Added $added item(s) to \"$listName\" ($skipped already there)"
            else "Added $added item(s) to \"$listName\""
        } else {
            if (skipped > 0) "已加入 $added 項去「$listName」（$skipped 項已經喺清單）"
            else "已加入 $added 項去「$listName」"
        }
    fun templateSaveCurrent(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Save current list as template" else "將目前清單儲存做範本"
    fun templateNameLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Template name" else "範本名稱"
    fun templateNameRequired(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Please enter a template name" else "請輸入範本名稱"
    fun templateCurrentEmpty(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "The current list is empty, nothing to save."
        else "目前清單係空嘅，冇嘢可以儲存。"
    fun templateSavedMsg(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Template \"$name\" saved" else "範本「$name」已儲存"
    fun templateDeleteConfirm(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Delete template \"$name\"?" else "確定刪除範本「$name」？"
    fun templateNoLists(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Create a list first, then apply a template."
        else "請先建立至少一個清單，先至可以套用範本。"
    // v54.65 預設範本可編輯（本地覆寫）＋加入清單時可新增清單
    fun templateEdit(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Edit" else "編輯"
    fun templateEditTitle(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Edit Template: $name" else "編輯範本：$name"
    fun templateAddItem(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Add Item" else "新增商品"
    fun templateResetPreset(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Restore Original" else "還原預設"
    fun templateItemNameLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Item name" else "商品名稱"
    fun templateQuantityLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Qty" else "數量"
    fun templateUnitLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Unit" else "單位"
    fun templateCategoryLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Category" else "分類"
    fun templateEditSavedMsg(lang: AppLanguage, name: String) =
        if (lang == AppLanguage.EN) "Template \"$name\" updated" else "範本「$name」已更新"
    fun templateEditEmptyMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Keep at least one item with a name." else "至少保留一項有名稱嘅商品。"
    fun templateNewList(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "New List" else "新增清單"

    // v54.58 掃收據自動入存貨
    fun receiptAlsoAddToStorage(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Also add to storage" else "同時加入存貨"
    fun receiptAlsoAddToStorageHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Checked items go into household storage. Expiry dates are estimates by category — you can edit them in storage."
        else "已打勾嘅貨會加入家居存貨；到期日係按分類估計，之後可以喺存貨入面改。"
    fun receiptAddedToStorageMsg(lang: AppLanguage, added: Int, updated: Int) =
        if (lang == AppLanguage.EN) "Storage: $added new, $updated topped up (expiry dates are estimates)"
        else "存貨：新增 $added 項、補充 $updated 項（到期日係估計）"
    fun receiptAlreadyAddedToStorageMsg(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "This receipt was already added to storage."
        else "呢張收據已經加入過存貨，唔會重複加入。"

    // v54.58 優惠券掃碼加入
    fun couponCodeLabel(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Coupon barcode / QR (optional)" else "優惠券條碼／二維碼（可唔填）"
    fun couponScanCode(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Scan code" else "掃描條碼"
    fun couponShowCode(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Show code" else "出示條碼"
    fun couponShowCodeHint(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Show this to the cashier to scan."
        else "俾收銀員掃呢個碼就得。"
    fun couponHasCode(lang: AppLanguage) =
        if (lang == AppLanguage.EN) "Has barcode" else "有條碼"
}
