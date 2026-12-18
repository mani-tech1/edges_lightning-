package com.manish.edgelightning.model

import kotlinx.serialization.Serializable

@Serializable
data class Preset(
    val id: String,
    val name: String,
    val category: String,
    val config: LightConfig,
    val favourite: Boolean = false
)

/** The file written by "Export settings" and read by "Import settings". */
@Serializable
data class ExportBundle(
    val app: String = "EdgeLightning",
    val version: Int = 1,
    val config: LightConfig,
    val presets: List<Preset> = emptyList(),
    val library: ColorLibrary = ColorLibrary(),
    val settings: AppSettings = AppSettings()
)

object BuiltInPresets {
    val categories = listOf("Default", "Gaming", "Neon", "Rainbow")

    private fun p(
        id: String,
        name: String,
        category: String,
        effect: EdgeEffect,
        style: EdgeStyle,
        colors: List<Long>,
        tweak: (LightConfig) -> LightConfig = { it }
    ): Preset {
        val ints = colors.map { it.toInt() }
        val n = ints.size.coerceIn(1, 4)
        val padded = List(4) { ints.getOrElse(it) { ints.last() } }
        val base = LightConfig(
            effect = effect, style = style, colors = padded, colorCount = n, stops = evenStops(n)
        )
        return Preset("builtin_$id", name, category, tweak(base))
    }

    private val cyan = 0xFF00E5FFL
    private val pink = 0xFFFF2BD6L
    private val violet = 0xFF7C4DFFL

    val all: List<Preset> = listOf(
        // Default
        p("rainbow_flow", "Rainbow Flow", "Default", EdgeEffect.RAINBOW_FLOW, EdgeStyle.CLASSIC, listOf(cyan, pink)),
        p("cyber_gradient", "Cyber Gradient", "Default", EdgeEffect.GRADIENT_FLOW, EdgeStyle.GRADIENT, listOf(cyan, pink, violet)),
        p("soft_breathing", "Soft Breathing", "Default", EdgeEffect.BREATHING, EdgeStyle.THIN_BORDER,
            listOf(0xFFFFF4E0L, 0xFFFFD6A5L)) { it.copy(speed = 0.8f) },
        p("ocean_waves", "Ocean Waves", "Default", EdgeEffect.OCEAN, EdgeStyle.CLASSIC, listOf(0xFF00B4DBL, 0xFF00F5D4L)),
        p("aurora_night", "Aurora Night", "Default", EdgeEffect.AURORA, EdgeStyle.AURORA, listOf(0xFF00FF9DL, 0xFF3D5AFEL)),
        // Gaming
        p("rgb_gamer", "RGB Gamer", "Gaming", EdgeEffect.RAINBOW_FLOW, EdgeStyle.RGB_GAMING, listOf(cyan, pink)) { it.copy(speed = 1.6f) },
        p("fire_rage", "Fire Rage", "Gaming", EdgeEffect.FIRE, EdgeStyle.CLASSIC, listOf(0xFFFF1744L, 0xFFFFEA00L)) { it.copy(thickness = 6f) },
        p("red_scanner", "Red Scanner", "Gaming", EdgeEffect.SCANNER, EdgeStyle.CLASSIC, listOf(0xFFFF1744L, 0xFFFF6D00L)) { it.copy(speed = 1.4f) },
        p("dual_scanner_pro", "Dual Scanner Pro", "Gaming", EdgeEffect.DUAL_SCANNER, EdgeStyle.CLASSIC, listOf(cyan, pink)),
        p("meteor_strike", "Meteor Strike", "Gaming", EdgeEffect.METEOR, EdgeStyle.NEON, listOf(0xFFFF9100L, 0xFFFFEA00L)) { it.copy(speed = 1.3f) },
        // Neon
        p("neon_cyan", "Neon Cyan", "Neon", EdgeEffect.BREATHING, EdgeStyle.NEON, listOf(cyan)),
        p("neon_pink_pulse", "Neon Pink Pulse", "Neon", EdgeEffect.NEON_GLOW_PULSE, EdgeStyle.NEON, listOf(pink, violet)),
        p("neon_lime_chase", "Neon Lime Chase", "Neon", EdgeEffect.CHASING_LIGHT, EdgeStyle.NEON, listOf(0xFF76FF03L, 0xFF00E676L)),
        p("neon_purple_comet", "Neon Purple Comet", "Neon", EdgeEffect.COMET, EdgeStyle.NEON, listOf(0xFFE040FBL, violet)),
        // Rainbow
        p("rainbow_chase", "Rainbow Chase", "Rainbow", EdgeEffect.RAINBOW_CHASE, EdgeStyle.CLASSIC, listOf(cyan, pink)),
        p("rainbow_dots", "Rainbow Dots", "Rainbow", EdgeEffect.RAINBOW_FLOW, EdgeStyle.DOTTED, listOf(cyan, pink)) { it.copy(thickness = 6f) },
        p("spectrum_bars", "Spectrum Bars", "Rainbow", EdgeEffect.RAINBOW_FLOW, EdgeStyle.SPECTRUM, listOf(cyan, pink)),
        p("rainbow_plasma", "Rainbow Plasma", "Rainbow", EdgeEffect.PLASMA, EdgeStyle.RAINBOW, listOf(cyan, pink))
    )
}
