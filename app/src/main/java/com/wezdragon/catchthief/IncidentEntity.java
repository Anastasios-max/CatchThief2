package com.wezdragon.catchthief;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "incidents")
public class IncidentEntity {
    @PrimaryKey(autoGenerate = true)
    public long id = 0;

    public long timestamp;
    public String triggerType;
    public String photoPath;
    public String videoPath;
    public String audioPath;
    public double latitude;
    public double longitude;
    public boolean synced;

    // Πεδία που χρησιμοποιεί το EvidenceFragment
    public String eventTypeCode = "";
    public String timestampText = "";
    public String locationText = "";
    public String mapsUrl = "";
    public boolean hasAudioVideo = false;
    public String carrier = "";
    public int attempts = 0;
    public String mediaFilePaths = ""; // String για να δουλεύει το .split() στο Kotlin

    public IncidentEntity() {
    }
}
