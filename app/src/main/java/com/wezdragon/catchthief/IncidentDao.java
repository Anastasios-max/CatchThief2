package com.wezdragon.catchthief;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface IncidentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(IncidentEntity incident);

    @Query("SELECT * FROM incidents ORDER BY timestamp DESC")
    List<IncidentEntity> getAllIncidents();

    @Query("SELECT * FROM incidents WHERE id = :id LIMIT 1")
    IncidentEntity getIncidentById(long id);

    @Query("DELETE FROM incidents WHERE id = :id")
    void deleteById(long id);

    @Delete
    void delete(IncidentEntity incident);

    @Query("DELETE FROM incidents")
    void clearAll();
}
