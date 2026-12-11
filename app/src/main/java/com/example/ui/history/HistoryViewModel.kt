package com.example.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VertiGuideApplication
import com.example.data.local.ManeuverSessionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class HistorySummaryStats(
  val totalSessions: Int = 0,
  val averageAlignmentPercent: Int = 0,
  val averageReliefPoints: Float = 0f,
)

data class HistoryUiState(
  val sessions: List<ManeuverSessionEntity> = emptyList(),
  val stats: HistorySummaryStats = HistorySummaryStats(),
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = (application as VertiGuideApplication).sessionRepository

  val uiState: StateFlow<HistoryUiState> = repository.allSessions
    .map { list ->
      val avgAlign = if (list.isNotEmpty()) {
        list.map { it.alignmentAccuracyPercent }.average().roundToInt()
      } else 0
      val avgRelief = if (list.isNotEmpty()) {
        list.map { (it.preVertigoScore - it.postVertigoScore).toFloat() }.average().toFloat()
      } else 0f
      HistoryUiState(
        sessions = list,
        stats = HistorySummaryStats(
          totalSessions = list.size,
          averageAlignmentPercent = avgAlign,
          averageReliefPoints = avgRelief,
        ),
      )
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = HistoryUiState(),
    )

  fun deleteSession(id: Long) {
    viewModelScope.launch {
      repository.deleteSession(id)
    }
  }
}
