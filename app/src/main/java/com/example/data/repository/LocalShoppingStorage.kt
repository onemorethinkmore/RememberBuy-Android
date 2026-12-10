package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.backup.model.ShoppingBackupPayload
import com.example.backup.model.ShoppingItemBackup
import com.example.backup.model.ShoppingListBackup
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

class LocalShoppingStorage(val context: Context) {
    private val file = File(context.filesDir, "local_shopping_data.json")
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ShoppingBackupPayload::class.java)

    fun loadData(): Pair<List<ShoppingList>, List<ShoppingItem>> {
        if (!file.exists()) {
            return Pair(emptyList(), emptyList())
        }
        return try {
            val json = file.readText(Charsets.UTF_8)
            val payload = adapter.fromJson(json)
            if (payload != null && payload.lists.isNotEmpty()) {
                var migrated = false
                val lists = payload.lists.map { listBackup ->
                    var list = listBackup.toShoppingList()
                    if (list.name == "日常採買清單" || list.name == "日常採購清單" || list.name == "日常購物清單" || list.name == "日常記住買") {
                        migrated = true
                        list = list.copy(name = "日常清單")
                    }
                    if ((list.id == "local_default_list" || list.name == "日常清單") &&
                        (list.colorHex == "#006C4C" || list.colorHex == "#B67C5E" || list.colorHex == "#1BCBF2")
                    ) {
                        migrated = true
                        list = list.copy(colorHex = "#8B5CF6")
                    }
                    list
                }
                val items = if (payload.items.isEmpty()) {
                    if (migrated) {
                        saveData(lists, emptyList())
                    }
                    emptyList()
                } else {
                    val mappedItems = payload.items.map { it.toShoppingItem() }
                    val categoryMigrated = mappedItems.zip(payload.items).any { (mapped, raw) ->
                        mapped.category != raw.category || mapped.unit != raw.unit
                    }
                    if (migrated || categoryMigrated) {
                        saveData(lists, mappedItems)
                    }
                    mappedItems
                }
                Pair(lists, items)
            } else {
                Pair(emptyList(), emptyList())
            }
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to read local shopping data", e)
            Pair(emptyList(), emptyList())
        }
    }

    fun saveData(lists: List<ShoppingList>, items: List<ShoppingItem>) {
        try {
            val payload = ShoppingBackupPayload(
                version = 1,
                app = "SmartShoppingList",
                exportedAt = System.currentTimeMillis(),
                userId = "guest_user",
                userEmail = "本機離線訪客",
                totalLists = lists.size,
                totalItems = items.size,
                lists = lists.map { ShoppingListBackup.fromShoppingList(it) },
                items = items.map { ShoppingItemBackup.fromShoppingItem(it) }
            )
            val json = adapter.toJson(payload)
            file.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save local shopping data", e)
        }
    }

    private val presetsFile = File(context.filesDir, "custom_presets.json")
    private val presetsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.model.PresetItem::class.java)
    private val presetsAdapter = moshi.adapter<List<com.example.data.model.PresetItem>>(presetsType)

    fun loadPresets(): List<com.example.data.model.PresetItem> {
        if (!presetsFile.exists()) {
            return com.example.data.model.DEFAULT_PRESETS
        }
        return try {
            val json = presetsFile.readText(Charsets.UTF_8)
            val list = presetsAdapter.fromJson(json)
            if (list == null) {
                // A malformed/null file is not the same as an intentionally empty preset list.
                com.example.data.model.DEFAULT_PRESETS
            } else {
                // Keep [] as a valid user choice; do not silently restore defaults.
                val normalized = list.map { p ->
                    p.copy(
                        category = com.example.util.Strings.normalizeCategory(p.category, p.name),
                        unit = com.example.util.Strings.normalizeUnit(p.unit)
                    )
                }
                if (normalized != list) savePresets(normalized)
                normalized
            }
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load presets", e)
            com.example.data.model.DEFAULT_PRESETS
        }
    }

    fun savePresets(presets: List<com.example.data.model.PresetItem>) {
        try {
            val json = presetsAdapter.toJson(presets)
            presetsFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save presets", e)
        }
    }

    private val storeTagsFile = File(context.filesDir, "local_store_tags.json")
    private val storeTagsType = com.squareup.moshi.Types.newParameterizedType(
        List::class.java,
        com.example.data.model.StoreTag::class.java
    )
    private val storeTagsAdapter = moshi.adapter<List<com.example.data.model.StoreTag>>(storeTagsType)

    // null = 尚未建立檔案（用預設店舖）；[] = 用戶刪晒（保留空清單）
    fun loadStoreTags(): List<com.example.data.model.StoreTag>? {
        if (!storeTagsFile.exists()) return null
        return try {
            val json = storeTagsFile.readText(Charsets.UTF_8)
            storeTagsAdapter.fromJson(json)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load store tags", e)
            null
        }
    }

    fun saveStoreTags(tags: List<com.example.data.model.StoreTag>) {
        try {
            val json = storeTagsAdapter.toJson(tags)
            storeTagsFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save store tags", e)
        }
    }

    private val dissolvedStateFile = File(context.filesDir, "local_dissolved_state.json")
    private val dissolvedStateAdapter = moshi.adapter(com.example.data.model.DissolvedStateRecord::class.java)

    fun loadDissolvedState(): com.example.data.model.DissolvedStateRecord {
        if (!dissolvedStateFile.exists()) return com.example.data.model.DissolvedStateRecord()
        return try {
            val json = dissolvedStateFile.readText(Charsets.UTF_8)
            dissolvedStateAdapter.fromJson(json) ?: com.example.data.model.DissolvedStateRecord()
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load dissolved state", e)
            com.example.data.model.DissolvedStateRecord()
        }
    }

    fun saveDissolvedState(state: com.example.data.model.DissolvedStateRecord) {
        try {
            val json = dissolvedStateAdapter.toJson(state)
            dissolvedStateFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save dissolved state", e)
        }
    }

    private val storageItemsFile = File(context.filesDir, "local_storage_items.json")
    private val storageItemsType = com.squareup.moshi.Types.newParameterizedType(
        List::class.java,
        com.example.backup.model.StorageItemBackup::class.java
    )
    private val storageItemsAdapter = moshi.adapter<List<com.example.backup.model.StorageItemBackup>>(storageItemsType)

    fun loadStorageItems(): List<com.example.data.model.StorageItem> {
        if (!storageItemsFile.exists()) return emptyList()
        return try {
            val json = storageItemsFile.readText(Charsets.UTF_8)
            val list = storageItemsAdapter.fromJson(json)
            list?.map { it.toStorageItem() } ?: emptyList()
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load storage items", e)
            emptyList()
        }
    }

    fun saveStorageItems(items: List<com.example.data.model.StorageItem>) {
        try {
            val backupList = items.map { com.example.backup.model.StorageItemBackup.fromStorageItem(it) }
            val json = storageItemsAdapter.toJson(backupList)
            storageItemsFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save storage items", e)
        }
    }

    private val customCategoriesFile = File(context.filesDir, "custom_categories.json")
    private val customCategoriesType = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
    private val customCategoriesAdapter = moshi.adapter<List<String>>(customCategoriesType)

    private val customCategoryIconsFile = File(context.filesDir, "custom_category_icons.json")
    private val customCategoryIconsType = com.squareup.moshi.Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        String::class.java
    )
    private val customCategoryIconsAdapter = moshi.adapter<Map<String, String>>(customCategoryIconsType)

    fun loadCustomCategories(): List<String> {
        if (!customCategoriesFile.exists()) return emptyList()
        return try {
            val json = customCategoriesFile.readText(Charsets.UTF_8)
            customCategoriesAdapter.fromJson(json)
                ?.map { it.trim() }
                ?.filter {
                    it.isNotBlank() &&
                        it != "全部" &&
                        !com.example.util.CategoryCatalog.isBuiltInCategory(it)
                }
                ?.distinct()
                ?: emptyList()
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load custom categories", e)
            emptyList()
        }
    }

    fun saveCustomCategories(categories: List<String>) {
        try {
            val clean = categories
                .map { it.trim().take(20) }
                .filter {
                    it.isNotBlank() &&
                        it != "全部" &&
                        !com.example.util.CategoryCatalog.isBuiltInCategory(it)
                }
                .distinct()
            val json = customCategoriesAdapter.toJson(clean)
            customCategoriesFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save custom categories", e)
        }
    }

    fun loadCustomCategoryIcons(): Map<String, String> {
        if (!customCategoryIconsFile.exists()) return emptyMap()
        return try {
            val json = customCategoryIconsFile.readText(Charsets.UTF_8)
            val loaded = customCategoryIconsAdapter.fromJson(json).orEmpty()
                .mapKeys { it.key.trim() }
                .filter { (cat, iconKey) ->
                    cat.isNotBlank() && com.example.util.CategoryCatalog.isValidIconKey(iconKey)
                }
            com.example.util.CategoryCatalog.syncCustomIcons(loaded)
            loaded
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load custom category icons", e)
            emptyMap()
        }
    }

    fun saveCustomCategoryIcons(icons: Map<String, String>) {
        try {
            val clean = icons
                .mapKeys { it.key.trim().take(20) }
                .filter { (cat, iconKey) ->
                    cat.isNotBlank() && com.example.util.CategoryCatalog.isValidIconKey(iconKey)
                }
            com.example.util.CategoryCatalog.syncCustomIcons(clean)
            val json = customCategoryIconsAdapter.toJson(clean)
            customCategoryIconsFile.writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save custom category icons", e)
        }
    }

    fun loadLanguage(): com.example.util.AppLanguage {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val code = prefs.getString("language_code", "zh") ?: "zh"
        return if (code == "en") com.example.util.AppLanguage.EN else com.example.util.AppLanguage.ZH
    }

    fun saveLanguage(lang: com.example.util.AppLanguage) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("language_code", lang.code).apply()
    }

    // v54.38 語音輸入語言（粵語 zh-HK／國語 zh-TW／英語 en-US，本地 only，記住上次選擇）
    fun loadVoiceLocaleTag(): String {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val tag = prefs.getString("voice_locale_tag", "zh-HK") ?: "zh-HK"
        return if (tag == "zh-TW" || tag == "en-US") tag else "zh-HK"
    }

    fun saveVoiceLocaleTag(tag: String) {
        val valid = if (tag == "zh-TW" || tag == "en-US") tag else "zh-HK"
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("voice_locale_tag", valid).apply()
    }

    // v54.26 外觀設定（模式 + 主色，本地 only）
    fun loadThemeModeName(): String {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        return prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
    }

    fun saveThemeModeName(name: String) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("theme_mode", name).apply()
    }

    fun loadAccentColorArgb(): Int {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        return prefs.getInt("theme_accent_argb", 0xFFFF6B4A.toInt())
    }

    fun saveAccentColorArgb(argb: Int) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putInt("theme_accent_argb", argb).apply()
    }

    private val priceWatchType = com.squareup.moshi.Types.newParameterizedType(
        List::class.java,
        com.example.data.model.PriceWatchStorageEntry::class.java
    )
    private val priceWatchAdapter = moshi.adapter<List<com.example.data.model.PriceWatchStorageEntry>>(priceWatchType)

    private fun priceWatchFile(scopeUid: String): File {
        val safeUid = scopeUid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "guest_user" }
        return File(context.filesDir, "price_watches_$safeUid.json")
    }

    fun loadPriceWatches(scopeUid: String = "guest_user"): List<com.example.data.model.PriceWatchItem> {
        val target = priceWatchFile(scopeUid)
        if (!target.exists()) return emptyList()
        return try {
            val json = target.readText(Charsets.UTF_8)
            priceWatchAdapter.fromJson(json)
                ?.map { it.toPriceWatchItem() }
                ?: emptyList()
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to load price watches for $scopeUid", e)
            emptyList()
        }
    }

    fun savePriceWatches(scopeUid: String = "guest_user", watches: List<com.example.data.model.PriceWatchItem>) {
        try {
            val entries = watches.map { com.example.data.model.PriceWatchStorageEntry.fromPriceWatchItem(it) }
            val json = priceWatchAdapter.toJson(entries)
            priceWatchFile(scopeUid).writeText(json, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("LocalStorage", "Failed to save price watches for $scopeUid", e)
        }
    }

    fun isPriceMonitorNotificationsEnabled(): Boolean {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        return prefs.getBoolean("price_monitor_notifications_enabled", true)
    }

    fun setPriceMonitorNotificationsEnabled(enabled: Boolean) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("price_monitor_notifications_enabled", enabled).apply()
    }

    fun loadLastPriceCheckMillis(): Long {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        return prefs.getLong("last_price_monitor_check_ms", 0L)
    }

    fun saveLastPriceCheckMillis(millis: Long) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_price_monitor_check_ms", millis).apply()
    }

    // v54.24：關注貨品特價通知去重（本地 only，唔同步）
    // 每行 "通知時間毫秒|簽名"；讀寫時清走 14 日前嘅記錄，上限 500 條。
    fun loadNotifiedWatchSpecialSignatures(): Map<String, Long> {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val raw = prefs.getString("watch_special_notified_signatures", "") ?: ""
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        return raw.lineSequence()
            .mapNotNull { line ->
                val sep = line.indexOf('|')
                if (sep <= 0) null
                else {
                    val millis = line.substring(0, sep).toLongOrNull()
                    val signature = line.substring(sep + 1)
                    if (millis == null || signature.isBlank() || millis < cutoff) null
                    else signature to millis
                }
            }
            .toMap()
    }

    fun saveNotifiedWatchSpecialSignatures(signatures: Map<String, Long>) {
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        val kept = signatures.entries
            .filter { it.value >= cutoff }
            .sortedByDescending { it.value }
            .take(500)
        val raw = kept.joinToString("\n") { "${it.value}|${it.key}" }
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("watch_special_notified_signatures", raw).apply()
    }

    // v54.31：關鍵字特價訂閱（本地 only，唔同步）
    // 每行一個關鍵字；讀寫時經 KeywordSpecialsMatcher.normalize 清理。
    fun loadSubscribedKeywords(): List<String> {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val raw = prefs.getString("subscribed_special_keywords", "") ?: ""
        return KeywordSpecialsMatcher.normalize(raw.lines())
    }

    fun saveSubscribedKeywords(keywords: List<String>) {
        val cleaned = KeywordSpecialsMatcher.normalize(keywords)
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("subscribed_special_keywords", cleaned.joinToString("\n")).apply()
    }

    // v54.31：關鍵字特價通知去重（同關注貨一樣：14 日清理，上限 500 條）
    fun loadNotifiedKeywordSpecialSignatures(): Map<String, Long> {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val raw = prefs.getString("keyword_special_notified_signatures", "") ?: ""
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        return raw.lineSequence()
            .mapNotNull { line ->
                val sep = line.indexOf('|')
                if (sep <= 0) null
                else {
                    val millis = line.substring(0, sep).toLongOrNull()
                    val signature = line.substring(sep + 1)
                    if (millis == null || signature.isBlank() || millis < cutoff) null
                    else signature to millis
                }
            }
            .toMap()
    }

    fun saveNotifiedKeywordSpecialSignatures(signatures: Map<String, Long>) {
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        val kept = signatures.entries
            .filter { it.value >= cutoff }
            .sortedByDescending { it.value }
            .take(500)
        val raw = kept.joinToString("\n") { "${it.value}|${it.key}" }
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("keyword_special_notified_signatures", raw).apply()
    }

    // v54.44：價錢下跌即刻通知去重（本地 only，唔同步）
    // key = watch id（冇 id 就用 itemCode|productName）；value = "新價|當日午夜毫秒|通知時間毫秒"。
    // 每行 "key|新價|當日午夜毫秒|通知時間毫秒"；讀寫時清走 90 日前嘅記錄，上限 200 條。
    // 同一件貨同一個新價同一日最多通知一次。
    fun loadNotifiedPriceDrops(): Map<String, String> {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val raw = prefs.getString("price_drop_notified", "") ?: ""
        val cutoff = System.currentTimeMillis() - 90L * 24 * 60 * 60 * 1000
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 4) null
                else {
                    val notifiedAt = parts[3].toLongOrNull()
                    val key = parts[0]
                    val record = "${parts[1]}|${parts[2]}|${parts[3]}"
                    if (notifiedAt == null || key.isBlank() || notifiedAt < cutoff) null
                    else key to record
                }
            }
            .toMap()
    }

    fun saveNotifiedPriceDrops(records: Map<String, String>) {
        val cutoff = System.currentTimeMillis() - 90L * 24 * 60 * 60 * 1000
        val kept = records.entries
            .filter { (_, value) ->
                (value.split("|").getOrNull(2)?.toLongOrNull() ?: 0L) >= cutoff
            }
            .sortedByDescending { (_, value) ->
                value.split("|").getOrNull(2)?.toLongOrNull() ?: 0L
            }
            .take(200)
        val raw = kept.joinToString("\n") { "${it.key}|${it.value}" }
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("price_drop_notified", raw).apply()
    }

    // v54.44：優惠券到期提醒去重（本地 only，唔同步）
    // 每行 "通知時間毫秒|couponId|提醒種類(3d/today)"；讀寫時清走 60 日前嘅記錄，上限 500 條。
    fun loadNotifiedCouponReminders(): Map<String, Long> {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val raw = prefs.getString("coupon_notified_reminders", "") ?: ""
        val cutoff = System.currentTimeMillis() - 60L * 24 * 60 * 60 * 1000
        return raw.lineSequence()
            .mapNotNull { line ->
                val sep = line.indexOf('|')
                if (sep <= 0) null
                else {
                    val millis = line.substring(0, sep).toLongOrNull()
                    val key = line.substring(sep + 1)
                    if (millis == null || key.isBlank() || millis < cutoff) null
                    else key to millis
                }
            }
            .toMap()
    }

    fun saveNotifiedCouponReminders(records: Map<String, Long>) {
        val cutoff = System.currentTimeMillis() - 60L * 24 * 60 * 60 * 1000
        val kept = records.entries
            .filter { it.value >= cutoff }
            .sortedByDescending { it.value }
            .take(500)
        val raw = kept.joinToString("\n") { "${it.value}|${it.key}" }
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("coupon_notified_reminders", raw).apply()
    }
}
