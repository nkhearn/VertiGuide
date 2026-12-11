package com.example.ui.session

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AlignmentTelemetryCard
import com.example.ui.components.EarCanal3DCanvas
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoolMistText
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TealDeep
import com.example.ui.theme.TealPrimary
import kotlin.math.roundToInt

@Composable
fun ActiveSessionScreen(
  state: SessionUiState,
  onCalibrateNow: () -> Unit,
  onStartHandsFreeCountdown: () -> Unit,
  onRecalibrate: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleVoice: (Boolean) -> Unit,
  onPreviousStep: () -> Unit,
  onNextStep: () -> Unit,
  onEndEarly: () -> Unit,
  onPostVertigoChange: (Int) -> Unit,
  onNotesChange: (String) -> Unit,
  onSaveSession: () -> Unit,
  onDiscardSession: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  // Keep screen awake during calibration and active maneuvers
  DisposableEffect(Unit) {
    val window = (context as? Activity)?.window
    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  BackHandler {
    when (state.stage) {
      SessionStage.CALIBRATING -> onDiscardSession()
      SessionStage.ACTIVE -> onEndEarly()
      SessionStage.COMPLETED -> onDiscardSession()
      SessionStage.SETUP -> Unit
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    when (state.stage) {
      SessionStage.CALIBRATING -> {
        CalibrationView(
          state = state,
          onCalibrateNow = onCalibrateNow,
          onStartHandsFree = onStartHandsFreeCountdown,
          onCancel = onDiscardSession,
        )
      }
      SessionStage.ACTIVE -> {
        LiveGuidanceView(
          state = state,
          onRecalibrate = onRecalibrate,
          onTogglePause = onTogglePause,
          onToggleVoice = onToggleVoice,
          onPreviousStep = onPreviousStep,
          onNextStep = onNextStep,
          onEndEarly = onEndEarly,
        )
      }
      SessionStage.COMPLETED -> {
        SessionSummaryView(
          state = state,
          onPostVertigoChange = onPostVertigoChange,
          onNotesChange = onNotesChange,
          onSave = onSaveSession,
          onDiscard = onDiscardSession,
        )
      }
      SessionStage.SETUP -> Unit
    }
  }
}

@Composable
private fun CalibrationView(
  state: SessionUiState,
  onCalibrateNow: () -> Unit,
  onStartHandsFree: () -> Unit,
  onCancel: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 600.dp)
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${state.maneuverType.shortName} • ${state.affectedEar.displayName}",
        style = MaterialTheme.typography.titleMedium,
        color = TealPrimary,
      )
      IconButton(
        onClick = onCancel,
        modifier = Modifier.testTag("cancel_calibration_button"),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = CoolMistText)
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Box(
        modifier = Modifier
          .size(116.dp)
          .clip(CircleShape)
          .background(TealDeep)
          .border(2.dp, TealPrimary, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (state.handsFreeCountdownSec != null) {
          Text(
            text = "${state.handsFreeCountdownSec}",
            style = MaterialTheme.typography.headlineLarge,
            color = AmberSecondary,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.CenterFocusStrong,
            contentDescription = "Neutral calibration",
            tint = TealPrimary,
            modifier = Modifier.size(52.dp),
          )
        }
      }

      Text(
        text = stringResource(R.string.calibration_title),
        style = MaterialTheme.typography.headlineSmall,
        color = AlabasterText,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.calibration_body, state.mountPosition.labelResName),
        style = MaterialTheme.typography.bodyLarge,
        color = CoolMistText,
        textAlign = TextAlign.Center,
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Button(
        onClick = onCalibrateNow,
        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = ObsidianBg),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("calibrate_now_button"),
      ) {
        Text(
          text = stringResource(R.string.calibrate_now),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }

      OutlinedButton(
        onClick = onStartHandsFree,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("hands_free_calibrate_button"),
      ) {
        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.calibrate_countdown))
      }
    }
  }
}

@Composable
private fun LiveGuidanceView(
  state: SessionUiState,
  onRecalibrate: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleVoice: (Boolean) -> Unit,
  onPreviousStep: () -> Unit,
  onNextStep: () -> Unit,
  onEndEarly: () -> Unit,
) {
  val step = state.currentStep
  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 640.dp)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top bar with protocol, step indicator, audio mute & end button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${state.maneuverType.shortName} • ${state.affectedEar.displayName}",
          style = MaterialTheme.typography.titleMedium,
          color = TealPrimary,
        )
        Text(
          text = stringResource(
            R.string.step_progress_fmt,
            state.currentStepIndex + 1,
            state.protocol.steps.size,
          ),
          style = MaterialTheme.typography.labelMedium,
          color = CoolMistText,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
          onClick = { onToggleVoice(!state.voiceEnabled) },
          modifier = Modifier.testTag("active_voice_toggle"),
        ) {
          Icon(
            imageVector = if (state.voiceEnabled) {
              Icons.AutoMirrored.Rounded.VolumeUp
            } else {
              Icons.AutoMirrored.Rounded.VolumeOff
            },
            contentDescription = "Toggle voice cues",
            tint = if (state.voiceEnabled) TealPrimary else CoolMistText,
          )
        }
        IconButton(
          onClick = onRecalibrate,
          modifier = Modifier.testTag("recalibrate_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CenterFocusStrong,
            contentDescription = stringResource(R.string.recalibrate),
            tint = AmberSecondary,
          )
        }
        IconButton(
          onClick = onEndEarly,
          modifier = Modifier.testTag("end_session_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.end_session),
            tint = CoralAlert,
          )
        }
      }
    }

    // Step indicator dots
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      state.protocol.steps.forEachIndexed { idx, _ ->
        val color = when {
          idx < state.currentStepIndex -> TealPrimary
          idx == state.currentStepIndex -> AmberSecondary
          else -> SlateBorder
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .height(5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color),
        )
      }
    }

    // Live 3D Inner Ear Simulation Canvas
    EarCanal3DCanvas(
      affectedEar = state.affectedEar,
      activeCanal = state.maneuverType.targetCanal,
      headQuaternion = state.headQuaternion,
      crystalPositions = state.crystalPositions,
      isAligned = state.isAligned,
      modifier = Modifier
        .fillMaxWidth()
        .height(250.dp),
    )

    // Real-Time Alignment Gauge + Countdown
    AlignmentTelemetryCard(
      angularErrorDeg = state.angularErrorDeg,
      toleranceDeg = step.toleranceDeg,
      isAligned = state.isAligned,
      holdRemainingSec = state.holdRemainingSec,
      holdTotalSec = step.holdSeconds,
      yawDeg = state.headAngles.yawLeftDeg,
      pitchDeg = state.headAngles.pitchBackDeg,
      rollDeg = state.headAngles.rollLeftDownDeg,
      directionalCue = state.directionalCue,
    )

    // Current Step Instruction Card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = step.title,
        style = MaterialTheme.typography.titleMedium,
        color = AlabasterText,
      )
      Text(
        text = step.instruction,
        style = MaterialTheme.typography.bodyMedium,
        color = CoolMistText,
      )
    }

    // Step navigation & Pause controls
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onPreviousStep,
        enabled = state.currentStepIndex > 0,
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("previous_step_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.previous_step))
      }

      OutlinedButton(
        onClick = onTogglePause,
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("pause_resume_button"),
      ) {
        Icon(
          imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          stringResource(if (state.isPaused) R.string.resume_session else R.string.pause_session),
        )
      }

      Button(
        onClick = onNextStep,
        colors = ButtonDefaults.buttonColors(containerColor = TealDeep, contentColor = TealPrimary),
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("next_step_button"),
      ) {
        Text(if (state.currentStepIndex == state.protocol.steps.lastIndex) "Finish" else "Next")
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun SessionSummaryView(
  state: SessionUiState,
  onPostVertigoChange: (Int) -> Unit,
  onNotesChange: (String) -> Unit,
  onSave: () -> Unit,
  onDiscard: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 600.dp)
      .verticalScroll(rememberScrollState())
      .padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(modifier = Modifier.height(12.dp))
    Box(
      modifier = Modifier
        .size(84.dp)
        .clip(CircleShape)
        .background(TealDeep)
        .border(2.dp, TealPrimary, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Completed",
        tint = TealPrimary,
        modifier = Modifier.size(44.dp),
      )
    }

    Text(
      text = stringResource(R.string.session_complete_title),
      style = MaterialTheme.typography.headlineSmall,
      color = AlabasterText,
    )

    Text(
      text = stringResource(
        R.string.session_complete_body,
        state.stepsCompletedCount,
        state.protocol.steps.size,
        state.averageAlignmentPercent,
      ),
      style = MaterialTheme.typography.bodyLarge,
      color = CoolMistText,
      textAlign = TextAlign.Center,
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(SlateSurface)
        .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.post_vertigo_label),
          style = MaterialTheme.typography.titleMedium,
          color = AlabasterText,
        )
        Text(
          text = "${state.postVertigoScore} / 10",
          style = MaterialTheme.typography.titleMedium,
          color = TealPrimary,
        )
      }
      Slider(
        value = state.postVertigoScore.toFloat(),
        onValueChange = { onPostVertigoChange(it.roundToInt()) },
        valueRange = 1f..10f,
        steps = 8,
        colors = SliderDefaults.colors(
          thumbColor = TealPrimary,
          activeTrackColor = TealPrimary,
          inactiveTrackColor = SlateSurfaceElevated,
        ),
        modifier = Modifier.testTag("post_vertigo_slider"),
      )

      OutlinedTextField(
        value = state.sessionNotes,
        onValueChange = onNotesChange,
        placeholder = { Text(stringResource(R.string.session_notes_hint)) },
        minLines = 2,
        maxLines = 4,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = TealPrimary,
          unfocusedBorderColor = SlateBorder,
          focusedTextColor = AlabasterText,
          unfocusedTextColor = AlabasterText,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("session_notes_input"),
      )
    }

    Button(
      onClick = onSave,
      colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = ObsidianBg),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .testTag("save_session_button"),
    ) {
      Text(
        text = stringResource(R.string.save_session),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    }

    OutlinedButton(
      onClick = onDiscard,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(50.dp)
        .testTag("discard_session_button"),
    ) {
      Text(stringResource(R.string.discard_session))
    }
  }
}
