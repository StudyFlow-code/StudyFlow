package com.studyflow.app.ui.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * True when the person turned animations off in the phone settings ("Remove animations" or an animator scale
 * of 0). Components with looping motion check it and show a still version instead. It is read when the
 * composable enters the screen, so a change takes effect the next time the screen is opened.
 */
@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
