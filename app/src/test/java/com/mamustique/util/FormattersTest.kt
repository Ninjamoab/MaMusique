package com.mamustique.util

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class FormattersTest {
    private lateinit var previousLocale: Locale

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun `formats short and long durations`() {
        assertEquals("0:00", Formatters.duration(0L))
        assertEquals("1:05", Formatters.duration(65_000L))
        assertEquals("1:01:05", Formatters.duration(3_665_000L))
    }

    @Test
    fun `formats bitrate and speed`() {
        assertEquals("320 kbit/s", Formatters.bitrate(320_000))
        assertEquals("Bitrate inconnu", Formatters.bitrate(0))
        assertEquals("1.25x", Formatters.speed(1.25f))
    }
}
