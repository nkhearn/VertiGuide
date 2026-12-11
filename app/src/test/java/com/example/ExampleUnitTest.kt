package com.example

import com.example.domain.ManeuverCatalog
import com.example.domain.ManeuverType
import com.example.sensor.Quaternion
import com.example.sensor.Vec3
import com.example.sensor.extractHeadAngles
import com.example.simulation.AffectedEar
import com.example.simulation.CrystalPhysicsEngine
import com.example.simulation.EarCanalGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {

  @Test
  fun `quaternion head posture avoids gimbal lock when supine extended`() {
    val qSupineExtended = Quaternion.fromHeadPosture(
      yawLeftDeg = 45f,
      pitchBackDeg = 115f,
      rollLeftDownDeg = 0f,
    )
    val angles = extractHeadAngles(qSupineExtended)
    assertTrue("Expected pitch near 115 deg, got ${angles.pitchBackDeg}", abs(angles.pitchBackDeg - 115f) < 3f)
    // Gravity in head space should point toward crown (+Y) and back of head (-Z)
    assertTrue("Expected gravity -Z component when supine", angles.gravityInHead.z < -0.5f)
    assertTrue("Expected gravity +Y component when head extended", angles.gravityInHead.y > 0.2f)
  }

  @Test
  fun `maneuver catalog parameterizes left vs right ear targets`() {
    val leftEpley = ManeuverCatalog.getProtocol(ManeuverType.EPLEY, AffectedEar.LEFT)
    val rightEpley = ManeuverCatalog.getProtocol(ManeuverType.EPLEY, AffectedEar.RIGHT)

    assertEquals(5, leftEpley.steps.size)
    assertEquals(5, rightEpley.steps.size)

    val leftStep1Angles = extractHeadAngles(leftEpley.steps[0].targetQuaternion)
    val rightStep1Angles = extractHeadAngles(rightEpley.steps[0].targetQuaternion)

    assertTrue("Left Epley step 1 should turn head left (+yaw)", leftStep1Angles.yawLeftDeg > 30f)
    assertTrue("Right Epley step 1 should turn head right (-yaw)", rightStep1Angles.yawLeftDeg < -30f)

    // Verify all 4 requested maneuvers exist with valid positive hold durations
    ManeuverType.entries.forEach { type ->
      val protocol = ManeuverCatalog.getProtocol(type, AffectedEar.RIGHT)
      assertTrue("${type.name} should have >= 4 steps", protocol.steps.size >= 4)
      assertTrue(protocol.steps.all { it.holdSeconds > 0 && it.toleranceDeg > 0f })
    }
  }

  @Test
  fun `crystal physics engine advances crystals along posterior canal under supine gravity`() {
    val canal = EarCanalGeometry.posteriorCanalPoints(AffectedEar.RIGHT)
    val engine = CrystalPhysicsEngine()
    engine.resetToAmpulla()
    val startProgress = engine.averageProgress()

    // Simulate Epley Step 2 posture for Right ear
    val step2Quat = ManeuverCatalog.getProtocol(ManeuverType.EPLEY, AffectedEar.RIGHT).steps[1].targetQuaternion
    val gravityInHead = extractHeadAngles(step2Quat).gravityInHead

    repeat(90) {
      engine.step(dtSeconds = 0.03f, gravityInHead = gravityInHead, canalPoints = canal)
    }

    val endProgress = engine.averageProgress()
    assertTrue("Expected crystals to move from ampulla ($startProgress -> $endProgress)", endProgress > startProgress + 0.05f)
  }
}
