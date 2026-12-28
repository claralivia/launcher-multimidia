package dev.claralivia.launcher.obd

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ElmParserTest {
    @Test
    fun `reads the data bytes after the header, ignoring spaces and line breaks`() {
        assertArrayEquals(intArrayOf(0x1A, 0xF8), ElmParser.data("41 0C 1A F8\r", "410C", 2))
    }

    @Test
    fun `returns null when the car does not support the parameter`() {
        assertNull(ElmParser.data("NO DATA", "410C", 2))
        assertNull(ElmParser.data("41 0C 1A", "410C", 2))
    }

    @Test
    fun `reads the battery voltage`() {
        assertEquals(13.9, ElmParser.voltage("13.9V")!!, 0.001)
        assertNull(ElmParser.voltage("?"))
    }

    @Test
    fun `decodes stored trouble codes`() {
        assertEquals(listOf("P0301", "P0420"), ElmParser.troubleCodes("43 02 03 01 04 20"))
    }

    @Test
    fun `reports no trouble codes as an empty list`() {
        assertEquals(emptyList<String>(), ElmParser.troubleCodes("43 00"))
        assertEquals(emptyList<String>(), ElmParser.troubleCodes("NO DATA"))
        assertNull(ElmParser.troubleCodes("BUS ERROR"))
    }
}
