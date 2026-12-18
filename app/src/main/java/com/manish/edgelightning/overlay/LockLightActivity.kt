package com.manish.edgelightning.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.manish.edgelightning.R
import com.manish.edgelightning.data.AppRepository
import com.manish.edgelightning.engine.EdgeLightView
import com.manish.edgelightning.engine.RenderPolicy
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.EdgeStyle
import com.manish.edgelightning.model.NotifLook
import com.manish.edgelightning.model.withLook
import com.manish.edgelightning.permissions.Permissions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lights the screen edges when a notification arrives while the screen is OFF or LOCKED.
 * A normal overlay cannot be drawn then, so this transparent activity wakes the screen, shows itself
 * above the lock screen (without unlocking) and draws the same lighting engine for a few seconds.
 * Tap anywhere to close it.
 */
class LockLightActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_EFFECT = "effect"
        private const val EXTRA_STYLE = "style"
        private const val EXTRA_COLORS = "colors"
        private const val EXTRA_DURATION = "duration"
        private const val CHANNEL_ID = "edge_lock_light"
        private const val NOTIF_ID = 1002

        private fun buildIntent(ctx: Context, look: NotifLook): Intent =
            Intent(ctx, LockLightActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(EXTRA_EFFECT, look.effect.name)
                .putExtra(EXTRA_STYLE, look.style.name)
                .putExtra(EXTRA_COLORS, look.colors.toIntArray())
                .putExtra(EXTRA_DURATION, look.durationSec)

        /**
         * Starts the lock-screen lighting. It tries a direct start (allowed because the app has the
         * "display over other apps" permission) and also posts a full-screen-intent notification,
         * which is the other way Android lets an app appear over the lock screen.
         */
        fun launch(ctx: Context, look: NotifLook) {
            val intent = buildIntent(ctx, look)
            try {
                val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
                @Suppress("DEPRECATION")
                pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "EdgeLightning:lock"
                ).acquire((look.durationSec + 2) * 1000L) // wakes the screen, releases itself
            } catch (e: Exception) {
                // no wake permission; the activity's turn-screen-on flag may still work
            }
            try {
                ctx.startActivity(intent)
            } catch (e: Exception) {
                // blocked by the system or the phone maker; the notification path below may still work
            }
            postFullScreenNotification(ctx, intent)
        }

        private fun postFullScreenNotification(ctx: Context, intent: Intent) {
            if (!Permissions.hasPostNotifications(ctx)) return
            try {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(CHANNEL_ID, "Lock-screen lighting", NotificationManager.IMPORTANCE_HIGH)
                channel.setSound(null, null)
                channel.enableVibration(false)
                channel.description = "Used only to light the screen edges over the lock screen"
                nm.createNotificationChannel(channel)
                val pi = PendingIntent.getActivity(
                    ctx, 7, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_edge)
                    .setContentTitle("Edge Lightning")
                    .setContentText("New notification")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setFullScreenIntent(pi, true)
                    .setAutoCancel(true)
                    .setTimeoutAfter(6000)
                    .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                    .build()
                nm.notify(NOTIF_ID, n)
            } catch (e: Exception) {
                // notification permission or channel problem; nothing more to do
            }
        }
    }

    private var lightView: EdgeLightView? = null
    private var timer: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val lp = window.attributes
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        lp.screenBrightness = 0.2f // dim, like an always-on display, while the lights play
        window.attributes = lp
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val v = EdgeLightView(this)
        v.setOnClickListener { finish() }
        lightView = v
        setContentView(
            v,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIF_ID)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    private fun readLook(i: Intent): NotifLook = NotifLook(
        effect = try {
            EdgeEffect.valueOf(i.getStringExtra(EXTRA_EFFECT) ?: "")
        } catch (e: Exception) {
            EdgeEffect.RUNNING_LIGHT
        },
        style = try {
            EdgeStyle.valueOf(i.getStringExtra(EXTRA_STYLE) ?: "")
        } catch (e: Exception) {
            EdgeStyle.NEON
        },
        colors = i.getIntArrayExtra(EXTRA_COLORS)?.toList()?.take(4)?.ifEmpty { null } ?: NotifLook().colors,
        durationSec = i.getIntExtra(EXTRA_DURATION, 6).coerceIn(1, 60)
    )

    private fun show(i: Intent) {
        val look = readLook(i)
        timer?.cancel()
        timer = lifecycleScope.launch {
            val repo = AppRepository.get(applicationContext)
            repo.awaitLoaded()
            val s = repo.settings.value
            val cfg = repo.config.value
            lightView?.setOptions(
                RenderPolicy.options(s.animationQuality, s.perfMode, s.reduceGlow, cfg.fpsLimit)
            )
            lightView?.setConfig(cfg.withLook(look))
            delay(look.durationSec * 1000L)
            finish()
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        lightView = null
        super.onDestroy()
    }
}
