package com.studyflow.app.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The real phone settings. Everything used here exists on every supported version (API 26 and later) and
 * needs no permission: the animator duration scale is observed through the settings provider, Battery Saver
 * through [PowerManager] and its change broadcast.
 */
private class AndroidMotionSettingsSource(private val context: Context) : MotionSettingsSource {

    override fun animatorDurationScale(): Float =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

    override fun isBatterySaverOn(): Boolean =
        context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

    override fun watch(onChanged: () -> Unit): () -> Unit {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                onChanged()
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                onChanged()
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            // A protected system broadcast: only the system can send it, so exported is safe, and unlike
            // NOT_EXPORTED it adds no permission requirement for the sender on Android 12 and lower.
            ContextCompat.RECEIVER_EXPORTED,
        )
        return {
            context.contentResolver.unregisterContentObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }
}

/**
 * The phone's motion policy as Compose state, so an open screen follows changes. Watching stops while the app
 * is in the background and the settings are read again when it returns.
 */
@Composable
internal fun rememberSystemMotionPolicy(): MotionPolicy {
    val context = LocalContext.current.applicationContext
    val source = remember(context) { AndroidMotionSettingsSource(context) }
    val policies = remember(source) { source.policies() }
    val initial = remember(source) { source.currentPolicy() }
    return policies.collectAsStateWithLifecycle(initialValue = initial).value
}
