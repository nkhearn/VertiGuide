package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SessionRepository

class VertiGuideApplication : Application() {
  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val sessionRepository: SessionRepository by lazy { SessionRepository(database.sessionDao()) }
  val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
}
