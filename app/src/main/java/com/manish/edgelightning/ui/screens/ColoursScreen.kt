@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.manish.edgelightning.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import com.manish.edgelightning.ui.components.GradientSliderRow
import com.manish.edgelightning.ui.components.PinnedPreview
import com.manish.edgelightning.ui.components.SegmentedChoice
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.model.LightConfig
import com.manish.edgelightning.model.SavedCombo
import com.manish.edgelightning.model.evenStops
import com.manish.edgelightning.ui.MainViewModel
import com.manish.edgelightning.ui.PRESET_PALETTES
import com.manish.edgelightning.ui.colorOfHsv
import com.manish.edgelightning.ui.components.ChipFlow
import com.manish.edgelightning.ui.components.ColorSwatch
import com.manish.edgelightning.ui.components.ColorWheel
import com.manish.edgelightning.ui.components.EmptyHint
import com.manish.edgelightning.ui.components.SectionCard
import com.manish.edgelightning.ui.components.SliderRow
import com.manish.edgelightning.ui.components.SwitchRow
import com.manish.edgelightning.ui.components.brushOf
import com.manish.edgelightning.ui.hexOf
import com.manish.edgelightning.ui.hsvOf
import com.manish.edgelightning.ui.padColors
import com.manish.edgelightning.ui.parseHex
import com.manish.edgelightning.ui.randomColor
import com.manish.edgelightning.ui.randomPalette
import java.util.Random
import kotlin.math.roundToInt

private val EDGE_NAMES = listOf("Top", "Right", "Bottom", "Left")
private val PICKER_MODES = listOf("Wheel", "HSV", "RGB", "HEX")

private fun getTarget(c: LightConfig, t: Int): Int =
    if (t < 4) c.colors.getOrElse(t) { -1 } else c.edgeColors.getOrElse(t - 4) { -1 }

private fun setTarget(c: LightConfig, t: Int, color: Int): LightConfig =
    if (t < 4) {
        val l = c.colors.toMutableList()
        while (l.size < 4) l.add(-1)
        l[t] = color
        c.copy(colors = l)
    } else {
        val l = c.edgeColors.toMutableList()
        while (l.size < 4) l.add(-1)
        l[t - 4] = color
        c.copy(edgeColors = l)
    }

@Composable
fun ColoursScreen(vm: MainViewModel) {
    val cfg by vm.config.collectAsStateWithLifecycle()
    val lib by vm.library.collectAsStateWithLifecycle()
    val rnd = remember { Random() }

    var target by rememberSaveable { mutableStateOf(0) }
    var mode by rememberSaveable { mutableStateOf("Wheel") }
    var showSave by remember { mutableStateOf(false) }

    val n = cfg.colorCount.coerceIn(1, 4)
    val safeTarget = if (target < 4 && target >= n) 0 else if (target >= 4 && !cfg.edgeColorsEnabled) 0 else target
    val current = getTarget(cfg, safeTarget)

    // HSV state is kept separately so hue / saturation survive when the colour is grey or black.
    var hsv by remember(safeTarget) { mutableStateOf(hsvOf(current)) }
    LaunchedEffect(current) {
        if (colorOfHsv(current ushr 24, hsv[0], hsv[1], hsv[2]) != current) hsv = hsvOf(current)
    }
    val alpha = current ushr 24

    fun setColor(c: Int) = vm.update { setTarget(it, safeTarget, c) }
    fun setHsv(h: Float, s: Float, v: Float) {
        hsv = floatArrayOf(h, s, v)
        setColor(colorOfHsv(alpha, h, s, v))
    }
    fun commit() = vm.addHistory(current or -0x1000000)

    Column(Modifier.fillMaxSize()) {
        PinnedPreview(
            vm,
            listOf(
                "Colours" to (if (n == 1) "1 (solid)" else "$n colours"),
                "Angle" to "${cfg.gradientAngle.roundToInt()}°",
                "Gradient speed" to "${(cfg.gradientSpeed * 10).roundToInt() / 10f}x",
                "Opacity" to "${(alpha * 100 / 255f).roundToInt()}%"
            )
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------------- gradient + targets ----------------
            SectionCard("Colours & gradient") {
                Text("Number of gradient colours", style = MaterialTheme.typography.bodyMedium)
                SegmentedChoice(listOf(1, 2, 3, 4), n, { if (it == 1) "1 (solid)" else "$it colours" }) { count ->
                    vm.update { it.copy(colorCount = count, stops = evenStops(count)) }
                }
                LightStrip(cfg, n, safeTarget) { target = it }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    for (i in 0 until n) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ColorSwatch(cfg.colors.getOrElse(i) { -1 }, size = 48.dp, selected = safeTarget == i,
                                onClick = { target = i })
                            Text("${i + 1}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (cfg.edgeColorsEnabled) {
                    Text("Individual edge colours", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (i in 0 until 4) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ColorSwatch(cfg.edgeColors.getOrElse(i) { -1 }, size = 48.dp,
                                    selected = safeTarget == 4 + i, onClick = { target = 4 + i })
                                Text(EDGE_NAMES[i], style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // ---------------- picker ----------------
            SectionCard("Colour picker") {
                SegmentedChoice(PICKER_MODES, mode, { it }) { mode = it }
                val opaque = Color(current or -0x1000000)
                when (mode) {
                    "Wheel" -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            ColorWheel(
                                hue = hsv[0], sat = hsv[1], value = hsv[2],
                                onChange = { h, s -> setHsv(h, s, hsv[2]) },
                                onFinish = ::commit,
                                modifier = Modifier.size(240.dp)
                            )
                        }
                        GradientSliderRow(
                            "Brightness (V)", hsv[2], 0f..1f, "${(hsv[2] * 100).roundToInt()}%",
                            brush = Brush.horizontalGradient(listOf(Color.Black, Color.hsv(hsv[0], hsv[1], 1f))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { setHsv(hsv[0], hsv[1], it) }
                    }
                    "HSV" -> {
                        GradientSliderRow(
                            "Hue", hsv[0], 0f..359f, "${hsv[0].roundToInt()}°",
                            brush = Brush.horizontalGradient(
                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                            ),
                            thumbColor = opaque, onFinished = ::commit
                        ) { setHsv(it, hsv[1], hsv[2]) }
                        GradientSliderRow(
                            "Saturation", hsv[1], 0f..1f, "${(hsv[1] * 100).roundToInt()}%",
                            brush = Brush.horizontalGradient(listOf(Color.hsv(hsv[0], 0f, 1f), Color.hsv(hsv[0], 1f, 1f))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { setHsv(hsv[0], it, hsv[2]) }
                        GradientSliderRow(
                            "Value", hsv[2], 0f..1f, "${(hsv[2] * 100).roundToInt()}%",
                            brush = Brush.horizontalGradient(listOf(Color.Black, Color.hsv(hsv[0], hsv[1], 1f))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { setHsv(hsv[0], hsv[1], it) }
                    }
                    "RGB" -> {
                        val r = (current shr 16) and 0xFF
                        val g = (current shr 8) and 0xFF
                        val b = current and 0xFF
                        fun rgb(nr: Int, ng: Int, nb: Int) =
                            setColor((alpha shl 24) or (nr shl 16) or (ng shl 8) or nb)
                        fun solid(nr: Int, ng: Int, nb: Int) = Color(0xFF000000.toInt() or (nr shl 16) or (ng shl 8) or nb)
                        GradientSliderRow(
                            "Red", r.toFloat(), 0f..255f, "$r",
                            brush = Brush.horizontalGradient(listOf(solid(0, g, b), solid(255, g, b))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { rgb(it.roundToInt(), g, b) }
                        GradientSliderRow(
                            "Green", g.toFloat(), 0f..255f, "$g",
                            brush = Brush.horizontalGradient(listOf(solid(r, 0, b), solid(r, 255, b))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { rgb(r, it.roundToInt(), b) }
                        GradientSliderRow(
                            "Blue", b.toFloat(), 0f..255f, "$b",
                            brush = Brush.horizontalGradient(listOf(solid(r, g, 0), solid(r, g, 255))),
                            thumbColor = opaque, onFinished = ::commit
                        ) { rgb(r, g, it.roundToInt()) }
                    }
                    else -> {
                        var text by remember(current) { mutableStateOf(hexOf(current)) }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { v ->
                                val clean = v.filter { it.isLetterOrDigit() }.take(6).uppercase()
                                text = clean
                                parseHex(clean)?.let { rgb ->
                                    setColor((alpha shl 24) or rgb)
                                    vm.addHistory(0xFF000000.toInt() or rgb)
                                }
                            },
                            label = { Text("HEX colour (RRGGBB)") },
                            prefix = { Text("#") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                GradientSliderRow(
                    "Opacity", alpha / 255f, 0.05f..1f, "${(alpha * 100 / 255f).roundToInt()}%",
                    brush = Brush.horizontalGradient(listOf(opaque.copy(alpha = 0.05f), opaque)),
                    thumbColor = opaque
                ) { v ->
                    setColor(((v * 255f).roundToInt().coerceIn(13, 255) shl 24) or (current and 0xFFFFFF))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val fav = (current or -0x1000000) in lib.favourites
                    OutlinedButton(onClick = { vm.toggleFavourite(current or -0x1000000) }, modifier = Modifier.weight(1f)) {
                        Icon(if (fav) Icons.Default.Star else Icons.Default.StarBorder, null)
                        Text(if (fav) "  Favourited" else "  Favourite")
                    }
                    OutlinedButton(onClick = { vm.addCustom(current or -0x1000000) }, modifier = Modifier.weight(1f)) {
                        Text("+ Custom")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { setColor(randomColor(rnd)); commit() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Casino, null)
                        Text("  Random colour")
                    }
                    OutlinedButton(
                        onClick = {
                            val p = randomPalette(rnd)
                            vm.update { it.copy(colors = padColors(p), colorCount = p.size, stops = evenStops(p.size)) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Random palette") }
                }
            }

            // ---------------- gradient controls ----------------
            SectionCard("Gradient controls") {
                if (n > 1) {
                    for (i in 0 until n) {
                        val lo = if (i == 0) 0f else cfg.stops[i - 1] + 0.02f
                        val hi = if (i == n - 1) 1f else cfg.stops[i + 1] - 0.02f
                        SliderRow(
                            "Colour ${i + 1} position", cfg.stops[i].coerceIn(lo, maxOf(lo, hi)), 0f..1f,
                            "${(cfg.stops[i] * 100).roundToInt()}%"
                        ) { v ->
                            vm.update {
                                val s = it.stops.toMutableList()
                                s[i] = v.coerceIn(lo, maxOf(lo, hi))
                                it.copy(stops = s)
                            }
                        }
                    }
                }
                SliderRow("Gradient angle (direction)", cfg.gradientAngle, 0f..360f, "${cfg.gradientAngle.roundToInt()}°") { v ->
                    vm.update { it.copy(gradientAngle = v) }
                }
                SliderRow("Gradient speed", cfg.gradientSpeed, 0.1f..3f, "${(cfg.gradientSpeed * 10).roundToInt() / 10f}x") { v ->
                    vm.update { it.copy(gradientSpeed = v) }
                }
            }

            // ---------------- palettes ----------------
            SectionCard("Preset palettes") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PRESET_PALETTES) { p ->
                        Column(
                            Modifier.combinedClickable(onClick = {
                                vm.update {
                                    it.copy(colors = padColors(p.colors), colorCount = p.colors.size, stops = evenStops(p.colors.size))
                                }
                                vm.addHistory(p.colors[0])
                            }),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier
                                    .width(84.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(brushOf(p.colors))
                            )
                            Text(p.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            SectionCard("Favourite colours") {
                if (lib.favourites.isEmpty()) EmptyHint("No favourites yet")
                else {
                    SwatchRow(lib.favourites, onTap = { setColor(it) }, onLong = { vm.removeFavourite(it) })
                }
            }

            SectionCard("Custom colours") {
                if (lib.custom.isEmpty()) EmptyHint("No custom colours yet")
                else {
                    SwatchRow(lib.custom, onTap = { setColor(it) }, onLong = { vm.removeCustom(it) })
                }
            }

            SectionCard("Recent colours") {
                if (lib.history.isEmpty()) EmptyHint("No recent colours")
                else {
                    SwatchRow(lib.history, onTap = { setColor(it) }, onLong = null)
                    TextButton(onClick = vm::clearHistory) { Text("Clear history") }
                }
            }

            SectionCard("Saved combinations") {
                Button(onClick = { showSave = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Save current colours as a combination")
                }
                if (lib.combos.isEmpty()) EmptyHint("No saved combinations yet.")
                else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(lib.combos.size) { idx ->
                            val combo = lib.combos[idx]
                            Column(
                                Modifier.combinedClickable(
                                    onClick = { vm.applyCombo(combo) },
                                    onLongClick = { vm.deleteCombo(idx) }
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier
                                        .width(84.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(brushOf(combo.colors))
                                )
                                Text(combo.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            SectionCard("Individual edge colours") {
                SwitchRow(
                    "Different colour per edge", cfg.edgeColorsEnabled,
                    { on -> vm.update { it.copy(edgeColorsEnabled = on) } }
                )
            }
        }
    }

    if (showSave) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSave = false },
            title = { Text("Save combination") },
            text = {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(24) },
                    label = { Text("Name") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.saveCombo(name); showSave = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSave = false }) { Text("Cancel") } }
        )
    }
}

private fun stopBrush(cfg: LightConfig, n: Int): Brush {
    if (n <= 1) {
        val c = Color(cfg.colors.getOrElse(0) { -1 })
        return Brush.horizontalGradient(listOf(c, c))
    }
    val pairs = Array(n) { i -> cfg.stops.getOrElse(i) { 1f }.coerceIn(0f, 1f) to Color(cfg.colors.getOrElse(i) { -1 }) }
    return Brush.horizontalGradient(*pairs)
}

/** Rich light-strip preview of the gradient with a marker on every colour stop (tap one to edit it). */
@Composable
private fun LightStrip(cfg: LightConfig, n: Int, selected: Int, onSelect: (Int) -> Unit) {
    val brush = stopBrush(cfg, n)
    val positions = if (n <= 1) listOf(0.5f) else List(n) { cfg.stops.getOrElse(it) { 1f }.coerceIn(0f, 1f) }
    val ring = MaterialTheme.colorScheme.primary
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp)) {
        val w = maxWidth
        // soft halo layers, then the bright core – layered fills, no blur, so it is cheap everywhere
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(brush).alpha(0.08f))
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).background(brush).alpha(0.16f))
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(18.dp).clip(CircleShape).background(brush))
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = (-4).dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f))
        )
        positions.forEachIndexed { i, p ->
            val sel = selected == i
            val d = if (sel) 26.dp else 20.dp
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (w - 26.dp) * p + (26.dp - d) / 2)
                    .size(d)
                    .clip(CircleShape)
                    .background(if (sel) ring else Color.White)
                    .padding(if (sel) 3.dp else 2.dp)
                    .clip(CircleShape)
                    .background(Color(cfg.colors.getOrElse(i) { -1 } or -0x1000000))
                    .clickable { onSelect(i) }
            )
        }
    }
}

@Composable
private fun SwatchRow(colors: List<Int>, onTap: (Int) -> Unit, onLong: ((Int) -> Unit)?) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(colors) { c ->
            ColorSwatch(c, size = 40.dp, onClick = { onTap(c) }, onLongClick = onLong?.let { f -> { f(c) } })
        }
    }
}
