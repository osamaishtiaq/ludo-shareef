package com.ludoshareef.app.ui

import org.junit.Assert.*
import org.junit.Test

class GameLayoutTest {
    @Test fun `portrait phones and tablets put controls below`() {
        for ((w, h) in listOf(412f to 915f, 360f to 640f, 800f to 1280f)) {
            val layout = chooseLayout(w, h)
            assertFalse("$w x $h", layout.isBeside)
            assertTrue(layout.board <= w && layout.board + 262 <= h)
        }
    }

    @Test fun `wide and nearly square screens put controls beside`() {
        for ((w, h) in listOf(915f to 412f, 841f to 701f, 1280f to 800f)) {
            val layout = chooseLayout(w, h)
            assertTrue("$w x $h", layout.isBeside)
            assertTrue(layout.board <= h && layout.board + layout.panel <= w)
        }
    }

    @Test fun `tabletop keeps the board above the hinge`() {
        val layout = chooseLayout(701f, 841f, Fold(isHorizontal = true, start = 410f, end = 431f))
        assertFalse(layout.isBeside)
        assertTrue(layout.board <= 410f)
        assertEquals(431f, layout.splitEnd)
    }

    @Test fun `book keeps the board on one side of the hinge`() {
        val layout = chooseLayout(841f, 701f, Fold(isHorizontal = false, start = 410f, end = 431f))
        assertTrue(layout.isBeside)
        assertTrue(layout.board <= 410f)
        assertTrue(431f + layout.panel <= 841f)
    }

    @Test fun `a fold that leaves no room for controls is ignored`() {
        assertNull(chooseLayout(400f, 420f, Fold(isHorizontal = true, start = 250f, end = 250f)).splitStart)
    }
}
