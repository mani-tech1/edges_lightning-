package com.manish.edgelightning.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.components.PinnedPreview
import com.manish.edgelightning.ui.components.SegmentedChoice
import com.manish.edgelightning.ui.components.EmptyHint
import com.manish.edgelightning.ui.components.SectionCard
import com.manish.edgelightning.ui.components.SliderRow
import com.manish.edgelightning.ui.components.SwitchRow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun dp1(v: Float) = String.format(Locale.US, "%.1f dp", v)
private fun pct(v: Float) = "${(v * 100f).roundToInt()}%"

@Composable
fun CustomizeScreen(vm: MainViewModel) {
    val cfg by vm.config.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val view = LocalView.current

    Column(Modifier.fillMaxSize()) {
        PinnedPreview(
            vm,
            listOf(
                "Thickness" to dp1(cfg.thickness),
                "Spacing" to dp1(cfg.spacing),
                "Layers" to "${cfg.layers}",
                "Radius" to dp1(cfg.cornerRadius),
                "Glow" to pct(cfg.glowIntensity),
                "Blur" to dp1(cfg.glowBlur)
            )
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard("Border", live = true) {
                SliderRow("Thickness", cfg.thickness, 1f..24f, dp1(cfg.thickness)) { v ->
                    vm.update { it.copy(thickness = v) }
                }
                SliderRow("Spacing from screen edge", cfg.spacing, 0f..24f, dp1(cfg.spacing)) { v ->
                    vm.update { it.copy(spacing = v) }
                }
                SliderRow("Border opacity", cfg.borderOpacity, 0.05f..1f, pct(cfg.borderOpacity)) { v ->
                    vm.update { it.copy(borderOpacity = v) }
                }
                Text("Border layers", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                SegmentedChoice(listOf(1, 2, 3), cfg.layers, { "$it" }) { n -> vm.update { it.copy(layers = n) } }
                SliderRow(
                    "Gap between layers", cfg.layerGap, 0f..12f, dp1(cfg.layerGap),
                    enabled = cfg.layers > 1
                ) { v -> vm.update { it.copy(layerGap = v) } }
            }

            SectionCard("Corners", live = true) {
                SwitchRow(
                    "Same radius for all corners", cfg.radiusLinked,
                    { on ->
                        vm.update {
                            if (on) it.copy(radiusLinked = true)
                            else it.copy(
                                radiusLinked = false,
                                cornerTL = it.cornerRadius, cornerTR = it.cornerRadius,
                                cornerBR = it.cornerRadius, cornerBL = it.cornerRadius
                            )
                        }
                    }
                )
                if (cfg.radiusLinked) {
                    SliderRow("Corner radius", cfg.cornerRadius, 0f..60f, dp1(cfg.cornerRadius)) { v ->
                        vm.update { it.copy(cornerRadius = v) }
                    }
                } else {
                    SliderRow("Top-left", cfg.cornerTL, 0f..60f, dp1(cfg.cornerTL)) { v -> vm.update { it.copy(cornerTL = v) } }
                    SliderRow("Top-right", cfg.cornerTR, 0f..60f, dp1(cfg.cornerTR)) { v -> vm.update { it.copy(cornerTR = v) } }
                    SliderRow("Bottom-right", cfg.cornerBR, 0f..60f, dp1(cfg.cornerBR)) { v -> vm.update { it.copy(cornerBR = v) } }
                    SliderRow("Bottom-left", cfg.cornerBL, 0f..60f, dp1(cfg.cornerBL)) { v -> vm.update { it.copy(cornerBL = v) } }
                }
            }

            SectionCard("Glow", live = true) {
                SliderRow("Glow intensity", cfg.glowIntensity, 0f..1f, pct(cfg.glowIntensity)) { v ->
                    vm.update { it.copy(glowIntensity = v) }
                }
                SliderRow("Glow blur (spread)", cfg.glowBlur, 0f..40f, dp1(cfg.glowBlur)) { v ->
                    vm.update { it.copy(glowBlur = v) }
                }
                SwitchRow("Inner glow", cfg.innerGlow, { on -> vm.update { it.copy(innerGlow = on) } })
                SwitchRow("Outer glow", cfg.outerGlow, { on -> vm.update { it.copy(outerGlow = on) } })
            }

            SectionCard("Edge visibility") {
                SwitchRow("Top edge", cfg.showTop, { on -> vm.update { it.copy(showTop = on) } })
                SwitchRow("Right edge", cfg.showRight, { on -> vm.update { it.copy(showRight = on) } })
                SwitchRow("Bottom edge", cfg.showBottom, { on -> vm.update { it.copy(showBottom = on) } })
                SwitchRow("Left edge", cfg.showLeft, { on -> vm.update { it.copy(showLeft = on) } })
            }

            SectionCard("Notch & punch-hole", live = true) {
                SwitchRow(
                    "Wrap around the notch", cfg.notchEnabled,
                    { on -> vm.update { it.copy(notchEnabled = on) } }
                )
                OutlinedButton(
                    onClick = {
                        val r = detectNotch(view)
                        if (r == null) {
                            Toast.makeText(ctx, "No notch or punch-hole detected on this screen.", Toast.LENGTH_LONG).show()
                        } else {
                            vm.update {
                                it.copy(
                                    notchEnabled = true,
                                    notchWidth = r.widthDp.coerceIn(4f, 120f),
                                    notchHeight = r.heightDp.coerceIn(4f, 80f),
                                    notchOffsetX = r.offsetXDp.coerceIn(-150f, 150f)
                                )
                            }
                            Toast.makeText(ctx, "Notch detected and applied.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Auto-detect notch") }
                SliderRow("Notch width", cfg.notchWidth, 4f..120f, dp1(cfg.notchWidth), enabled = cfg.notchEnabled) { v ->
                    vm.update { it.copy(notchWidth = v) }
                }
                SliderRow("Notch height", cfg.notchHeight, 4f..80f, dp1(cfg.notchHeight), enabled = cfg.notchEnabled) { v ->
                    vm.update { it.copy(notchHeight = v) }
                }
                SliderRow("Horizontal offset", cfg.notchOffsetX, -150f..150f, dp1(cfg.notchOffsetX), enabled = cfg.notchEnabled) { v ->
                    vm.update { it.copy(notchOffsetX = v) }
                }
            }

            SectionCard("Screen calibration") {
                SliderRow("Left offset", cfg.calibLeft, -10f..40f, dp1(cfg.calibLeft)) { v -> vm.update { it.copy(calibLeft = v) } }
                SliderRow("Top offset", cfg.calibTop, -10f..40f, dp1(cfg.calibTop)) { v -> vm.update { it.copy(calibTop = v) } }
                SliderRow("Right offset", cfg.calibRight, -10f..40f, dp1(cfg.calibRight)) { v -> vm.update { it.copy(calibRight = v) } }
                SliderRow("Bottom offset", cfg.calibBottom, -10f..40f, dp1(cfg.calibBottom)) { v -> vm.update { it.copy(calibBottom = v) } }
                OutlinedButton(
                    onClick = {
                        vm.update { it.copy(calibLeft = 0f, calibTop = 0f, calibRight = 0f, calibBottom = 0f) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Reset calibration") }
            }
        }
    }
}

private class NotchResult(val widthDp: Float, val heightDp: Float, val offsetXDp: Float)

/** Reads the real display cut-out from the system. */
private fun detectNotch(view: android.view.View): NotchResult? {
    val insets = view.rootWindowInsets ?: return null
    val cutout = insets.displayCutout ?: return null
    val dm = view.resources.displayMetrics
    val sw = dm.widthPixels
    val rect = cutout.boundingRects
        .filter { it.top <= 1 }
        .minByOrNull { abs(it.centerX() - sw / 2) } ?: return null
    return NotchResult(
        widthDp = rect.width() / dm.density,
        heightDp = rect.bottom / dm.density,
        offsetXDp = (rect.centerX() - sw / 2f) / dm.density
    )
}
