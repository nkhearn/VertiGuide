package com.example.simulation

import com.example.sensor.Quaternion
import com.example.sensor.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AffectedEar(val displayName: String, val sign: Float) {
  LEFT("Left Ear", 1f),
  RIGHT("Right Ear", -1f),
}

enum class TargetCanal(val label: String) {
  POSTERIOR("Posterior Semicircular Canal"),
  HORIZONTAL("Horizontal (Lateral) Canal"),
}

data class CanalSample(
  val position: Vec3,
  val tangent: Vec3,
)

/**
 * Generates anatomically faithful 3D centerlines for the three semicircular canals
 * (Posterior, Horizontal, Anterior) and the Utricle vestibule for either the Left or Right ear
 * in Anatomical Head Coordinates (+X Left, +Y Up, +Z Forward).
 */
object EarCanalGeometry {

  private const val SAMPLES = 44

  /**
   * Returns a normalized 3D centerline for the Posterior canal from Ampulla (u = 0)
   * through the dependent loop (u = 0.35..0.65) and Common Crus (u = 0.85) into the Utricle (u = 1.0).
   */
  fun posteriorCanalPoints(ear: AffectedEar): List<Vec3> {
    val s = ear.sign // +1 Left, -1 Right
    // Posterior canal lies in a vertical plane angled 45° laterally and backward:
    // Radial outward direction in horizontal plane = (s * 0.707, 0, -0.707)
    val radial = Vec3(s * 0.7071f, 0f, -0.7071f)
    val up = Vec3.UNIT_Y
    val center = radial * 0.42f + Vec3(0f, -0.08f, 0f)
    val radius = 0.44f

    return (0..SAMPLES).map { idx ->
      val u = idx.toFloat() / SAMPLES
      if (u <= 0.85f) {
        // Sweep from inferior-anterior ampulla (-115°) around posterior-inferior-superior arc to common crus (+110°)
        val t = u / 0.85f
        val thetaDeg = -115f + t * 225f
        val rad = thetaDeg * (PI / 180.0).toFloat()
        center + radial * (cos(rad) * radius) + up * (sin(rad) * radius)
      } else {
        // Common crus descending straight into the Utricle at origin (0, 0, 0)
        val t = (u - 0.85f) / 0.15f
        val endArcRad = 110f * (PI / 180.0).toFloat()
        val crusStart = center + radial * (cos(endArcRad) * radius) + up * (sin(endArcRad) * radius)
        val utricleEntry = Vec3(s * 0.04f, 0.02f, 0f)
        crusStart * (1f - t) + utricleEntry * t
      }
    }
  }

  /**
   * Returns a normalized 3D centerline for the Horizontal (Lateral) canal tilted 30° up anteriorly,
   * from Anterior Ampulla (u = 0) around the lateral loop into the Posterior Utricle (u = 1.0).
   */
  fun horizontalCanalPoints(ear: AffectedEar): List<Vec3> {
    val s = ear.sign
    val lateral = Vec3(s, 0f, 0f)
    // Tilted 30° up anteriorly
    val antPost = Vec3(0f, 0.5f, 0.866f).normalized()
    val center = lateral * 0.36f + Vec3(0f, 0.08f, 0f)
    val radius = 0.40f

    return (0..SAMPLES).map { idx ->
      val u = idx.toFloat() / SAMPLES
      if (u <= 0.88f) {
        val t = u / 0.88f
        // Start near anterior ampulla (+85° toward nose), sweep laterally (0°) to posterior (-140°)
        val thetaDeg = 85f - t * 235f
        val rad = thetaDeg * (PI / 180.0).toFloat()
        center + lateral * (cos(rad) * radius) + antPost * (sin(rad) * radius)
      } else {
        val t = (u - 0.88f) / 0.12f
        val endRad = -150f * (PI / 180.0).toFloat()
        val tail = center + lateral * (cos(endRad) * radius) + antPost * (sin(endRad) * radius)
        val utricleEntry = Vec3(s * 0.05f, 0.02f, -0.04f)
        tail * (1f - t) + utricleEntry * t
      }
    }
  }

  /**
   * Anterior (Superior) semicircular canal for complete 3D labyrinth context.
   */
  fun anteriorCanalPoints(ear: AffectedEar): List<Vec3> {
    val s = ear.sign
    val radial = Vec3(s * 0.7071f, 0f, 0.7071f)
    val up = Vec3.UNIT_Y
    val center = radial * 0.34f + Vec3(0f, 0.28f, 0f)
    val radius = 0.40f

    return (0..32).map { idx ->
      val t = idx.toFloat() / 32f
      val thetaDeg = -45f + t * 225f
      val rad = thetaDeg * (PI / 180.0).toFloat()
      center + radial * (cos(rad) * radius) + up * (sin(rad) * radius)
    }
  }

  fun sampleCanal(points: List<Vec3>, u: Float): CanalSample {
    val clamped = u.coerceIn(0f, 1f)
    val maxIdx = points.lastIndex
    val scaled = clamped * maxIdx
    val i0 = scaled.toInt().coerceIn(0, maxIdx - 1)
    val frac = scaled - i0
    val p0 = points[i0]
    val p1 = points[i0 + 1]
    val pos = p0 * (1f - frac) + p1 * frac
    val tangent = (p1 - p0).normalized()
    return CanalSample(pos, tangent)
  }
}

/**
 * Gravity-driven fluid-damped otoconia crystal cluster simulator.
 * Each particle slides along the active semicircular canal's 3D centerline according to the
 * real gravity vector transformed into the Head coordinate frame.
 */
class CrystalPhysicsEngine {
  data class Particle(
    var u: Float,
    var velocity: Float = 0f,
    val radialJitter: Vec3,
    val sizeScale: Float,
  )

  private val particles = listOf(
    Particle(0.06f, 0f, Vec3(0.015f, 0.01f, -0.01f), 1.15f),
    Particle(0.08f, 0f, Vec3(-0.012f, 0.016f, 0.01f), 0.95f),
    Particle(0.10f, 0f, Vec3(0.01f, -0.015f, 0.014f), 1.05f),
    Particle(0.11f, 0f, Vec3(-0.014f, -0.008f, -0.012f), 0.85f),
    Particle(0.13f, 0f, Vec3(0.006f, 0.012f, 0.015f), 0.90f),
  )

  fun resetToAmpulla() {
    val initialPositions = listOf(0.06f, 0.08f, 0.10f, 0.11f, 0.13f)
    particles.forEachIndexed { idx, p ->
      p.u = initialPositions[idx]
      p.velocity = 0f
    }
  }

  fun setTargetProgressForPreview(progress: Float) {
    val base = progress.coerceIn(0.06f, 0.96f)
    particles.forEachIndexed { idx, p ->
      p.u = (base + (idx - 2) * 0.018f).coerceIn(0.04f, 0.98f)
      p.velocity = 0f
    }
  }

  fun step(
    dtSeconds: Float,
    gravityInHead: Vec3,
    canalPoints: List<Vec3>,
    minimumStepFloorProgress: Float = 0.05f,
  ): List<Pair<Vec3, Float>> {
    val dt = dtSeconds.coerceIn(0.001f, 0.05f)
    val gUnit = gravityInHead.normalized()
    return particles.map { p ->
      val sample = EarCanalGeometry.sampleCanal(canalPoints, p.u)
      // Acceleration along canal tangent driven by gravity
      val accel = gUnit.dot(sample.tangent) * 0.55f
      // Viscous endolymph damping
      p.velocity = (p.velocity + accel * dt) * 0.88f
      p.u = (p.u + p.velocity * dt).coerceIn(minimumStepFloorProgress, 0.98f)
      if (p.u >= 0.97f) {
        // Crystals settled into the utricle floor
        p.velocity *= 0.3f
      }
      val updatedSample = EarCanalGeometry.sampleCanal(canalPoints, p.u)
      (updatedSample.position + p.radialJitter) to p.sizeScale
    }
  }

  fun averageProgress(): Float = particles.map { it.u }.average().toFloat()

  fun currentPositions(canalPoints: List<Vec3>): List<Pair<Vec3, Float>> =
    particles.map { p ->
      val sample = EarCanalGeometry.sampleCanal(canalPoints, p.u)
      (sample.position + p.radialJitter) to p.sizeScale
    }
}
