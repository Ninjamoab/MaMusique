package com.mamustique.util

import com.mamustique.data.model.AppSettings
import com.mamustique.data.model.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SettingsTest {
    @Test
    fun `vibe dark palette is the default`() {
        val settings = AppSettings()
        assertEquals(AppTheme.DARK, settings.theme)
        assertFalse(settings.dynamicColors)
    }
}
