package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DEFAULT_PRESETS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalShoppingStoragePresetTest {
    @Test
    fun `missing preset file returns defaults for first launch`() {
        val context = freshContext()
        assertEquals(DEFAULT_PRESETS, LocalShoppingStorage(context).loadPresets())
    }

    @Test
    fun `intentionally empty preset list remains empty`() {
        val context = freshContext()
        val storage = LocalShoppingStorage(context)
        storage.savePresets(emptyList())
        assertTrue(storage.loadPresets().isEmpty())
    }

    private fun freshContext(): Context {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.filesDir.resolve("custom_presets.json").delete()
        return context
    }
}
