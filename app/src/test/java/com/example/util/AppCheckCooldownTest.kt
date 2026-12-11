package com.example.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v54.45: App Check 換 token 失敗後要有冷卻期，唔好短時間內重複打去 Firebase
 * （否則會撞正 "Too many attempts" 限流）。
 */
class AppCheckCooldownTest {

    @Test
    fun shouldSkipAppCheckRetry_noPreviousFailure_neverSkips() {
        assertFalse(shouldSkipAppCheckRetry(lastFailureAtMs = 0L, nowMs = 10_000L))
    }

    @Test
    fun shouldSkipAppCheckRetry_recentFailure_skips() {
        assertTrue(shouldSkipAppCheckRetry(lastFailureAtMs = 1_000L, nowMs = 20_000L))
    }

    @Test
    fun shouldSkipAppCheckRetry_failureOlderThanCooldown_retries() {
        // 預設冷卻 30 秒：失敗發生喺 1 秒，宜家 31 秒之後 → 可以再試
        assertFalse(shouldSkipAppCheckRetry(lastFailureAtMs = 1_000L, nowMs = 31_001L))
    }

    @Test
    fun shouldSkipAppCheckRetry_exactlyAtCooldownBoundary_retries() {
        assertFalse(shouldSkipAppCheckRetry(lastFailureAtMs = 1_000L, nowMs = 31_000L))
    }

    @Test
    fun shouldSkipAppCheckRetry_customCooldown_respected() {
        assertTrue(shouldSkipAppCheckRetry(lastFailureAtMs = 1_000L, nowMs = 5_000L, cooldownMs = 10_000L))
        assertFalse(shouldSkipAppCheckRetry(lastFailureAtMs = 1_000L, nowMs = 11_001L, cooldownMs = 10_000L))
    }
}
