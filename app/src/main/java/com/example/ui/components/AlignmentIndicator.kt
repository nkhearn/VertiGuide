package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoolMistText
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TealPrimary
import kotlin.math.roundToInt

/**
 * High-contrast, low-glare alignment gauge showing angular error vs target zone,
 * live hold countdown progress arc, and intuitive head orientation readouts.
 */
@Composable
fun AlignmentTelemetryCard(
  angularErrorDeg: Float,
  toleranceDeg: Float,
  isAligned: Boolean,
  holdRemainingSec: Int,
  holdTotalSec: Int,
  yawDeg: Float,
  pitchDeg: Float,
  rollDeg: Float,
  directionalCue: String,
  modifier: Modifier = Modifier,
) {
  val statusColor by animateColorAsState(
    targetValue = when {
      isAligned -> TealPrimary
      angularErrorDeg < toleranceDeg * 1.8f -> AmberSecondary
      else -> CoralAlert
    },
    animationSpec = spring(),
    label = "alignmentColor",
  )

  val holdProgress = if (holdTotalSec > 0) {
    ((holdTotalSec - holdRemainingSec).toFloat() / holdTotalSec.toFloat()).coerceIn(0f, 1f)
  } else 0f

  val animatedHold by animateFloatAsState(
    targetValue = holdProgress,
    animationSpec = spring(),
    label = "holdProgress",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(SlateSurface)
      .border(1.dp, if (isAligned) TealPrimary.copy(alpha = 0.5f) else SlateBorder, RoundedCornerShape(20.dp))
      .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Circular hold timer & alignment ring
    Box(
      modifier = Modifier.size(86.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 7.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        drawArc(
          color = SlateSurfaceElevated,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokeWidth),
        )
        drawArc(
          color = statusColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedHold,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "${holdRemainingSec}s",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = AlabasterText,
        )
        Text(
          text = if (isAligned) "HOLD" else "WAIT",
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
        )
      }
    }

    Spacer(modifier = Modifier.width(16.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
          contentDescription = if (isAligned) "Aligned" else "Adjusting",
          tint = statusColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isAligned) "Aligned — Hold Steady" else directionalCue,
          style = MaterialTheme.typography.titleMedium,
          color = statusColor,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Deviation: ${angularErrorDeg.roundToInt()}° (target ≤ ${toleranceDeg.roundToInt()}°)",
        style = MaterialTheme.typography.labelMedium,
        color = CoolMistText,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        AngleChip(label = "PITCH", valueDeg = pitchDeg)
        AngleChip(label = "TURN", valueDeg = yawDeg)
        AngleChip(label = "ROLL", valueDeg = rollDeg)
      }
    }
  }
}

@Composable
private fun AngleChip(label: String, valueDeg: Float) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(10.dp))
      .background(SlateSurfaceElevated)
      .padding(horizontal = 10.dp, vertical = 5.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = CoolMistText,
    )
    Text(
      text = "${valueDeg.roundToInt()}°",
      style = MaterialTheme.typography.labelMedium,
      color = AlabasterText,
    )
  }
}
