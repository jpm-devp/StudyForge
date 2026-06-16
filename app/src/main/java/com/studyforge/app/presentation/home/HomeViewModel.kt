package com.studyforge.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyforge.app.domain.usecase.DayActivity
import com.studyforge.app.domain.usecase.GetStudyStatsUseCase
import com.studyforge.app.domain.usecase.StudyStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val streak: Int = 0,
    val xpTotal: Int = 0,
    val xpGoal: Int = 500,
    val cardsStudiedToday: Int = 0,
    val dailyGoal: Int = 20,
    val dueCardsCount: Int = 0,
    val weeklyActivity: List<DayActivity> = emptyList(),
    val motivationalQuote: String = "",
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getStudyStatsUseCase: GetStudyStatsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val quotes = listOf(
        "\"The secret of getting ahead is getting started.\" — Mark Twain",
        "\"An investment in knowledge pays the best interest.\" — Benjamin Franklin",
        "\"Education is not the filling of a pail, but the lighting of a fire.\" — W.B. Yeats",
        "\"The more that you read, the more things you will know.\" — Dr. Seuss",
        "\"Push yourself, because no one else is going to do it for you.\""
    )

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val stats = getStudyStatsUseCase()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    streak = stats.streak,
                    xpTotal = stats.xpTotal,
                    cardsStudiedToday = stats.totalCardsStudiedToday,
                    dueCardsCount = stats.dueCardsCount,
                    weeklyActivity = stats.weeklyActivity,
                    motivationalQuote = quotes[(System.currentTimeMillis() / 86_400_000 % quotes.size).toInt()]
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load stats"
                )
            }
        }
    }
}
