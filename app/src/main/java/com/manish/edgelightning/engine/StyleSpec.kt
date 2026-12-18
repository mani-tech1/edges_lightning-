package com.manish.edgelightning.engine

import com.manish.edgelightning.model.EdgeStyle

enum class ColorMode { EFFECT, PALETTE, RAINBOW, DUAL_TONE, SPECTRUM, AURORA, LIQUID, GAMING }

enum class GlowMode { BOTH, INNER, OUTER, NONE }

/**
 * How an [EdgeStyle] changes the structure of the border.
 * dash: 0 solid, 1 dotted, 2 dashed, 3 short bars. cornerMode: 0 as configured, 1 sharp, 2 rounded.
 */
class StyleSpec(
    val lines: Int = 1,
    val thickMul: Float = 1f,
    val glowMul: Float = 1f,
    val glowMode: GlowMode? = null,
    val dash: Int = 0,
    val colorMode: ColorMode = ColorMode.EFFECT,
    val cornerMode: Int = 0,
    val whiteCore: Boolean = false,
    val glowPasses: Int = 4
)

fun styleSpec(style: EdgeStyle): StyleSpec = when (style) {
    EdgeStyle.CLASSIC -> StyleSpec()
    EdgeStyle.GRADIENT -> StyleSpec(colorMode = ColorMode.PALETTE)
    EdgeStyle.RAINBOW -> StyleSpec(colorMode = ColorMode.RAINBOW)
    EdgeStyle.NEON -> StyleSpec(thickMul = 0.8f, glowMul = 1.8f, whiteCore = true)
    EdgeStyle.DOUBLE_LINE -> StyleSpec(lines = 2, thickMul = 0.6f)
    EdgeStyle.TRIPLE_LINE -> StyleSpec(lines = 3, thickMul = 0.5f)
    EdgeStyle.DOTTED -> StyleSpec(dash = 1)
    EdgeStyle.DASHED -> StyleSpec(dash = 2)
    EdgeStyle.THIN_BORDER -> StyleSpec(thickMul = 0.4f, glowMul = 0.5f)
    EdgeStyle.THICK_BORDER -> StyleSpec(thickMul = 2.2f)
    EdgeStyle.ROUNDED_CORNER -> StyleSpec(cornerMode = 2)
    EdgeStyle.SHARP_CORNER -> StyleSpec(cornerMode = 1)
    EdgeStyle.INNER_GLOW -> StyleSpec(thickMul = 0.8f, glowMul = 1.8f, glowMode = GlowMode.INNER)
    EdgeStyle.OUTER_GLOW -> StyleSpec(glowMul = 1.8f, glowMode = GlowMode.OUTER)
    EdgeStyle.DUAL_TONE -> StyleSpec(colorMode = ColorMode.DUAL_TONE)
    EdgeStyle.MULTI_LAYER_GLOW -> StyleSpec(glowMul = 1.6f, glowPasses = 7)
    EdgeStyle.SPECTRUM -> StyleSpec(dash = 3, colorMode = ColorMode.SPECTRUM)
    EdgeStyle.AURORA -> StyleSpec(thickMul = 1.3f, glowMul = 1.4f, colorMode = ColorMode.AURORA)
    EdgeStyle.LIQUID_GRADIENT -> StyleSpec(thickMul = 1.4f, glowMul = 1.2f, colorMode = ColorMode.LIQUID)
    EdgeStyle.RGB_GAMING -> StyleSpec(lines = 3, thickMul = 0.55f, colorMode = ColorMode.GAMING)
}
