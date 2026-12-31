package com.ludoshareef.app

import com.ludoshareef.core.Event
import org.junit.Assert.*
import org.junit.Test

class HapticsTest {
    /** Player 0 is a person, 1 and 2 are computers. */
    private fun feel(event: Event) = hapticFor(event) { it == 0 }

    @Test fun `each moment of a person's turn has its own feel`() {
        val moments = listOf(
            Event.Rolled(0, 3), Event.Rolled(0, 6), Event.Captured(by = 0, player = 1, token = 0, from = 5),
            Event.TurnBurned(0), Event.ReachedHome(0, 1), Event.PlayerFinished(0, 1),
        ).map(::feel)
        assertEquals(Haptic.entries, moments)
    }

    @Test fun `computers only vibrate the phone when they capture a person`() {
        assertNull(feel(Event.Rolled(1, 6)))
        assertNull(feel(Event.TurnBurned(1)))
        assertNull(feel(Event.ReachedHome(1, 0)))
        assertNull(feel(Event.PlayerFinished(1, 1)))
        assertNull(feel(Event.Captured(by = 1, player = 2, token = 0, from = 5)))
        assertEquals(Haptic.KILL, feel(Event.Captured(by = 1, player = 0, token = 0, from = 5)))
    }

    @Test fun `moving and finishing second stay quiet`() {
        assertNull(feel(Event.Moved(0, 0, listOf(1, 2, 3))))
        assertNull(feel(Event.PlayerFinished(0, 2)))
    }

    @Test fun `every pattern pairs each length with a valid strength`() {
        for (haptic in Haptic.entries) {
            assertEquals(haptic.name, haptic.timings.size, haptic.strengths.size)
            assertTrue(haptic.strengths.all { it in 0..255 })
        }
    }
}
