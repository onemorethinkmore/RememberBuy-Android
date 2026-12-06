package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageUploadHelperTest {

    @Test
    fun computeScaledDimensions_scalesLandscapePreservingAspectRatio() {
        val (w, h) = ImageUploadHelper.computeScaledDimensions(4000, 3000, maxEdge = 1280)
        assertEquals(1280, w)
        assertEquals(960, h)
    }

    @Test
    fun computeScaledDimensions_scalesPortraitPreservingAspectRatio() {
        val (w, h) = ImageUploadHelper.computeScaledDimensions(3024, 4032, maxEdge = 1280)
        assertEquals(960, w)
        assertEquals(1280, h)
    }

    @Test
    fun computeScaledDimensions_doesNotUpscaleSmallImage() {
        val (w, h) = ImageUploadHelper.computeScaledDimensions(800, 600, maxEdge = 1280)
        assertEquals(800, w)
        assertEquals(600, h)
    }

    @Test
    fun computeScaledDimensions_keepsExactMaxEdgeUntouched() {
        val (w, h) = ImageUploadHelper.computeScaledDimensions(1280, 720, maxEdge = 1280)
        assertEquals(1280, w)
        assertEquals(720, h)
    }

    @Test
    fun formatSizeKb_formatsKbAndMb() {
        assertEquals("512.0 KB", ImageUploadHelper.formatSizeKb(512L * 1024L))
        assertEquals("2.50 MB (2560 KB)", ImageUploadHelper.formatSizeKb(2560L * 1024L))
    }

    @Test
    fun compressionDefaults_preserve1280pxAndQuality78Contract() {
        assertEquals(1280, ImageUploadHelper.MAX_LONG_EDGE_PX)
        assertEquals(78, ImageUploadHelper.DEFAULT_JPEG_QUALITY)
        assertEquals(800 * 1024L, ImageUploadHelper.TARGET_MAX_BYTES)
    }
}
