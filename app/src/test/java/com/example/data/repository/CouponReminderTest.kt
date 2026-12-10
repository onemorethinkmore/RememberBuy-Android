package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CouponReminderTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun coupon(expiryDay: Long, used: Boolean = false) = Coupon(
        id = "c1",
        store = "百佳",
        title = "滿 $200 減 $20",
        expiryDateMillis = expiryDay,
        used = used
    )

    @Test
    fun `daysUntilExpiry counts calendar days`() {
        val now = millis(2026, 11, 11)
        assertEquals(3, CouponReminders.daysUntilExpiry(coupon(millis(2026, 11, 14)), now))
        assertEquals(0, CouponReminders.daysUntilExpiry(coupon(millis(2026, 11, 11)), now))
        assertEquals(-1, CouponReminders.daysUntilExpiry(coupon(millis(2026, 11, 10)), now))
    }

    @Test
    fun `daysUntilExpiry is null without an expiry date`() {
        assertNull(CouponReminders.daysUntilExpiry(coupon(0L), millis(2026, 11, 11)))
    }

    @Test
    fun `dueKinds fires 3 days before and on the day only`() {
        val now = millis(2026, 11, 11)
        assertEquals(
            listOf(CouponReminders.KIND_3_DAYS),
            CouponReminders.dueKinds(coupon(millis(2026, 11, 14)), now)
        )
        assertEquals(
            listOf(CouponReminders.KIND_TODAY),
            CouponReminders.dueKinds(coupon(millis(2026, 11, 11)), now)
        )
        assertEquals(emptyList<String>(), CouponReminders.dueKinds(coupon(millis(2026, 11, 12)), now))
        assertEquals(emptyList<String>(), CouponReminders.dueKinds(coupon(millis(2026, 11, 13)), now))
        assertEquals(emptyList<String>(), CouponReminders.dueKinds(coupon(millis(2026, 11, 15)), now))
        assertEquals(emptyList<String>(), CouponReminders.dueKinds(coupon(millis(2026, 11, 10)), now))
    }

    @Test
    fun `dueKinds never fires for used coupons`() {
        val now = millis(2026, 11, 11)
        assertEquals(
            emptyList<String>(),
            CouponReminders.dueKinds(coupon(millis(2026, 11, 14), used = true), now)
        )
        assertEquals(
            emptyList<String>(),
            CouponReminders.dueKinds(coupon(millis(2026, 11, 11), used = true), now)
        )
    }

    @Test
    fun `isExpired and isActive agree`() {
        val now = millis(2026, 11, 11)
        val expired = coupon(millis(2026, 11, 10))
        assertTrue(CouponReminders.isExpired(expired, now))
        assertFalse(CouponReminders.isActive(expired, now))

        val active = coupon(millis(2026, 11, 11))
        assertFalse(CouponReminders.isExpired(active, now))
        assertTrue(CouponReminders.isActive(active, now))

        val used = coupon(millis(2026, 11, 14), used = true)
        assertFalse(CouponReminders.isActive(used, now))
    }
}
