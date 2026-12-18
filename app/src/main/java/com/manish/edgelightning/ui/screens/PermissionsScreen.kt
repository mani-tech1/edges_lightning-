package com.manish.edgelightning.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.manish.edgelightning.permissions.Permissions
import com.manish.edgelightning.ui.components.SubScreenBar

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    // re-read every status whenever the screen comes back from system settings
    val overlay = remember(tick) { Permissions.canDrawOverlays(ctx) }
    val postNotif = remember(tick) { Permissions.hasPostNotifications(ctx) }
    val listener = remember(tick) { Permissions.hasNotificationListener(ctx) }
    val battery = remember(tick) { Permissions.isIgnoringBatteryOptimizations(ctx) }

    fun openOr(primary: android.content.Intent, fallback: android.content.Intent? = null) {
        if (!Permissions.open(ctx, primary) && fallback != null) Permissions.open(ctx, fallback)
    }

    Column(Modifier.fillMaxSize()) {
        SubScreenBar("Permissions", onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionRow("Display over other apps", "Required", overlay) {
                openOr(Permissions.overlaySettingsIntent(ctx))
            }
            if (Permissions.needsPostNotifications()) {
                PermissionRow("Notifications", "Recommended", postNotif) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            PermissionRow("Notification access", "For notification lighting", listener) {
                openOr(Permissions.listenerSettingsIntent())
            }
            PermissionRow("Battery optimization", "Set to unrestricted", battery) {
                openOr(Permissions.batteryRequestIntent(ctx), Permissions.batteryListIntent())
            }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Realme / ColorOS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "In App info allow: Auto-launch, Battery > Allow background activity, " +
                            "Pop-ups while in background, Show on lock screen.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(
                        onClick = { openOr(Permissions.appDetailsIntent(ctx)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open App info") }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, tag: String, granted: Boolean, onAction: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    if (granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    null,
                    tint = if (granted) Color(0xFF6FA57C) else MaterialTheme.colorScheme.error
                )
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        (if (granted) "Granted" else "Not granted") + "  ·  " + tag,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (granted) {
                OutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text("Open settings") }
            } else {
                Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text("Grant") }
            }
        }
    }
}
