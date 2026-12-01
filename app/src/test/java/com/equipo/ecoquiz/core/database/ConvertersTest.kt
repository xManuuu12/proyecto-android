package com.equipo.ecoquiz.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `round trip string list conversion`() {
        val original = listOf("Amarillo", "Azul", "Verde", "Orgánico")
        val encoded = converters.fromList(original)
        val decoded = converters.toList(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `empty string converts to empty list`() {
        assertEquals(emptyList<String>(), converters.toList(""))
    }
}
