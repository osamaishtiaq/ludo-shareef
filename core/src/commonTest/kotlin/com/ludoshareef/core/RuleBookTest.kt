package com.ludoshareef.core

import kotlin.test.*

class RuleBookTest {
    @Test fun each_option_changes_one_rule_and_back() {
        for (option in RuleOption.entries) {
            val off = option.set(Rules(), false)
            assertTrue(option.isOn(Rules()) && !option.isOn(off), option.name)
            for (other in RuleOption.entries) if (other != option) assertTrue(other.isOn(off), "${option.name} changed ${other.name}")
            assertEquals(Rules(), option.set(off, true))
        }
    }

    @Test fun how_to_play_changes_with_every_option() {
        val texts = (0 until 32).map { mix ->
            RuleBook.describe(RuleOption.entries.foldIndexed(Rules()) { i, r, o -> o.set(r, mix shr i and 1 == 0) })
        }
        // Without the need for a kill, the lap option changes nothing: 16 texts with it and 8 without.
        assertEquals(24, texts.toSet().size)
        assertEquals(listOf(RuleOption.LAP), RuleOption.entries.filter { it.needs != null })
    }

    @Test fun wording_suits_children() {
        val texts = RuleOption.entries.flatMap { listOf(it.title, it.on, it.off) } + (0 until 32).flatMap { mix ->
            RuleBook.describe(RuleOption.entries.foldIndexed(Rules()) { i, r, o -> o.set(r, mix shr i and 1 == 0) })
                .flatMap { listOf(it.title, it.body) }
        }
        assertTrue(texts.none { "kill" in it.lowercase() }, "say capture, not kill")
    }

    @Test fun how_to_play_says_what_is_in_use() {
        fun body(rules: Rules) = RuleBook.describe(rules).joinToString(" ") { "${it.title}. ${it.body}" }
        assertTrue("keep going round" in body(Rules()))
        assertTrue("wait on the last square" in body(Rules(lapWithoutKill = false)))
        assertTrue("Stacks are not safe" in body(Rules(stacksAreSafe = false)))
        assertTrue("Only a six gives another roll" in body(Rules(bonusRollOnCapture = false, bonusRollOnHome = false)))
        assertFalse("capture a piece or" in body(Rules(bonusRollOnCapture = false)))
    }
}
