package com.example.ui.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VertiGuideApplication
import com.example.audio.AudioGuidanceManager
import com.example.data.local.ManeuverSessionEntity
import com.example.domain.ManeuverCatalog
import com.example.domain.ManeuverProtocol
import com.example.domain.ManeuverStep
import com.example.domain.ManeuverType
import com.example.sensor.HeadAngles
import com.example.sensor.HeadOrientationTracker
import com.example.sensor.MountPosition
import com.example.sensor.Quaternion
import com.example.sensor.SensorSourceMode
import com.example.sensor.Vec3
import com.example.simulation.AffectedEar
import com.example.simulation.CrystalPhysicsEngine
import com.example.simulation.EarCanalGeometry
import com.example.simulation.TargetCanal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SessionStage {
  SETUP,
  CALIBRATING,
  ACTIVE,
  COMPLETED,
}

data class SessionUiState(
  val stage: SessionStage = SessionStage.SETUP,
  val affectedEar: AffectedEar = AffectedEar.RIGHT,
  val mountPosition: MountPosition = MountPosition.FOREHEAD,
  val maneuverType: ManeuverType = ManeuverType.EPLEY,
  val preVertigoScore: Int = 5,
  val postVertigoScore: Int = 3,
  val sessionNotes: String = "",
  val voiceEnabled: Boolean = true,
  val chimesEnabled: Boolean = true,
  val sensorSourceMode: SensorSourceMode = SensorSourceMode.UNAVAILABLE,
  val isCalibrated: Boolean = false,
  val handsFreeCountdownSec: Int? = null,
  val protocol: ManeuverProtocol = ManeuverCatalog.getProtocol(ManeuverType.EPLEY, AffectedEar.RIGHT),
  val currentStepIndex: Int = 0,
  val headQuaternion: Quaternion = Quaternion.IDENTITY,
  val headAngles: HeadAngles = HeadAngles(0f, 0f, 0f, Vec3(0f, -1f, 0f)),
  val angularErrorDeg: Float = 0f,
  val isAligned: Boolean = false,
  val directionalCue: String = "Follow step instruction",
  val holdRemainingSec: Int = 30,
  val isPaused: Boolean = false,
  val crystalPositions: List<Pair<Vec3, Float>> = emptyList(),
  val totalElapsedSec: Int = 0,
  val stepsCompletedCount: Int = 0,
  val averageAlignmentPercent: Int = 0,
  val sessionSaved: Boolean = false,
) {
  val currentStep: ManeuverStep
    get() = protocol.steps.getOrElse(currentStepIndex) { protocol.steps.first() }
}

class SessionViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as VertiGuideApplication
  private val sessionRepository = app.sessionRepository
  private val prefsRepository = app.preferencesRepository
  private val sensorTracker = HeadOrientationTracker(application)
  private val audioGuidance = AudioGuidanceManager(application)
  private val crystalEngine = CrystalPhysicsEngine()

  private val _uiState = MutableStateFlow(SessionUiState())
  val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

  private var sensorLoopJob: Job? = null
  private var handsFreeJob: Job? = null
  private var alignedSamples = 0
  private var totalSamples = 0
  private var holdSubSecondAccumulator = 0f
  private var wasAlignedLastTick = false
  private var lastAdjustPromptMs = 0L
  private var currentCanalPoints: List<Vec3> = emptyList()

  init {
    viewModelScope.launch {
      prefsRepository.settings.collect { settings ->
        if (_uiState.value.stage == SessionStage.SETUP) {
          val protocol = ManeuverCatalog.getProtocol(settings.preferredManeuver, settings.preferredEar)
          sensorTracker.setMountPosition(settings.preferredMount)
          audioGuidance.voiceEnabled = settings.voiceEnabled
          audioGuidance.chimesEnabled = settings.chimesEnabled
          _uiState.update {
            it.copy(
              affectedEar = settings.preferredEar,
              mountPosition = settings.preferredMount,
              maneuverType = settings.preferredManeuver,
              voiceEnabled = settings.voiceEnabled,
              chimesEnabled = settings.chimesEnabled,
              protocol = protocol,
            )
          }
        }
      }
    }

    viewModelScope.launch {
      sensorTracker.telemetry.collect { telemetry ->
        _uiState.update {
          it.copy(
            sensorSourceMode = telemetry.sourceMode,
            isCalibrated = telemetry.isCalibrated,
          )
        }
      }
    }
    sensorTracker.start()
  }

  fun selectEar(ear: AffectedEar) {
    viewModelScope.launch { prefsRepository.updateEar(ear) }
    val protocol = ManeuverCatalog.getProtocol(_uiState.value.maneuverType, ear)
    _uiState.update { it.copy(affectedEar = ear, protocol = protocol) }
  }

  fun selectMount(mount: MountPosition) {
    sensorTracker.setMountPosition(mount)
    viewModelScope.launch { prefsRepository.updateMount(mount) }
    _uiState.update { it.copy(mountPosition = mount) }
  }

  fun selectManeuver(type: ManeuverType) {
    viewModelScope.launch { prefsRepository.updateManeuver(type) }
    val protocol = ManeuverCatalog.getProtocol(type, _uiState.value.affectedEar)
    _uiState.update { it.copy(maneuverType = type, protocol = protocol) }
  }

  fun setPreVertigoScore(score: Int) {
    _uiState.update { it.copy(preVertigoScore = score.coerceIn(1, 10)) }
  }

  fun setPostVertigoScore(score: Int) {
    _uiState.update { it.copy(postVertigoScore = score.coerceIn(1, 10)) }
  }

  fun setSessionNotes(notes: String) {
    _uiState.update { it.copy(sessionNotes = notes) }
  }

  fun toggleVoice(enabled: Boolean) {
    audioGuidance.voiceEnabled = enabled
    if (!enabled) audioGuidance.stopSpeaking()
    viewModelScope.launch { prefsRepository.updateVoiceEnabled(enabled) }
    _uiState.update { it.copy(voiceEnabled = enabled) }
  }

  fun toggleChimes(enabled: Boolean) {
    audioGuidance.chimesEnabled = enabled
    viewModelScope.launch { prefsRepository.updateChimesEnabled(enabled) }
    _uiState.update { it.copy(chimesEnabled = enabled) }
  }

  fun enterCalibration() {
    sensorTracker.start()
    sensorTracker.clearCalibration()
    crystalEngine.resetToAmpulla()
    val state = _uiState.value
    val protocol = ManeuverCatalog.getProtocol(state.maneuverType, state.affectedEar)
    currentCanalPoints = canalPointsFor(state.maneuverType, state.affectedEar)
    _uiState.update {
      it.copy(
        stage = SessionStage.CALIBRATING,
        protocol = protocol,
        currentStepIndex = 0,
        handsFreeCountdownSec = null,
        sessionSaved = false,
        stepsCompletedCount = 0,
        totalElapsedSec = 0,
        averageAlignmentPercent = 0,
        crystalPositions = crystalEngine.currentPositions(currentCanalPoints),
      )
    }
    audioGuidance.speak(
      "Sit upright looking straight ahead with your phone strapped to your ${state.mountPosition.labelResName}. Tap Calibrate or Hands-Free Start when ready."
    )
  }

  fun startHandsFreeCalibrationCountdown() {
    handsFreeJob?.cancel()
    handsFreeJob = viewModelScope.launch {
      audioGuidance.speak("Hold steady. Calibrating in 3.")
      for (sec in 3 downTo 1) {
        _uiState.update { it.copy(handsFreeCountdownSec = sec) }
        audioGuidance.playCountdownTick()
        if (sec < 3) audioGuidance.speak("$sec")
        delay(1000L)
      }
      _uiState.update { it.copy(handsFreeCountdownSec = null) }
      calibrateAndBegin()
    }
  }

  fun calibrateAndBegin() {
    handsFreeJob?.cancel()
    sensorTracker.calibrateNeutral()
    crystalEngine.resetToAmpulla()
    alignedSamples = 0
    totalSamples = 0
    holdSubSecondAccumulator = 0f
    wasAlignedLastTick = false

    val state = _uiState.value
    currentCanalPoints = canalPointsFor(state.maneuverType, state.affectedEar)
    val firstStep = state.protocol.steps.first()

    _uiState.update {
      it.copy(
        stage = SessionStage.ACTIVE,
        currentStepIndex = 0,
        holdRemainingSec = firstStep.holdSeconds,
        isPaused = false,
        handsFreeCountdownSec = null,
      )
    }
    audioGuidance.playAlignedLockChime()
    audioGuidance.speak("Calibrated. ${firstStep.spokenInstruction}")
    startActiveTrackingLoop()
  }

  fun recalibrateNow() {
    sensorTracker.calibrateNeutral()
    audioGuidance.playAlignedLockChime()
    audioGuidance.speak("Neutral position re-calibrated.")
  }

  fun togglePause() {
    val pausedNow = !_uiState.value.isPaused
    _uiState.update { it.copy(isPaused = pausedNow) }
    if (pausedNow) {
      audioGuidance.speak("Session paused.")
    } else {
      audioGuidance.speak("Resumed. ${_uiState.value.currentStep.directionalHint}")
    }
  }

  fun goToStep(newIndex: Int, fromAutoAdvance: Boolean = false) {
    val steps = _uiState.value.protocol.steps
    if (newIndex < 0) return
    if (newIndex >= steps.size) {
      finishSession(completedAllSteps = true)
      return
    }
    val step = steps[newIndex]
    holdSubSecondAccumulator = 0f
    wasAlignedLastTick = false
    _uiState.update {
      it.copy(
        currentStepIndex = newIndex,
        holdRemainingSec = step.holdSeconds,
        isAligned = false,
        stepsCompletedCount = maxOf(it.stepsCompletedCount, newIndex),
      )
    }
    if (fromAutoAdvance) {
      audioGuidance.playStepCompleteChime()
    }
    audioGuidance.speak(step.spokenInstruction)
  }

  fun endSessionEarly() {
    finishSession(completedAllSteps = false)
  }

  private fun finishSession(completedAllSteps: Boolean) {
    sensorLoopJob?.cancel()
    handsFreeJob?.cancel()
    val accuracy = if (totalSamples > 0) {
      ((alignedSamples.toFloat() / totalSamples.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else 0
    val state = _uiState.value
    val completedCount = if (completedAllSteps) state.protocol.steps.size else state.stepsCompletedCount
    _uiState.update {
      it.copy(
        stage = SessionStage.COMPLETED,
        stepsCompletedCount = completedCount,
        averageAlignmentPercent = accuracy,
        postVertigoScore = state.preVertigoScore,
      )
    }
    if (completedAllSteps) {
      audioGuidance.playStepCompleteChime()
      audioGuidance.speak("Maneuver complete. Slowly relax and rate your current dizziness when ready.")
    } else {
      audioGuidance.speak("Session ended. Rest calmly for a moment.")
    }
  }

  fun saveSessionAndExit(onSaved: () -> Unit) {
    val state = _uiState.value
    viewModelScope.launch {
      sessionRepository.saveSession(
        ManeuverSessionEntity(
          timestampMillis = System.currentTimeMillis(),
          maneuverTypeName = state.maneuverType.name,
          affectedEarName = state.affectedEar.name,
          mountPositionName = state.mountPosition.name,
          stepsCompleted = state.stepsCompletedCount,
          totalSteps = state.protocol.steps.size,
          durationSeconds = state.totalElapsedSec,
          alignmentAccuracyPercent = state.averageAlignmentPercent,
          preVertigoScore = state.preVertigoScore,
          postVertigoScore = state.postVertigoScore,
          notes = state.sessionNotes.trim(),
        )
      )
      _uiState.update {
        it.copy(
          stage = SessionStage.SETUP,
          sessionSaved = true,
          sessionNotes = "",
        )
      }
      onSaved()
    }
  }

  fun discardAndExit(onExit: () -> Unit) {
    sensorLoopJob?.cancel()
    handsFreeJob?.cancel()
    audioGuidance.stopSpeaking()
    _uiState.update { it.copy(stage = SessionStage.SETUP, sessionNotes = "") }
    onExit()
  }

  private fun startActiveTrackingLoop() {
    sensorLoopJob?.cancel()
    sensorLoopJob = viewModelScope.launch {
      var lastTickNs = System.nanoTime()
      var elapsedSubSec = 0f

      while (_uiState.value.stage == SessionStage.ACTIVE) {
        delay(32L) // ~30fps UI & crystal physics update
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastTickNs) * 1e-9f).coerceIn(0.01f, 0.1f)
        lastTickNs = nowNs

        val state = _uiState.value
        val telemetry = sensorTracker.telemetry.value
        val step = state.currentStep

        val errorDeg = telemetry.relativeHeadQuaternion.angularDistanceDegrees(step.targetQuaternion)
        val aligned = errorDeg <= step.toleranceDeg

        if (!state.isPaused) {
          totalSamples++
          if (aligned) alignedSamples++
          elapsedSubSec += dt
        }

        val floorProgress = if (state.currentStepIndex == 0) 0.05f else {
          state.protocol.steps[state.currentStepIndex - 1].expectedCrystalProgress * 0.8f
        }
        val crystals = crystalEngine.step(
          dtSeconds = dt,
          gravityInHead = telemetry.headAngles.gravityInHead,
          canalPoints = currentCanalPoints,
          minimumStepFloorProgress = floorProgress,
        )

        var remainingSec = state.holdRemainingSec
        if (!state.isPaused) {
          if (aligned) {
            if (!wasAlignedLastTick) {
              audioGuidance.playAlignedLockChime()
              if (remainingSec > 4) {
                audioGuidance.speak("Aligned. Hold steady.", interrupt = false)
              }
            }
            holdSubSecondAccumulator += dt
            if (holdSubSecondAccumulator >= 1f) {
              holdSubSecondAccumulator -= 1f
              remainingSec = (remainingSec - 1).coerceAtLeast(0)
              if (remainingSec in 1..3) {
                audioGuidance.playCountdownTick()
              }
              if (remainingSec == 0) {
                goToStep(state.currentStepIndex + 1, fromAutoAdvance = true)
                wasAlignedLastTick = false
                continue
              }
            }
          } else {
            val nowMs = System.currentTimeMillis()
            if (wasAlignedLastTick && nowMs - lastAdjustPromptMs > 4500L) {
              audioGuidance.playAdjustPromptTone()
              lastAdjustPromptMs = nowMs
            }
          }
          wasAlignedLastTick = aligned
        }

        val elapsedInt = state.totalElapsedSec + if (elapsedSubSec >= 1f) {
          elapsedSubSec -= 1f
          1
        } else 0

        _uiState.update {
          it.copy(
            headQuaternion = telemetry.relativeHeadQuaternion,
            headAngles = telemetry.headAngles,
            angularErrorDeg = errorDeg,
            isAligned = aligned,
            directionalCue = computeDirectionalCue(step, telemetry.headAngles),
            holdRemainingSec = remainingSec,
            crystalPositions = crystals,
            totalElapsedSec = elapsedInt,
          )
        }
      }
    }
  }

  private fun computeDirectionalCue(step: ManeuverStep, angles: HeadAngles): String {
    val targetAngles = com.example.sensor.extractHeadAngles(step.targetQuaternion)
    val pitchDelta = targetAngles.pitchBackDeg - angles.pitchDegSafe()
    val rollDelta = targetAngles.rollLeftDownDeg - angles.rollLeftDownDeg
    val yawDelta = normalizeAngleDeg(targetAngles.yawLeftDeg - angles.yawLeftDeg)

    return when {
      abs(pitchDelta) > 18f ->
        if (pitchDelta > 0f) "Tilt head further back" else "Lift head / sit more upright"
      abs(rollDelta) > 20f ->
        if (rollDelta > 0f) "Tilt left ear downward" else "Tilt right ear downward"
      abs(yawDelta) > 16f ->
        if (yawDelta > 0f) "Turn head toward left" else "Turn head toward right"
      else -> step.directionalHint
    }
  }

  private fun HeadAngles.pitchDegSafe(): Float = pitchBackDeg

  private fun normalizeAngleDeg(angle: Float): Float {
    var a = angle
    while (a > 180f) a -= 360f
    while (a < -180f) a += 360f
    return a
  }

  private fun canalPointsFor(type: ManeuverType, ear: AffectedEar): List<Vec3> =
    when (type.targetCanal) {
      TargetCanal.POSTERIOR -> EarCanalGeometry.posteriorCanalPoints(ear)
      TargetCanal.HORIZONTAL -> EarCanalGeometry.horizontalCanalPoints(ear)
    }

  override fun onCleared() {
    super.onCleared()
    sensorLoopJob?.cancel()
    handsFreeJob?.cancel()
    sensorTracker.stop()
    audioGuidance.release()
  }
}
