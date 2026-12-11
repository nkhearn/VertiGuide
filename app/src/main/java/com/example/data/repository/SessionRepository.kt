package com.example.data.repository

import com.example.data.local.ManeuverSessionEntity
import com.example.data.local.SessionDao
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {
  val allSessions: Flow<List<ManeuverSessionEntity>> = sessionDao.observeAllSessions()

  suspend fun saveSession(session: ManeuverSessionEntity): Long = sessionDao.insertSession(session)

  suspend fun deleteSession(id: Long) = sessionDao.deleteSessionById(id)

  suspend fun clearAll() = sessionDao.clearAllSessions()
}
