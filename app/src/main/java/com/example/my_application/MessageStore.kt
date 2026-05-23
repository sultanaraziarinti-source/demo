package com.example.my_application

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class MessageEntry(
    val unit: String,
    val date: String,
    val message: String,
    val updatedAt: Long,
    val name: String = "",
    val amount: String = ""
)

class MessageStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getMessage(unit: String, date: String): String? {
        val map = readMap(unit)
        return map[date]?.message
    }

    fun getEntry(unit: String, date: String): MessageEntry? = readMap(unit)[date]

    fun saveMessage(unit: String, date: String, message: String, name: String, amount: String) {
        val map = readMap(unit).toMutableMap()
        map[date] = MessageEntry(
            unit = unit,
            date = date,
            message = message,
            updatedAt = System.currentTimeMillis(),
            name = name,
            amount = amount
        )
        writeMap(unit, map)
    }

    fun deleteMessage(unit: String, date: String) {
        val map = readMap(unit).toMutableMap()
        map.remove(date)
        writeMap(unit, map)
    }

    fun markedDates(unit: String): Set<String> = readMap(unit).keys

    fun allEntriesForYear(year: Int): List<MessageEntry> {
        val prefix = "$year-"
        val result = mutableListOf<MessageEntry>()
        for ((key, value) in prefs.all) {
            if (!key.startsWith(KEY_UNIT_PREFIX)) continue
            val unit = key.removePrefix(KEY_UNIT_PREFIX)
            val map = decode(value as? String)
            for ((date, entry) in map) {
                if (date.startsWith(prefix)) {
                    result.add(entry.copy(unit = unit, date = date))
                }
            }
        }
        return result.sortedWith(compareBy({ it.date }, { it.unit }))
    }

    private fun readMap(unit: String): Map<String, MessageEntry> {
        val raw = prefs.getString(KEY_UNIT_PREFIX + unit, null)
        return decode(raw)
    }

    private fun writeMap(unit: String, map: Map<String, MessageEntry>) {
        prefs.edit().putString(KEY_UNIT_PREFIX + unit, gson.toJson(map)).apply()
    }

    private fun decode(raw: String?): Map<String, MessageEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        val type = object : TypeToken<Map<String, MessageEntry>>() {}.type
        return try {
            gson.fromJson<Map<String, MessageEntry>>(raw, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    companion object {
        private const val PREFS = "rent_flat_messages"
        private const val KEY_UNIT_PREFIX = "unit:"
    }
}