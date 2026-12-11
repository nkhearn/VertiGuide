package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.sensor.Quaternion
import com.example.sensor.Vec3
import com.example.simulation.AffectedEar
import com.example.simulation.EarCanalGeometry
import com.example.simulation.TargetCanal
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoolMistText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealPrimary
import kotlin.math.min

private data class ProjectedSegment(
  val start2D: Offset,
  val end2D: Offset,
  val avgDepth: Float,
  val radiusPx: Float,
  val color: Color,
  val glow: Boolean,
)

private data class ProjectedParticle(
  val center2D: Offset,
  val depth: Float,
  val radiusPx: Float,
  val isCrystal: Boolean,
  val color: Color,
)

/**
 * Interactive 3D perspective Canvas rendering the selected inner ear's three semicircular canals
 * (Posterior, Horizontal, Anterior), Utricle vestibule, live gravity vector, and otoconia crystal
 * particles rotating smoothly with the user's real-time calibrated head quaternion.
 */
@Composable
fun EarCanal3DCanvas(
  affectedEar: AffectedEar,
  activeCanal: TargetCanal,
  headQuaternion: Quaternion,
  crystalPositions: List<Pair<Vec3, Float>>,
  isAligned: Boolean,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
) {
  val posteriorPts = remember(affectedEar) { EarCanalGeometry.posteriorCanalPoints(affectedEar) }
  val horizontalPts = remember(affectedEar) { EarCanalGeometry.horizontalCanalPoints(affectedEar) }
  val anteriorPts = remember(affectedEar) { EarCanalGeometry.anteriorCanalPoints(affectedEar) }

  // Fixed slight isometric camera pitch/yaw in world space so 3D canal loops separate clearly
  val cameraViewQuat = remember {
    val camPitch = Quaternion.fromAxisAngle(Vec3.UNIT_X, 16f)
    val camYaw = Quaternion.fromAxisAngle(Vec3.UNIT_Y, -24f)
    (camPitch * camYaw).normalized()
  }

  val activeColor = if (isAligned) TealPrimary else Color(0xFF63B3ED)
  val inactiveColor = Color(0xFF3A4E66)

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.radialGradient(
          colors = listOf(Color(0xFF132230), ObsidianBg),
        )
      )
      .border(1.dp, if (isAligned) TealPrimary.copy(alpha = 0.55f) else SlateBorder, RoundedCornerShape(24.dp)),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val scale = min(size.width, size.height) * 0.42f
      val centerX = size.width * 0.5f
      val centerY = size.height * 0.5f
      val cameraDist = 3.2f

      fun project(headSpacePt: Vec3): Pair<Offset, Float> {
        // Rotate ear model by calibrated head orientation in World space, then into Camera view
        val worldPt = headQuaternion.rotate(headSpacePt)
        val camPt = cameraViewQuat.rotate(worldPt)
        val zPerspective = (cameraDist - camPt.z).coerceAtLeast(0.8f)
        val factor = (cameraDist / zPerspective) * scale
        // Screen Y is inverted relative to +Y Up
        val sx = centerX + camPt.x * factor
        val sy = centerY - camPt.y * factor
        return Offset(sx, sy) to camPt.z
      }

      // Draw subtle reference horizon ring & gravity arrow (gravity always points straight down in World!)
      drawGravityReference(size.width, size.height, scale)

      val segments = ArrayList<ProjectedSegment>(140)

      fun addCanalSegments(pts: List<Vec3>, baseColor: Color, isHighlighted: Boolean) {
        val projected = pts.map { project(it) }
        val strokeBase = if (isHighlighted) scale * 0.085f else scale * 0.055f
        for (i in 0 until projected.lastIndex) {
          val (p0, z0) = projected[i]
          val (p1, z1) = projected[i + 1]
          val avgZ = (z0 + z1) * 0.5f
          // Depth shading: closer (+Z) is brighter, farther (-Z) is dimmer
          val depthAlpha = ((avgZ + 0.9f) / 1.8f).coerceIn(0.28f, 1.0f)
          val shaded = baseColor.copy(alpha = if (isHighlighted) (0.35f + 0.55f * depthAlpha) else (0.18f + 0.35f * depthAlpha))
          segments.add(
            ProjectedSegment(
              start2D = p0,
              end2D = p1,
              avgDepth = avgZ,
              radiusPx = strokeBase,
              color = shaded,
              glow = isHighlighted,
            )
          )
        }
      }

      addCanalSegments(
        anteriorPts,
        inactiveColor,
        isHighlighted = false,
      )
      addCanalSegments(
        horizontalPts,
        if (activeCanal == TargetCanal.HORIZONTAL) activeColor else inactiveColor,
        isHighlighted = activeCanal == TargetCanal.HORIZONTAL,
      )
      addCanalSegments(
        posteriorPts,
        if (activeCanal == TargetCanal.POSTERIOR) activeColor else inactiveColor,
        isHighlighted = activeCanal == TargetCanal.POSTERIOR,
      )

      // Painter's algorithm sort: draw farthest (-Z) first, closest (+Z) last
      segments.sortBy { it.avgDepth }

      for (seg in segments) {
        if (seg.glow) {
          drawLine(
            color = seg.color.copy(alpha = seg.color.alpha * 0.28f),
            start = seg.start2D,
            end = seg.end2D,
            strokeWidth = seg.radiusPx * 1.9f,
            cap = StrokeCap.Round,
          )
        }
        drawLine(
          color = seg.color,
          start = seg.start2D,
          end = seg.end2D,
          strokeWidth = seg.radiusPx,
          cap = StrokeCap.Round,
        )
        // Subtle specular highlight core on highlighted canal
        if (seg.glow) {
          drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = seg.start2D,
            end = seg.end2D,
            strokeWidth = seg.radiusPx * 0.28f,
            cap = StrokeCap.Round,
          )
        }
      }

      // Project Utricle & Ampulla & Otoconia crystals
      val particles = ArrayList<ProjectedParticle>(10)
      val (utricle2D, utricleZ) = project(Vec3(affectedEar.sign * 0.04f, 0.02f, 0f))
      particles.add(
        ProjectedParticle(
          center2D = utricle2D,
          depth = utricleZ,
          radiusPx = scale * 0.13f,
          isCrystal = false,
          color = TealPrimary.copy(alpha = 0.28f),
        )
      )

      crystalPositions.forEach { (pt, sizeScale) ->
        val (p2d, pz) = project(pt)
        particles.add(
          ProjectedParticle(
            center2D = p2d,
            depth = pz + 0.05f,
            radiusPx = scale * 0.042f * sizeScale,
            isCrystal = true,
            color = AmberSecondary,
          )
        )
      }

      particles.sortBy { it.depth }
      for (item in particles) {
        if (item.isCrystal) {
          // Outer soft glow
          drawCircle(
            color = item.color.copy(alpha = 0.35f),
            radius = item.radiusPx * 2.1f,
            center = item.center2D,
          )
          // Crystal body
          drawCircle(
            color = item.color,
            radius = item.radiusPx,
            center = item.center2D,
          )
          // Specular dot
          drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = item.radiusPx * 0.35f,
            center = item.center2D + Offset(-item.radiusPx * 0.28f, -item.radiusPx * 0.28f),
          )
        } else {
          // Utricle translucent chamber
          drawCircle(
            color = item.color,
            radius = item.radiusPx,
            center = item.center2D,
          )
          drawCircle(
            color = TealPrimary.copy(alpha = 0.65f),
            radius = item.radiusPx,
            center = item.center2D,
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }

      // Draw head nose orientation tick so user can clearly tell which way the ear is facing
      val nosePt = project(Vec3(0f, 0f, 0.88f)).first
      val originPt = project(Vec3.ZERO).first
      drawLine(
        color = CoolMistText.copy(alpha = 0.22f),
        start = originPt,
        end = nosePt,
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = CoolMistText.copy(alpha = 0.45f),
        radius = 3.dp.toPx(),
        center = nosePt,
      )
    }

    // Subtle anatomical legend overlay
    Text(
      text = badgeText ?: "${affectedEar.displayName} • ${activeCanal.label}",
      style = MaterialTheme.typography.labelSmall,
      color = CoolMistText,
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(14.dp),
    )

    Text(
      text = "Amber = Crystals  •  G ↓",
      style = MaterialTheme.typography.labelSmall,
      color = AmberSecondary.copy(alpha = 0.9f),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(14.dp),
    )
  }
}

private fun DrawScope.drawGravityReference(width: Float, height: Float, scale: Float) {
  // Subtle concentric clinical reticle
  val center = Offset(width * 0.5f, height * 0.5f)
  drawCircle(
    color = SlateBorder.copy(alpha = 0.45f),
    radius = scale * 1.05f,
    center = center,
    style = Stroke(width = 1.dp.toPx()),
  )
  // Gravity arrow on bottom-left showing true downward pull
  val gx = width * 0.08f
  val gTop = height * 0.72f
  val gBottom = height * 0.88f
  drawLine(
    color = CoolMistText.copy(alpha = 0.4f),
    start = Offset(gx, gTop),
    end = Offset(gx, gBottom),
    strokeWidth = 2.dp.toPx(),
    cap = StrokeCap.Round,
  )
  val arrowPath = Path().apply {
    moveTo(gx, gBottom + 4.dp.toPx())
    lineTo(gx - 5.dp.toPx(), gBottom - 4.dp.toPx())
    lineTo(gx + 5.dp.toPx(), gBottom - 4.dp.toPx())
    close()
  }
  drawPath(arrowPath, color = CoolMistText.copy(alpha = 0.5f))
}
