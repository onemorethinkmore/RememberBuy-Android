package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.util.CategoryCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.UUID

/**
 * v54.58 清單範本：一套預先寫好嘅商品，一撳成套加入揀好嘅清單。
 * 預設範本（打邊爐／BBQ／去旅行／搬屋）寫死喺程式入面；
 * 自訂範本（由現有清單儲存）只存喺手機
 * （filesDir/list_templates/templates.json），唔經 Firestore。
 * v54.65：預設範本都可以編輯——改動存做本地覆寫
 * （filesDir/list_templates/preset_overrides.json），顯示／套用時
 * 以覆寫版本為準；刪除覆寫就還原返程式內置原版。
 */
data class TemplateItem(
    val name: String = "",
    val category: String = CategoryCatalog.CATEGORY_OTHER,
    val quantity: Int = 1,
    val unit: String = "個"
)

data class ListTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val items: List<TemplateItem> = emptyList(),
    /** true = 程式內置預設範本（唔可以刪除）；自訂範本存本地 JSON 嗰陣係 false。 */
    val isPreset: Boolean = false
)

object ListTemplatePresets {
    private fun item(name: String, category: String, unit: String = "個", quantity: Int = 1) =
        TemplateItem(name = name, category = category, quantity = quantity, unit = unit)

    val ALL: List<ListTemplate> = listOf(
        ListTemplate(
            id = "preset_hotpot",
            name = "打邊爐",
            isPreset = true,
            items = listOf(
                item("肥牛片", CategoryCatalog.CATEGORY_MEAT, "盒"),
                item("豬肉片", CategoryCatalog.CATEGORY_MEAT, "盒"),
                item("魚蛋", CategoryCatalog.CATEGORY_FROZEN, "包"),
                item("牛丸", CategoryCatalog.CATEGORY_FROZEN, "包"),
                item("蟹柳", CategoryCatalog.CATEGORY_FROZEN, "包"),
                item("生菜", CategoryCatalog.CATEGORY_VEGETABLES, "棵"),
                item("茼蒿", CategoryCatalog.CATEGORY_VEGETABLES, "扎"),
                item("金菇", CategoryCatalog.CATEGORY_VEGETABLES, "包"),
                item("冬菇", CategoryCatalog.CATEGORY_VEGETABLES, "包"),
                item("豆腐", CategoryCatalog.CATEGORY_PANTRY, "盒"),
                item("炸魚皮", CategoryCatalog.CATEGORY_PANTRY, "包"),
                item("烏冬", CategoryCatalog.CATEGORY_PANTRY, "包"),
                item("沙茶醬", CategoryCatalog.CATEGORY_CONDIMENTS, "樽"),
                item("汽水", CategoryCatalog.CATEGORY_DRINKS, "支", quantity = 2)
            )
        ),
        ListTemplate(
            id = "preset_bbq",
            name = "BBQ",
            isPreset = true,
            items = listOf(
                item("雞翼", CategoryCatalog.CATEGORY_MEAT, "包"),
                item("豬扒", CategoryCatalog.CATEGORY_MEAT, "包"),
                item("牛扒", CategoryCatalog.CATEGORY_MEAT, "包"),
                item("腸仔", CategoryCatalog.CATEGORY_FROZEN, "包"),
                item("魚蛋", CategoryCatalog.CATEGORY_FROZEN, "包"),
                item("粟米", CategoryCatalog.CATEGORY_VEGETABLES, "條", quantity = 4),
                item("蕃薯", CategoryCatalog.CATEGORY_VEGETABLES, "個", quantity = 4),
                item("棉花糖", CategoryCatalog.CATEGORY_SNACKS, "包"),
                item("蜜糖", CategoryCatalog.CATEGORY_CONDIMENTS, "樽"),
                item("燒烤叉", CategoryCatalog.CATEGORY_HOUSEHOLD, "包"),
                item("錫紙", CategoryCatalog.CATEGORY_HOUSEHOLD, "卷"),
                item("紙巾", CategoryCatalog.CATEGORY_HOUSEHOLD, "包")
            )
        ),
        ListTemplate(
            id = "preset_travel",
            name = "去旅行",
            isPreset = true,
            items = listOf(
                item("旅行裝洗頭水", CategoryCatalog.CATEGORY_HOUSEHOLD, "支"),
                item("牙刷", CategoryCatalog.CATEGORY_HOUSEHOLD, "支"),
                item("牙膏", CategoryCatalog.CATEGORY_HOUSEHOLD, "支"),
                item("濕紙巾", CategoryCatalog.CATEGORY_HOUSEHOLD, "包"),
                item("充電線", CategoryCatalog.CATEGORY_HOUSEHOLD, "條"),
                item("旅行轉插頭", CategoryCatalog.CATEGORY_HOUSEHOLD, "個"),
                item("拖鞋", CategoryCatalog.CATEGORY_HOUSEHOLD, "對"),
                item("密實袋", CategoryCatalog.CATEGORY_HOUSEHOLD, "盒"),
                item("藥水膠布", CategoryCatalog.CATEGORY_HOUSEHOLD, "盒"),
                item("頸枕", CategoryCatalog.CATEGORY_HOUSEHOLD, "個"),
                item("眼罩", CategoryCatalog.CATEGORY_HOUSEHOLD, "個")
            )
        ),
        ListTemplate(
            id = "preset_moving",
            name = "搬屋",
            isPreset = true,
            items = listOf(
                item("紙箱", CategoryCatalog.CATEGORY_HOUSEHOLD, "個", quantity = 10),
                item("封箱膠紙", CategoryCatalog.CATEGORY_HOUSEHOLD, "卷", quantity = 2),
                item("泡泡紙", CategoryCatalog.CATEGORY_HOUSEHOLD, "卷"),
                item("垃圾袋", CategoryCatalog.CATEGORY_HOUSEHOLD, "包"),
                item("清潔劑", CategoryCatalog.CATEGORY_HOUSEHOLD, "支"),
                item("抹布", CategoryCatalog.CATEGORY_HOUSEHOLD, "包"),
                item("工作手套", CategoryCatalog.CATEGORY_HOUSEHOLD, "對"),
                item("標籤貼紙", CategoryCatalog.CATEGORY_HOUSEHOLD, "包"),
                item("剪刀", CategoryCatalog.CATEGORY_HOUSEHOLD, "把"),
                item("飲用水", CategoryCatalog.CATEGORY_DRINKS, "支", quantity = 2)
            )
        )
    )
}

/**
 * 範本套用純邏輯（唔掂 Android，可單元測試）：
 * 同目標清單入面已有嘅未買商品同名就唔重複加入（計入 skipped），
 * 範本入面自己重複嘅名先合併數量。
 */
object TemplateApplyPlanner {
    data class Plan(val toAdd: List<TemplateItem>, val skippedCount: Int)

    fun normalizeName(name: String): String = name.trim().lowercase()

    fun plan(
        templateItems: List<TemplateItem>,
        existingUnpurchasedNames: Collection<String>
    ): Plan {
        val existing = existingUnpurchasedNames.map { normalizeName(it) }.toSet()
        val merged = LinkedHashMap<String, TemplateItem>()
        for (raw in templateItems) {
            val name = raw.name.trim()
            if (name.isBlank()) continue
            val key = normalizeName(name)
            val prev = merged[key]
            merged[key] = if (prev == null) {
                raw.copy(name = name, quantity = raw.quantity.coerceAtLeast(1))
            } else {
                prev.copy(quantity = prev.quantity + raw.quantity.coerceAtLeast(1))
            }
        }
        val toAdd = merged.values.filter { normalizeName(it.name) !in existing }
        return Plan(toAdd = toAdd, skippedCount = merged.size - toAdd.size)
    }
}

/**
 * v54.65 預設範本編輯純邏輯（唔掂 Android，可單元測試）：
 * 用戶改過嘅預設範本存做「覆寫」清單（id 同內置預設一樣），
 * 顯示時將覆寫嘅商品套返落內置預設（名稱／id／isPreset 以內置為準）。
 */
object PresetTemplateOverrides {
    /** 清理編輯後嘅商品：去空白名、數量至少 1、單位／分類冇填就用預設。 */
    fun sanitizeItems(items: List<TemplateItem>): List<TemplateItem> =
        items.mapNotNull { raw ->
            val name = raw.name.trim()
            if (name.isBlank()) null else TemplateItem(
                name = name,
                category = CategoryCatalog.sanitizeCategory(raw.category),
                quantity = raw.quantity.coerceAtLeast(1),
                unit = raw.unit.trim().ifBlank { "個" }
            )
        }

    /** 內置預設＋本地覆寫合併成實際顯示／套用嘅範本清單。 */
    fun merge(
        presets: List<ListTemplate>,
        overrides: List<ListTemplate>
    ): List<ListTemplate> {
        val byId = overrides.associateBy { it.id }
        return presets.map { preset ->
            val override = byId[preset.id] ?: return@map preset
            val items = sanitizeItems(override.items)
            if (items.isEmpty()) preset else preset.copy(items = items)
        }
    }
}

class ListTemplateStore(context: Context) {
    companion object {
        private const val TAG = "ListTemplateStore"
        const val TEMPLATE_DIR = "list_templates"
        const val TEMPLATE_FILE = "templates.json"
        const val PRESET_OVERRIDES_FILE = "preset_overrides.json"
    }

    private val dir: File = File(context.applicationContext.filesDir, TEMPLATE_DIR)
        .apply { mkdirs() }
    private val file: File get() = File(dir, TEMPLATE_FILE)
    private val overridesFile: File get() = File(dir, PRESET_OVERRIDES_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter<List<ListTemplate>>(
        Types.newParameterizedType(List::class.java, ListTemplate::class.java)
    )

    @Synchronized
    fun loadCustom(): List<ListTemplate> {
        if (!file.exists()) return emptyList()
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
                .map { it.copy(isPreset = false) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load list templates: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    @Synchronized
    fun saveCustom(templates: List<ListTemplate>) {
        try {
            file.writeText(
                adapter.toJson(templates.filterNot { it.isPreset }),
                Charsets.UTF_8
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save list templates: ${e.javaClass.simpleName}")
        }
    }

    /** v54.65：讀用戶改過嘅預設範本覆寫（冇改過就空清單）。 */
    @Synchronized
    fun loadPresetOverrides(): List<ListTemplate> {
        if (!overridesFile.exists()) return emptyList()
        return try {
            adapter.fromJson(overridesFile.readText(Charsets.UTF_8)).orEmpty()
                .filter { it.id.startsWith("preset_") }
                .map { it.copy(isPreset = true) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load preset overrides: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    /** v54.65：儲存一個預設範本嘅編輯版本（覆寫內置原版）。 */
    @Synchronized
    fun savePresetOverride(template: ListTemplate) {
        val items = PresetTemplateOverrides.sanitizeItems(template.items)
        if (items.isEmpty()) return
        val updated = loadPresetOverrides().filterNot { it.id == template.id } +
            template.copy(items = items, isPreset = true)
        writeOverrides(updated)
    }

    /** v54.65：刪除覆寫，還原返內置原版預設範本。 */
    @Synchronized
    fun clearPresetOverride(presetId: String) {
        writeOverrides(loadPresetOverrides().filterNot { it.id == presetId })
    }

    private fun writeOverrides(overrides: List<ListTemplate>) {
        try {
            overridesFile.writeText(adapter.toJson(overrides), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save preset overrides: ${e.javaClass.simpleName}")
        }
    }
}
