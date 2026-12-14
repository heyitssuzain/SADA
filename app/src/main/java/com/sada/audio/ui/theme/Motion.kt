package com.sada.audio.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * True when the user asked SADA (or the system) to reduce motion. Every animation in the app
 * runs through [motionDuration] or checks this flag, so transitions collapse instead of
 * merely getting faster.
 */
val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun rememberSystemAnimationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

fun motionDuration(reduced: Boolean, millis: Int): Int = if (reduced) 0 else millis
