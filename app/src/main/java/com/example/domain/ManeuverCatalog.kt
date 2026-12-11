package com.example.domain

import com.example.sensor.Quaternion
import com.example.sensor.Vec3
import com.example.simulation.AffectedEar
import com.example.simulation.TargetCanal

enum class ManeuverType(
  val title: String,
  val shortName: String,
  val targetCanal: TargetCanal,
  val durationMinutes: String,
  val summary: String,
  val clinicalNote: String,
) {
  EPLEY(
    title = "Epley Maneuver",
    shortName = "Epley",
    targetCanal = TargetCanal.POSTERIOR,
    durationMinutes = "3–4 min",
    summary = "Gold-standard canalith repositioning for Posterior Canal BPPV using 45° head turns and extension.",
    clinicalNote = "Most common BPPV form (~85%). Keep your chin slightly extended during steps 2 and 3 over a pillow beneath your shoulders.",
  ),
  SEMONT(
    title = "Semont Liberatory Maneuver",
    shortName = "Semont",
    targetCanal = TargetCanal.POSTERIOR,
    durationMinutes = "3 min",
    summary = "Brisk side-to-side liberatory arc designed to dislodge stubborn posterior canal crystals.",
    clinicalNote = "Useful when neck extension is uncomfortable or crystals adhere near the cupula. Move smoothly in a single arc on step 3.",
  ),
  BRANDT_DAROFF(
    title = "Brandt-Daroff Exercises",
    shortName = "Brandt-Daroff",
    targetCanal = TargetCanal.POSTERIOR,
    durationMinutes = "3 min",
    summary = "Gentle side-lying habituation and debris dispersal sequence alternating left and right.",
    clinicalNote = "Often used for residual dizziness or mild bilateral symptoms. Can be repeated 2–3 times daily as advised.",
  ),
  BBQ_ROLL(
    title = "Lempert (BBQ Roll) Maneuver",
    shortName = "BBQ Roll",
    targetCanal = TargetCanal.HORIZONTAL,
    durationMinutes = "3–4 min",
    summary = "Four sequential 90° body-and-head rolls away from the affected ear for Horizontal Canal BPPV.",
    clinicalNote = "Targets horizontal (lateral) canal BPPV where lying on your side triggers intense horizontal vertigo.",
  ),
}

data class ManeuverStep(
  val index: Int,
  val title: String,
  val instruction: String,
  val spokenInstruction: String,
  val directionalHint: String,
  val holdSeconds: Int,
  val targetQuaternion: Quaternion,
  val toleranceDeg: Float,
  val expectedCrystalProgress: Float,
  val targetPitchLabel: String,
  val targetTurnLabel: String,
)

data class ManeuverProtocol(
  val type: ManeuverType,
  val ear: AffectedEar,
  val steps: List<ManeuverStep>,
)

object ManeuverCatalog {

  /**
   * Builds a supine/reclined orientation by pitching backward around Head -X,
   * then rotating around the head/spine +Y axis.
   */
  private fun bedPosture(pitchBackDeg: Float, spineTurnLeftDeg: Float): Quaternion {
    val qPitch = Quaternion.fromAxisAngle(Vec3(-1f, 0f, 0f), pitchBackDeg)
    val qSpin = Quaternion.fromAxisAngle(Vec3.UNIT_Y, spineTurnLeftDeg)
    return (qPitch * qSpin).normalized()
  }

  /**
   * Builds a side-lying posture by tilting sideways around Head -Z (+90° = Left ear down,
   * -90° = Right ear down), then rotating around Head +Y (nose angled up or down 45°).
   */
  private fun sideLyingPosture(sideTiltLeftDownDeg: Float, yawLeftDeg: Float): Quaternion {
    val qRoll = Quaternion.fromAxisAngle(Vec3(0f, 0f, -1f), sideTiltLeftDownDeg)
    val qYaw = Quaternion.fromAxisAngle(Vec3.UNIT_Y, yawLeftDeg)
    return (qRoll * qYaw).normalized()
  }

  fun getProtocol(type: ManeuverType, ear: AffectedEar): ManeuverProtocol {
    val s = ear.sign // +1f Left, -1f Right
    val affectedWord = if (ear == AffectedEar.LEFT) "left" else "right"
    val unaffectedWord = if (ear == AffectedEar.LEFT) "right" else "left"

    val steps =
      when (type) {
        ManeuverType.EPLEY -> listOf(
          ManeuverStep(
            index = 0,
            title = "Turn Head 45° Toward $affectedWord Ear",
            instruction = "Sit upright on the edge of your bed and turn your head 45° toward your $affectedWord ear.",
            spokenInstruction = "Step 1. Sit upright and turn your head 45 degrees toward your $affectedWord ear.",
            directionalHint = "Turn 45° $affectedWord",
            holdSeconds = 6,
            targetQuaternion = bedPosture(pitchBackDeg = 0f, spineTurnLeftDeg = s * 45f),
            toleranceDeg = 20f,
            expectedCrystalProgress = 0.10f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "45° $affectedWord",
          ),
          ManeuverStep(
            index = 1,
            title = "Lie Back with Head Extended",
            instruction = "Keeping your head turned 45° $affectedWord, lie back swiftly so your shoulders rest on a pillow and your head hangs ~25° back.",
            spokenInstruction = "Step 2. Lie back swiftly with your head still turned $affectedWord and tilted 25 degrees back. Hold steady.",
            directionalHint = "Lie back 115°, keep head $affectedWord",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 115f, spineTurnLeftDeg = s * 45f),
            toleranceDeg = 24f,
            expectedCrystalProgress = 0.36f,
            targetPitchLabel = "115° Extended",
            targetTurnLabel = "45° $affectedWord",
          ),
          ManeuverStep(
            index = 2,
            title = "Turn Head 90° Toward $unaffectedWord Ear",
            instruction = "Without lifting your head, turn it 90° toward your $unaffectedWord ear until angled 45° $unaffectedWord.",
            spokenInstruction = "Step 3. Keep your head resting back and turn it 90 degrees toward your $unaffectedWord ear.",
            directionalHint = "Rotate head 45° $unaffectedWord",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 115f, spineTurnLeftDeg = -s * 45f),
            toleranceDeg = 24f,
            expectedCrystalProgress = 0.64f,
            targetPitchLabel = "115° Extended",
            targetTurnLabel = "45° $unaffectedWord",
          ),
          ManeuverStep(
            index = 3,
            title = "Roll onto $unaffectedWord Side",
            instruction = "Roll your body and head together another 90° onto your $unaffectedWord side so your nose points 45° downward toward the floor.",
            spokenInstruction = "Step 4. Roll your body onto your $unaffectedWord side and angle your nose 45 degrees toward the floor.",
            directionalHint = "Roll onto $unaffectedWord side, nose down",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 90f, spineTurnLeftDeg = -s * 135f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.88f,
            targetPitchLabel = "Side-lying",
            targetTurnLabel = "Nose 45° down",
          ),
          ManeuverStep(
            index = 4,
            title = "Sit Slowly Upright",
            instruction = "Keep your chin tucked slightly (~20°) and slowly swing your legs over the bed to sit upright.",
            spokenInstruction = "Step 5. Slowly sit upright while tucking your chin slightly forward. Hold for 20 seconds.",
            directionalHint = "Sit upright, chin tucked 20°",
            holdSeconds = 20,
            targetQuaternion = bedPosture(pitchBackDeg = -20f, spineTurnLeftDeg = 0f),
            toleranceDeg = 22f,
            expectedCrystalProgress = 0.98f,
            targetPitchLabel = "-20° Chin Tuck",
            targetTurnLabel = "0° Center",
          ),
        )

        ManeuverType.SEMONT -> listOf(
          ManeuverStep(
            index = 0,
            title = "Turn Head 45° Away from $affectedWord Ear",
            instruction = "Sit upright on the side of the bed and turn your head 45° toward your $unaffectedWord ear.",
            spokenInstruction = "Step 1. Sit upright and turn your head 45 degrees toward your $unaffectedWord ear.",
            directionalHint = "Turn 45° $unaffectedWord",
            holdSeconds = 6,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = 0f, yawLeftDeg = -s * 45f),
            toleranceDeg = 20f,
            expectedCrystalProgress = 0.12f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "45° $unaffectedWord",
          ),
          ManeuverStep(
            index = 1,
            title = "Lie Swiftly onto $affectedWord Side",
            instruction = "Keeping your head turned 45°, swiftly lie sideways onto your $affectedWord shoulder so you look 45° upward at the ceiling.",
            spokenInstruction = "Step 2. Quickly lie onto your $affectedWord side looking 45 degrees upward. Hold steady.",
            directionalHint = "Lie on $affectedWord side, look up",
            holdSeconds = 45,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = s * 90f, yawLeftDeg = -s * 45f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.45f,
            targetPitchLabel = "Side-lying",
            targetTurnLabel = "Look 45° up",
          ),
          ManeuverStep(
            index = 2,
            title = "Swing Rapidly to $unaffectedWord Side",
            instruction = "In one smooth arc without pausing upright, swing your body 180° onto your $unaffectedWord side so your nose points 45° toward the bed.",
            spokenInstruction = "Step 3. Swing briskly across to your $unaffectedWord side so your nose points down toward the bed.",
            directionalHint = "Swing to $unaffectedWord side, nose down",
            holdSeconds = 45,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = -s * 90f, yawLeftDeg = -s * 45f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.88f,
            targetPitchLabel = "Side-lying",
            targetTurnLabel = "Nose 45° down",
          ),
          ManeuverStep(
            index = 3,
            title = "Return Slowly Upright",
            instruction = "Sit up slowly while keeping your head level and gaze straight ahead.",
            spokenInstruction = "Step 4. Slowly return to an upright sitting position and rest.",
            directionalHint = "Sit upright",
            holdSeconds = 20,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = 0f, yawLeftDeg = 0f),
            toleranceDeg = 22f,
            expectedCrystalProgress = 0.98f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "0° Center",
          ),
        )

        ManeuverType.BRANDT_DAROFF -> listOf(
          ManeuverStep(
            index = 0,
            title = "Lie onto $affectedWord Side (Nose 45° Up)",
            instruction = "From sitting upright, quickly lie onto your $affectedWord side with your head angled 45° upward toward the ceiling.",
            spokenInstruction = "Step 1. Lie quickly onto your $affectedWord side with your nose angled 45 degrees upward.",
            directionalHint = "Lie $affectedWord side, look up 45°",
            holdSeconds = 30,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = s * 90f, yawLeftDeg = -s * 45f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.34f,
            targetPitchLabel = "Side-lying",
            targetTurnLabel = "45° $unaffectedWord",
          ),
          ManeuverStep(
            index = 1,
            title = "Return Upright & Rest",
            instruction = "Sit back upright facing forward and allow any spinning sensation to settle.",
            spokenInstruction = "Step 2. Sit upright facing straight ahead and hold for 30 seconds.",
            directionalHint = "Sit upright facing forward",
            holdSeconds = 30,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = 0f, yawLeftDeg = 0f),
            toleranceDeg = 22f,
            expectedCrystalProgress = 0.56f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "0° Center",
          ),
          ManeuverStep(
            index = 2,
            title = "Lie onto $unaffectedWord Side (Nose 45° Up)",
            instruction = "Quickly lie onto your $unaffectedWord side with your head angled 45° upward toward the ceiling.",
            spokenInstruction = "Step 3. Lie quickly onto your $unaffectedWord side with your nose angled 45 degrees upward.",
            directionalHint = "Lie $unaffectedWord side, look up 45°",
            holdSeconds = 30,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = -s * 90f, yawLeftDeg = s * 45f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.82f,
            targetPitchLabel = "Side-lying",
            targetTurnLabel = "45° $affectedWord",
          ),
          ManeuverStep(
            index = 3,
            title = "Sit Upright to Finish",
            instruction = "Return upright and rest quietly before standing.",
            spokenInstruction = "Step 4. Sit upright facing forward to complete the cycle.",
            directionalHint = "Sit upright",
            holdSeconds = 20,
            targetQuaternion = sideLyingPosture(sideTiltLeftDownDeg = 0f, yawLeftDeg = 0f),
            toleranceDeg = 22f,
            expectedCrystalProgress = 0.98f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "0° Center",
          ),
        )

        ManeuverType.BBQ_ROLL -> listOf(
          ManeuverStep(
            index = 0,
            title = "Lie Flat on Your Back (Supine)",
            instruction = "Lie flat on your back facing the ceiling with a thin pillow supporting your head comfortably.",
            spokenInstruction = "Step 1. Lie flat on your back looking straight up at the ceiling.",
            directionalHint = "Lie flat facing ceiling",
            holdSeconds = 20,
            targetQuaternion = bedPosture(pitchBackDeg = 90f, spineTurnLeftDeg = 0f),
            toleranceDeg = 24f,
            expectedCrystalProgress = 0.18f,
            targetPitchLabel = "90° Supine",
            targetTurnLabel = "0° Center",
          ),
          ManeuverStep(
            index = 1,
            title = "Turn 90° Toward $unaffectedWord Side",
            instruction = "Roll your head and body 90° onto your $unaffectedWord side so your $unaffectedWord ear faces the bed.",
            spokenInstruction = "Step 2. Roll 90 degrees onto your $unaffectedWord side. Hold for 30 seconds.",
            directionalHint = "Roll onto $unaffectedWord side",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 90f, spineTurnLeftDeg = -s * 90f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.42f,
            targetPitchLabel = "90° Side",
            targetTurnLabel = "90° $unaffectedWord",
          ),
          ManeuverStep(
            index = 2,
            title = "Roll 90° Face-Down (Prone)",
            instruction = "Continue rolling another 90° onto your stomach (or propped on elbows) with your forehead facing the mattress.",
            spokenInstruction = "Step 3. Continue rolling another 90 degrees so you are facing straight down toward the bed.",
            directionalHint = "Roll face-down (prone)",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 90f, spineTurnLeftDeg = -s * 180f),
            toleranceDeg = 28f,
            expectedCrystalProgress = 0.68f,
            targetPitchLabel = "Prone",
            targetTurnLabel = "180° Face down",
          ),
          ManeuverStep(
            index = 3,
            title = "Roll 90° onto $affectedWord Side",
            instruction = "Continue rolling in the same direction onto your $affectedWord side.",
            spokenInstruction = "Step 4. Keep rolling in the same direction onto your $affectedWord side. Hold for 30 seconds.",
            directionalHint = "Roll onto $affectedWord side",
            holdSeconds = 30,
            targetQuaternion = bedPosture(pitchBackDeg = 90f, spineTurnLeftDeg = s * 90f),
            toleranceDeg = 26f,
            expectedCrystalProgress = 0.90f,
            targetPitchLabel = "90° Side",
            targetTurnLabel = "90° $affectedWord",
          ),
          ManeuverStep(
            index = 4,
            title = "Sit Slowly Upright",
            instruction = "Push yourself smoothly up from your side into an upright seated posture.",
            spokenInstruction = "Step 5. Slowly push up to a seated upright position.",
            directionalHint = "Sit upright",
            holdSeconds = 20,
            targetQuaternion = bedPosture(pitchBackDeg = 0f, spineTurnLeftDeg = 0f),
            toleranceDeg = 22f,
            expectedCrystalProgress = 0.98f,
            targetPitchLabel = "0° Upright",
            targetTurnLabel = "0° Center",
          ),
        )
      }

    return ManeuverProtocol(type = type, ear = ear, steps = steps)
  }
}
