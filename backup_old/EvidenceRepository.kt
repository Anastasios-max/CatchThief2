package com.wezdragon.catchthief
import android.content.Context
class EvidenceRepository(context: Context) {
    private val memory = mutableListOf<IncidentRecord>()
    fun getAll(): List<IncidentRecord> = memory.toList()
    fun getAllIncidents(): List<IncidentRecord> = getAll()
    fun getIncidents(): List<IncidentRecord> = getAll()
    fun insert(record: IncidentRecord) { memory.removeAll { it.id == record.id }; memory.add(0, record) }
    fun addIncident(record: IncidentRecord) = insert(record)
    fun add(record: IncidentRecord) = insert(record)
    fun delete(record: IncidentRecord) { memory.removeAll { it.id == record.id } }
    fun deleteById(id: String) { memory.removeAll { it.id == id } }
    fun deleteIncident(id: String) = deleteById(id)
    fun clearAll() { memory.clear() }
    fun clear() = clearAll()
    fun fromEntity(e: IncidentEntity): IncidentRecord = IncidentRecord.fromEntity(e)
    fun toEntity(r: IncidentRecord): IncidentEntity = r.toEntity()
}
