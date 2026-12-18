package com.manish.edgelightning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import android.widget.Toast
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.ui.platform.LocalContext
import com.manish.edgelightning.overlay.OverlayService
import com.manish.edgelightning.permissions.Permissions
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.manish.edgelightning.ui.components.LocalPreviewToggle
import com.manish.edgelightning.ui.components.PreviewToggle
import com.manish.edgelightning.ui.theme.LocalEdgeColors
import com.manish.edgelightning.ui.theme.LocalLightAccent
import com.manish.edgelightning.ui.theme.lightAccentOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manish.edgelightning.ui.components.InteractionPrefs
import com.manish.edgelightning.ui.components.LocalAppSettings
import com.manish.edgelightning.ui.components.LocalInteraction
import com.manish.edgelightning.ui.components.rememberTap
import com.manish.edgelightning.ui.screens.ColoursScreen
import com.manish.edgelightning.ui.screens.CustomizeScreen
import com.manish.edgelightning.ui.screens.EffectsScreen
import com.manish.edgelightning.ui.screens.HomeScreen
import com.manish.edgelightning.ui.screens.PermissionsScreen
import com.manish.edgelightning.ui.screens.PresetsScreen
import com.manish.edgelightning.ui.screens.SettingsScreen

private class NavItem(val label: String, val icon: ImageVector, val outlined: ImageVector)

private val NAV = listOf(
    NavItem("Home", Icons.Default.Home, Icons.Outlined.Home),
    NavItem("Effects", Icons.Default.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem("Colours", Icons.Default.Palette, Icons.Outlined.Palette),
    NavItem("Customize", Icons.Default.Tune, Icons.Outlined.Tune),
    NavItem("Settings", Icons.Default.Settings, Icons.Outlined.Settings)
)

@Composable
private fun AppBody(vm: MainViewModel) {
    val tap = rememberTap()
    val animate = LocalInteraction.current.uiAnimations
    val state by vm.loadState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // null = the five main tabs; otherwise "presets" or "permissions"
    var route by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var previewOpen by rememberSaveable { mutableStateOf(true) }
    val previewToggle = remember(previewOpen) { PreviewToggle(previewOpen) { previewOpen = !previewOpen } }

    BackHandler(enabled = route != null) { route = null }

    val notice = (state as? LoadState.Ready)?.notice
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            vm.dismissNotice()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (route == null) {
                val ctx = LocalContext.current
                SmallFloatingActionButton(
                    onClick = {
                        tap()
                        if (!Permissions.canDrawOverlays(ctx)) {
                            Toast.makeText(
                                ctx, "Allow 'Display over other apps' first (Settings > Permissions).",
                                Toast.LENGTH_LONG
                            ).show()
                            Permissions.open(ctx, Permissions.overlaySettingsIntent(ctx))
                        } else {
                            // same lighting a real notification plays
                            OverlayService.notify(ctx, vm.settings.value.notif.default)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.PlayArrow, "Run lighting") }
            }
        },
        bottomBar = {
            if (route == null) {
                val cs = MaterialTheme.colorScheme
                val hair = LocalEdgeColors.current.hairline
                NavigationBar(
                    containerColor = cs.background,
                    tonalElevation = 0.dp,
                    modifier = Modifier.drawBehind {
                        drawLine(hair, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                    }
                ) {
                    NAV.forEachIndexed { i, item ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tap(); tab = i },
                            icon = { Icon(if (tab == i) item.icon else item.outlined, item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = cs.primary,
                                selectedTextColor = cs.onSurface,
                                indicatorColor = cs.primary.copy(alpha = 0.16f),
                                unselectedIconColor = cs.onSurfaceVariant,
                                unselectedTextColor = cs.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        CompositionLocalProvider(LocalPreviewToggle provides previewToggle) {
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (state is LoadState.Loading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                val r = route
                if (r != null) {
                    when (r) {
                        "presets" -> PresetsScreen(vm, onBack = { route = null })
                        else -> PermissionsScreen(onBack = { route = null })
                    }
                } else {
                    val tabContent: @Composable (Int) -> Unit = { t ->
                        when (t) {
                            0 -> HomeScreen(vm, onNavigate = { tab = it })
                            1 -> EffectsScreen(vm)
                            2 -> ColoursScreen(vm)
                            3 -> CustomizeScreen(vm)
                            else -> SettingsScreen(vm, onOpen = { route = it })
                        }
                    }
                    if (animate) {
                        Crossfade(targetState = tab, label = "tabs") { t -> tabContent(t) }
                    } else {
                        tabContent(tab)
                    }
                }
            }
        }
        }
    }
}

@Composable
fun AppRoot(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val prefs = remember(settings.haptics, settings.sounds, settings.confirmDialogs, settings.uiAnimations) {
        InteractionPrefs(settings.haptics, settings.sounds, settings.confirmDialogs, settings.uiAnimations)
    }
    // first lighting colour -> subtle "active" highlights across the UI (only recomposes when it changes)
    val firstColourFlow = remember(vm) { vm.config.map { it.colors.getOrElse(0) { -1 } }.distinctUntilChanged() }
    val firstColour by firstColourFlow.collectAsStateWithLifecycle(initialValue = vm.config.value.colors.getOrElse(0) { -1 })
    val lightAccent = lightAccentOf(firstColour, LocalEdgeColors.current.dark)
    CompositionLocalProvider(
        LocalAppSettings provides settings,
        LocalInteraction provides prefs,
        LocalLightAccent provides lightAccent
    ) {
        AppBody(vm)
    }
}
