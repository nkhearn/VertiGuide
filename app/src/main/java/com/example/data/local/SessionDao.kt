package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
  @Query("SELECT * FROM maneuver_sessions ORDER BY timestampMillis DESC")
  fun observeAllSessions(): Flow<List<ManeuverSessionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: ManeuverSessionEntity): Long

  @Query("DELETE FROM maneuver_sessions WHERE id = :id")
  suspend fun deleteSessionById(id: Long)

  @Query("DELETE FROM maneuver_sessions")
  suspend fun clearAllSessions()
}
