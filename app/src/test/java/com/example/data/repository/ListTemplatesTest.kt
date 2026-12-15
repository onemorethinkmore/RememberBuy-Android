package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListTemplatesTest {

    @Test
    fun presets_haveFourTemplatesWithItems() {
        assertEquals(4, ListTemplatePresets.ALL.size)
        assertEquals(
            listOf("打邊爐", "BBQ", "去旅行", "搬屋"),
            ListTemplatePresets.ALL.map { it.name }
        )
        assertTrue(ListTemplatePresets.ALL.all { it.isPreset && it.items.isNotEmpty() })
    }

    @Test
    fun plan_skipsExistingUnpurchasedSameName() {
        val template = listOf(
            TemplateItem(name = "肥牛片"),
            TemplateItem(name = "生菜"),
            TemplateItem(name = "汽水")
        )
        val plan = TemplateApplyPlanner.plan(template, listOf("生菜", " 汽水 "))
        assertEquals(listOf("肥牛片"), plan.toAdd.map { it.name })
        assertEquals(2, plan.skippedCount)
    }

    @Test
    fun plan_mergesDuplicatesWithinTemplate() {
        val template = listOf(
            TemplateItem(name = "紙箱", quantity = 5),
            TemplateItem(name = "紙箱", quantity = 5),
            TemplateItem(name = "膠紙")
        )
        val plan = TemplateApplyPlanner.plan(template, emptyList())
        assertEquals(2, plan.toAdd.size)
        assertEquals(10, plan.toAdd.first { it.name == "紙箱" }.quantity)
        assertEquals(0, plan.skippedCount)
    }

    @Test
    fun plan_ignoresBlankNames() {
        val plan = TemplateApplyPlanner.plan(
            listOf(TemplateItem(name = "  "), TemplateItem(name = "牛奶")),
            emptyList()
        )
        assertEquals(listOf("牛奶"), plan.toAdd.map { it.name })
    }

    @Test
    fun presetOverride_replacesItemsKeepsPresetIdentity() {
        val override = ListTemplate(
            id = "preset_hotpot",
            name = "改咗名都唔算",
            items = listOf(TemplateItem(name = " 響鈴 ", category = "乾貨", quantity = 2, unit = "包"))
        )
        val merged = PresetTemplateOverrides.merge(ListTemplatePresets.ALL, listOf(override))
        val hotpot = merged.first { it.id == "preset_hotpot" }
        assertEquals("打邊爐", hotpot.name)
        assertTrue(hotpot.isPreset)
        assertEquals(listOf("響鈴"), hotpot.items.map { it.name })
        // 未改過嘅預設照舊
        assertEquals(
            ListTemplatePresets.ALL.first { it.id == "preset_bbq" }.items,
            merged.first { it.id == "preset_bbq" }.items
        )
    }

    @Test
    fun presetOverride_emptyOrBlankItems_fallsBackToOriginal() {
        val override = ListTemplate(
            id = "preset_bbq",
            name = "BBQ",
            items = listOf(TemplateItem(name = "   "))
        )
        val merged = PresetTemplateOverrides.merge(ListTemplatePresets.ALL, listOf(override))
        assertEquals(
            ListTemplatePresets.ALL.first { it.id == "preset_bbq" }.items,
            merged.first { it.id == "preset_bbq" }.items
        )
    }

    @Test
    fun sanitizeItems_trimsAndDefaults() {
        val cleaned = PresetTemplateOverrides.sanitizeItems(
            listOf(
                TemplateItem(name = " 牛奶 ", category = "", quantity = 0, unit = " "),
                TemplateItem(name = "")
            )
        )
        assertEquals(1, cleaned.size)
        assertEquals("牛奶", cleaned[0].name)
        assertEquals("其他", cleaned[0].category)
        assertEquals(1, cleaned[0].quantity)
        assertEquals("個", cleaned[0].unit)
    }
}
