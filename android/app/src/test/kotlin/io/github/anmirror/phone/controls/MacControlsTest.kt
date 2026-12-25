package io.github.anmirror.phone.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MacControlsTest {
    @Test
    fun nothingSavedGivesTheBuiltIns() {
        assertEquals(MacControls.builtIn, MacControls.decode(null))
        assertEquals(MacControls.builtIn, MacControls.decode(""))
    }

    @Test
    fun orderSwitchesAndCustomButtonsSurvive() {
        val mine = assertNotNull(MacControls.custom("c1", "New | note", "n", Mods.COMMAND))
        val buttons = MacControls.move(MacControls.builtIn, 0, 1).map { if (it.id == "lock") it.copy(on = false) else it } + mine
        assertEquals(buttons, MacControls.decode(MacControls.encode(buttons)))
        assertEquals("New   note", mine.name)
    }

    @Test
    fun aBuiltInMissingFromTheSavedTextGoesLast() {
        val got = MacControls.decode("lock|0")
        assertEquals("lock", got.first().id)
        assertEquals(false, got.first().on)
        assertEquals(MacControls.builtIn.size, got.size)
    }

    @Test
    fun badLinesAreDropped() {
        assertEquals(MacControls.builtIn, MacControls.decode("x\nc1|1|999|0|Bad code\nc2|1|3|99|Bad modifiers\nc3|1|3|0|"))
    }

    @Test
    fun movingStopsAtTheEnds() {
        val b = MacControls.builtIn
        assertEquals(b, MacControls.move(b, 0, -1))
        assertEquals(b, MacControls.move(b, b.lastIndex, 1))
        assertEquals(b[1], MacControls.move(b, 0, 1)[0])
    }

    @Test
    fun customNeedsANameAndAKnownKey() {
        assertNull(MacControls.custom("c", " ", "n", 0))
        assertNull(MacControls.custom("c", "Name", "nope", 0))
        assertEquals(49, MacControls.custom("c", "Name", " space ", 0)?.code)
    }

    @Test
    fun everyCodeIsAMacKeyCode() {
        val all = MacControls.builtIn + MacControls.apps.flatMap { it.buttons } +
            listOf(MacControls.volumeDown, MacControls.mute, MacControls.volumeUp, MacControls.previous, MacControls.playPause, MacControls.next)
        assertTrue(all.all { it.code in 0..127 && it.modifiers in 0..31 })
        assertEquals(MacControls.builtIn.size, MacControls.builtIn.map { it.id }.toSet().size)
    }
}
