package com.manish.edgelightning.overlay

import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.manish.edgelightning.data.AppRepository
import kotlinx.coroutines.launch

/** Listens for every notification (any app) and lights the screen edges. */
class NotificationLightingService : NotificationListenerService() {

    private val seen = HashMap<String, Long>() // notification key -> its timestamp

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        seen.remove(sbn.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // apps re-post the same notification to update it (progress, music...): that is not a new one
        val stamp = sbn.notification.`when`
        if (seen.put(sbn.key, stamp) == stamp) return
        if (seen.size > 300) seen.clear()
        val repo = AppRepository.get(this)
        val ctx = applicationContext
        repo.scope.launch {
            repo.awaitLoaded()
            val s = repo.settings.value.notif
            if (!s.enabled) return@launch
            if (sbn.packageName == ctx.packageName) return@launch
            if (s.skipOngoing && sbn.isOngoing) return@launch
            if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return@launch
            val look = s.default // the same look for every notification, whichever app posted it
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            val offOrLocked = !pm.isInteractive || km.isKeyguardLocked
            if (offOrLocked && s.wakeScreen) {
                LockLightActivity.launch(ctx, look) // screen off / locked: wake it and light over the lock screen
            } else {
                OverlayService.notify(ctx, look) // screen on and unlocked: normal overlay
            }
        }
    }
}
