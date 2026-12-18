package com.manish.edgelightning.ui

import android.graphics.Color as AColor
import java.util.Locale
import java.util.Random

fun hexOf(c: Int): String = String.format(Locale.US, "%06X", c and 0xFFFFFF)

fun parseHex(s: String): Int? {
    val t = s.trim().removePrefix("#")
    if (t.length != 6) return null
    return t.toIntOrNull(16)
}

fun hsvOf(c: Int): FloatArray {
    val a = FloatArray(3)
    AColor.colorToHSV(c, a)
    return a
}

fun colorOfHsv(alpha: Int, h: Float, s: Float, v: Float): Int =
    AColor.HSVToColor(alpha.coerceIn(0, 255), floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))

fun randomColor(rnd: Random): Int =
    colorOfHsv(255, rnd.nextFloat() * 360f, 0.7f + 0.3f * rnd.nextFloat(), 0.9f + 0.1f * rnd.nextFloat())

/** 2-4 harmonious colours (analogous, triadic or complementary). */
fun randomPalette(rnd: Random): List<Int> {
    val n = 2 + rnd.nextInt(3)
    val base = rnd.nextFloat() * 360f
    val scheme = rnd.nextInt(3)
    return List(n) { i ->
        val hue = when (scheme) {
            0 -> base + 35f * i
            1 -> base + 120f * i
            else -> base + 180f * (i % 2) + 20f * (i / 2)
        }
        colorOfHsv(255, hue, 0.7f + 0.3f * rnd.nextFloat(), 0.9f + 0.1f * rnd.nextFloat())
    }
}

fun padColors(list: List<Int>): List<Int> = List(4) { list.getOrElse(it) { list.lastOrNull() ?: -1 } }
