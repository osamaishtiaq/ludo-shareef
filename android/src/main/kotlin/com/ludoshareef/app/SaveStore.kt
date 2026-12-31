package com.ludoshareef.app

import android.content.Context
import androidx.core.content.edit
import com.ludoshareef.core.RuleOption
import com.ludoshareef.core.Rules

/** Keeps the unfinished game, if there is one. */
class SaveStore(context: Context) {
    private val prefs = context.getSharedPreferences("game", Context.MODE_PRIVATE)

    fun read(): String? = prefs.getString(KEY, null)
    fun write(save: String?) = prefs.edit { if (save == null) remove(KEY) else putString(KEY, save) }

    private companion object { const val KEY = "save" }
}

/** Choices that outlive a game. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var vibration: Boolean
        get() = prefs.getBoolean(VIBRATION, true)
        set(on) = prefs.edit { putBoolean(VIBRATION, on) }

    /** With two or more people, turn each player's dice towards their side of the table. */
    var facePlayers: Boolean
        get() = prefs.getBoolean(FACE_PLAYERS, true)
        set(on) = prefs.edit { putBoolean(FACE_PLAYERS, on) }

    /** Rules for the next game. */
    var rules: Rules
        get() = RuleOption.entries.fold(Rules()) { rules, option ->
            option.set(rules, prefs.getBoolean(RULE + option.name, option.isOn(rules)))
        }
        set(rules) = prefs.edit {
            for (option in RuleOption.entries) putBoolean(RULE + option.name, option.isOn(rules))
        }

    private companion object {
        const val RULE = "rule."
        const val VIBRATION = "vibration"
        const val FACE_PLAYERS = "facePlayers"
    }
}
