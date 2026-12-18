package com.manish.edgelightning.engine

import android.content.Context
import android.os.SystemClock
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View
import com.manish.edgelightning.model.LightConfig
import kotlin.math.min

/**
 * View that owns an [EdgeLightRenderer] and drives it with Choreographer.
 * Used by the in-app preview, the full-screen preview and (Phase 2) the overlay window.
 *
 * Sizes in the config are dp of the real device. [unit] (px per config dp) is derived from the
 * view's short side divided by the real screen's short side in dp, so a small preview thumbnail
 * looks like a scaled-down copy of what the full screen will show.
 */
class EdgeLightView(context: Context) : View(context), Choreographer.FrameCallback {

    private val renderer = EdgeLightRenderer()
    private val refWidthDp: Float
    private var lastFrameNs = 0L
    private var posted = false
    private var attached = false
    private var fps = 30
    private var lastDoFrameMs = 0L
    private val watchdog = object : Runnable {
        override fun run() {
            if (!attached) return
            // a frame callback that never fired (posted stuck on true) is cleared and re-posted
            if (posted && SystemClock.uptimeMillis() - lastDoFrameMs > 2000L) posted = false
            syncLoop()
            postDelayed(this, 1000L)
        }
    }

    /** Compose uses this to know which reset request it already delivered. */
    var restartToken = 0

    init {
        val dm = resources.displayMetrics
        refWidthDp = min(dm.widthPixels, dm.heightPixels) / dm.density
        setWillNotDraw(false)
    }

    /** Quality / frame-rate limits (from the performance settings). */
    fun setOptions(o: RenderOptions) {
        fps = o.fps.coerceIn(5, 120)
        renderer.setOptions(o)
        syncLoop()
        invalidate()
    }

    fun setConfig(config: LightConfig) {
        renderer.setConfig(config)
        syncLoop()
        invalidate()
    }

    /** Extra inset in pixels per edge (overlay: keep clear of status / navigation bar). */
    fun setExtraInsets(l: Float, t: Float, r: Float, b: Float) {
        renderer.setExtraInsets(l, t, r, b)
        invalidate()
    }

    fun restart() {
        renderer.restart()
        lastFrameNs = 0L
        syncLoop()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        renderer.setSize(w, h, min(w, h) / refWidthDp)
    }

    override fun onDraw(canvas: Canvas) {
        renderer.draw(canvas)
    }

    private fun shouldRun(): Boolean =
        attached && isShown && windowVisibility == VISIBLE && renderer.isAnimating()

    private fun syncLoop() {
        if (shouldRun() && !posted) {
            posted = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        posted = false
        lastDoFrameMs = SystemClock.uptimeMillis()
        if (!shouldRun()) {
            lastFrameNs = 0L
            return
        }
        if (lastFrameNs == 0L) lastFrameNs = frameTimeNanos
        val elapsed = frameTimeNanos - lastFrameNs
        val interval = 1_000_000_000L / fps
        if (elapsed >= interval - 2_000_000L) {
            renderer.advance(min(elapsed / 1_000_000f, 100f))
            lastFrameNs = frameTimeNanos
            invalidate()
        }
        syncLoop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        lastDoFrameMs = SystemClock.uptimeMillis()
        syncLoop()
        postDelayed(watchdog, 1000L)
    }

    override fun onDetachedFromWindow() {
        attached = false
        removeCallbacks(watchdog)
        Choreographer.getInstance().removeFrameCallback(this)
        posted = false
        lastFrameNs = 0L
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != VISIBLE) lastFrameNs = 0L
        syncLoop()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE) lastFrameNs = 0L
        syncLoop()
    }
}
