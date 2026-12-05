package com.studyflow.app.testing

import com.studyflow.app.domain.model.ThemeMode
import com.studyflow.app.domain.repository.ThemePreferenceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class InMemoryThemePreferenceRepository(initial: ThemeMode = ThemeMode.Default) : ThemePreferenceRepository {
    private val mode = MutableStateFlow(initial)
    override val themeMode: StateFlow<ThemeMode> = mode
    override fun setThemeMode(mode: ThemeMode) {
        this.mode.value = mode
    }
}
