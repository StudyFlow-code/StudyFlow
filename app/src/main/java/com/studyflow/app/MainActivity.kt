package com.studyflow.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyflow.app.ui.home.HomeRoute
import com.studyflow.app.ui.language.DebugLanguagePanel
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * Extends AppCompatActivity because Android requires it for per-app language on Compose apps
 * (AppCompatDelegate.setApplicationLocales), see docs/adr/0002-per-app-language.md.
 */
class MainActivity : AppCompatActivity() {

    /** The theme the system bars were last configured for, so the same style is never applied twice. */
    private var appliedDarkBars: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as StudyFlowApplication).container

        // The saved theme is already in memory (read in StudyFlowApplication), so the bars can match
        // it from the very first frame, even when it differs from the phone's theme.
        val phoneIsDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        applySystemBars(container.themePreferenceRepository.themeMode.value.isDark(phoneIsDark))

        setContent {
            val themeMode by container.themePreferenceRepository.themeMode.collectAsStateWithLifecycle()
            val darkTheme = themeMode.isDark(systemIsDark = isSystemInDarkTheme())

            // Later theme changes (for example from a future picker) restyle the bars. On the first
            // composition this is a no-op because onCreate already applied the same style.
            DisposableEffect(darkTheme) {
                applySystemBars(darkTheme)
                onDispose {}
            }

            StudyFlowTheme(themeMode = themeMode) {
                Box {
                    HomeRoute(repository = container.appInfoRepository)
                    if (BuildConfig.DEBUG) {
                        DebugLanguagePanel(
                            repository = container.languageRepository,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }

    /** Status and navigation bar icons must follow the chosen theme, which can differ from the phone's. */
    private fun applySystemBars(darkTheme: Boolean) {
        if (appliedDarkBars == darkTheme) return
        appliedDarkBars = darkTheme
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM) { darkTheme },
        )
    }

    private companion object {
        val LIGHT_NAV_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DARK_NAV_SCRIM = Color.argb(0x80, 0x08, 0x0D, 0x24)
    }
}
