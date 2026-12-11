package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "maneuver_sessions")
data class ManeuverSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampMillis: Long = System.currentTimeMillis(),
  val maneuverTypeName: String,
  val affectedEarName: String,
  val mountPositionName: String,
  val stepsCompleted: Int,
  val totalSteps: Int,
  val durationSeconds: Int,
  val alignmentAccuracyPercent: Int,
  val preVertigoScore: Int,
  val postVertigoScore: Int,
  val notes: String = "",
)
