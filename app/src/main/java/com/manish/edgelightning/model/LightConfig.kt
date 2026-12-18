package com.manish.edgelightning.model

import kotlinx.serialization.Serializable

/** Evenly spaced gradient stops (list always has 4 entries; only the first [n] are used). */
fun evenStops(n: Int): List<Float> =
    List(4) { i -> if (n <= 1) 0f else i.coerceAtMost(n - 1).toFloat() / (n - 1) }

/**
 * The single shared lighting configuration. The in-app preview, the full-screen preview and
 * (Phase 2) the real overlay all render from this exact model with the same engine.
 * All sizes are in dp (relative to the real device screen).
 */
@Serializable
data class LightConfig(
    // --- look ---
    val effect: EdgeEffect = EdgeEffect.RAINBOW_FLOW,
    val style: EdgeStyle = EdgeStyle.CLASSIC,

    // --- colours ---
    val colors: List<Int> = DEFAULT_COLORS,
    val colorCount: Int = 2,
    val stops: List<Float> = evenStops(2),
    val gradientAngle: Float = 45f,
    val gradientSpeed: Float = 1f,
    val edgeColorsEnabled: Boolean = false,
    /** top, right, bottom, left */
    val edgeColors: List<Int> = DEFAULT_EDGE_COLORS,

    // --- border ---
    val thickness: Float = 4f,
    val spacing: Float = 0f,
    val borderOpacity: Float = 1f,
    val layers: Int = 1,
    val layerGap: Float = 3f,

    // --- corners ---
    val radiusLinked: Boolean = true,
    val cornerRadius: Float = 28f,
    val cornerTL: Float = 28f,
    val cornerTR: Float = 28f,
    val cornerBR: Float = 28f,
    val cornerBL: Float = 28f,

    // --- glow ---
    val glowIntensity: Float = 0.7f,
    val glowBlur: Float = 14f,
    val innerGlow: Boolean = true,
    val outerGlow: Boolean = true,

    // --- edge visibility ---
    val showTop: Boolean = true,
    val showRight: Boolean = true,
    val showBottom: Boolean = true,
    val showLeft: Boolean = true,

    // --- notch / punch-hole ---
    val notchEnabled: Boolean = false,
    val notchWidth: Float = 22f,
    val notchHeight: Float = 22f,
    val notchOffsetX: Float = 0f,

    // --- screen calibration ---
    val calibLeft: Float = 0f,
    val calibTop: Float = 0f,
    val calibRight: Float = 0f,
    val calibBottom: Float = 0f,

    // --- animation ---
    val speed: Float = 1f,
    val clockwise: Boolean = true,
    val durationSec: Float = 30f,
    val smoothness: Float = 0.3f,
    val brightness: Float = 1f,
    val loop: Boolean = true,
    val paused: Boolean = false,
    val fpsLimit: Int = 30,
    val transitionMs: Int = 600,
    val randomMode: Boolean = false,
    val randomIntervalSec: Float = 8f
) {
    companion object {
        val DEFAULT_COLORS: List<Int> = listOf(
            0xFFE0A85A.toInt(), 0xFFD9826B.toInt(), 0xFF8A6FC4.toInt(), 0xFFEFC970.toInt()
        )
        val DEFAULT_EDGE_COLORS: List<Int> = listOf(
            0xFFE0A85A.toInt(), 0xFF7FB5A9.toInt(), 0xFFD9826B.toInt(), 0xFF8FA8D6.toInt()
        )
    }
}
