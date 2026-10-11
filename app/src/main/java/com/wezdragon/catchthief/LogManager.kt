package com.wezdragon.catchthief

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class SecurityEventType(val displayName: String) {
    BREAK_IN("Διάρρηξη"),
    FAILED_UNLOCK("Αποτυχία ξεκλειδώματος"),
    FAKE_HOME("Ψεύτικη αρχική οθόνη")
}

data class LogEntry(
    val id: Long = System.currentTimeMillis(),
    val timestamp: String = "",
    val location: String = "",
    val eventType: SecurityEventType = SecurityEventType.FAILED_UNLOCK,
    val mediaPaths: List<String> = emptyList(),
    val hasVideoAudio: Boolean = false,
    val carrier: String = "",
    val mapsUrl: String = "",
    val attempts: Int = 1
)

object LogManager {
    private const val PREFS_NAME = "catchthief_logs"
    private const val KEY_LOGS = "logs_json"

    fun getLogs(context: Context): List<LogEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_LOGS, null) ?: return emptyList()
        val list = mutableListOf<LogEntry>()

        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val typeName = obj.optString("eventType", SecurityEventType.FAILED_UNLOCK.name)
                val eventType = try {
                    SecurityEventType.valueOf(typeName)
                } catch (e: Exception) {
                    SecurityEventType.FAILED_UNLOCK
                }

                val mediaArray = obj.optJSONArray("mediaPaths")
                val mediaList = mutableListOf<String>()
                if (mediaArray != null) {
                    for (j in 0 until mediaArray.length()) {
                        mediaList.add(mediaArray.getString(j))
                    }
                }

                list.add(
                    LogEntry(
                        id = obj.optLong("id", System.currentTimeMillis()),
                        timestamp = obj.optString("timestamp", ""),
                        location = obj.optString("location", ""),
                        eventType = eventType,
                        mediaPaths = mediaList,
                        hasVideoAudio = obj.optBoolean("hasVideoAudio", false),
                        carrier = obj.optString("carrier", ""),
                        mapsUrl = obj.optString("mapsUrl", ""),
                        attempts = obj.optInt("attempts", 1)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun addLog(context: Context, entry: LogEntry) {
        val currentLogs = getLogs(context).toMutableList()
        currentLogs.add(0, entry)

        val array = JSONArray()
        for (item in currentLogs) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("timestamp", item.timestamp)
            obj.put("location", item.location)
            obj.put("eventType", item.eventType.name)
            obj.put("hasVideoAudio", item.hasVideoAudio)
            obj.put("carrier", item.carrier)
            obj.put("mapsUrl", item.mapsUrl)
            obj.put("attempts", item.attempts)

            val mediaArray = JSONArray()
            item.mediaPaths.forEach { mediaArray.put(it) }
            obj.put("mediaPaths", mediaArray)

            array.put(obj)
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LOGS, array.toString()).apply()
    }
}