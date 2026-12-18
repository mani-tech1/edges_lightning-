package com.manish.edgelightning.ui.components

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.manish.edgelightning.model.AppSettings

/** The current app settings, available to every composable (used by the preview renderer). */
val LocalAppSettings = compositionLocalOf { AppSettings() }

/** Interaction preferences (Settings > Interaction + the UI animation switch). */
class InteractionPrefs(
    val haptics: Boolean = true,
    val sounds: Boolean = false,
    val confirm: Boolean = true,
    val uiAnimations: Boolean = true
)

val LocalInteraction = compositionLocalOf { InteractionPrefs() }

/** Returns a function that gives haptic / sound feedback according to the user's settings. */
@Composable
fun rememberTap(): () -> Unit {
    val view = LocalView.current
    val prefs = LocalInteraction.current
    return remember(view, prefs.haptics, prefs.sounds) {
        {
            if (prefs.haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            if (prefs.sounds) view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }
}
