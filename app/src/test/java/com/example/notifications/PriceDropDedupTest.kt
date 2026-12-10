package com.example.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PriceDropDedupTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `no record means notify`() {
        assertTrue(
            PriceDropDedup.shouldNotify(emptyMap(), "w1", 18.0, millis(2026, 11, 11))
        )
    }

    @Test
    fun `same drop same day does not notify again`() {
        val now = millis(2026, 11, 11, 10)
        val laterSameDay = millis(2026, 11, 11, 18)
        val existing = mapOf("w1" to PriceDropDedup.recordValue(18.0, now))
        assertFalse(PriceDropDedup.shouldNotify(existing, "w1", 18.0, laterSameDay))
    }

    @Test
    fun `same drop next day may notify again`() {
        val now = millis(2026, 11, 11, 10)
        val nextDay = millis(2026, 11, 12, 10)
        val existing = mapOf("w1" to PriceDropDedup.recordValue(18.0, now))
        assertTrue(PriceDropDedup.shouldNotify(existing, "w1", 18.0, nextDay))
    }

    @Test
    fun `further drop same day notifies again`() {
        val now = millis(2026, 11, 11, 10)
        val laterSameDay = millis(2026, 11, 11, 18)
        val existing = mapOf("w1" to PriceDropDedup.recordValue(18.0, now))
        assertTrue(PriceDropDedup.shouldNotify(existing, "w1", 15.5, laterSameDay))
    }

    @Test
    fun `different watch is independent`() {
        val now = millis(2026, 11, 11, 10)
        val existing = mapOf("w1" to PriceDropDedup.recordValue(18.0, now))
        assertTrue(PriceDropDedup.shouldNotify(existing, "w2", 18.0, now))
    }

    @Test
    fun `formatHkPrice trims trailing zeros`() {
        assertEquals("18", PriceDropDedup.formatHkPrice(18.0))
        assertEquals("18.5", PriceDropDedup.formatHkPrice(18.5))
        assertEquals("18.9", PriceDropDedup.formatHkPrice(18.9))
    }
}
