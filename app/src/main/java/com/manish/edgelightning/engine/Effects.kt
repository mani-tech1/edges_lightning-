package com.manish.edgelightning.engine

import android.graphics.Color as AColor
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.LightConfig
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TWO_PI = 6.2831855f
private const val PI_F = 3.1415927f
private const val WHITE = -1
private const val PARTICLES = 10

private fun frac(x: Float): Float = x - floor(x)
private fun sq(x: Float): Float = x * x
private fun sin01(x: Float): Float = 0.5f + 0.5f * sin(TWO_PI * x)
private fun smoothstep(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Triangle wave 0..1..0 with period 2. */
private fun tri(x: Float): Float {
    val m = frac(x * 0.5f) * 2f
    return if (m < 1f) m else 2f - m
}

private fun hash(n: Int): Float {
    var x = n
    x = x xor (x ushr 16)
    x *= 0x7feb352d
    x = x xor (x ushr 15)
    x *= 0x846ca68b.toInt()
    x = x xor (x ushr 16)
    return (x and 0xFFFFFF) / 16777216f
}

private fun noise(x: Float): Float {
    val i = floor(x)
    val f = x - i
    val u = f * f * (3f - 2f * f)
    val ii = i.toInt()
    val a = hash(ii)
    return a + (hash(ii + 1) - a) * u
}

/**
 * Evaluates every animation effect and style colour source.
 *
 * Position on the edge: t = 0..1 clockwise from top-centre; (nx, ny) = -1..1 screen coordinates of the
 * point; a = 0..1 angle around the screen centre; edge = 0 top, 1 right, 2 bottom, 3 left.
 * pt = time (speed-scaled, always forward), ps = spatial phase (also reverses with direction).
 * No allocations happen in [color] / [styleColor]; they run for every gradient stop on every frame.
 */
class EffectEngine {
    private val pal = PaletteLut()
    private val colors = IntArray(4)
    private val stopsArr = FloatArray(4)
    private var colorN = 2
    private var gradDirX = 1f
    private var gradDirY = 0f
    private var gradSpeed = 1f
    private var col2 = WHITE
    private var baseH = 0f
    private var baseS = 1f
    private var baseV = 1f
    private val hsvScratch = FloatArray(3)

    private val pSeed = FloatArray(PARTICLES)
    private val pSpeed = FloatArray(PARTICLES)
    private val pTail = FloatArray(PARTICLES)
    private val pCol = IntArray(PARTICLES)
    private val pPos = FloatArray(PARTICLES)

    init {
        for (i in 0 until PARTICLES) {
            pSeed[i] = hash(i * 31 + 5)
            pSpeed[i] = 0.08f + hash(i * 17 + 3) * 0.22f
            pTail[i] = 0.04f + hash(i * 13 + 9) * 0.07f
            pCol[i] = ColorUtil.hsv(hash(i * 7 + 1), 1f, 1f)
        }
    }

    fun configure(cfg: LightConfig) {
        colorN = cfg.colorCount.coerceIn(1, 4)
        for (i in 0 until 4) {
            colors[i] = cfg.colors.getOrElse(i) { WHITE }
            stopsArr[i] = cfg.stops.getOrElse(i) { i / 3f }
        }
        pal.build(colors, stopsArr, colorN)
        val r = Math.toRadians(cfg.gradientAngle.toDouble())
        gradDirX = cos(r).toFloat()
        gradDirY = sin(r).toFloat()
        gradSpeed = cfg.gradientSpeed
        AColor.colorToHSV(colors[0], hsvScratch)
        baseH = hsvScratch[0] / 360f
        baseS = hsvScratch[1]
        baseV = hsvScratch[2]
        col2 = if (colorN >= 2) colors[1] else ColorUtil.hsv(baseH + 0.5f, baseS, baseV)
    }

    /** Call once per line before evaluating its stops. */
    fun beginLine(ps: Float) {
        for (i in 0 until PARTICLES) pPos[i] = frac(pSeed[i] + ps * pSpeed[i])
    }

    /** Some effects also modulate the glow strength. */
    fun glowMod(e: EdgeEffect, pt: Float): Float =
        if (e == EdgeEffect.NEON_GLOW_PULSE) 0.35f + 0.65f * sin01(pt * 0.7f) else 1f

    fun color(
        e: EdgeEffect, k: Int, t: Float, nx: Float, ny: Float, a: Float, edge: Int, pt: Float, ps: Float
    ): Int {
        return when (e) {
            EdgeEffect.RAINBOW_FLOW -> ColorUtil.hsv(t - ps * 0.15f, 1f, 1f)

            EdgeEffect.COLOR_ROTATION -> ColorUtil.hsv(baseH + pt * 0.08f + t * 0.15f, baseS, baseV)

            EdgeEffect.GRADIENT_FLOW -> {
                val s = (nx * gradDirX + ny * gradDirY) / (abs(gradDirX) + abs(gradDirY) + 1e-4f)
                pal.loopAt(0.5f + 0.5f * s - ps * 0.12f * gradSpeed)
            }

            EdgeEffect.BREATHING -> {
                val s = sin01(pt * 0.22f)
                ColorUtil.mulAlpha(pal.loopAt(t), 0.1f + 0.9f * s * s)
            }

            EdgeEffect.PULSE -> {
                val c = frac(pt * 0.9f)
                val b = max(exp(-sq((c - 0.08f) / 0.06f)), 0.7f * exp(-sq((c - 0.30f) / 0.07f)))
                ColorUtil.mulAlpha(pal.loopAt(t), 0.1f + 0.9f * b)
            }

            EdgeEffect.WAVE -> {
                val w = sin01(t * 3f - ps * 0.5f)
                ColorUtil.mulAlpha(pal.loopAt(t - ps * 0.1f), 0.08f + 0.92f * w * w)
            }

            EdgeEffect.RUNNING_LIGHT -> {
                val head = frac(ps * 0.22f)
                val d = frac(head - t)
                val tail = if (d < 0.16f) sq(1f - d / 0.16f) else 0f
                ColorUtil.mulAlpha(pal.loopAt(head), 0.08f + 0.92f * tail)
            }

            EdgeEffect.CHASING_LIGHT -> {
                val x = t * 8f - ps * 0.8f
                val idx = floor(x).toInt()
                val f = x - floor(x)
                val en = (1f - abs(f - 0.25f) * 4f).coerceIn(0f, 1f)
                val aa = (en * 3f).coerceIn(0f, 1f)
                ColorUtil.mulAlpha(pal.at((idx and 7) / 7f), 0.04f + 0.96f * aa)
            }

            EdgeEffect.SCANNER -> {
                val p = tri(pt * 0.6f) * 2f - 1f
                val band = (1f - abs(ny - p) / 0.3f).coerceIn(0f, 1f)
                ColorUtil.mulAlpha(pal.loopAt(pt * 0.1f), 0.06f + 0.94f * band * band)
            }

            EdgeEffect.DUAL_SCANNER -> {
                val p1 = tri(pt * 0.6f) * 2f - 1f
                val p2 = tri(pt * 0.45f + 0.5f) * 2f - 1f
                val ay = (1f - abs(ny - p1) / 0.3f).coerceIn(0f, 1f)
                val ax = (1f - abs(nx - p2) / 0.3f).coerceIn(0f, 1f)
                val m = max(ax, ay)
                val c = ColorUtil.lerp(pal.at(0f), col2, ax / (ax + ay + 1e-4f))
                ColorUtil.mulAlpha(c, 0.06f + 0.94f * m * m)
            }

            EdgeEffect.METEOR -> {
                val d1 = frac(ps * 0.5f - t)
                val d2 = frac(ps * 0.5f + 0.5f - t)
                val d = min(d1, d2)
                val len = 0.22f
                if (d >= len) {
                    ColorUtil.mulAlpha(pal.at(1f), 0.05f)
                } else {
                    val x = 1f - d / len
                    val w = (1f - d / 0.03f).coerceIn(0f, 1f)
                    ColorUtil.mulAlpha(ColorUtil.lerp(pal.at(d / len), WHITE, w), 0.05f + 0.95f * x * x)
                }
            }

            EdgeEffect.COMET -> {
                val d = frac(ps * 0.18f - t)
                val len = 0.45f
                if (d >= len) {
                    ColorUtil.mulAlpha(pal.at(1f), 0.04f)
                } else {
                    val x = 1f - d / len
                    val w = (1f - d / 0.05f).coerceIn(0f, 1f)
                    ColorUtil.mulAlpha(
                        ColorUtil.lerp(pal.at(d / len), WHITE, w * 0.8f), 0.04f + 0.96f * x * x * x
                    )
                }
            }

            EdgeEffect.SPARKLE -> {
                val step = floor(pt * 6f).toInt()
                val f = frac(pt * 6f)
                val r = hash(k * 7919 + step * 104729)
                if (r > 0.93f) {
                    val s = sin(PI_F * f)
                    val c = ColorUtil.lerp(pal.loopAt(hash(k + step * 3)), WHITE, 0.5f)
                    ColorUtil.mulAlpha(c, 0.07f + 0.93f * s)
                } else {
                    ColorUtil.mulAlpha(pal.loopAt(t), 0.07f)
                }
            }

            EdgeEffect.TWINKLE -> {
                val g = k / 3
                val sp = 0.35f + hash(g + 991) * 0.6f
                val v = sin01(pt * sp + hash(g))
                ColorUtil.mulAlpha(pal.loopAt(hash(g * 13 + 7)), 0.05f + 0.95f * v * v * v)
            }

            EdgeEffect.FLASH -> {
                val x = pt * 1.6f
                val n = floor(x).toInt()
                val f = x - floor(x)
                ColorUtil.mulAlpha(pal.at(hash(n)), 0.03f + 0.97f * exp(-5f * f))
            }

            EdgeEffect.STROBE -> {
                val parity = (floor(t * 12f).toInt() + floor(pt * 14f).toInt()) and 1
                ColorUtil.mulAlpha(pal.loopAt(t), if (parity == 0) 1f else 0.02f)
            }

            EdgeEffect.FLICKER -> {
                val n1 = noise(pt * 9f)
                val n2 = noise(pt * 5f + t * 6f)
                ColorUtil.mulAlpha(pal.loopAt(t), 0.3f + 0.7f * (0.6f * n1 + 0.4f * n2))
            }

            EdgeEffect.COLOR_SHIFT -> {
                val x = pt * 0.4f
                val i = floor(x).toInt()
                val f = smoothstep(0.6f, 1f, x - floor(x))
                ColorUtil.lerp(colors[Math.floorMod(i, colorN)], colors[Math.floorMod(i + 1, colorN)], f)
            }

            EdgeEffect.DUAL_WAVE -> {
                val w1 = sin01(t * 2f - ps * 0.35f)
                val w2 = sin01(t * 3f + ps * 0.5f)
                val a1 = w1 * w1
                val a2 = w2 * w2
                val c = ColorUtil.lerp(pal.at(0f), col2, a2 / (a1 + a2 + 1e-4f))
                ColorUtil.mulAlpha(c, 0.08f + 0.92f * max(a1, a2))
            }

            EdgeEffect.AURORA -> {
                val wob = sin(TWO_PI * (t * 3f + ps * 0.12f))
                val u = frac(t * 0.5f + 0.2f * sin(TWO_PI * (t * 2f + ps * 0.07f)) + ps * 0.02f)
                val v = sin01(t * 2f - ps * 0.1f + 0.15f * wob)
                ColorUtil.mulAlpha(Palettes.aurora.loopAt(u), 0.2f + 0.8f * v * v)
            }

            EdgeEffect.LIQUID -> {
                val u = t + 0.12f * sin(TWO_PI * (t * 2f + ps * 0.1f)) +
                    0.08f * sin(TWO_PI * (t * 3f - ps * 0.07f)) - ps * 0.04f
                ColorUtil.mulAlpha(pal.loopAt(u), 0.7f + 0.3f * sin01(t * 1.5f - ps * 0.08f))
            }

            EdgeEffect.FIRE -> {
                val heat = (ny + 1f) * 0.5f
                val n = noise(t * 30f + pt * 7f) * 0.6f + noise(t * 55f - pt * 11f + 7f) * 0.4f
                val h = (heat.pow(1.3f) * (0.55f + 0.7f * n)).coerceIn(0f, 1f)
                ColorUtil.mulAlpha(Palettes.fire.at(h), 0.12f + 0.88f * h)
            }

            EdgeEffect.OCEAN -> {
                val w1 = sin01(t * 2.5f - ps * 0.18f)
                val w2 = sin01(t * 5f + ps * 0.1f)
                val v = (w1 * 0.7f + w2 * 0.3f).coerceIn(0f, 1f)
                ColorUtil.mulAlpha(Palettes.ocean.at(v), 0.5f + 0.5f * v)
            }

            EdgeEffect.PLASMA -> {
                val v = (sin(nx * 3f + pt * 0.8f) + sin(ny * 4f - pt * 1.1f) +
                    sin((nx + ny) * 3f + pt * 0.6f) + sin(sqrt(nx * nx + ny * ny) * 5f - pt)) * 0.125f + 0.5f
                if (colorN >= 2) pal.loopAt(v) else ColorUtil.hsv(v, 0.85f, 1f)
            }

            EdgeEffect.RAINBOW_CHASE -> {
                val x = t * 8f - ps * 0.9f
                val i = floor(x).toInt()
                val f = x - floor(x)
                ColorUtil.mulAlpha(
                    ColorUtil.hsv((i and 7) / 8f, 1f, 1f), max(0.08f, (min(f, 1f - f) * 14f).coerceIn(0f, 1f))
                )
            }

            EdgeEffect.ROTATING_GRADIENT -> pal.loopAt(frac(a - ps * 0.12f * gradSpeed))

            EdgeEffect.CENTER_PULSE -> {
                val d = if ((edge and 1) == 0) abs(nx) else abs(ny)
                val r = frac(pt * 0.45f)
                val ring = exp(-sq((d - r * 1.1f) / 0.14f))
                ColorUtil.mulAlpha(pal.loopAt(r + d * 0.3f), 0.05f + 0.95f * ring * (1f - 0.5f * r))
            }

            EdgeEffect.RANDOM_RGB -> {
                val b = floor(t * 12f).toInt()
                val x = pt * 0.8f
                val s = floor(x).toInt()
                val f = smoothstep(0f, 1f, x - floor(x))
                ColorUtil.lerp(
                    ColorUtil.hsv(hash(b * 131 + s * 7), 1f, 1f),
                    ColorUtil.hsv(hash(b * 131 + (s + 1) * 7), 1f, 1f), f
                )
            }

            EdgeEffect.NEON_GLOW_PULSE ->
                ColorUtil.mulAlpha(pal.loopAt(t - ps * 0.05f), 0.55f + 0.45f * sin01(pt * 0.7f))

            EdgeEffect.COLORFUL_PARTICLES -> {
                var best = 0f
                var bi = 0
                for (i in 0 until PARTICLES) {
                    val d = frac(pPos[i] - t)
                    val x = 1f - d / pTail[i]
                    if (x > 0f) {
                        val v = x * x
                        if (v > best) { best = v; bi = i }
                    }
                }
                ColorUtil.mulAlpha(pCol[bi], 0.03f + 0.97f * best)
            }
        }
    }

    /** Colour source used by styles that bring their own colours (RGB only; alpha comes from the effect). */
    fun styleColor(mode: ColorMode, t: Float, nx: Float, ny: Float, pt: Float, ps: Float, lineOff: Float): Int {
        return when (mode) {
            ColorMode.EFFECT -> 0
            ColorMode.PALETTE -> pal.loopAt(t - ps * 0.08f * gradSpeed)
            ColorMode.RAINBOW -> ColorUtil.hsv(t - ps * 0.12f + lineOff, 1f, 1f)
            ColorMode.DUAL_TONE -> {
                val ang = pt * 0.2f
                val s = nx * cos(ang) + ny * sin(ang)
                ColorUtil.lerp(pal.at(0f), col2, smoothstep(-0.25f, 0.25f, s))
            }
            ColorMode.SPECTRUM -> {
                val u = frac(t - ps * 0.1f)
                ColorUtil.hsv(0.8f * (if (u < 0.5f) u * 2f else 2f - u * 2f), 1f, 1f)
            }
            ColorMode.AURORA ->
                Palettes.aurora.loopAt(frac(t * 0.5f + 0.2f * sin(TWO_PI * (t * 2f + ps * 0.07f))))
            ColorMode.LIQUID -> pal.loopAt(
                t + 0.12f * sin(TWO_PI * (t * 2f + ps * 0.1f)) + 0.08f * sin(TWO_PI * (t * 3f - ps * 0.07f))
            )
            ColorMode.GAMING -> ColorUtil.hsv(t * 0.5f - ps * 0.5f + lineOff, 1f, 1f)
        }
    }
}
