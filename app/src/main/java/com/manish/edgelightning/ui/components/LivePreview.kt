@file:OptIn(ExperimentalLayoutApi::class)

package com.manish.edgelightning.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.engine.EdgeLightView
import com.manish.edgelightning.engine.RenderPolicy
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import com.manish.edgelightning.ui.theme.LocalLightAccent

/** Whether the pinned preview strip on Effects / Colours / Customize is expanded. */
class PreviewToggle(val open: Boolean, val toggle: () -> Unit)

val LocalPreviewToggle = compositionLocalOf { PreviewToggle(true) {} }

/**
 * A phone-shaped frame running the real [EdgeLightView] with the real [com.manish.edgelightning.model.LightConfig],
 * so border thickness, corner radius, glow, colours and the notch contour all show exactly as on the device
 * (scaled down). The caller sets the size; use roughly a 1 : 2 ratio.
 */
@Composable
fun LiveEdgePreview(vm: MainViewModel, modifier: Modifier = Modifier) {
    val cfg by vm.config.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val restartKey by vm.restartKey.collectAsStateWithLifecycle()
    val accent = LocalLightAccent.current
    val config = cfg
    val key = restartKey
    val options = remember(s.previewQuality, s.perfMode, s.reduceGlow, config.fpsLimit, s.previewFpsLimit) {
        RenderPolicy.options(s.previewQuality, s.perfMode, s.reduceGlow, config.fpsLimit, fpsCap = s.previewFpsLimit)
    }
    val shape = RoundedCornerShape(percent = 12)
    Box(
        modifier
            .drawBehind {
                val g = 4.dp.toPx()
                drawRoundRect(
                    accent.copy(alpha = 0.05f), Offset(-g, -g),
                    Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(size.width * 0.12f + g)
                )
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF050506), Color(0xFF0D0E12))))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        AndroidView(
            factory = { EdgeLightView(it) },
            modifier = Modifier.fillMaxSize(),
            update = { v ->
                v.setOptions(options)
                v.setConfig(config)
                if (v.restartToken != key) {
                    v.restartToken = key
                    v.restart()
                }
            }
        )
    }
}

/** A small "label / value" cell. Values use tabular figures so they stay still while a slider moves. */
@Composable
fun ValueChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LocalEdgeColors.current.raised)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.merge(TabularNums),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Pinned above the scrolling content of a tuning screen: live preview + the values that drive it. */
@Composable
fun PinnedPreview(vm: MainViewModel, chips: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val toggle = LocalPreviewToggle.current
    val e = LocalEdgeColors.current
    val accent = LocalLightAccent.current
    Surface(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = e.card,
        border = BorderStroke(1.dp, e.hairline)
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { toggle.toggle() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Text(
                    "Live preview",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (toggle.open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    if (toggle.open) "Hide preview" else "Show preview",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = toggle.open) {
                Row(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LiveEdgePreview(vm, Modifier.width(84.dp).height(168.dp))
                    FlowRow(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chips.forEach { (l, v) -> ValueChip(l, v) }
                    }
                }
            }
        }
    }
}
