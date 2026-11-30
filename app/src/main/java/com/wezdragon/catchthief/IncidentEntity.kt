package com.wezdragon.catchthief

data class IncidentEntity(
    var id: Long = 0L,
    var timestampText: String = "",
    var locationText: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var mediaFilePaths: String = "",
    var eventTypeCode: String = "UNKNOWN",
    var carrier: String = "",
    var mapsUrl: String = "",
    var attempts: Int = 0,
    var hasAudioVideo: Boolean = false,
    var timestamp: Long = 0L,
    var triggerType: String = "",
    var photoPath: String = "",
    var videoPath: String = "",
    var audioPath: String = "",
    var synced: Boolean = false,
    var categoryTag: String = "",
    var isLocked: Boolean = false,
    var description: String = ""
)
