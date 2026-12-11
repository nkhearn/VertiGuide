package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

enum class MountPosition(val labelResName: String) {
  FOREHEAD("Forehead"),
  LEFT_SIDE("Left Side of Face"),
  RIGHT_SIDE("Right Side of Face"),
}

enum class SensorSourceMode {
  GAME_ROTATION_VECTOR,
  ROTATION_VECTOR,
  ACCEL_GYRO_FALLBACK,
  UNAVAILABLE,
}

data class SensorTelemetry(
  val sourceMode: SensorSourceMode = SensorSourceMode.UNAVAILABLE,
  val isCalibrated: Boolean = false,
  val relativeHeadQuaternion: Quaternion = Quaternion.IDENTITY,
  val headAngles: HeadAngles = HeadAngles(0f, 0f, 0f, Vec3(0f, -1f, 0f)),
  val hasGravityReading: Boolean = false,
)

/**
 * Fuses Android orientation sensors (Game Rotation Vector preferred to avoid bedframe magnetic
 * distortion, with fallback to Rotation Vector or Accel+Gyro complementary fusion) into
 * calibrated Anatomical Head Coordinates (+X Left, +Y Up, +Z Forward) regardless of whether
 * the phone is strapped to the forehead or either side of the face.
 */
class HeadOrientationTracker(context: Context) : SensorEventListener {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

  private val gameRotationSensor: Sensor? =
    sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
  private val rotationSensor: Sensor? =
    sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
  private val accelSensor: Sensor? =
    sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val gyroSensor: Sensor? =
    sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
  private val magSensor: Sensor? =
    sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

  private val _telemetry = MutableStateFlow(
    SensorTelemetry(sourceMode = determineInitialMode())
  )
  val telemetry: StateFlow<SensorTelemetry> = _telemetry.asStateFlow()

  private var mountPosition: MountPosition = MountPosition.FOREHEAD
  private var latestWorldFromHead: Quaternion = Quaternion.IDENTITY
  private var calibratedRefWorldFromHead: Quaternion? = null

  // Fallback fusion state
  private val accelValues = FloatArray(3)
  private val magValues = FloatArray(3)
  private var hasAccel = false
  private var hasMag = false
  private var lastGyroTimestampNs = 0L
  private var fallbackWorldFromPhone: Quaternion = Quaternion.IDENTITY
  private var isListening = false

  private fun determineInitialMode(): SensorSourceMode =
    when {
      gameRotationSensor != null -> SensorSourceMode.GAME_ROTATION_VECTOR
      rotationSensor != null -> SensorSourceMode.ROTATION_VECTOR
      accelSensor != null -> SensorSourceMode.ACCEL_GYRO_FALLBACK
      else -> SensorSourceMode.UNAVAILABLE
    }

  fun setMountPosition(mount: MountPosition) {
    mountPosition = mount
  }

  fun start() {
    if (isListening) return
    val mode = determineInitialMode()
    _telemetry.value = _telemetry.value.copy(sourceMode = mode)
    when (mode) {
      SensorSourceMode.GAME_ROTATION_VECTOR -> {
        sensorManager.registerListener(this, gameRotationSensor, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
      }
      SensorSourceMode.ROTATION_VECTOR -> {
        sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
      }
      SensorSourceMode.ACCEL_GYRO_FALLBACK -> {
        accelSensor?.let {
          sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroSensor?.let {
          sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magSensor?.let {
          sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        isListening = true
      }
      SensorSourceMode.UNAVAILABLE -> Unit
    }
  }

  fun stop() {
    if (!isListening) return
    sensorManager.unregisterListener(this)
    isListening = false
    lastGyroTimestampNs = 0L
  }

  /**
   * Captures current upright heading while preserving true vertical gravity alignment so pitch/roll
   * targets remain accurate relative to earth gravity even if the user tilted slightly at start.
   */
  fun calibrateNeutral() {
    val current = latestWorldFromHead
    val forwardWorld = current.rotate(Vec3.UNIT_Z)
    // Project head forward vector onto the horizontal Earth plane (World X-Y, where +Z is World Up)
    val horizForward = Vec3(forwardWorld.x, forwardWorld.y, 0f)
    val refForward =
      if (horizForward.length() > 0.1f) horizForward.normalized() else Vec3(0f, 1f, 0f)
    val refUp = Vec3(0f, 0f, 1f) // Earth Up in Android SensorManager world coords
    val refLeft = refUp.cross(refForward).normalized() // Left (+X) x Up (+Y) = Forward (+Z)

    // Basis columns in Android World Coordinates for Neutral Upright Head:
    // Head +X = refLeft, Head +Y = refUp, Head +Z = refForward
    calibratedRefWorldFromHead = Quaternion.fromBasis(refLeft, refUp, refForward)
    emitTelemetry(current)
  }

  fun clearCalibration() {
    calibratedRefWorldFromHead = null
    _telemetry.value = _telemetry.value.copy(isCalibrated = false)
  }

  override fun onSensorChanged(event: SensorEvent) {
    when (event.sensor.type) {
      Sensor.TYPE_GAME_ROTATION_VECTOR,
      Sensor.TYPE_ROTATION_VECTOR -> {
        val quatArray = FloatArray(4)
        SensorManager.getQuaternionFromVector(quatArray, event.values)
        // SensorManager returns [w, x, y, z]
        val worldFromPhone = Quaternion(quatArray[0], quatArray[1], quatArray[2], quatArray[3]).normalized()
        updateFromWorldPhone(worldFromPhone)
      }
      Sensor.TYPE_ACCELEROMETER -> {
        System.arraycopy(event.values, 0, accelValues, 0, 3)
        hasAccel = true
        if (gyroSensor == null) {
          computeAccelMagOrientation()
        } else {
          fuseAccelWithGyro()
        }
      }
      Sensor.TYPE_MAGNETIC_FIELD -> {
        System.arraycopy(event.values, 0, magValues, 0, 3)
        hasMag = true
      }
      Sensor.TYPE_GYROSCOPE -> {
        if (lastGyroTimestampNs != 0L) {
          val dt = (event.timestamp - lastGyroTimestampNs) * 1e-9f
          if (dt in 0f..0.2f) {
            val omega = Vec3(event.values[0], event.values[1], event.values[2])
            val mag = omega.length()
            if (mag > 1e-4f) {
              val angleDeg = (mag * dt) * Quaternion.RAD_TO_DEG
              val delta = Quaternion.fromAxisAngle(omega / mag, angleDeg)
              fallbackWorldFromPhone = (fallbackWorldFromPhone * delta).normalized()
            }
          }
        }
        lastGyroTimestampNs = event.timestamp
        if (hasAccel) {
          fuseAccelWithGyro()
        } else {
          updateFromWorldPhone(fallbackWorldFromPhone)
        }
      }
    }
  }

  private operator fun Vec3.div(scalar: Float): Vec3 = Vec3(x / scalar, y / scalar, z / scalar)

  private fun computeAccelMagOrientation() {
    if (!hasAccel) return
    val gWorldFromPhone = if (hasMag) {
      val rotMatrix = FloatArray(9)
      if (SensorManager.getRotationMatrix(rotMatrix, null, accelValues, magValues)) {
        matrixToQuaternion(rotMatrix)
      } else {
        gravityVectorToWorldFromPhone(accelValues)
      }
    } else {
      gravityVectorToWorldFromPhone(accelValues)
    }
    fallbackWorldFromPhone = gWorldFromPhone
    updateFromWorldPhone(gWorldFromPhone)
  }

  private fun fuseAccelWithGyro() {
    if (!hasAccel) return
    val accelQuat = gravityVectorToWorldFromPhone(accelValues)
    // Complementary blend toward accelerometer tilt while preserving gyro heading
    fallbackWorldFromPhone = Quaternion.slerp(fallbackWorldFromPhone, accelQuat, 0.06f)
    updateFromWorldPhone(fallbackWorldFromPhone)
  }

  private fun gravityVectorToWorldFromPhone(accel: FloatArray): Quaternion {
    // Accelerometer measures reaction to gravity (+Z_world in phone coordinates when stationary)
    val upInPhone = Vec3(accel[0], accel[1], accel[2]).normalized()
    // Build an orthonormal phone frame whose up aligns with World +Z
    val approxForward = if (kotlin.math.abs(upInPhone.z) < 0.9f) Vec3.UNIT_Z else Vec3.UNIT_Y
    val xPhone = approxForward.cross(upInPhone).normalized()
    val yPhone = upInPhone.cross(xPhone).normalized()
    // World vectors of phone axes: we want R_world_from_phone such that R * upInPhone = (0,0,1)
    // Using transpose (inverse) of basis [xPhone, yPhone, upInPhone]
    val r00 = xPhone.x; val r01 = xPhone.y; val r02 = xPhone.z
    val r10 = yPhone.x; val r11 = yPhone.y; val r12 = yPhone.z
    val r20 = upInPhone.x; val r21 = upInPhone.y; val r22 = upInPhone.z
    return Quaternion.fromBasis(
      Vec3(r00, r10, r20),
      Vec3(r01, r11, r21),
      Vec3(r02, r12, r22),
    )
  }

  private fun matrixToQuaternion(m: FloatArray): Quaternion =
    Quaternion.fromBasis(
      Vec3(m[0], m[3], m[6]),
      Vec3(m[1], m[4], m[7]),
      Vec3(m[2], m[5], m[8]),
    )

  private fun mountHeadFromPhone(): Quaternion =
    when (mountPosition) {
      // Forehead: screen faces outward (+Z_phone = +Z_head Forward, +Y_phone = +Y_head Up, +X_phone = +X_head Left)
      MountPosition.FOREHEAD -> Quaternion.IDENTITY
      // Left side of face: phone screen faces Left (+X_head), so phone +Z maps to Head +X -> +90° around Head +Y
      MountPosition.LEFT_SIDE -> Quaternion.fromAxisAngle(Vec3.UNIT_Y, 90f)
      // Right side of face: phone screen faces Right (-X_head), so phone +Z maps to Head -X -> -90° around Head +Y
      MountPosition.RIGHT_SIDE -> Quaternion.fromAxisAngle(Vec3.UNIT_Y, -90f)
    }

  private fun updateFromWorldPhone(worldFromPhone: Quaternion) {
    val headFromPhone = mountHeadFromPhone()
    val worldFromHead = (worldFromPhone * headFromPhone.conjugate()).normalized()
    latestWorldFromHead = worldFromHead
    emitTelemetry(worldFromHead)
  }

  private fun emitTelemetry(worldFromHead: Quaternion) {
    val ref = calibratedRefWorldFromHead
    val qRel = if (ref != null) {
      (ref.conjugate() * worldFromHead).normalized()
    } else {
      // Before explicit calibration, align vertical world Z to Head Y for live preview
      val defaultRef = Quaternion.fromAxisAngle(Vec3.UNIT_X, 90f)
      (defaultRef.conjugate() * worldFromHead).normalized()
    }
    val angles = extractHeadAngles(qRel)
    _telemetry.value = _telemetry.value.copy(
      isCalibrated = ref != null,
      relativeHeadQuaternion = qRel,
      headAngles = angles,
      hasGravityReading = true,
    )
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
