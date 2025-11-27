package com.example.project23arcore.storage

import android.content.Context
import androidx.core.content.edit
import kotlin.math.roundToInt

class MeasurementStore(context: Context) {

    private val prefs = context.getSharedPreferences("measurements", Context.MODE_PRIVATE)

    fun persistMeasurement(distanceMeters: Float) {
        val history = loadHistory().toMutableList()
        history.add(0, distanceMeters)
        val payload = history.take(10).joinToString(separator = "|") { it.format() }
        prefs.edit {
            putString(KEY_HISTORY, payload)
        }
    }

    fun loadHistory(): List<Float> {
        val raw = prefs.getString(KEY_HISTORY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { it.toFloatOrNull() }
    }

    private fun Float.format(): String = ((this * 100).roundToInt() / 100f).toString()

    companion object {
        private const val KEY_HISTORY = "history"
    }
}

