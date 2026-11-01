package com.wezdragon.catchthief

import java.io.File

enum class SecurityEventType(val rawCode: String) {
    BREAK_IN("BREAK_IN"),
    FAILED_UNLOCK("FAILED_UNLOCK"),
    FAKE_HOME("FAKE_HOME"),
    SIM_CHANGE("SIM_CHANGE")
}

data class EvidenceMediaItem(
    val file: File,
    val isVideo: Boolean
)

data class IncidentRecord(
    val id: Long,
    val timestampText: String,
    val locationText: String,
    val mapsUrl: String,
    val eventType: SecurityEventType,
    val mediaList: List<EvidenceMediaItem>,
    val hasAudioVideo: Boolean,
    val carrier: String,
    val attempts: Int
)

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