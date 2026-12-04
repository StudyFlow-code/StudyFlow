package com.studyflow.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.repository.AppInfoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * MVVM + unidirectional data flow:
 *  - the screen collects [uiState] (state flows down),
 *  - the screen reports user actions through [onEvent] (events flow up),
 *  - only this class decides how events change state.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    repository: AppInfoRepository,
) : ViewModel() {

    private val retryCount = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = retryCount
        .flatMapLatest {
            repository.observeAppInfo()
                .map<AppInfo, HomeUiState> { HomeUiState.Ready(it) }
                .onStart { emit(HomeUiState.Loading) }
                .catch { emit(HomeUiState.Failed) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HomeUiState.Loading,
        )

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.RetryClicked -> retryCount.update { it + 1 }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repository: AppInfoRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
