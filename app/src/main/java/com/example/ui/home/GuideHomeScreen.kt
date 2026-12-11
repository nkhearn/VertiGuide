package com.example.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ManeuverType
import com.example.sensor.MountPosition
import com.example.sensor.SensorSourceMode
import com.example.simulation.AffectedEar
import com.example.ui.session.SessionUiState
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.AmberDeep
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
fun GuideHomeScreen(
  state: SessionUiState,
  onSelectEar: (AffectedEar) -> Unit,
  onSelectMount: (MountPosition) -> Unit,
  onSelectManeuver: (ManeuverType) -> Unit,
  onPreVertigoChange: (Int) -> Unit,
  onToggleVoice: (Boolean) -> Unit,
  onToggleChimes: (Boolean) -> Unit,
  onStartGuidedSession: () -> Unit,
  onOpenManeuverPreview: (ManeuverType) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 640.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero illustration header blended softly into ObsidianBg
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .clip(RoundedCornerShape(24.dp))
          .border(1.dp, SlateBorder, RoundedCornerShape(24.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_ear_labyrinth_hero),
          contentDescription = "Inner ear semicircular canals illustration",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f)),
              )
            ),
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(18.dp),
        ) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = AlabasterText,
          )
          Text(
            text = stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TealPrimary,
          )
        }
      }

      // Sensor readiness status pill
      SensorStatusBanner(sourceMode = state.sensorSourceMode)

      // Clinical notice
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(AmberDeep.copy(alpha = 0.45f))
          .border(1.dp, AmberSecondary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
          .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Icon(
          imageVector = Icons.Rounded.MedicalInformation,
          contentDescription = "Clinical guidance notice",
          tint = AmberSecondary,
          modifier = Modifier.size(20.dp),
        )
        Column {
          Text(
            text = stringResource(R.string.disclaimer_title),
            style = MaterialTheme.typography.labelLarge,
            color = AmberSecondary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.disclaimer_body),
            style = MaterialTheme.typography.bodyMedium,
            color = AlabasterText.copy(alpha = 0.9f),
          )
        }
      }

      // 1. Affected Ear Selection (Required before starting)
      SectionCard(title = stringResource(R.string.select_ear_label)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EarOptionTile(
            ear = AffectedEar.LEFT,
            selected = state.affectedEar == AffectedEar.LEFT,
            onClick = { onSelectEar(AffectedEar.LEFT) },
            modifier = Modifier
              .weight(1f)
              .testTag("select_left_ear"),
          )
          EarOptionTile(
            ear = AffectedEar.RIGHT,
            selected = state.affectedEar == AffectedEar.RIGHT,
            onClick = { onSelectEar(AffectedEar.RIGHT) },
            modifier = Modifier
              .weight(1f)
              .testTag("select_right_ear"),
          )
        }
      }

      // 2. Phone Strap Position
      SectionCard(title = stringResource(R.string.select_mount_label)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MountPosition.entries.forEach { mount ->
              val selected = state.mountPosition == mount
              FilterChip(
                selected = selected,
                onClick = { onSelectMount(mount) },
                label = {
                  Text(
                    text = when (mount) {
                      MountPosition.FOREHEAD -> "Forehead"
                      MountPosition.LEFT_SIDE -> "Left Side"
                      MountPosition.RIGHT_SIDE -> "Right Side"
                    },
                    maxLines = 1,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TealDeep,
                  selectedLabelColor = TealPrimary,
                  selectedLeadingIconColor = TealPrimary,
                  containerColor = SlateSurfaceElevated,
                  labelColor = CoolMistText,
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("mount_${mount.name.lowercase()}"),
              )
            }
          }
          Text(
            text = when (state.mountPosition) {
              MountPosition.FOREHEAD -> stringResource(R.string.mount_hint_forehead)
              MountPosition.LEFT_SIDE -> stringResource(R.string.mount_hint_left)
              MountPosition.RIGHT_SIDE -> stringResource(R.string.mount_hint_right)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = CoolMistText,
          )
        }
      }

      // 3. Maneuver Protocol Picker
      SectionCard(title = stringResource(R.string.select_maneuver_label)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ManeuverType.entries.take(2).forEach { maneuver ->
              ManeuverChip(
                maneuver = maneuver,
                selected = state.maneuverType == maneuver,
                onClick = { onSelectManeuver(maneuver) },
                modifier = Modifier.weight(1f),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ManeuverType.entries.drop(2).forEach { maneuver ->
              ManeuverChip(
                maneuver = maneuver,
                selected = state.maneuverType == maneuver,
                onClick = { onSelectManeuver(maneuver) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Text(
            text = state.maneuverType.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = CoolMistText,
          )

          OutlinedButton(
            onClick = { onOpenManeuverPreview(state.maneuverType) },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("preview_maneuver_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ScreenRotation,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.view_instructions_cta))
          }
        }
      }

      // 4. Pre-Session Dizziness & Audio Cues
      SectionCard(title = stringResource(R.string.pre_vertigo_label)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Mild to Severe Scale",
              style = MaterialTheme.typography.bodyMedium,
              color = CoolMistText,
            )
            Text(
              text = "${state.preVertigoScore} / 10",
              style = MaterialTheme.typography.titleMedium,
              color = AmberSecondary,
            )
          }
          Slider(
            value = state.preVertigoScore.toFloat(),
            onValueChange = { onPreVertigoChange(it.roundToInt()) },
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
              thumbColor = AmberSecondary,
              activeTrackColor = AmberSecondary,
              inactiveTrackColor = SlateSurfaceElevated,
            ),
            modifier = Modifier.testTag("pre_vertigo_slider"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(20.dp),
              )
              Text("Spoken Voice Guidance", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(
              checked = state.voiceEnabled,
              onCheckedChange = onToggleVoice,
              colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TealPrimary),
              modifier = Modifier.testTag("voice_toggle"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(20.dp),
              )
              Text("Alignment & Timer Chimes", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(
              checked = state.chimesEnabled,
              onCheckedChange = onToggleChimes,
              colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TealPrimary),
              modifier = Modifier.testTag("chimes_toggle"),
            )
          }
        }
      }

      // Primary Start CTA
      Button(
        onClick = onStartGuidedSession,
        colors = ButtonDefaults.buttonColors(
          containerColor = TealPrimary,
          contentColor = ObsidianBg,
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .testTag("start_session_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "${stringResource(R.string.start_session_cta)} (${state.affectedEar.displayName})",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SensorStatusBanner(sourceMode: SensorSourceMode) {
  val (text, color) = when (sourceMode) {
    SensorSourceMode.GAME_ROTATION_VECTOR,
    SensorSourceMode.ROTATION_VECTOR -> stringResource(R.string.sensor_ready) to TealPrimary
    SensorSourceMode.ACCEL_GYRO_FALLBACK -> stringResource(R.string.sensor_fallback) to AmberSecondary
    SensorSourceMode.UNAVAILABLE -> stringResource(R.string.sensor_missing) to CoralAlert
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(SlateSurface)
      .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Sensors,
      contentDescription = "Sensor status",
      tint = color,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = color,
    )
  }
}

@Composable
private fun SectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(SlateSurface)
      .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = AlabasterText,
    )
    content()
  }
}

@Composable
private fun EarOptionTile(
  ear: AffectedEar,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .height(54.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(if (selected) TealDeep else SlateSurfaceElevated)
      .border(1.dp, if (selected) TealPrimary else SlateBorder, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.Hearing,
      contentDescription = null,
      tint = if (selected) TealPrimary else CoolMistText,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = ear.displayName,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) TealPrimary else AlabasterText,
    )
  }
}

@Composable
private fun ManeuverChip(
  maneuver: ManeuverType,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(52.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) TealDeep else SlateSurfaceElevated)
      .border(1.dp, if (selected) TealPrimary else SlateBorder, RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp)
      .testTag("maneuver_chip_${maneuver.name.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = maneuver.shortName,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) TealPrimary else AlabasterText,
      )
      Text(
        text = maneuver.targetCanal.name.lowercase().replaceFirstChar { it.uppercase() },
        style = MaterialTheme.typography.labelSmall,
        color = CoolMistText,
      )
    }
  }
}
