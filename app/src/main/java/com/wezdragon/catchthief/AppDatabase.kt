package com.wezdragon.catchthief

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "catchthief_database", null, 2) {

    private val daoInstance = SqliteIncidentDao(this)

    fun incidentDao(): IncidentDao = daoInstance

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS incidents (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestampText TEXT NOT NULL DEFAULT '',
                locationText TEXT NOT NULL DEFAULT '',
                latitude REAL NOT NULL DEFAULT 0.0,
                longitude REAL NOT NULL DEFAULT 0.0,
                mediaFilePaths TEXT NOT NULL DEFAULT '',
                eventTypeCode TEXT NOT NULL DEFAULT 'UNKNOWN',
                carrier TEXT NOT NULL DEFAULT '',
                mapsUrl TEXT NOT NULL DEFAULT '',
                attempts INTEGER NOT NULL DEFAULT 0,
                hasAudioVideo INTEGER NOT NULL DEFAULT 0,
                timestamp INTEGER NOT NULL DEFAULT 0,
                triggerType TEXT NOT NULL DEFAULT '',
                photoPath TEXT NOT NULL DEFAULT '',
                videoPath TEXT NOT NULL DEFAULT '',
                audioPath TEXT NOT NULL DEFAULT '',
                synced INTEGER NOT NULL DEFAULT 0,
                categoryTag TEXT NOT NULL DEFAULT '',
                isLocked INTEGER NOT NULL DEFAULT 0,
                description TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS incidents")
        onCreate(db)
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = AppDatabase(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}

private class SqliteIncidentDao(private val helper: SQLiteOpenHelper) : IncidentDao {

    override fun insert(e: IncidentEntity) {
        val db = helper.writableDatabase
        val values = toContentValues(e, includeId = e.id > 0L)
        val newId = db.insertWithOnConflict("incidents", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        if (e.id == 0L && newId > 0L) {
            e.id = newId
        }
    }

    override fun insertAll(list: List<IncidentEntity>) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            for (item in list) {
                insert(item)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun update(e: IncidentEntity) {
        val db = helper.writableDatabase
        db.update("incidents", toContentValues(e, includeId = true), "id = ?", arrayOf(e.id.toString()))
    }

    override fun delete(e: IncidentEntity) {
        deleteById(e.id)
    }

    override fun clearAll() {
        helper.writableDatabase.delete("incidents", null, null)
    }

    override fun getAll(): List<IncidentEntity> {
        val result = mutableListOf<IncidentEntity>()
        val cursor = helper.readableDatabase.rawQuery(
            "SELECT * FROM incidents ORDER BY timestamp DESC",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                result.add(fromCursor(it))
            }
        }
        return result
    }

    override fun getById(id: Long): IncidentEntity? {
        val cursor = helper.readableDatabase.rawQuery(
            "SELECT * FROM incidents WHERE id = ? LIMIT 1",
            arrayOf(id.toString())
        )
        cursor.use {
            return if (it.moveToFirst()) fromCursor(it) else null
        }
    }

    override fun deleteById(id: Long) {
        helper.writableDatabase.delete("incidents", "id = ?", arrayOf(id.toString()))
    }

    private fun toContentValues(e: IncidentEntity, includeId: Boolean): ContentValues {
        return ContentValues().apply {
            if (includeId) put("id", e.id)
            put("timestampText", e.timestampText)
            put("locationText", e.locationText)
            put("latitude", e.latitude)
            put("longitude", e.longitude)
            put("mediaFilePaths", e.mediaFilePaths)
            put("eventTypeCode", e.eventTypeCode)
            put("carrier", e.carrier)
            put("mapsUrl", e.mapsUrl)
            put("attempts", e.attempts)
            put("hasAudioVideo", if (e.hasAudioVideo) 1 else 0)
            put("timestamp", e.timestamp)
            put("triggerType", e.triggerType)
            put("photoPath", e.photoPath)
            put("videoPath", e.videoPath)
            put("audioPath", e.audioPath)
            put("synced", if (e.synced) 1 else 0)
            put("categoryTag", e.categoryTag)
            put("isLocked", if (e.isLocked) 1 else 0)
            put("description", e.description)
        }
    }

    private fun fromCursor(c: Cursor): IncidentEntity {
        return IncidentEntity(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            timestampText = c.getString(c.getColumnIndexOrThrow("timestampText")) ?: "",
            locationText = c.getString(c.getColumnIndexOrThrow("locationText")) ?: "",
            latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
            longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
            mediaFilePaths = c.getString(c.getColumnIndexOrThrow("mediaFilePaths")) ?: "",
            eventTypeCode = c.getString(c.getColumnIndexOrThrow("eventTypeCode")) ?: "UNKNOWN",
            carrier = c.getString(c.getColumnIndexOrThrow("carrier")) ?: "",
            mapsUrl = c.getString(c.getColumnIndexOrThrow("mapsUrl")) ?: "",
            attempts = c.getInt(c.getColumnIndexOrThrow("attempts")),
            hasAudioVideo = c.getInt(c.getColumnIndexOrThrow("hasAudioVideo")) != 0,
            timestamp = c.getLong(c.getColumnIndexOrThrow("timestamp")),
            triggerType = c.getString(c.getColumnIndexOrThrow("triggerType")) ?: "",
            photoPath = c.getString(c.getColumnIndexOrThrow("photoPath")) ?: "",
            videoPath = c.getString(c.getColumnIndexOrThrow("videoPath")) ?: "",
            audioPath = c.getString(c.getColumnIndexOrThrow("audioPath")) ?: "",
            synced = c.getInt(c.getColumnIndexOrThrow("synced")) != 0,
            categoryTag = c.getString(c.getColumnIndexOrThrow("categoryTag")) ?: "",
            isLocked = c.getInt(c.getColumnIndexOrThrow("isLocked")) != 0,
            description = c.getString(c.getColumnIndexOrThrow("description")) ?: ""
        )
    }
}
