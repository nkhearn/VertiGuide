package com.example.ui.maneuvers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ManeuverCatalog
import com.example.domain.ManeuverType
import com.example.sensor.Quaternion
import com.example.simulation.AffectedEar
import com.example.simulation.CrystalPhysicsEngine
import com.example.simulation.EarCanalGeometry
import com.example.simulation.TargetCanal
import com.example.ui.components.EarCanal3DCanvas
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoolMistText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TealDeep
import com.example.ui.theme.TealPrimary

@Composable
fun ManeuversScreen(
  selectedManeuver: ManeuverType,
  selectedEar: AffectedEar,
  onSelectManeuver: (ManeuverType) -> Unit,
  onSelectEar: (AffectedEar) -> Unit,
  onUseForSession: (ManeuverType, AffectedEar) -> Unit,
  modifier: Modifier = Modifier,
) {
  var previewStepIdx by remember(selectedManeuver) { mutableIntStateOf(0) }
  val protocol = remember(selectedManeuver, selectedEar) {
    ManeuverCatalog.getProtocol(selectedManeuver, selectedEar)
  }
  val activeStep = protocol.steps.getOrElse(previewStepIdx) { protocol.steps.first() }

  // Smooth quaternion + crystal animation between preview steps
  var startQuat by remember { mutableStateOf(Quaternion.IDENTITY) }
  var currentQuat by remember { mutableStateOf(activeStep.targetQuaternion) }
  var startProgress by remember { mutableStateOf(0.08f) }
  var currentProgress by remember { mutableStateOf(activeStep.expectedCrystalProgress) }

  val animFraction = remember { Animatable(1f) }

  LaunchedEffect(selectedManeuver, selectedEar, previewStepIdx) {
    startQuat = currentQuat
    startProgress = currentProgress
    animFraction.snapTo(0f)
    animFraction.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
    ) {
      currentQuat = Quaternion.slerp(startQuat, activeStep.targetQuaternion, value)
      currentProgress = startProgress + (activeStep.expectedCrystalProgress - startProgress) * value
    }
  }

  val canalPoints = remember(selectedManeuver, selectedEar) {
    when (selectedManeuver.targetCanal) {
      TargetCanal.POSTERIOR -> EarCanalGeometry.posteriorCanalPoints(selectedEar)
      TargetCanal.HORIZONTAL -> EarCanalGeometry.horizontalCanalPoints(selectedEar)
    }
  }
  val previewCrystals = remember(canalPoints, currentProgress) {
    val engine = CrystalPhysicsEngine()
    engine.setTargetProgressForPreview(currentProgress)
    engine.currentPositions(canalPoints)
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.maneuvers_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AlabasterText,
          )
          Text(
            text = stringResource(R.string.maneuvers_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = CoolMistText,
          )
        }
      }

      // Maneuver Selector Carousel
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(ManeuverType.entries) { maneuver ->
            val isSelected = maneuver == selectedManeuver
            FilterChip(
              selected = isSelected,
              onClick = { onSelectManeuver(maneuver) },
              label = { Text(maneuver.shortName) },
              leadingIcon = if (isSelected) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TealDeep,
                selectedLabelColor = TealPrimary,
                selectedLeadingIconColor = TealPrimary,
                containerColor = SlateSurface,
                labelColor = CoolMistText,
              ),
              modifier = Modifier
                .height(48.dp)
                .testTag("library_chip_${maneuver.name.lowercase()}"),
            )
          }
        }
      }

      // Ear toggle for preview
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AffectedEar.entries.forEach { ear ->
            val selected = ear == selectedEar
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) TealDeep else SlateSurface)
                .border(1.dp, if (selected) TealPrimary else SlateBorder, RoundedCornerShape(14.dp))
                .clickable { onSelectEar(ear) }
                .testTag("preview_ear_${ear.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Preview: ${ear.displayName}",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TealPrimary else CoolMistText,
              )
            }
          }
        }
      }

      // Interactive 3D Step Preview Canvas
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${stringResource(R.string.preview_3d_label)} • Step ${previewStepIdx + 1}",
            style = MaterialTheme.typography.labelLarge,
            color = TealPrimary,
          )
          EarCanal3DCanvas(
            affectedEar = selectedEar,
            activeCanal = selectedManeuver.targetCanal,
            headQuaternion = currentQuat,
            crystalPositions = previewCrystals,
            isAligned = true,
            badgeText = "Step Preview (${activeStep.targetPitchLabel} • ${activeStep.targetTurnLabel})",
            modifier = Modifier
              .fillMaxWidth()
              .height(235.dp),
          )
        }
      }

      // Overview & Clinical Note
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface)
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = selectedManeuver.title,
              style = MaterialTheme.typography.titleMedium,
              color = AlabasterText,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = selectedManeuver.durationMinutes,
              style = MaterialTheme.typography.labelMedium,
              color = AmberSecondary,
            )
          }
          Text(
            text = selectedManeuver.targetCanal.label,
            style = MaterialTheme.typography.labelMedium,
            color = TealPrimary,
          )
          Text(
            text = selectedManeuver.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = CoolMistText,
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(SlateSurfaceElevated)
              .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = AmberSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = selectedManeuver.clinicalNote,
              style = MaterialTheme.typography.bodyMedium,
              color = AlabasterText.copy(alpha = 0.9f),
            )
          }
        }
      }

      // Interactive Step-by-Step Cards
      itemsIndexed(protocol.steps) { index, step ->
        val isPreviewing = index == previewStepIdx
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isPreviewing) TealDeep.copy(alpha = 0.55f) else SlateSurface)
            .border(
              1.dp,
              if (isPreviewing) TealPrimary else SlateBorder,
              RoundedCornerShape(18.dp),
            )
            .clickable { previewStepIdx = index }
            .padding(14.dp)
            .testTag("preview_step_$index"),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(if (isPreviewing) TealPrimary else SlateSurfaceElevated),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${index + 1}",
              style = MaterialTheme.typography.labelLarge,
              color = if (isPreviewing) ObsidianBg else AlabasterText,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPreviewing) TealPrimary else AlabasterText,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${step.holdSeconds}s",
                style = MaterialTheme.typography.labelMedium,
                color = AmberSecondary,
              )
            }
            Text(
              text = step.instruction,
              style = MaterialTheme.typography.bodyMedium,
              color = CoolMistText,
            )
            Text(
              text = "Target: ${step.targetPitchLabel} • ${step.targetTurnLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = TealPrimary.copy(alpha = 0.85f),
            )
          }
        }
      }

      // Action CTA
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = { onUseForSession(selectedManeuver, selectedEar) },
          colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = ObsidianBg),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("use_protocol_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${stringResource(R.string.use_protocol_cta)} (${selectedManeuver.shortName})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}
