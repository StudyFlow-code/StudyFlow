package com.studyflow.app.ui.home

import com.studyflow.app.domain.model.AppInfo

/** Everything the home screen can show. The screen is a pure function of this state. */
sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(val appInfo: AppInfo) : HomeUiState

    data object Failed : HomeUiState
}

/** Everything the user can do on the home screen. Events flow up, state flows down. */
sealed interface HomeEvent {
    data object RetryClicked : HomeEvent
}
