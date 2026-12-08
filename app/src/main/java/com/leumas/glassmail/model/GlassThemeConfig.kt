package com.leumas.glassmail.model

enum class GlassStyleMode(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    FROSTED("Frosted Glass"),
    SOLID("Solid Dark")
}

enum class AppBackgroundPreset(val label: String) {
    OBSIDIAN_FLOW("Obsidian Flow"),
    DEEP_OCEAN("Deep Ocean"),
    AMBER_DUSK("Amber Dusk"),
    PURE_VOID("Pure Void")
}

data class GlassThemeConfig(
    val styleMode: GlassStyleMode = GlassStyleMode.LIQUID_GLASS,
    val backgroundPreset: AppBackgroundPreset = AppBackgroundPreset.OBSIDIAN_FLOW,
    val cardCornerRadiusDp: Int = 24,
    val pillCornerRadiusDp: Int = 28,
    val glassOpacity: Float = 0.84f,
    val refractionEnabled: Boolean = true,
    val softGlowEnabled: Boolean = true,
    val cardGlowIntensity: Float = 0.18f,
    val ambientBackdropGlow: Float = 0.25f,
    val slightSwipeThresholdFraction: Float = 0.22f,
    val fullSwipeThresholdFraction: Float = 0.55f,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val priorityOnlyNotifications: Boolean = false,
    val accentColorHex: Long = 0xFF4FD1FFL
)
