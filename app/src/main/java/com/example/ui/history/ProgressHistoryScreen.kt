package com.example.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ManeuverSessionEntity
import com.example.domain.ManeuverType
import com.example.sensor.MountPosition
import com.example.simulation.AffectedEar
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressHistoryScreen(
  state: HistoryUiState,
  onDeleteSession: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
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
            text = stringResource(R.string.progress_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AlabasterText,
          )
          Text(
            text = stringResource(R.string.progress_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = CoolMistText,
          )
        }
      }

      // Summary KPI row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatCard(
            label = stringResource(R.string.stat_sessions),
            value = "${state.stats.totalSessions}",
            accent = AlabasterText,
            modifier = Modifier.weight(1f),
          )
          StatCard(
            label = stringResource(R.string.stat_accuracy),
            value = "${state.stats.averageAlignmentPercent}%",
            accent = TealPrimary,
            modifier = Modifier.weight(1f),
          )
          val relief = state.stats.averageReliefPoints
          val reliefText = if (state.stats.totalSessions == 0) "—" else {
            val rounded = (relief * 10f).roundToInt() / 10f
            if (rounded >= 0f) "-$rounded" else "+${-rounded}"
          }
          StatCard(
            label = stringResource(R.string.stat_relief),
            value = reliefText,
            accent = AmberSecondary,
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (state.sessions.isEmpty()) {
        item {
          EmptyHistoryCard()
        }
      } else {
        item {
          SymptomTrendChart(sessions = state.sessions.reversed().takeLast(12))
        }

        items(state.sessions, key = { it.id }) { session ->
          SessionHistoryCard(
            session = session,
            onDelete = { onDeleteSession(session.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun StatCard(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = CoolMistText,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall,
      color = accent,
    )
  }
}

@Composable
private fun SymptomTrendChart(sessions: List<ManeuverSessionEntity>) {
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
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.trend_chart_title),
        style = MaterialTheme.typography.titleMedium,
        color = AlabasterText,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("● Pre", style = MaterialTheme.typography.labelSmall, color = AmberSecondary)
        Text("● Post", style = MaterialTheme.typography.labelSmall, color = TealPrimary)
      }
    }

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(150.dp),
    ) {
      val padLeft = 14.dp.toPx()
      val padRight = 14.dp.toPx()
      val padTop = 12.dp.toPx()
      val padBottom = 16.dp.toPx()
      val w = size.width - padLeft - padRight
      val h = size.height - padTop - padBottom

      // Horizontal 1..10 reference lines
      for (level in listOf(2, 5, 8, 10)) {
        val y = padTop + h * (1f - (level - 1f) / 9f)
        drawLine(
          color = SlateBorder.copy(alpha = 0.55f),
          start = Offset(padLeft, y),
          end = Offset(padLeft + w, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      fun xFor(idx: Int): Float =
        if (sessions.size == 1) padLeft + w * 0.5f
        else padLeft + w * (idx.toFloat() / (sessions.size - 1).toFloat())

      fun yFor(score: Int): Float =
        padTop + h * (1f - (score.coerceIn(1, 10) - 1f) / 9f)

      val prePath = Path()
      val postPath = Path()

      sessions.forEachIndexed { idx, s ->
        val x = xFor(idx)
        val yPre = yFor(s.preVertigoScore)
        val yPost = yFor(s.postVertigoScore)
        if (idx == 0) {
          prePath.moveTo(x, yPre)
          postPath.moveTo(x, yPost)
        } else {
          prePath.lineTo(x, yPre)
          postPath.lineTo(x, yPost)
        }
      }

      if (sessions.size > 1) {
        drawPath(
          path = prePath,
          color = AmberSecondary.copy(alpha = 0.75f),
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
          path = postPath,
          color = TealPrimary,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      sessions.forEachIndexed { idx, s ->
        val x = xFor(idx)
        drawCircle(
          color = AmberSecondary,
          radius = 4.dp.toPx(),
          center = Offset(x, yFor(s.preVertigoScore)),
        )
        drawCircle(
          color = TealPrimary,
          radius = 5.dp.toPx(),
          center = Offset(x, yFor(s.postVertigoScore)),
        )
      }
    }
  }
}

@Composable
private fun SessionHistoryCard(
  session: ManeuverSessionEntity,
  onDelete: () -> Unit,
) {
  val dateText = remember(session.timestampMillis) {
    SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.timestampMillis))
  }
  val maneuverTitle = remember(session.maneuverTypeName) {
    runCatching { ManeuverType.valueOf(session.maneuverTypeName).title }.getOrDefault(session.maneuverTypeName)
  }
  val earLabel = remember(session.affectedEarName) {
    runCatching { AffectedEar.valueOf(session.affectedEarName).displayName }.getOrDefault(session.affectedEarName)
  }
  val mountLabel = remember(session.mountPositionName) {
    runCatching { MountPosition.valueOf(session.mountPositionName).labelResName }.getOrDefault(session.mountPositionName)
  }

  val delta = session.preVertigoScore - session.postVertigoScore
  val deltaColor = when {
    delta > 0 -> TealPrimary
    delta == 0 -> CoolMistText
    else -> CoralAlert
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
      .padding(16.dp)
      .testTag("session_card_${session.id}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = maneuverTitle,
          style = MaterialTheme.typography.titleMedium,
          color = AlabasterText,
        )
        Text(
          text = dateText,
          style = MaterialTheme.typography.labelSmall,
          color = CoolMistText,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_session_${session.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.delete_session_cd),
          tint = CoolMistText,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MetadataPill("$earLabel • $mountLabel")
      MetadataPill("${session.stepsCompleted}/${session.totalSteps} steps")
      MetadataPill("${session.alignmentAccuracyPercent}% align")
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SlateSurfaceElevated)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Dizziness: ${session.preVertigoScore} → ${session.postVertigoScore}",
        style = MaterialTheme.typography.labelMedium,
        color = AlabasterText,
      )
      Text(
        text = when {
          delta > 0 -> "Improved by $delta"
          delta == 0 -> "Unchanged"
          else -> "Up by ${-delta}"
        },
        style = MaterialTheme.typography.labelMedium,
        color = deltaColor,
      )
    }

    if (session.notes.isNotBlank()) {
      Text(
        text = session.notes,
        style = MaterialTheme.typography.bodyMedium,
        color = CoolMistText,
      )
    }
  }
}

@Composable
private fun MetadataPill(text: String) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(SlateSurfaceElevated)
      .padding(horizontal = 8.dp, vertical = 4.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = CoolMistText,
    )
  }
}

@Composable
private fun EmptyHistoryCard() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(SlateSurface)
      .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
      .padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(TealDeep),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Timeline,
        contentDescription = null,
        tint = TealPrimary,
        modifier = Modifier.size(32.dp),
      )
    }
    Text(
      text = stringResource(R.string.history_empty_title),
      style = MaterialTheme.typography.titleMedium,
      color = AlabasterText,
    )
    Text(
      text = stringResource(R.string.history_empty_body),
      style = MaterialTheme.typography.bodyMedium,
      color = CoolMistText,
      textAlign = TextAlign.Center,
    )
  }
}
