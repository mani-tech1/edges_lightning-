package com.manish.edgelightning.model

import kotlinx.serialization.Serializable

enum class Quality(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }

enum class PerfMode(val label: String) { BATTERY("Battery saver"), BALANCED("Balanced"), HIGH("High performance") }

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

/** How a notification looks when it lights the edges. */
@Serializable
data class NotifLook(
    val effect: EdgeEffect = EdgeEffect.RUNNING_LIGHT,
    val style: EdgeStyle = EdgeStyle.NEON,
    val colors: List<Int> = listOf(0xFFE0A85A.toInt(), 0xFFD9826B.toInt()),
    val durationSec: Int = 6
)

/** A per-app notification rule. */
@Serializable
data class AppRule(
    val pkg: String,
    val label: String,
    val enabled: Boolean = true,
    val look: NotifLook = NotifLook()
)

@Serializable
data class NotifSettings(
    val enabled: Boolean = true,
    val default: NotifLook = NotifLook(),
    val rules: List<AppRule> = emptyList(),
    val skipOngoing: Boolean = true,
    val onlyUseRules: Boolean = false,
    /** Light up over the lock screen (waking the screen) when a notification arrives while it is off or locked. */
    val wakeScreen: Boolean = true
)

/** Behaviour settings that are not part of the lighting look itself. */
@Serializable
data class AppSettings(
    val lightingEnabled: Boolean = false,
    val pauseWhenScreenOff: Boolean = true,
    val hideInApp: Boolean = true,
    val avoidStatusBar: Boolean = false,
    val avoidNavBar: Boolean = false,
    val startOnBoot: Boolean = false,
    val excludedApps: List<String> = emptyList(),
    val favouriteBuiltIns: List<String> = emptyList(),
    val notif: NotifSettings = NotifSettings(),

    // Preview
    val previewQuality: Quality = Quality.MEDIUM,
    val previewFpsLimit: Int = 30,

    // Lighting
    val autoStartLighting: Boolean = false,
    val defaultEffect: EdgeEffect = EdgeEffect.RAINBOW_FLOW,
    val defaultColor: Int? = null,

    // Performance
    val perfMode: PerfMode = PerfMode.BALANCED,
    val animationQuality: Quality = Quality.MEDIUM,
    val reduceGlow: Boolean = false,

    // Appearance
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accent: Int? = null,
    val uiAnimations: Boolean = true,

    // Interaction
    val haptics: Boolean = true,
    val sounds: Boolean = false,
    val confirmDialogs: Boolean = true
)
