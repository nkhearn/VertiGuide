package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ManeuverSessionEntity
import com.example.data.repository.SessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase
  private lateinit var repository: SessionRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = SessionRepository(db.sessionDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `app name matches VertiGuide`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("VertiGuide", appName)
  }

  @Test
  fun `session repository saves and deletes local maneuver records`() = runTest {
    val id = repository.saveSession(
      ManeuverSessionEntity(
        maneuverTypeName = "EPLEY",
        affectedEarName = "RIGHT",
        mountPositionName = "FOREHEAD",
        stepsCompleted = 5,
        totalSteps = 5,
        durationSeconds = 116,
        alignmentAccuracyPercent = 91,
        preVertigoScore = 7,
        postVertigoScore = 2,
        notes = "Smooth recovery",
      )
    )

    val savedList = repository.allSessions.first()
    assertEquals(1, savedList.size)
    assertEquals(91, savedList.first().alignmentAccuracyPercent)
    assertEquals(2, savedList.first().postVertigoScore)

    repository.deleteSession(id)
    val afterDelete = repository.allSessions.first()
    assertEquals(0, afterDelete.size)
  }
}
