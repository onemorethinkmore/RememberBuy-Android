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
}
