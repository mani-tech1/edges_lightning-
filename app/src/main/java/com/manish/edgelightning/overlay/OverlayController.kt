package com.manish.edgelightning.overlay

import kotlinx.coroutines.flow.MutableStateFlow

/** Process-wide overlay state shared between the UI and the services. */
object OverlayController {
    /** True while the overlay lighting service is actively lighting the screen. */
    val running = MutableStateFlow(false)

    /** Pause state of the real overlay only (the in-app preview has its own pause). */
    val paused = MutableStateFlow(false)

    /** True while Edge Lightning's own UI is on screen. */
    val appInForeground = MutableStateFlow(false)
}
