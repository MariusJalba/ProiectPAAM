package com.example.demo2

import android.content.Context
import android.content.SharedPreferences

class NotesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("voice_notes", Context.MODE_PRIVATE)

    fun addNote(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return

        val timestamp = System.currentTimeMillis()
        val key = "note_$timestamp"

        prefs.edit()
            .putString(key, clean)
            .apply()
    }

    fun getAllNotes(): List<String> {
        val all = prefs.all
            .filterKeys { it.startsWith("note_") }
            .toSortedMap()
        return all.values.mapNotNull { it as? String }
    }

    fun getLastNote(): String? {
        return getAllNotes().lastOrNull()
    }

    fun clearAllNotes() {
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("note_") }
            .forEach { editor.remove(it) }
        editor.apply()
    }
}
