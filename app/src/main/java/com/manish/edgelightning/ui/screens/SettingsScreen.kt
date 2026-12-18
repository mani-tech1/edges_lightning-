@file:OptIn(ExperimentalLayoutApi::class)

package com.manish.edgelightning.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.PerfMode
import com.manish.edgelightning.model.Quality
import com.manish.edgelightning.model.ThemeMode
import com.manish.edgelightning.overlay.OverlayService
import com.manish.edgelightning.permissions.Permissions
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.components.CollapsibleGroup
import com.manish.edgelightning.ui.components.NavRow
import com.manish.edgelightning.ui.components.RowDivider
import com.manish.edgelightning.ui.components.SegmentedChoice
import com.manish.edgelightning.ui.components.TabularNums
import com.manish.edgelightning.ui.components.ChoicePill
import com.manish.edgelightning.ui.components.ColorSwatch
import com.manish.edgelightning.ui.components.LocalInteraction
import com.manish.edgelightning.ui.components.SwitchRow
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

private val ACCENTS = listOf(
    0xFFE0A85AL, 0xFF7FB5A9L, 0xFFD9826BL, 0xFF8FA8D6L, 0xFFC48FA6L, 0xFFA3B86CL, 0xFFB9A5D6L
).map { it.toInt() }

private val DEFAULT_COLORS = listOf(
    0xFFE0A85AL, 0xFFD9826BL, 0xFFC48FA6L, 0xFFB9A5D6L, 0xFF8FA8D6L, 0xFF7FB5A9L, 0xFFF2EEE4L
).map { it.toInt() }

private val FPS_CHOICES = listOf(15, 24, 30, 45, 60)

/** One collapsible heading; its rows are separated by hairlines. */
@Composable
private fun Group(title: String, open: String?, onToggle: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    CollapsibleGroup(title, expanded = open == title, onToggle = { onToggle(title) }, content = content)
}

/** Label above a control (selector, swatches …) as one settings row. */
@Composable
private fun SelectorRow(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, onOpen: (String) -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val cfg by vm.config.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val confirmOn = LocalInteraction.current.confirm
    var confirm by remember { mutableStateOf<String?>(null) }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

    fun doReset(which: String) {
        when (which) {
            "lighting" -> vm.resetConfig()
            "library" -> vm.resetLibrary()
            "presets" -> vm.resetPresets()
            else -> vm.resetAppSettings()
        }
    }

    fun requestReset(which: String) {
        if (confirmOn) confirm = which else doReset(which)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val text = vm.exportJson()
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
                    } catch (e: Exception) {
                        false
                    }
                }
                toast(if (ok) "Settings exported." else "Could not write the file.")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    try {
                        ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) }
                    } catch (e: Exception) {
                        null
                    }
                }
                if (text == null) toast("Could not read the file.")
                else toast(vm.importJson(text) ?: "Settings imported.")
            }
        }
    }

    // only one group is open at a time; leaving the tab disposes this state, so everything starts closed
    var openGroup by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        Group("Notification lighting", openGroup, { openGroup = if (openGroup == it) null else it }) {
            SwitchRow("Keep clear of status bar", s.avoidStatusBar, { on -> vm.updateSettings { it.copy(avoidStatusBar = on) } })
            RowDivider()
            SwitchRow("Keep clear of navigation bar", s.avoidNavBar, { on -> vm.updateSettings { it.copy(avoidNavBar = on) } })
            RowDivider()
            SelectorRow("Default effect") {
                EffectDropdown(s.defaultEffect) { e -> vm.updateSettings { it.copy(defaultEffect = e) } }
            }
            RowDivider()
            SelectorRow("Default colour") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChoicePill("Auto", s.defaultColor == null, { vm.updateSettings { it.copy(defaultColor = null) } })
                    DEFAULT_COLORS.forEach { c ->
                        ColorSwatch(c, size = 36.dp, selected = s.defaultColor == c,
                            onClick = { vm.updateSettings { it.copy(defaultColor = c) } })
                    }
                }
            }
            RowDivider()
            NavRow("Presets", { onOpen("presets") })
        }

        Group("Performance", openGroup, { openGroup = if (openGroup == it) null else it }) {
            SelectorRow("Mode") {
                SegmentedChoice(PerfMode.values().toList(), s.perfMode, { it.label }) { m ->
                    vm.updateSettings { it.copy(perfMode = m) }
                }
            }
            RowDivider()
            SelectorRow("Animation quality") {
                SegmentedChoice(Quality.values().toList(), s.animationQuality, { it.label }) { q ->
                    vm.updateSettings { it.copy(animationQuality = q) }
                }
            }
            RowDivider()
            SelectorRow("Frame rate limit") {
                SegmentedChoice(FPS_CHOICES, cfg.fpsLimit, { "$it fps" }) { f ->
                    vm.update { it.copy(fpsLimit = f) }
                }
            }
            RowDivider()
            SwitchRow("Reduce glow rendering", s.reduceGlow, { on -> vm.updateSettings { it.copy(reduceGlow = on) } })
        }

        Group("Appearance", openGroup, { openGroup = if (openGroup == it) null else it }) {
            SelectorRow("Theme") {
                SegmentedChoice(ThemeMode.values().toList(), s.themeMode, { it.label }) { m ->
                    vm.updateSettings { it.copy(themeMode = m) }
                }
            }
            RowDivider()
            SelectorRow("Accent colour") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChoicePill("Default", s.accent == null, { vm.updateSettings { it.copy(accent = null) } })
                    ACCENTS.forEach { c ->
                        ColorSwatch(c, size = 36.dp, selected = s.accent == c,
                            onClick = { vm.updateSettings { it.copy(accent = c) } })
                    }
                }
            }
            RowDivider()
            SwitchRow("UI animations", s.uiAnimations, { on -> vm.updateSettings { it.copy(uiAnimations = on) } })
        }

        Group("Interaction", openGroup, { openGroup = if (openGroup == it) null else it }) {
            SwitchRow("Haptic feedback", s.haptics, { on -> vm.updateSettings { it.copy(haptics = on) } })
            RowDivider()
            SwitchRow("Sound effects", s.sounds, { on -> vm.updateSettings { it.copy(sounds = on) } })
            RowDivider()
            SwitchRow("Confirmation dialogs", s.confirmDialogs, { on -> vm.updateSettings { it.copy(confirmDialogs = on) } })
        }

        Group("General", openGroup, { openGroup = if (openGroup == it) null else it }) {
            InfoRow("Language", "English")
            RowDivider()
            NavRow("Permissions", { onOpen("permissions") })
            RowDivider()
            NavRow("Export settings", { exportLauncher.launch("edge-lightning-backup.json") })
            RowDivider()
            NavRow("Import settings", {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            })
            RowDivider()
            NavRow("Reset lighting", { requestReset("lighting") }, destructive = true)
            RowDivider()
            NavRow("Reset presets", { requestReset("presets") }, destructive = true)
            RowDivider()
            NavRow("Clear colour library", { requestReset("library") }, destructive = true)
            RowDivider()
            NavRow("Reset all settings", { requestReset("settings") }, destructive = true)
        }
    }

    confirm?.let { which ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = {
                Text(
                    when (which) {
                        "lighting" -> "Reset lighting?"
                        "presets" -> "Reset presets?"
                        "library" -> "Clear colour library?"
                        else -> "Reset all settings?"
                    }
                )
            },
            text = {
                Text(
                    when (which) {
                        "lighting" -> "Effect, style, colours, border, glow and animation return to defaults."
                        "presets" -> "Your own presets are deleted and built-in favourites are cleared."
                        "library" -> "Favourites, custom colours, history and saved combinations are deleted."
                        else -> "Performance, appearance, interaction and notification lighting return to defaults."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    doReset(which)
                    confirm = null
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EffectDropdown(selected: EdgeEffect, onSelect: (EdgeEffect) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(selected.label, modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowDown, null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            EdgeEffect.values().forEach { e ->
                DropdownMenuItem(
                    text = { Text(e.label) },
                    onClick = {
                        onSelect(e)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.merge(TabularNums),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
