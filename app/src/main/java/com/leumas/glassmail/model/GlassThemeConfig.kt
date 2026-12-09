package com.leumas.glassmail.model

enum class GlassStyleMode(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    FROSTED("Frosted Glass"),
    SOLID("Solid Dark")
}

/** Look of the bottom navigation bar's selection. */
enum class BottomBarStyle(val label: String, val description: String) {
    LIQUID_LENS("Liquid lens", "A glass bubble that magnifies the tab under it"),
    CLASSIC("Classic pill", "Flat glass highlight, icons magnify as you scrub")
}

/** How the bottom navigation pill labels its destinations. */
enum class BottomBarLabelMode(val label: String, val description: String) {
    HYBRID("Hybrid", "Icons, with the label fading in under the magnifier"),
    ICON_ONLY("Icons only", "Clean icons, no labels"),
    TEXT_ONLY("Text only", "Labels without icons"),
    BOTH("Icons + text", "Always show the icon and its label")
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
    val accentColorHex: Long = 0xFF4FD1FFL,
    val bottomBarLabelMode: BottomBarLabelMode = BottomBarLabelMode.BOTH,
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.LIQUID_LENS
)
