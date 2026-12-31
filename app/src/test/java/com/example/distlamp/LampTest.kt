package com.example.distlamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LampTest {

    /** Fausse torche : note les ordres reçus et peut simuler une panne. */
    private class FakeTorch : Torch {
        val commands = mutableListOf<Boolean>()
        var isBroken = false

        override fun setEnabled(on: Boolean): Boolean {
            commands += on
            return !isBroken
        }
    }

    private val torch = FakeTorch()
    private val lamp = Lamp(torch)

    @Test
    fun `lamp is off at start and sends no command`() {
        assertFalse(lamp.isOn)
        assertEquals(emptyList<Boolean>(), torch.commands)
    }

    @Test
    fun `true turns on then false turns off`() {
        lamp.update(true)
        assertTrue(lamp.isOn)

        lamp.update(false)
        assertFalse(lamp.isOn)
        assertEquals(listOf(true, false), torch.commands)
    }

    @Test
    fun `missing database value turns the lamp off`() {
        lamp.update(true)
        lamp.update(null)

        assertFalse(lamp.isOn)
        assertEquals(listOf(true, false), torch.commands)
    }

    @Test
    fun `lamp stays shown as off when turning on fails`() {
        torch.isBroken = true
        lamp.update(true)

        assertFalse(lamp.isOn)
    }

    @Test
    fun `lamp stays shown as on when turning off fails`() {
        lamp.update(true)
        torch.isBroken = true
        lamp.update(false)

        assertTrue(lamp.isOn)
    }

    @Test
    fun `change made outside the app is followed without sending a command`() {
        assertTrue(lamp.sync(true))
        assertTrue(lamp.isOn)
        assertTrue(lamp.sync(false))
        assertFalse(lamp.isOn)
        assertEquals(emptyList<Boolean>(), torch.commands)
    }

    @Test
    fun `state already known is not a change`() {
        lamp.update(true)

        assertFalse(lamp.sync(true))
        assertTrue(lamp.isOn)
    }

    @Test
    fun `lamp never turns on without a flash`() {
        val lampWithoutFlash = Lamp(null)
        lampWithoutFlash.update(true)

        assertFalse(lampWithoutFlash.sync(true))
        assertFalse(lampWithoutFlash.hasFlash)
        assertFalse(lampWithoutFlash.isOn)
    }
}
