package com.manish.edgelightning.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.overlay.LockLightActivity
import com.manish.edgelightning.permissions.Permissions
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.components.IconBadge
import com.manish.edgelightning.ui.components.LiveEdgePreview
import com.manish.edgelightning.ui.components.Pressable
import com.manish.edgelightning.ui.components.SliderRow
import com.manish.edgelightning.ui.components.SubHeading
import com.manish.edgelightning.ui.components.brushOf
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import com.manish.edgelightning.ui.theme.LocalLightAccent
import kotlin.math.roundToInt

/**
 * Home = everything about notification lighting on one calm screen:
 * master switch, the look that will play (live), two quick toggles, duration and a lock-screen test.
 * The look itself is edited in the Effects, Colours and Customize tabs.
 */
@Composable
fun HomeScreen(vm: MainViewModel, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val e = LocalEdgeColors.current
    val cs = MaterialTheme.colorScheme
    val accent = LocalLightAccent.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val cfg by vm.config.collectAsStateWithLifecycle()
    val n = settings.notif

    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val hasAccess = remember(tick) { Permissions.hasNotificationListener(ctx) }
    val canDraw = remember(tick) { Permissions.canDrawOverlays(ctx) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Home", style = MaterialTheme.typography.headlineMedium)

        // Only shown while something is missing; disappears as soon as access is granted.
        if (!hasAccess) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.error.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, cs.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.material3.Icon(Icons.Default.Warning, null, tint = cs.error)
                    Text(
                        "Allow notification access so Edge Lightning can see your notifications.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { Permissions.open(ctx, Permissions.listenerSettingsIntent()) }) { Text("Allow") }
                }
            }
        }

        // ── master switch ────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = e.card,
            border = BorderStroke(1.5.dp, if (n.enabled) accent.copy(alpha = 0.55f) else e.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                Modifier.background(
                    Brush.horizontalGradient(
                        listOf(if (n.enabled) accent.copy(alpha = 0.09f) else Color.Transparent, Color.Transparent)
                    )
                )
            ) {
                Row(
                    Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconBadge(
                        if (n.enabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        if (n.enabled) accent else cs.onSurfaceVariant
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Notification lighting", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                !n.enabled -> "Off"
                                !canDraw -> "Needs 'Display over other apps'"
                                else -> "On - every notification lights the edges"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (n.enabled && !canDraw) cs.error else cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = n.enabled,
                        onCheckedChange = { on -> vm.updateNotif { it.copy(enabled = on) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = cs.onSurfaceVariant,
                            uncheckedTrackColor = e.raised,
                            uncheckedBorderColor = cs.outline
                        )
                    )
                }
            }
        }

        // ── the look that will play ──────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = e.card,
            border = BorderStroke(1.dp, e.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LiveEdgePreview(vm, Modifier.width(96.dp).height(192.dp))
                Column(
                    Modifier.weight(1f).height(192.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SubHeading("What a notification plays")
                        Text(cfg.effect.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(cfg.style.label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(brushOf(cfg.colors.take(cfg.colorCount.coerceIn(1, 4))))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(1) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Change effect") }
                        OutlinedButton(
                            onClick = { onNavigate(2) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Change colours") }
                    }
                }
            }
        }

        // ── quick toggles ────────────────────────────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(
                icon = Icons.Default.Lock,
                label = "Screen off & lock screen",
                on = n.wakeScreen,
                modifier = Modifier.weight(1f)
            ) { vm.updateNotif { it.copy(wakeScreen = !it.wakeScreen) } }
            ToggleTile(
                icon = Icons.Default.NotificationsOff,
                label = "Skip ongoing notifications",
                on = n.skipOngoing,
                modifier = Modifier.weight(1f)
            ) { vm.updateNotif { it.copy(skipOngoing = !it.skipOngoing) } }
        }

        // ── duration ─────────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = e.card,
            border = BorderStroke(1.dp, e.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Icon(Icons.Default.Timer, null, tint = cs.primary)
                    Text("How long it lights up", style = MaterialTheme.typography.titleSmall)
                }
                SliderRow(
                    "Duration", n.default.durationSec.toFloat(), 2f..20f, "${n.default.durationSec} s"
                ) { v -> vm.updateNotif { it.copy(default = it.default.copy(durationSec = v.roundToInt())) } }
            }
        }

        OutlinedButton(
            onClick = {
                if (!canDraw) {
                    Toast.makeText(ctx, "Allow 'Display over other apps' first (Settings > Permissions).", Toast.LENGTH_LONG).show()
                } else {
                    LockLightActivity.launch(ctx, n.default)
                }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Test lock-screen lighting") }
    }
}

/** Square-ish tile that toggles one option when tapped; tinted and outlined while on. */
@Composable
private fun ToggleTile(
    icon: ImageVector,
    label: String,
    on: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val e = LocalEdgeColors.current
    val cs = MaterialTheme.colorScheme
    val tint = if (on) cs.primary else cs.onSurfaceVariant
    Pressable(
        onClick = onToggle,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (on) androidx.compose.ui.graphics.lerp(e.card, cs.primary, 0.10f) else e.card,
        border = BorderStroke(if (on) 1.5.dp else 1.dp, if (on) cs.primary.copy(alpha = 0.6f) else e.hairline)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2)
                Text(
                    if (on) "On" else "Off",
                    style = MaterialTheme.typography.labelSmall,
                    color = tint
                )
            }
        }
    }
}
