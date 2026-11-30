package com.wezdragon.catchthief

interface IncidentDao {
    fun insert(e: IncidentEntity)
    fun insertAll(list: List<IncidentEntity>)
    fun update(e: IncidentEntity)
    fun delete(e: IncidentEntity)
    fun clearAll()
    fun getAll(): List<IncidentEntity>
    fun getById(id: Long): IncidentEntity?
    fun deleteById(id: Long)
}
