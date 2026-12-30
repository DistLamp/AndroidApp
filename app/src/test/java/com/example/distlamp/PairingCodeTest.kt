package com.example.distlamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingCodeTest {

    @Test
    fun `generated codes match the database rules`() {
        // Même expression que dans firebase/database.rules.json
        val expected = Regex("^[A-HJ-NP-Z2-9]{8}$")
        repeat(1_000) {
            val code = PairingCode.generate()
            assertTrue(code, expected.matches(code))
        }
    }

    @Test
    fun `alphabet has no duplicates nor ambiguous characters`() {
        assertEquals(32, PairingCode.ALPHABET.toSet().size)
        assertTrue(PairingCode.ALPHABET.none { it in "IO01" })
    }

    @Test
    fun `generated codes are different`() {
        assertEquals(1_000, List(1_000) { PairingCode.generate() }.toSet().size)
    }

    @Test
    fun `format splits the code in two`() {
        assertEquals("K7QF-3MXP", PairingCode.format("K7QF3MXP"))
    }
}
