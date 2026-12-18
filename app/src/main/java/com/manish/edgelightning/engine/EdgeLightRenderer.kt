package com.manish.edgelightning.engine

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathEffect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.LightConfig
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The one and only lighting renderer. The in-app preview, the full-screen preview and the Phase 2
 * overlay all use this class through [EdgeLightView], so they always look identical.
 *
 * How it works: the border is one closed path stroked with a SweepGradient. The gradient is made of
 * ~250 colour stops placed around the screen centre; each stop gets its colour from the active effect
 * evaluated at that point of the edge. So one frame costs ~250 effect evaluations plus a handful of
 * drawPath calls (no per-segment drawing, no blur filters), which is cheap enough for low-end phones.
 */
class EdgeLightRenderer {

    private class Op(
        val path: Path,
        val width: Float,
        val alpha: Float,
        val line: Int, // -1 = solid white core
        val dash: PathEffect?,
        val cap: Paint.Cap,
        val glow: Boolean
    )

    private var cfg = LightConfig()
    private var opts = RenderOptions()
    private val fx = EffectEngine()
    private var spec = styleSpec(cfg.style)

    private var w = 0
    private var h = 0
    private var unit = 1f

    // gradient stops around the screen centre
    private var k = 0
    private var sPos = FloatArray(0)
    private var sT = FloatArray(0)
    private var sNx = FloatArray(0)
    private var sNy = FloatArray(0)
    private var sA = FloatArray(0)
    private var sEdge = IntArray(0)
    private val colorBuf = Array(3) { IntArray(0) }
    private val smoothBuf = Array(3) { IntArray(0) }
    private val shaders = arrayOfNulls<Shader>(3)

    private val ops = ArrayList<Op>()
    private var lineCount = 1
    private var planDirty = true
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val rect = RectF()

    private val visible = BooleanArray(4)
    private val edgeCols = IntArray(4)

    // extra insets in pixels (used by the overlay to stay clear of the status / navigation bar)
    private var exL = 0f
    private var exT = 0f
    private var exR = 0f
    private var exB = 0f

    // time
    private var pt = 0.0
    private var ps = 0.0
    private var elapsed = 0f
    var finished = false
        private set
    private var effEffect: EdgeEffect = cfg.effect
    private var prevEffect: EdgeEffect = cfg.effect
    private var transT = 1f
    private var transDur = 0f
    private var randomTimer = 0f
    private var frameAdvanced = false
    private var resetSmooth = true
    private val rng = java.util.Random()

    init {
        fx.configure(cfg)
        applyCaches()
    }

    fun isAnimating(): Boolean = !cfg.paused && !finished

    private fun applyCaches() {
        visible[0] = cfg.showTop
        visible[1] = cfg.showRight
        visible[2] = cfg.showBottom
        visible[3] = cfg.showLeft
        for (i in 0 until 4) edgeCols[i] = cfg.edgeColors.getOrElse(i) { -1 }
    }

    fun setConfig(c: LightConfig) {
        if (c == cfg) return
        val old = cfg
        cfg = c
        fx.configure(c)
        spec = styleSpec(c.style)
        applyCaches()
        if (c.effect != old.effect) {
            // no cross-fade while paused: a paused frame never advances, so it would show the OLD effect
            if (c.transitionMs > 0 && w > 0 && !c.paused) beginTransition(effEffect, c.effect, c.transitionMs.toFloat())
            effEffect = c.effect
        } else if (old.randomMode && !c.randomMode && effEffect != c.effect) {
            beginTransition(effEffect, c.effect, max(c.transitionMs, 300).toFloat())
            effEffect = c.effect
        }
        if (c.paused) transT = 1f
        // any change replays an animation that already ended (Loop off), so edits are always visible
        if (finished) {
            finished = false
            elapsed = 0f
        }
        planDirty = true
    }

    /** [unit] = pixels per config dp (see EdgeLightView). */
    fun setSize(width: Int, height: Int, unit: Float) {
        if (width == w && height == h && unit == this.unit) return
        w = width
        h = height
        this.unit = max(unit, 0.01f)
        if (w > 0 && h > 0) rebuildStops()
        planDirty = true
        resetSmooth = true
    }

    fun setOptions(o: RenderOptions) {
        if (o == opts) return
        val stopsChanged = o.stopCount != opts.stopCount
        opts = o
        if (stopsChanged && w > 0 && h > 0) {
            rebuildStops()
            resetSmooth = true
        }
        planDirty = true
    }

    fun setExtraInsets(l: Float, t: Float, r: Float, b: Float) {
        if (l == exL && t == exT && r == exR && b == exB) return
        exL = l
        exT = t
        exR = r
        exB = b
        planDirty = true
    }

    fun restart() {
        pt = 0.0
        ps = 0.0
        elapsed = 0f
        finished = false
        transT = 1f
        randomTimer = 0f
        effEffect = cfg.effect
        resetSmooth = true
        frameAdvanced = false
    }

    private fun beginTransition(from: EdgeEffect, to: EdgeEffect, ms: Float) {
        if (from == to) return
        prevEffect = from
        transT = 0f
        transDur = ms / 1000f
    }

    private fun pickRandomEffect() {
        val all = EdgeEffect.values()
        var n: EdgeEffect
        do {
            n = all[rng.nextInt(all.size)]
        } while (n == effEffect || n == EdgeEffect.STROBE)
        beginTransition(effEffect, n, max(cfg.transitionMs, 500).toFloat())
        effEffect = n
    }

    fun advance(dtMs: Float) {
        if (cfg.paused || finished) return
        val dt = dtMs / 1000f
        elapsed += dt
        if (!cfg.loop && elapsed >= cfg.durationSec) {
            finished = true
            return
        }
        pt += (dt * cfg.speed).toDouble()
        ps += (dt * cfg.speed * (if (cfg.clockwise) 1f else -1f)).toDouble()
        if (transT < 1f) transT = if (transDur <= 0f) 1f else min(1f, transT + dt / transDur)
        if (cfg.randomMode) {
            randomTimer += dt
            if (randomTimer >= cfg.randomIntervalSec) {
                randomTimer = 0f
                pickRandomEffect()
            }
        }
        frameAdvanced = true
    }

    // ---------------------------------------------------------------------------------------------
    // geometry
    // ---------------------------------------------------------------------------------------------

    private fun rebuildStops() {
        val hw = w / 2f
        val hh = h / 2f
        val per = 2f * (w + h)
        val corner = Math.toDegrees(atan2(hh.toDouble(), hw.toDouble())).toFloat()
        val base = opts.stopCount
        val angles = FloatArray(base + 1 + 8)
        var n = 0
        for (i in 0..base) angles[n++] = i * 360f / base
        val corners = floatArrayOf(corner, 180f - corner, 180f + corner, 360f - corner)
        for (c in corners) {
            angles[n++] = c - 0.02f
            angles[n++] = c + 0.02f
        }
        java.util.Arrays.sort(angles, 0, n)
        k = n
        sPos = FloatArray(k)
        sT = FloatArray(k)
        sNx = FloatArray(k)
        sNy = FloatArray(k)
        sA = FloatArray(k)
        sEdge = IntArray(k)
        for (i in 0 until 3) {
            colorBuf[i] = IntArray(k)
            smoothBuf[i] = IntArray(k)
        }
        for (i in 0 until k) {
            val a = angles[i]
            val rad = Math.toRadians(a.toDouble())
            val dx = cos(rad).toFloat()
            val dy = sin(rad).toFloat()
            val adx = abs(dx)
            val ady = abs(dy)
            val vertical = adx * hh > ady * hw
            val edge = if (vertical) (if (dx > 0f) 1 else 3) else (if (dy > 0f) 2 else 0)
            val s = if (vertical) hw / adx else hh / max(ady, 1e-6f)
            val px = s * dx
            val py = s * dy
            val d = when (edge) {
                0 -> if (px >= 0f) px else per + px
                1 -> hw + (py + hh)
                2 -> hw + h + (hw - px)
                else -> hw + h + w + (hh - py)
            }
            sEdge[i] = edge
            sT[i] = (d / per).coerceIn(0f, 1f)
            sNx[i] = px / hw
            sNy[i] = py / hh
            sA[i] = a / 360f
            sPos[i] = a / 360f
        }
        sPos[0] = 0f
        sPos[k - 1] = 1f
    }

    private fun rebuildPlan() {
        planDirty = false
        ops.clear()
        if (w <= 0 || h <= 0) return
        val c = cfg
        val s = spec
        val th = max(1f, c.thickness * unit * s.thickMul)
        val spacing = c.spacing * unit
        lineCount = max(s.lines, c.layers).coerceIn(1, 3)
        val gap = c.layerGap * unit
        val calL = c.calibLeft * unit + exL
        val calT = c.calibTop * unit + exT
        val calR = c.calibRight * unit + exR
        val calB = c.calibBottom * unit + exB

        fun radius(v: Float): Float = when (s.cornerMode) {
            1 -> 0f
            2 -> max(v, 28f) * unit
            else -> v * unit
        }
        val rTL = radius(if (c.radiusLinked) c.cornerRadius else c.cornerTL)
        val rTR = radius(if (c.radiusLinked) c.cornerRadius else c.cornerTR)
        val rBR = radius(if (c.radiusLinked) c.cornerRadius else c.cornerBR)
        val rBL = radius(if (c.radiusLinked) c.cornerRadius else c.cornerBL)

        val glowMode: GlowMode = s.glowMode ?: when {
            c.innerGlow && c.outerGlow -> GlowMode.BOTH
            c.innerGlow -> GlowMode.INNER
            c.outerGlow -> GlowMode.OUTER
            else -> GlowMode.NONE
        }
        val glowOn = c.glowIntensity > 0.01f && c.glowBlur > 0.5f && glowMode != GlowMode.NONE
        val spread = c.glowBlur * unit * opts.glowScale
        val passes = max(1, min(s.glowPasses, opts.maxGlowPasses))
        val passAlpha = (c.glowIntensity * s.glowMul / (passes * 0.6f + 1.2f)).coerceAtMost(0.6f)

        val dash: PathEffect? = when (s.dash) {
            1 -> DashPathEffect(floatArrayOf(0.1f, th * 2.2f), 0f)
            2 -> DashPathEffect(floatArrayOf(th * 4f, th * 2.5f), 0f)
            3 -> DashPathEffect(floatArrayOf(th * 1.4f, th * 0.9f), 0f)
            else -> null
        }
        val cap = if (s.dash == 1) Paint.Cap.ROUND else Paint.Cap.BUTT

        val notchOn = c.notchEnabled && c.notchWidth > 0f && c.notchHeight > 0f && h > w
        val ncx = w / 2f + c.notchOffsetX * unit
        val nhw = c.notchWidth * unit / 2f
        val nh = c.notchHeight * unit

        fun makePath(d: Float): Path {
            val l = calL + d
            val t = calT + d
            val r = w - calR - d
            val b = h - calB - d
            val p = Path()
            if (r - l < 4f || b - t < 4f) {
                p.addRect(l, t, max(r, l + 1f), max(b, t + 1f), Path.Direction.CW)
                return p
            }
            val maxR = min(r - l, b - t) / 2f
            val tl = (rTL - d).coerceIn(0f, maxR)
            val tr = (rTR - d).coerceIn(0f, maxR)
            val br = (rBR - d).coerceIn(0f, maxR)
            val bl = (rBL - d).coerceIn(0f, maxR)

            var bump = false
            var cxL = 0f
            var cxR = 0f
            var b0 = 0f
            var rb = 0f
            if (notchOn) {
                cxL = ncx - nhw - d
                cxR = ncx + nhw + d
                b0 = nh + d
                rb = min(min((b0 - t) / 2f, (cxR - cxL) / 2f), d + min(nhw, nh) * 0.5f)
                bump = rb > 0.5f && b0 - t > 2f && cxL - rb > l + tl && cxR + rb < r - tr
            }

            p.moveTo(l + tl, t)
            if (bump) {
                p.lineTo(cxL - rb, t)
                p.quadTo(cxL, t, cxL, t + rb)
                p.lineTo(cxL, b0 - rb)
                p.quadTo(cxL, b0, cxL + rb, b0)
                p.lineTo(cxR - rb, b0)
                p.quadTo(cxR, b0, cxR, b0 - rb)
                p.lineTo(cxR, t + rb)
                p.quadTo(cxR, t, cxR + rb, t)
            }
            p.lineTo(r - tr, t)
            if (tr > 0.5f) {
                rect.set(r - 2f * tr, t, r, t + 2f * tr)
                p.arcTo(rect, 270f, 90f, false)
            } else p.lineTo(r, t)
            p.lineTo(r, b - br)
            if (br > 0.5f) {
                rect.set(r - 2f * br, b - 2f * br, r, b)
                p.arcTo(rect, 0f, 90f, false)
            } else p.lineTo(r, b)
            p.lineTo(l + bl, b)
            if (bl > 0.5f) {
                rect.set(l, b - 2f * bl, l + 2f * bl, b)
                p.arcTo(rect, 90f, 90f, false)
            } else p.lineTo(l, b)
            p.lineTo(l, t + tl)
            if (tl > 0.5f) {
                rect.set(l, t, l + 2f * tl, t + 2f * tl)
                p.arcTo(rect, 180f, 90f, false)
            } else p.lineTo(l, t)
            p.close()
            return p
        }

        for (i in 0 until lineCount) {
            val d0 = spacing + th / 2f + i * (th + gap)
            if (glowOn) {
                for (p in passes downTo 1) {
                    val extra = spread * p / passes
                    val width: Float
                    val d: Float
                    when (glowMode) {
                        GlowMode.INNER -> { width = th + extra; d = d0 + extra / 2f }
                        GlowMode.OUTER -> { width = th + extra; d = d0 - extra / 2f }
                        else -> { width = th + 2f * extra; d = d0 }
                    }
                    ops.add(Op(makePath(d), width, passAlpha, i, dash, cap, true))
                }
            }
            ops.add(Op(makePath(d0), th, 1f, i, dash, cap, false))
            if (s.whiteCore) ops.add(Op(makePath(d0), max(1f, th * 0.45f), 0.9f, -1, null, Paint.Cap.BUTT, false))
        }
    }

    // ---------------------------------------------------------------------------------------------
    // drawing
    // ---------------------------------------------------------------------------------------------

    fun draw(canvas: Canvas) {
        if (w <= 0 || h <= 0 || k == 0 || finished) return
        if (planDirty) rebuildPlan()
        if (ops.isEmpty()) return

        val fade = if (!cfg.loop) ((cfg.durationSec - elapsed) / 0.6f).coerceIn(0f, 1f) else 1f
        val smoothK = if (frameAdvanced && !resetSmooth) cfg.smoothness * 0.8f else 0f
        frameAdvanced = false
        resetSmooth = false
        computeColors(fade, smoothK)

        val cx = w / 2f
        val cy = h / 2f
        for (ln in 0 until lineCount) shaders[ln] = SweepGradient(cx, cy, colorBuf[ln], sPos)

        val glowMod = fx.glowMod(effEffect, pt.toFloat())
        val opacity = cfg.borderOpacity
        for (i in 0 until ops.size) {
            val op = ops[i]
            paint.strokeWidth = op.width
            paint.strokeCap = op.cap
            paint.pathEffect = op.dash
            val a = (op.alpha * (if (op.glow) glowMod else 1f) * opacity * 255f).toInt().coerceIn(0, 255)
            if (op.line < 0) {
                paint.shader = null
                paint.color = -1
            } else {
                paint.shader = shaders[op.line]
            }
            paint.alpha = a
            canvas.drawPath(op.path, paint)
        }
        paint.shader = null
        paint.pathEffect = null
    }

    private fun computeColors(fade: Float, smoothK: Float) {
        val inTransition = transT < 1f
        val mode = spec.colorMode
        val ptf = pt.toFloat()
        val psf = ps.toFloat()
        val bright = cfg.brightness * fade
        for (ln in 0 until lineCount) {
            val lps = psf * (1f - 0.18f * ln)
            val lineOff = ln / 3f
            fx.beginLine(lps)
            val out = colorBuf[ln]
            val sm = smoothBuf[ln]
            for (i in 0 until k) {
                val t = sT[i]
                val nx = sNx[i]
                val ny = sNy[i]
                val e = sEdge[i]
                var c = fx.color(effEffect, i, t, nx, ny, sA[i], e, ptf, lps)
                if (inTransition) {
                    val c0 = fx.color(prevEffect, i, t, nx, ny, sA[i], e, ptf, lps)
                    c = ColorUtil.lerp(c0, c, transT)
                }
                if (mode != ColorMode.EFFECT) {
                    c = (fx.styleColor(mode, t, nx, ny, ptf, lps, lineOff) and 0x00FFFFFF) or (c and -0x1000000)
                }
                if (cfg.edgeColorsEnabled) {
                    val ec = edgeCols[e]
                    val a = ((c ushr 24) * (ec ushr 24)) / 255
                    c = (ec and 0x00FFFFFF) or (a shl 24)
                }
                c = if (visible[e]) ColorUtil.mulAlpha(c, bright) else c and 0x00FFFFFF
                if (smoothK > 0f) c = ColorUtil.lerp(sm[i], c, 1f - smoothK)
                sm[i] = c
                out[i] = c
            }
        }
    }
}
