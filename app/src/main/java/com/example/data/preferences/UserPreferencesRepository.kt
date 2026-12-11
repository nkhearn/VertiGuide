package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.ManeuverType
import com.example.sensor.MountPosition
import com.example.simulation.AffectedEar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vertiguide_prefs")

data class UserSettings(
  val preferredEar: AffectedEar = AffectedEar.RIGHT,
  val preferredMount: MountPosition = MountPosition.FOREHEAD,
  val preferredManeuver: ManeuverType = ManeuverType.EPLEY,
  val voiceEnabled: Boolean = true,
  val chimesEnabled: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val EAR = stringPreferencesKey("preferred_ear")
    val MOUNT = stringPreferencesKey("preferred_mount")
    val MANEUVER = stringPreferencesKey("preferred_maneuver")
    val VOICE = booleanPreferencesKey("voice_enabled")
    val CHIMES = booleanPreferencesKey("chimes_enabled")
  }

  val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    UserSettings(
      preferredEar = prefs[Keys.EAR]?.let { runCatching { AffectedEar.valueOf(it) }.getOrNull() }
        ?: AffectedEar.RIGHT,
      preferredMount = prefs[Keys.MOUNT]?.let { runCatching { MountPosition.valueOf(it) }.getOrNull() }
        ?: MountPosition.FOREHEAD,
      preferredManeuver = prefs[Keys.MANEUVER]?.let { runCatching { ManeuverType.valueOf(it) }.getOrNull() }
        ?: ManeuverType.EPLEY,
      voiceEnabled = prefs[Keys.VOICE] ?: true,
      chimesEnabled = prefs[Keys.CHIMES] ?: true,
    )
  }

  suspend fun updateEar(ear: AffectedEar) {
    context.dataStore.edit { it[Keys.EAR] = ear.name }
  }

  suspend fun updateMount(mount: MountPosition) {
    context.dataStore.edit { it[Keys.MOUNT] = mount.name }
  }

  suspend fun updateManeuver(maneuver: ManeuverType) {
    context.dataStore.edit { it[Keys.MANEUVER] = maneuver.name }
  }

  suspend fun updateVoiceEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.VOICE] = enabled }
  }

  suspend fun updateChimesEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.CHIMES] = enabled }
  }
}
