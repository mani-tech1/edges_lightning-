package com.manish.edgelightning.engine

import com.manish.edgelightning.model.PerfMode
import com.manish.edgelightning.model.Quality
import kotlin.math.max
import kotlin.math.min

/** How much work the renderer is allowed to do. Preview and overlay each get their own options. */
data class RenderOptions(
    val stopCount: Int = 240,
    val maxGlowPasses: Int = 7,
    val glowScale: Float = 1f,
    val fps: Int = 30
)

object RenderPolicy {
    /**
     * Turns the user's quality / performance settings into concrete limits.
     * Battery saver forces low quality, reduced glow and at most 20 fps.
     * High performance forces high quality at 60 fps.
     */
    fun options(
        quality: Quality,
        perf: PerfMode,
        reduceGlow: Boolean,
        configFps: Int,
        fpsCap: Int = 120
    ): RenderOptions {
        val q = when (perf) {
            PerfMode.BATTERY -> Quality.LOW
            PerfMode.HIGH -> Quality.HIGH
            PerfMode.BALANCED -> quality
        }
        val stops = when (q) {
            Quality.LOW -> 90
            Quality.MEDIUM -> 160
            Quality.HIGH -> 240
        }
        var passes = when (q) {
            Quality.LOW -> 2
            Quality.MEDIUM -> 4
            Quality.HIGH -> 7
        }
        var glowScale = if (q == Quality.LOW) 0.8f else 1f
        if (reduceGlow || perf == PerfMode.BATTERY) {
            passes = min(passes, 2)
            glowScale *= 0.7f
        }
        val fps = when (perf) {
            PerfMode.BATTERY -> min(configFps, 20)
            PerfMode.HIGH -> 60
            PerfMode.BALANCED -> configFps
        }
        return RenderOptions(stops, passes, glowScale, max(5, min(fps, fpsCap)))
    }
}
