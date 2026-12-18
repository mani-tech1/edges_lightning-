package com.manish.edgelightning.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.model.Preset
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.components.ChipFlow
import com.manish.edgelightning.ui.components.EmptyHint
import com.manish.edgelightning.ui.components.brushOf

private sealed interface PresetDialog {
    data object Save : PresetDialog
    data class Rename(val preset: Preset) : PresetDialog
    data class Delete(val preset: Preset) : PresetDialog
}

@Composable
fun PresetsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val cfg by vm.config.collectAsStateWithLifecycle()
    val presets by vm.allPresets.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("All") }
    var dialog by remember { mutableStateOf<PresetDialog?>(null) }
    val confirmOn = com.manish.edgelightning.ui.components.LocalInteraction.current.confirm

    val filters = listOf("All", "Favourites", "Default", "Gaming", "Neon", "Rainbow", "Custom")
    val shown = presets.filter {
        when (filter) {
            "All" -> true
            "Favourites" -> it.favourite
            else -> it.category == filter
        }
    }

    Column(Modifier.fillMaxSize()) {
        com.manish.edgelightning.ui.components.SubScreenBar("Presets", onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(onClick = { dialog = PresetDialog.Save }, modifier = Modifier.fillMaxWidth()) {
                Text("Save current look as a preset")
            }
            ChipFlow(filters, filter, { it }) { filter = it }
            if (shown.isEmpty()) {
                EmptyHint(
                    if (filter == "Favourites") "No favourites yet"
                    else "No presets here yet"
                )
            }
            shown.forEach { p ->
                PresetCard(
                    p,
                    onApply = { vm.applyPreset(p) },
                    onFavourite = { vm.togglePresetFavourite(p) },
                    onRename = { dialog = PresetDialog.Rename(p) },
                    onUpdate = { vm.updatePresetFromCurrent(p.id) },
                    onDuplicate = { vm.duplicatePreset(p) },
                    onDelete = { if (confirmOn) dialog = PresetDialog.Delete(p) else vm.deletePreset(p.id) }
                )
            }
        }
    }

    when (val d = dialog) {
        PresetDialog.Save -> NameDialog("Save preset", "", "Save", { dialog = null }) {
            vm.savePreset(it)
            dialog = null
        }
        is PresetDialog.Rename -> NameDialog("Rename preset", d.preset.name, "Rename", { dialog = null }) {
            vm.renamePreset(d.preset.id, it)
            dialog = null
        }
        is PresetDialog.Delete -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Delete preset?") },
            text = { Text("'${d.preset.name}' will be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePreset(d.preset.id)
                    dialog = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } }
        )
        null -> Unit
    }
}

@Composable
private fun PresetCard(
    p: Preset,
    onApply: () -> Unit,
    onFavourite: () -> Unit,
    onRename: () -> Unit,
    onUpdate: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val builtIn = p.id.startsWith("builtin_")
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .width(64.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brushOf(p.config.colors.take(p.config.colorCount.coerceIn(1, 4))))
            )
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "${p.category} · ${p.config.effect.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onFavourite) {
                Icon(if (p.favourite) Icons.Default.Star else Icons.Default.StarBorder, "Favourite")
            }
            OutlinedButton(onClick = onApply) { Text("Apply") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (!builtIn) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(
                            text = { Text("Update with current look") },
                            onClick = { menu = false; onUpdate() }
                        )
                    }
                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; onDuplicate() })
                    if (!builtIn) {
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(28) },
                label = { Text("Name") }, singleLine = true
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
