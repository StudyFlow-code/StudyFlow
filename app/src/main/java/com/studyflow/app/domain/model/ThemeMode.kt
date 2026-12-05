package com.studyflow.app.domain.model

/**
 * Which visual theme the user wants. Dark navy is the default; System follows the phone.
 * This is a pure preference: it has no relation to any plan or tier.
 */
enum class ThemeMode {
    Dark,
    Light,
    System,
    ;

    /** Resolves to a concrete dark/light choice. [systemIsDark] only matters for [System]. */
    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        Dark -> true
        Light -> false
        System -> systemIsDark
    }

    companion object {
        val Default: ThemeMode = Dark
    }
}
