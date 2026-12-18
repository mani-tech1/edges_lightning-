@file:OptIn(ExperimentalLayoutApi::class)

package com.manish.edgelightning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.EdgeStyle
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.components.ChoicePill
import com.manish.edgelightning.ui.components.EmptyHint
import com.manish.edgelightning.ui.components.PinnedPreview
import com.manish.edgelightning.ui.components.RowDivider
import com.manish.edgelightning.ui.components.SectionCard
import com.manish.edgelightning.ui.components.SegmentedChoice
import com.manish.edgelightning.ui.components.SliderRow
import com.manish.edgelightning.ui.components.SubHeading
import com.manish.edgelightning.ui.components.SwitchRow
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import com.manish.edgelightning.ui.theme.LocalLightAccent
import java.util.Locale
import kotlin.math.roundToInt

private fun f1(v: Float) = String.format(Locale.US, "%.1f", v)
private fun pct(v: Float) = "${(v * 100f).roundToInt()}%"

private val EFFECT_GROUPS: List<Pair<String, List<EdgeEffect>>> = listOf(
    "Flow & gradient" to listOf(
        EdgeEffect.RAINBOW_FLOW, EdgeEffect.COLOR_ROTATION, EdgeEffect.GRADIENT_FLOW,
        EdgeEffect.ROTATING_GRADIENT, EdgeEffect.RAINBOW_CHASE, EdgeEffect.PLASMA, EdgeEffect.LIQUID
    ),
    "Pulse & fade" to listOf(
        EdgeEffect.BREATHING, EdgeEffect.PULSE, EdgeEffect.CENTER_PULSE,
        EdgeEffect.NEON_GLOW_PULSE, EdgeEffect.COLOR_SHIFT, EdgeEffect.RANDOM_RGB
    ),
    "Motion & chase" to listOf(
        EdgeEffect.WAVE, EdgeEffect.DUAL_WAVE, EdgeEffect.RUNNING_LIGHT, EdgeEffect.CHASING_LIGHT,
        EdgeEffect.SCANNER, EdgeEffect.DUAL_SCANNER, EdgeEffect.METEOR, EdgeEffect.COMET
    ),
    "Sparkle & flash" to listOf(
        EdgeEffect.SPARKLE, EdgeEffect.TWINKLE, EdgeEffect.FLASH, EdgeEffect.STROBE,
        EdgeEffect.FLICKER, EdgeEffect.COLORFUL_PARTICLES
    ),
    "Nature" to listOf(EdgeEffect.AURORA, EdgeEffect.FIRE, EdgeEffect.OCEAN)
)

private val STYLE_GROUPS: List<Pair<String, List<EdgeStyle>>> = listOf(
    "Lines" to listOf(
        EdgeStyle.CLASSIC, EdgeStyle.GRADIENT, EdgeStyle.RAINBOW, EdgeStyle.NEON, EdgeStyle.DOUBLE_LINE,
        EdgeStyle.TRIPLE_LINE, EdgeStyle.DOTTED, EdgeStyle.DASHED, EdgeStyle.THIN_BORDER, EdgeStyle.THICK_BORDER
    ),
    "Corners & glow" to listOf(
        EdgeStyle.ROUNDED_CORNER, EdgeStyle.SHARP_CORNER, EdgeStyle.INNER_GLOW,
        EdgeStyle.OUTER_GLOW, EdgeStyle.MULTI_LAYER_GLOW
    ),
    "Colour & motion" to listOf(
        EdgeStyle.DUAL_TONE, EdgeStyle.SPECTRUM, EdgeStyle.AURORA, EdgeStyle.LIQUID_GRADIENT, EdgeStyle.RGB_GAMING
    )
)

/** Adds a "More" group for anything not listed above, so no effect or style can ever go missing. */
private fun <T> withRest(groups: List<Pair<String, List<T>>>, all: List<T>): List<Pair<String, List<T>>> {
    val used = groups.flatMap { it.second }.toSet()
    val rest = all.filter { it !in used }
    return if (rest.isEmpty()) groups else groups + ("More" to rest)
}

@Composable
private fun <T> GroupedPills(
    groups: List<Pair<String, List<T>>>,
    query: String,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    val q = query.trim()
    var shown = 0
    groups.forEachIndexed { gi, (name, items) ->
        val groupMatch = q.isNotEmpty() && name.contains(q, ignoreCase = true)
        val visible = if (q.isEmpty() || groupMatch) items else items.filter { label(it).contains(q, ignoreCase = true) }
        if (visible.isNotEmpty()) {
            shown += visible.size
            if (gi > 0 && shown > visible.size) RowDivider()
            SubHeading("$name  ·  ${visible.size}")
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val accent = LocalLightAccent.current
                visible.forEach { item ->
                    ChoicePill(label(item), item == selected, { onSelect(item) }, accent = accent)
                }
            }
        }
    }
    if (shown == 0) EmptyHint("No match for \"$q\"")
}

@Composable
fun EffectsScreen(vm: MainViewModel) {
    val cfg by vm.config.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val effectGroups = withRest(EFFECT_GROUPS, EdgeEffect.values().toList())
    val styleGroups = withRest(STYLE_GROUPS, EdgeStyle.values().toList())

    Column(Modifier.fillMaxSize()) {
        PinnedPreview(
            vm,
            listOf(
                "Effect" to cfg.effect.label,
                "Style" to cfg.style.label,
                "Speed" to "${f1(cfg.speed)}x",
                "Brightness" to pct(cfg.brightness)
            )
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val e = LocalEdgeColors.current
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(30) },
                singleLine = true,
                placeholder = { Text("Search effects & styles") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = e.card,
                    unfocusedContainerColor = e.card,
                    unfocusedBorderColor = e.hairline,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            SectionCard("Animation effect (${EdgeEffect.values().size})") {
                GroupedPills(effectGroups, query, cfg.effect, { it.label }) { e2 ->
                    vm.update { it.copy(effect = e2) }
                }
                if (cfg.effect.isFlashing) {
                    Text(
                        "Flashes quickly - may affect light-sensitive people",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            SectionCard("Edge style (${EdgeStyle.values().size})") {
                GroupedPills(styleGroups, query, cfg.style, { it.label }) { s ->
                    vm.update { it.copy(style = s) }
                }
            }

            SectionCard("Animation controls") {
                SubHeading("Motion")
                SliderRow("Speed", cfg.speed, 0.1f..4f, "${f1(cfg.speed)}x") { v ->
                    vm.update { it.copy(speed = v) }
                }
                Text("Direction", style = MaterialTheme.typography.bodyMedium)
                SegmentedChoice(listOf(true, false), cfg.clockwise, { if (it) "Clockwise" else "Counter-clockwise" }) { cw ->
                    vm.update { it.copy(clockwise = cw) }
                }
                SwitchRow("Loop", cfg.loop, { l -> vm.update { it.copy(loop = l) } })
                SliderRow(
                    "Duration", cfg.durationSec, 5f..300f, "${cfg.durationSec.roundToInt()} s",
                    enabled = !cfg.loop
                ) { v -> vm.update { it.copy(durationSec = v) } }
                SliderRow("Smoothness", cfg.smoothness, 0f..1f, pct(cfg.smoothness)) { v ->
                    vm.update { it.copy(smoothness = v) }
                }

                RowDivider()
                SubHeading("Light")
                SliderRow("Brightness", cfg.brightness, 0.1f..1f, pct(cfg.brightness)) { v ->
                    vm.update { it.copy(brightness = v) }
                }
                SliderRow("Glow intensity", cfg.glowIntensity, 0f..1f, pct(cfg.glowIntensity)) { v ->
                    vm.update { it.copy(glowIntensity = v) }
                }
                SliderRow(
                    "Transition duration", cfg.transitionMs.toFloat(), 0f..2000f, "${cfg.transitionMs} ms"
                ) { v -> vm.update { it.copy(transitionMs = v.roundToInt()) } }

                RowDivider()
                SubHeading("Playback")
                Text("Frame-rate limit", style = MaterialTheme.typography.bodyMedium)
                SegmentedChoice(listOf(15, 24, 30, 45, 60), cfg.fpsLimit, { "$it fps" }) { fps ->
                    vm.update { it.copy(fpsLimit = fps) }
                }
                SwitchRow("Pause animation", cfg.paused, { p -> vm.update { it.copy(paused = p) } })
                SwitchRow("Random effect mode", cfg.randomMode, { r -> vm.update { it.copy(randomMode = r) } })
                SliderRow(
                    "Change effect every", cfg.randomIntervalSec, 3f..60f, "${cfg.randomIntervalSec.roundToInt()} s",
                    enabled = cfg.randomMode
                ) { v -> vm.update { it.copy(randomIntervalSec = v) } }
            }
        }
    }
}
