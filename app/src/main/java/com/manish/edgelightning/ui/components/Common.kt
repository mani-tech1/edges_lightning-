@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.manish.edgelightning.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import com.manish.edgelightning.ui.theme.LocalLightAccent
import kotlin.math.roundToInt

/** Digits keep a fixed width so values never jitter while a slider is dragged. */
val TabularNums = TextStyle(fontFeatureSettings = "tnum")

@Composable
private fun <T> uiSpec(): AnimationSpec<T> =
    if (LocalInteraction.current.uiAnimations) tween(160) else snap()

// ───────────────────────── building blocks ─────────────────────────

/** Rounded surface with a press state (tiny scale + lighter fill). GPU-only: transform + colour. */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    color: Color = LocalEdgeColors.current.raised,
    border: BorderStroke? = BorderStroke(1.dp, LocalEdgeColors.current.hairline),
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tap = rememberTap()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.97f else 1f, uiSpec(), label = "press")
    val fill by animateColorAsState(
        if (pressed && enabled) lerp(color, Color.White, 0.07f) else color, uiSpec(), label = "pressFill"
    )
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .combinedClickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = { tap(); onClick() }
            ),
        content = content
    )
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalEdgeColors.current.hairline))
}

/** Small uppercase label that introduces a group inside a card. */
@Composable
fun SubHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun LiveBadge() {
    val accent = LocalLightAccent.current
    Row(
        Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        Text("LIVE", style = MaterialTheme.typography.labelSmall, color = accent)
    }
}

@Composable
fun ValuePill(text: String, enabled: Boolean = true) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.merge(TabularNums).copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(LocalEdgeColors.current.raised)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// ───────────────────────── cards & rows ─────────────────────────

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val e = LocalEdgeColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = e.card,
        border = BorderStroke(1.dp, e.hairline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 4.dp, height = 16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (live) LiveBadge()
            }
            content()
        }
    }
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    steps: Int = 0,
    onFinished: (() -> Unit)? = null,
    onChange: (Float) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val e = LocalEdgeColors.current
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.weight(1f)
            )
            ValuePill(valueText, enabled)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            onValueChangeFinished = onFinished,
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = e.track,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledThumbColor = cs.onSurface.copy(alpha = 0.25f),
                disabledActiveTrackColor = cs.onSurface.copy(alpha = 0.18f),
                disabledInactiveTrackColor = e.track,
                disabledActiveTickColor = Color.Transparent,
                disabledInactiveTickColor = Color.Transparent
            )
        )
    }
}

/**
 * Slider whose track *is* the colour ramp it controls (hue, brightness, opacity…).
 * Updates on every pointer move, so the value, thumb and lighting follow the finger instantly.
 */
@Composable
fun GradientSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    brush: Brush,
    thumbColor: Color,
    modifier: Modifier = Modifier,
    onFinished: (() -> Unit)? = null,
    onChange: (Float) -> Unit
) {
    val e = LocalEdgeColors.current
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinished)
    var widthPx by remember { mutableFloatStateOf(1f) }
    val thumbPx = with(LocalDensity.current) { 28.dp.toPx() }
    val span = range.endInclusive - range.start
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)

    fun at(x: Float) {
        val travel = (widthPx - thumbPx).coerceAtLeast(1f)
        val f = ((x - thumbPx / 2f) / travel).coerceIn(0f, 1f)
        change(range.start + f * span)
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            ValuePill(valueText)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(range.start, range.endInclusive) {
                    detectTapGestures(onTap = { at(it.x); finish?.invoke() })
                }
                .pointerInput(range.start, range.endInclusive) {
                    detectHorizontalDragGestures(
                        onDragStart = { at(it.x) },
                        onDragEnd = { finish?.invoke() },
                        onDragCancel = { finish?.invoke() },
                        onHorizontalDrag = { c, _ -> at(c.position.x) }
                    )
                }
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(e.track)
                    .background(brush)
                    .border(1.dp, e.hairline, CircleShape)
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(((widthPx - thumbPx) * frac).roundToInt(), 0) }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tap = rememberTap()
    val cs = MaterialTheme.colorScheme
    val e = LocalEdgeColors.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { tap(); onChange(it) },
            enabled = enabled,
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

/** A settings row that opens something: title on the left, optional value + chevron on the right. */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    destructive: Boolean = false
) {
    val tap = rememberTap()
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button) { tap(); onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (destructive) cs.error else cs.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.merge(TabularNums),
                color = cs.onSurfaceVariant
            )
        }
        if (!destructive) {
            Icon(Icons.Default.ChevronRight, null, tint = cs.onSurfaceVariant)
        }
    }
}

/** Big, easy-to-hit tile with an icon and a short label (used on Home). */
@Composable
fun ActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    wide: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val tint = if (enabled) cs.primary else cs.onSurface.copy(alpha = 0.35f)
    val textColor = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.35f)
    Pressable(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = LocalEdgeColors.current.card,
        enabled = enabled
    ) {
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconBadge(icon, tint)
                Text(label, style = MaterialTheme.typography.titleSmall, color = textColor, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ChevronRight, null, tint = cs.onSurfaceVariant)
            }
        } else {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconBadge(icon, tint)
                Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, color = textColor)
            }
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint) }
}

/** Large rounded button for primary actions (Pause / Resume, Surprise me …). */
@Composable
fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val e = LocalEdgeColors.current
    val fg = if (filled) cs.onPrimary else cs.onSurface
    Pressable(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (filled) cs.primary else e.raised,
        border = if (filled) null else BorderStroke(1.dp, e.hairline)
    ) {
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = fg)
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}

// ───────────────────────── choices ─────────────────────────

/** One option as a pill. The selected one gets a tinted fill and a soft glowing outline. */
@Composable
fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val e = LocalEdgeColors.current
    val cs = MaterialTheme.colorScheme
    val glow by animateFloatAsState(if (selected) 1f else 0f, uiSpec(), label = "pillGlow")
    val shape = RoundedCornerShape(12.dp)
    Pressable(
        onClick = onClick,
        modifier = modifier.drawBehind {
            if (glow > 0.01f) {
                val r = 12.dp.toPx()
                val g1 = 3.dp.toPx()
                val g2 = 6.dp.toPx()
                drawRoundRect(
                    accent.copy(alpha = 0.05f * glow), Offset(-g2, -g2),
                    Size(size.width + 2 * g2, size.height + 2 * g2), CornerRadius(r + g2)
                )
                drawRoundRect(
                    accent.copy(alpha = 0.10f * glow), Offset(-g1, -g1),
                    Size(size.width + 2 * g1, size.height + 2 * g1), CornerRadius(r + g1)
                )
            }
        },
        shape = shape,
        color = if (selected) lerp(e.raised, accent, 0.16f) else e.raised,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent.copy(alpha = 0.8f) else e.hairline)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun <T> ChipFlow(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit
) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            ChoicePill(label(item), item == selected, { onSelect(item) })
        }
    }
}

/** A few mutually exclusive options sharing one rounded track (2–5 short options). */
@Composable
fun <T> SegmentedChoice(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (T) -> Unit
) {
    val e = LocalEdgeColors.current
    val cs = MaterialTheme.colorScheme
    val tap = rememberTap()
    val track = RoundedCornerShape(14.dp)
    val seg = RoundedCornerShape(11.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(track)
            .background(e.raised)
            .border(1.dp, e.hairline, track)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEach { item ->
            val sel = item == selected
            val bg by animateColorAsState(
                if (sel) cs.primary.copy(alpha = 0.16f) else Color.Transparent, uiSpec(), label = "seg"
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(seg)
                    .background(bg)
                    .then(if (sel) Modifier.border(1.dp, cs.primary.copy(alpha = 0.6f), seg) else Modifier)
                    .clickable(enabled = enabled, role = Role.RadioButton) { tap(); onSelect(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(item),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) cs.onSurface else cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun ColorSwatch(
    color: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val ring = MaterialTheme.colorScheme.primary
    val hair = LocalEdgeColors.current.hairline
    Box(
        modifier
            .size(size)
            .then(if (selected) Modifier.border(2.5.dp, ring, CircleShape).padding(4.dp) else Modifier.padding(1.dp))
            .clip(CircleShape)
            .background(Color(color))
            .border(1.dp, hair.copy(alpha = 0.25f), CircleShape)
            .then(
                if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                else Modifier
            )
    )
}

fun brushOf(colors: List<Int>): Brush {
    val l = if (colors.size == 1) listOf(colors[0], colors[0]) else colors
    return Brush.horizontalGradient(l.map { Color(it) })
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * A settings group that is just a heading until it is tapped. Tapping the heading again closes it.
 * The caller owns [expanded], so it can keep only one group open and reset when the tab is left.
 */
@Composable
fun CollapsibleGroup(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentSpacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val e = LocalEdgeColors.current
    val tap = rememberTap()
    val turn by animateFloatAsState(if (expanded) 180f else 0f, uiSpec(), label = "chevron")
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = e.card,
        border = BorderStroke(1.dp, if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else e.hairline)
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(role = Role.Button) { tap(); onToggle() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = turn }
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    RowDivider()
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(contentSpacing),
                        content = content
                    )
                }
            }
        }
    }
}
