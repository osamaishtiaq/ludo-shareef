package com.ludoshareef.core

import kotlin.test.*

class TableLayoutTest {
    private val sizes = listOf(
        412 to 915, 360 to 640, 915 to 412, 640 to 360, 841 to 701, 701 to 841,
        800 to 1280, 1280 to 800, 1440 to 900, 700 to 700,
    ).map { it.first.toDouble() to it.second.toDouble() }

    private fun overlap(a: Area, b: Area) =
        a.x < b.right - 0.01 && b.x < a.right - 0.01 && a.y < b.bottom - 0.01 && b.y < a.bottom - 0.01

    private fun check(name: String, w: Double, h: Double, a: Arrangement) {
        val all = listOf(a.board, a.menu) + a.stations
        for (area in all) assertTrue(
            area.x >= -0.01 && area.y >= -0.01 && area.right <= w + 0.01 && area.bottom <= h + 0.01, "$name: $area is off screen",
        )
        for (i in all.indices) for (j in 0 until i) assertFalse(overlap(all[i], all[j]), "$name: ${all[i]} overlaps ${all[j]}")
    }

    @Test fun nothing_overlaps_or_leaves_the_screen() {
        for ((w, h) in sizes) check("$w x $h", w, h, TableLayout.arrange(w, h))
        val table = TableLayout.arrange(701.0, 841.0, Fold(true, 410.0, 431.0))
        val book = TableLayout.arrange(841.0, 701.0, Fold(false, 410.0, 431.0))
        check("tabletop", 701.0, 841.0, table)
        check("book", 841.0, 701.0, book)
    }

    @Test fun the_board_fills_the_short_side() {
        assertTrue(TableLayout.arrange(841.0, 701.0).board.width >= 680)
        for ((w, h) in sizes) {
            val short = minOf(w, h)
            val board = TableLayout.arrange(w, h).board.width
            assertTrue(board >= short * 0.95 || maxOf(w, h) - board <= 144.01, "$w x $h: board is only $board")
        }
    }

    @Test fun stations_sit_beside_their_own_corner() {
        for ((w, h) in sizes) {
            val a = TableLayout.arrange(w, h)
            a.stations.forEachIndexed { corner, s ->
                assertEquals(corner == 0 || corner == 3, s.x + s.width / 2 < w / 2, "$w x $h corner $corner")
                assertEquals(corner < 2, s.y + s.height / 2 < h / 2, "$w x $h corner $corner")
            }
        }
    }

    @Test fun dice_are_big_enough_to_tap_in_every_direction() {
        for ((w, h) in sizes) for (s in TableLayout.arrange(w, h).stations) {
            val least = if (minOf(w, h) <= 360) 42.0 else 48.0
            for ((sw, sh) in listOf(s.width to s.height, s.height to s.width)) {
                val die = TableLayout.station(sw, sh, 3).die
                assertTrue(die >= least, "$w x $h, station $sw x $sh: $die")
            }
        }
    }

    @Test fun a_long_bank_still_fits() {
        assertEquals(listOf(6, 6, 3).map { BankDie(it, 1) }, bankDice(listOf(6, 6, 3)))
        assertEquals(listOf(BankDie(6, 3), BankDie(3, 1)), bankDice(listOf(6, 6, 3, 6)))
        for ((w, h) in sizes) for (s in TableLayout.arrange(w, h).stations) for (dice in 1..7) {
            for ((sw, sh) in listOf(s.width to s.height, s.height to s.width)) {
                val layout = TableLayout.station(sw, sh, dice)
                val lines = (dice + layout.perLine - 1) / layout.perLine
                val wide = layout.perLine * (layout.die + 4) + if (layout.shape == StationShape.ROW) TableLayout.IDENTITY_WIDTH * layout.identity else 0.0
                val high = lines * (layout.die + 4) + if (layout.shape == StationShape.ROW) 0.0 else TableLayout.IDENTITY_HEIGHT * layout.identity
                assertTrue(TableLayout.IDENTITY_WIDTH * layout.identity <= sw && wide <= sw + 4 && high <= sh + 4, "$dice dice overflow $sw x $sh: $layout")
                assertTrue(layout.die >= 30, "$dice dice in $sw x $sh are only ${layout.die}")
            }
        }
    }

    @Test fun the_player_and_medal_grow_where_there_is_room() {
        val phone = TableLayout.arrange(412.0, 915.0).stations[2]
        assertTrue(TableLayout.station(phone.width, phone.height, 1).identity >= 1.5)
        val tablet = TableLayout.arrange(1280.0, 800.0).stations[2]
        assertEquals(1.8, TableLayout.station(tablet.width, tablet.height, 1).identity)
        // The same all through a turn.
        assertEquals(1, (1..7).map { TableLayout.station(phone.width, phone.height, it).identity }.toSet().size)
    }

    @Test fun a_fold_keeps_the_board_on_one_side() {
        val table = TableLayout.arrange(701.0, 841.0, Fold(true, 410.0, 431.0))
        assertTrue(table.isSplit && table.board.bottom <= 410 && table.stations.all { it.y >= 431 })
        val book = TableLayout.arrange(841.0, 701.0, Fold(false, 410.0, 431.0))
        assertTrue(book.isSplit && book.board.right <= 410 && book.stations.all { it.x >= 431 })
        assertFalse(TableLayout.arrange(400.0, 420.0, Fold(true, 250.0, 250.0)).isSplit)
    }
}
