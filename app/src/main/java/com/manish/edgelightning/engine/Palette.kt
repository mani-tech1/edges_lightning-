package com.manish.edgelightning.engine

import kotlin.math.floor

object ColorUtil {
    const val OPAQUE: Int = -0x1000000 // 0xFF000000

    /** Straight ARGB channel interpolation. No allocation. */
    fun lerp(a: Int, b: Int, f: Float): Int {
        val t = (f.coerceIn(0f, 1f) * 256f).toInt()
        val aa = a ushr 24
        val ar = (a shr 16) and 0xFF
        val ag = (a shr 8) and 0xFF
        val ab = a and 0xFF
        val ba = b ushr 24
        val br = (b shr 16) and 0xFF
        val bg = (b shr 8) and 0xFF
        val bb = b and 0xFF
        val oa = aa + (((ba - aa) * t) shr 8)
        val orr = ar + (((br - ar) * t) shr 8)
        val og = ag + (((bg - ag) * t) shr 8)
        val ob = ab + (((bb - ab) * t) shr 8)
        return (oa shl 24) or (orr shl 16) or (og shl 8) or ob
    }

    /** Multiplies the alpha channel by [f] (0..1). */
    fun mulAlpha(c: Int, f: Float): Int {
        val na = ((c ushr 24) * f.coerceIn(0f, 1f)).toInt()
        return (c and 0x00FFFFFF) or (na shl 24)
    }

    /** HSV (h wraps, s and v in 0..1) to opaque ARGB. No allocation. */
    fun hsv(h: Float, s: Float, v: Float): Int {
        val hh = (h - floor(h)) * 6f
        val i = hh.toInt()
        val f = hh - i
        val p = v * (1f - s)
        val q = v * (1f - s * f)
        val t = v * (1f - s * (1f - f))
        var r = 0f
        var g = 0f
        var b = 0f
        when (i) {
            0 -> { r = v; g = t; b = p }
            1 -> { r = q; g = v; b = p }
            2 -> { r = p; g = v; b = t }
            3 -> { r = p; g = q; b = v }
            4 -> { r = t; g = p; b = v }
            else -> { r = v; g = p; b = q }
        }
        return OPAQUE or ((r * 255f).toInt() shl 16) or ((g * 255f).toInt() shl 8) or (b * 255f).toInt()
    }
}

/** 256-entry colour ramp built from up to four colours + stops. */
class PaletteLut {
    private val lut = IntArray(256)

    fun build(colors: IntArray, stops: FloatArray, n: Int) {
        val count = n.coerceIn(1, 4)
        for (i in 0 until 256) {
            val u = i / 255f
            lut[i] = when {
                count == 1 -> colors[0]
                u <= stops[0] -> colors[0]
                u >= stops[count - 1] -> colors[count - 1]
                else -> {
                    var out = colors[count - 1]
                    for (k in 0 until count - 1) {
                        if (u <= stops[k + 1]) {
                            val span = stops[k + 1] - stops[k]
                            val f = if (span < 1e-4f) 0f else (u - stops[k]) / span
                            out = ColorUtil.lerp(colors[k], colors[k + 1], f)
                            break
                        }
                    }
                    out
                }
            }
        }
    }

    fun at(u: Float): Int = lut[(u.coerceIn(0f, 1f) * 255f + 0.5f).toInt()]

    /** Mirrored (ping-pong) lookup so any real number gives a seamless result. */
    fun loopAt(u: Float): Int {
        val m = u - floor(u)
        val tri = if (m < 0.5f) m * 2f else 2f - m * 2f
        return at(tri)
    }
}

/** Fixed palettes used by the Aurora / Fire / Ocean effects and styles. */
object Palettes {
    private val even4 = floatArrayOf(0f, 1f / 3f, 2f / 3f, 1f)

    private fun make(vararg c: Long): PaletteLut {
        val arr = IntArray(4) { c[it.coerceAtMost(c.size - 1)].toInt() }
        return PaletteLut().also { it.build(arr, even4, 4) }
    }

    val aurora: PaletteLut = make(0xFF00FF9DL, 0xFF00E5FFL, 0xFF3D5AFEL, 0xFF9C27B0L)
    val fire: PaletteLut = make(0xFF3A0500L, 0xFFD32F00L, 0xFFFF9800L, 0xFFFFF176L)
    val ocean: PaletteLut = make(0xFF001B4DL, 0xFF0277BDL, 0xFF00E5FFL, 0xFFE0FFFFL)
}
