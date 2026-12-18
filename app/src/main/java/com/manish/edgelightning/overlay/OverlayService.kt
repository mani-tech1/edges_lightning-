package com.manish.edgelightning.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.manish.edgelightning.R
import com.manish.edgelightning.data.AppRepository
import com.manish.edgelightning.engine.EdgeLightView
import com.manish.edgelightning.engine.RenderPolicy
import com.manish.edgelightning.model.AppSettings
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.EdgeStyle
import com.manish.edgelightning.model.LightConfig
import com.manish.edgelightning.model.NotifLook
import com.manish.edgelightning.model.withLook
import com.manish.edgelightning.permissions.Permissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Draws the notification lighting over whatever is on screen (any app, the home screen, this app).
 * Nothing is drawn until a notification arrives (or the Run button is tapped); the lighting plays for
 * the configured time and then the service stops itself.
 *
 * Screen off / locked is handled by [LockLightActivity].
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_NOTIFY = "com.manish.edgelightning.action.NOTIFY"

        private const val EXTRA_EFFECT = "effect"
        private const val EXTRA_STYLE = "style"
        private const val EXTRA_COLORS = "colors"
        private const val EXTRA_DURATION = "duration"

        private const val CHANNEL_ID = "edge_lighting_service"
        private const val NOTIF_ID = 1001

        /** Lights the edges for [look.durationSec] seconds, exactly like a real notification would. */
        fun notify(ctx: Context, look: NotifLook) {
            try {
                val i = Intent(ctx, OverlayService::class.java)
                    .setAction(ACTION_NOTIFY)
                    .putExtra(EXTRA_EFFECT, look.effect.name)
                    .putExtra(EXTRA_STYLE, look.style.name)
                    .putExtra(EXTRA_COLORS, look.colors.toIntArray())
                    .putExtra(EXTRA_DURATION, look.durationSec)
                ContextCompat.startForegroundService(ctx, i)
            } catch (e: Exception) {
                // Android may refuse to start a foreground service from the background; nothing to do.
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wm: WindowManager
    private lateinit var repo: AppRepository

    private var view: EdgeLightView? = null
    private var params: WindowManager.LayoutParams? = null
    private var observersStarted = false

    private var cfg = LightConfig()
    private var settings = AppSettings()
    private var notifCfg: LightConfig? = null
    private var notifJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repo = AppRepository.get(this)
        val channel = NotificationChannel(CHANNEL_ID, "Edge lighting", NotificationManager.IMPORTANCE_LOW)
        channel.description = "Shown for a moment while a notification light is playing"
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A service started with startForegroundService must call startForeground quickly.
        enterForeground()
        if (intent?.action == ACTION_NOTIFY) handleNotify(intent) else stopSelf()
        return START_NOT_STICKY
    }

    private fun handleNotify(intent: Intent) {
        val look = NotifLook(
            effect = try {
                EdgeEffect.valueOf(intent.getStringExtra(EXTRA_EFFECT) ?: "")
            } catch (e: Exception) {
                EdgeEffect.RUNNING_LIGHT
            },
            style = try {
                EdgeStyle.valueOf(intent.getStringExtra(EXTRA_STYLE) ?: "")
            } catch (e: Exception) {
                EdgeStyle.NEON
            },
            colors = intent.getIntArrayExtra(EXTRA_COLORS)?.toList()?.take(4)?.ifEmpty { null }
                ?: NotifLook().colors,
            durationSec = intent.getIntExtra(EXTRA_DURATION, 6).coerceIn(1, 60)
        )
        scope.launch {
            repo.awaitLoaded()
            if (!Permissions.canDrawOverlays(this@OverlayService)) {
                stopSelf()
                return@launch
            }
            ensureOverlay()
            notifJob?.cancel()
            notifCfg = repo.config.value.withLook(look)
            applyState()
            notifJob = launch {
                delay(look.durationSec * 1000L)
                notifCfg = null
                applyState()
                stopSelf()
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // overlay window
    // ------------------------------------------------------------------------------------------

    private fun ensureOverlay() {
        cfg = repo.config.value
        settings = repo.settings.value
        if (view == null) {
            val bounds = wm.maximumWindowMetrics.bounds
            val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            val lp = WindowManager.LayoutParams(
                bounds.width(), bounds.height(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags, PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                title = "EdgeLightning"
            }
            val v = EdgeLightView(this)
            v.visibility = View.GONE
            try {
                wm.addView(v, lp)
            } catch (e: Exception) {
                stopSelf()
                return
            }
            view = v
            params = lp
        }
        if (!observersStarted) {
            observersStarted = true
            scope.launch { repo.config.collect { cfg = it; applyState() } }
            scope.launch { repo.settings.collect { settings = it; applyState() } }
        }
    }

    /** Pushes the current config / visibility / insets to the overlay view. */
    private fun applyState() {
        val v = view ?: return
        val notif = notifCfg
        v.visibility = if (notif != null) View.VISIBLE else View.GONE
        applyInsets(v)
        v.setOptions(
            RenderPolicy.options(
                settings.animationQuality, settings.perfMode, settings.reduceGlow, cfg.fpsLimit
            )
        )
        v.setConfig(notif ?: cfg)
    }

    private fun applyInsets(v: EdgeLightView) {
        val b = wm.maximumWindowMetrics.bounds
        val portrait = b.height() > b.width()
        val top = if (portrait && settings.avoidStatusBar) systemDimen("status_bar_height") else 0
        val bottom = if (portrait && settings.avoidNavBar) systemDimen("navigation_bar_height") else 0
        v.setExtraInsets(0f, top.toFloat(), 0f, bottom.toFloat())
    }

    private fun systemDimen(name: String): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val v = view ?: return
        val lp = params ?: return
        val b = wm.maximumWindowMetrics.bounds
        lp.width = b.width()
        lp.height = b.height()
        try {
            wm.updateViewLayout(v, lp)
        } catch (e: Exception) {
            // view already gone
        }
        applyState()
    }

    // ------------------------------------------------------------------------------------------
    // foreground notification (only visible for the few seconds a light is playing)
    // ------------------------------------------------------------------------------------------

    private fun enterForeground() {
        try {
            val n: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_edge)
                .setContentTitle("Edge Lightning")
                .setContentText("Playing notification light")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build()
            ServiceCompat.startForeground(
                this, NOTIF_ID, n,
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                else ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
            )
        } catch (e: Exception) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        view?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
                // already removed
            }
        }
        view = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
