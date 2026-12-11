package com.example.sensor

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
  operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)

  operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)

  operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

  fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

  fun cross(other: Vec3): Vec3 =
    Vec3(
      y * other.z - z * other.y,
      z * other.x - x * other.z,
      x * other.y - y * other.x,
    )

  fun length(): Float = sqrt(x * x + y * y + z * z)

  fun normalized(): Vec3 {
    val len = length()
    return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
  }

  companion object {
    val ZERO = Vec3(0f, 0f, 0f)
    val UNIT_X = Vec3(1f, 0f, 0f)
    val UNIT_Y = Vec3(0f, 1f, 0f)
    val UNIT_Z = Vec3(0f, 0f, 1f)
  }
}

data class Quaternion(val w: Float, val x: Float, val y: Float, val z: Float) {
  fun conjugate(): Quaternion = Quaternion(w, -x, -y, -z)

  fun normalized(): Quaternion {
    val norm = sqrt(w * w + x * x + y * y + z * z)
    return if (norm > 1e-6f) {
      Quaternion(w / norm, x / norm, y / norm, z / norm)
    } else {
      IDENTITY
    }
  }

  operator fun times(q: Quaternion): Quaternion =
    Quaternion(
      w = w * q.w - x * q.x - y * q.y - z * q.z,
      x = w * q.x + x * q.w + y * q.z - z * q.y,
      y = w * q.y - x * q.z + y * q.w + z * q.x,
      z = w * q.z + x * q.y - y * q.x + z * q.w,
    )

  fun dot(q: Quaternion): Float = w * q.w + x * q.x + y * q.y + z * q.z

  fun rotate(v: Vec3): Vec3 {
    val qv = Quaternion(0f, v.x, v.y, v.z)
    val res = this * qv * conjugate()
    return Vec3(res.x, res.y, res.z)
  }

  fun angularDistanceDegrees(other: Quaternion): Float {
    val d = kotlin.math.abs(this.normalized().dot(other.normalized())).coerceIn(0f, 1f)
    return (2f * acos(d) * RAD_TO_DEG)
  }

  companion object {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    val IDENTITY = Quaternion(1f, 0f, 0f, 0f)

    fun fromAxisAngle(axis: Vec3, angleDeg: Float): Quaternion {
      val unit = axis.normalized()
      val halfRad = angleDeg * DEG_TO_RAD * 0.5f
      val s = sin(halfRad)
      return Quaternion(cos(halfRad), unit.x * s, unit.y * s, unit.z * s).normalized()
    }

    /**
     * Constructs a relative head orientation quaternion in Anatomical Head Coordinates:
     * +X = Left, +Y = Up (Crown), +Z = Forward (Nose).
     *
     * Applied sequentially in intrinsic head order:
     * 1) Yaw (positive = turn head Left, negative = turn head Right) around +Y
     * 2) PitchBack (positive = tilt head backward / lie supine, negative = chin tuck) around -X
     * 3) Roll (positive = tilt right ear toward right shoulder? Let's define positive roll = tilt Left ear down toward Left shoulder, around -Z)
     */
    fun fromHeadPosture(yawLeftDeg: Float, pitchBackDeg: Float, rollLeftDownDeg: Float): Quaternion {
      val qYaw = fromAxisAngle(Vec3.UNIT_Y, yawLeftDeg)
      val qPitch = fromAxisAngle(Vec3(-1f, 0f, 0f), pitchBackDeg)
      val qRoll = fromAxisAngle(Vec3(0f, 0f, -1f), rollLeftDownDeg)
      return (qYaw * qPitch * qRoll).normalized()
    }

    /**
     * Builds a quaternion from orthonormal world basis columns (xAxis, yAxis, zAxis).
     */
    fun fromBasis(xAxis: Vec3, yAxis: Vec3, zAxis: Vec3): Quaternion {
      val m00 = xAxis.x
      val m01 = yAxis.x
      val m02 = zAxis.x
      val m10 = xAxis.y
      val m11 = yAxis.y
      val m12 = zAxis.y
      val m20 = xAxis.z
      val m21 = yAxis.z
      val m22 = zAxis.z

      val trace = m00 + m11 + m22
      return if (trace > 0f) {
        val s = sqrt(trace + 1f) * 2f
        Quaternion(
          w = 0.25f * s,
          x = (m21 - m12) / s,
          y = (m02 - m20) / s,
          z = (m10 - m01) / s,
        ).normalized()
      } else if (m00 > m11 && m00 > m22) {
        val s = sqrt(1f + m00 - m11 - m22) * 2f
        Quaternion(
          w = (m21 - m12) / s,
          x = 0.25f * s,
          y = (m01 + m10) / s,
          z = (m02 + m20) / s,
        ).normalized()
      } else if (m11 > m22) {
        val s = sqrt(1f + m11 - m00 - m22) * 2f
        Quaternion(
          w = (m02 - m20) / s,
          x = (m01 + m10) / s,
          y = 0.25f * s,
          z = (m12 + m21) / s,
        ).normalized()
      } else {
        val s = sqrt(1f + m22 - m00 - m11) * 2f
        Quaternion(
          w = (m10 - m01) / s,
          x = (m02 + m20) / s,
          y = (m12 + m21) / s,
          z = 0.25f * s,
        ).normalized()
      }
    }

    fun slerp(a: Quaternion, b: Quaternion, t: Float): Quaternion {
      var dot = a.dot(b)
      var bNorm = b
      if (dot < 0f) {
        bNorm = Quaternion(-b.w, -b.x, -b.y, -b.z)
        dot = -dot
      }
      if (dot > 0.9995f) {
        return Quaternion(
          a.w + t * (bNorm.w - a.w),
          a.x + t * (bNorm.x - a.x),
          a.y + t * (bNorm.y - a.y),
          a.z + t * (bNorm.z - a.z),
        ).normalized()
      }
      val theta0 = acos(dot.coerceIn(-1f, 1f))
      val theta = theta0 * t
      val sinTheta = sin(theta)
      val sinTheta0 = sin(theta0)
      val s0 = cos(theta) - dot * sinTheta / sinTheta0
      val s1 = sinTheta / sinTheta0
      return Quaternion(
        s0 * a.w + s1 * bNorm.w,
        s0 * a.x + s1 * bNorm.x,
        s0 * a.y + s1 * bNorm.y,
        s0 * a.z + s1 * bNorm.z,
      ).normalized()
    }
  }
}

/**
 * Extracts intuitive anatomical head angles from a calibrated relative head quaternion:
 * - pitchBackDeg: 0° upright, +90° supine (face up), +115° head extended back 25°, -30° chin tucked
 * - yawLeftDeg: horizontal heading relative to neutral (+ left, - right)
 * - rollLeftDownDeg: side tilt relative to gravity (+ left ear down, - right ear down)
 */
data class HeadAngles(
  val yawLeftDeg: Float,
  val pitchBackDeg: Float,
  val rollLeftDownDeg: Float,
  val gravityInHead: Vec3,
)

fun extractHeadAngles(qRel: Quaternion): HeadAngles {
  // In Reference Head Space (where upright neutral is Identity):
  // Reference Up = (0, 1, 0), Reference Forward = (0, 0, 1), Reference Left = (1, 0, 0).
  // Gravity in Reference Space points down: (0, -1, 0).
  val gHead = qRel.conjugate().rotate(Vec3(0f, -1f, 0f)).normalized()

  // Current Head Nose (+Z) and Crown (+Y) in Reference Space:
  val noseWorld = qRel.rotate(Vec3.UNIT_Z).normalized()
  val crownWorld = qRel.rotate(Vec3.UNIT_Y).normalized()
  val leftWorld = qRel.rotate(Vec3.UNIT_X).normalized()

  // Pitch back: how much the nose tilts up toward Reference Up (+Y) and crown tilts back
  // At upright: noseWorld.y = 0, crownWorld.y = 1 -> atan2(0, 1) = 0°
  // Supine (+90°): noseWorld.y = 1, crownWorld.y = 0 -> atan2(1, 0) = +90°
  // Extended 25° (+115°): noseWorld.y = cos25, crownWorld.y = -sin25 -> +115°
  // Prone (-90°): noseWorld.y = -1, crownWorld.y = 0 -> -90°
  val horizUp = sqrt(noseWorld.x * noseWorld.x + noseWorld.z * noseWorld.z)
  val pitchBackDeg = atan2(noseWorld.y, if (crownWorld.y >= 0f) horizUp else -horizUp) *
    Quaternion.RAD_TO_DEG

  // Yaw in horizontal plane (Reference X-Z plane, where +Z is Forward and +X is Left):
  // If nose is nearly vertical (supine/prone), derive horizontal heading from crown or left vector!
  val yawLeftDeg =
    if (horizUp > 0.25f) {
      atan2(noseWorld.x, noseWorld.z) * Quaternion.RAD_TO_DEG
    } else {
      // Lying supine: crown points away from feet; -crown points toward feet (forward if facing up)
      // Wait: if lying supine looking straight up, crown points toward -Z (back of room), so -crownWorld is +Z!
      val dir = if (noseWorld.y >= 0f) crownWorld * -1f else crownWorld
      atan2(dir.x, dir.z) * Quaternion.RAD_TO_DEG
    }

  // Roll (Left ear down vs Right ear down): dot product of leftWorld with Reference Up (+Y)
  // Actually when Left ear goes down, leftWorld points toward Gravity (-Y), so -leftWorld.y > 0!
  val rollLeftDownDeg =
    atan2(-leftWorld.y, sqrt(leftWorld.x * leftWorld.x + leftWorld.z * leftWorld.z)) *
      Quaternion.RAD_TO_DEG

  return HeadAngles(
    yawLeftDeg = yawLeftDeg,
    pitchBackDeg = pitchBackDeg,
    rollLeftDownDeg = rollLeftDownDeg,
    gravityInHead = gHead,
  )
}
