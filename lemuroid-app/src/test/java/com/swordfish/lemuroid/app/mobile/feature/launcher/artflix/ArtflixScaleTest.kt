package com.swordfish.lemuroid.app.mobile.feature.launcher.artflix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtflixScaleTest {
    @Test
    fun landscapeScalesByHeight() {
        assertEquals(1f, ArtflixScale.of(960f, 540f).factor, 0.001f)
        assertEquals(411f / 540f, ArtflixScale.of(891f, 411f).factor, 0.001f)
    }

    @Test
    fun portraitScalesByWidthSoItemsKeepTheirSize() {
        assertEquals(ArtflixScale.of(891f, 411f).factor, ArtflixScale.of(411f, 891f).factor, 0.001f)
    }

    @Test
    fun portraitOnlyWhenTallerThanWide() {
        assertTrue(ArtflixScale.isPortrait(411f, 891f))
        assertFalse(ArtflixScale.isPortrait(891f, 411f))
        assertFalse(ArtflixScale.isPortrait(600f, 600f))
    }

    @Test
    fun referenceWidthIsTheScreenInMockupUnits() {
        assertEquals(540f, ArtflixScale.of(411f, 891f).ref(411f), 0.01f)
        assertEquals(960f, ArtflixScale.of(960f, 540f).ref(960f), 0.01f)
    }
}
