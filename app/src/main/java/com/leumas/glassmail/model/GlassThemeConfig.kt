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

/**
 * Colour theme for backgrounds and glass. Each one has a day and a night look; [AppearanceMode] picks
 * between them (or blends them through dawn and dusk). The accent colour is chosen separately.
 * (Enum names are stored in settings, so old names are kept.)
 */
enum class AppBackgroundPreset(val label: String) {
    OBSIDIAN_FLOW("Glacier"),
    DEEP_OCEAN("Lagoon"),
    AURORA("Aurora"),
    AMBER_DUSK("Sunset"),
    SAKURA("Sakura"),
    FOREST("Forest"),
    PURE_VOID("Mono")
}

/** Light/dark behaviour. */
enum class AppearanceMode(val label: String, val description: String) {
    AUTO_SUN("Day & night cycle", "Bright by day, dims through the evening, dark at night"),
    DAY("Always day", "Light glass on soft colour"),
    NIGHT("Always night", "Dark glass"),
    SYSTEM("Follow system", "Matches your phone's dark mode")
}

/** Icon family used in the bottom bar. */
enum class NavIconSet(val label: String) {
    OUTLINED("Outlined"),
    FILLED("Filled"),
    ROUNDED("Rounded"),
    SHARP("Sharp"),
    PLAYFUL("Playful")
}

/** Where search and compose live. */
enum class SearchPlacement(val label: String, val description: String) {
    BAR_BUTTON("Search beside the bar", "Magnifier next to the bottom bar; compose floats just above it"),
    FLOATING("Compose beside the bar", "Compose next to the bottom bar; magnifier floats above it"),
    TOP_FIELD("Search field at the top", "Always-ready search under your avatar; compose floats above the bar"),
    BOTTOM_FIELD("Search field at the bottom", "Search field sits above the bottom bar with compose beside it")
}

/** How many columns of cards on wide screens (unfolded foldables, tablets). */
enum class GridColumns(val label: String, val description: String) {
    AUTO("Automatic", "1 on phones, 2 on an open fold or small tablet, 3 on big tablets"),
    ONE("Always one", "A single column everywhere"),
    TWO("Two on wide screens", "Two side by side when there's room"),
    THREE("Three on wide screens", "Up to three side by side when there's room")
}

/** How much each card shows. */
enum class WatermarkStyle(val label: String, val description: String) {
    CIRCLE("Ambient circle", "A faded logo in a soft circle"),
    BIG("Big logo", "A large faded logo, cut off by the card's edge")
}

enum class CardDensity(val label: String, val description: String, val previewLines: Int) {
    COMPACT("Compact", "Sender and subject only", 0),
    COMFORTABLE("Comfortable", "Plus a two-line preview", 2),
    SPACIOUS("Spacious", "Plus a four-line preview", 4)
}

/** Where the account avatar sits in the header. */
enum class HeaderAvatarPosition(val label: String) {
    CENTER("Centre"),
    LEFT("Left")
}

/** What a sideways swipe on a card does. */
enum class SwipeLayout(val label: String, val description: String) {
    TWO_STAGE(
        "Actions only",
        "Short pull: star / read. Long pull: archive / bin."
    ),
    THREE_STAGE(
        "Browse + actions",
        "Tiny pull: next / previous email in the stack. Medium: star / read. Long: bin / archive."
    ),
    BROWSE_AND_FULL(
        "Browse + bin / archive",
        "Short pull: next / previous email in the stack. Long pull: bin / archive. Star with the ☆ button."
    )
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
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.LIQUID_LENS,
    val appearanceMode: AppearanceMode = AppearanceMode.AUTO_SUN,
    val navIconSet: NavIconSet = NavIconSet.OUTLINED,
    val searchPlacement: SearchPlacement = SearchPlacement.BAR_BUTTON,
    val headerAvatarPosition: HeaderAvatarPosition = HeaderAvatarPosition.CENTER,
    val swipeLayout: SwipeLayout = SwipeLayout.TWO_STAGE,
    /** Flick up/down on a stack to flip through it. */
    val verticalStackFlick: Boolean = true,
    /** 0 = needs a sharp flick, 1 = the lightest flick counts. */
    val flickSensitivity: Float = 0.6f,
    /** Carousel of important emails at the top of the Inbox. */
    val quickGlanceEnabled: Boolean = true,
    val quickGlanceCount: Int = 6,
    /** Collapsible date sections: daily, then weekly, then monthly, then yearly. */
    val dateGroupingEnabled: Boolean = true,
    /** Days shown one section per day (Today, Yesterday, Mon 7 Dec, ...). */
    val dailySectionDays: Int = 7,
    /** After the daily part, one section per week up to this many weeks back. */
    val weeklySectionWeeks: Int = 4,
    /** After the weekly part, one section per month up to this many months back; older mail is grouped by year. */
    val monthlySectionMonths: Int = 12,
    /** Weekly, monthly and yearly sections start collapsed. */
    val collapseOlderSections: Boolean = true,
    val gridColumns: GridColumns = GridColumns.AUTO,
    val cardDensity: CardDensity = CardDensity.COMFORTABLE,
    /** The round logo next to the sender name. */
    val showSenderLogo: Boolean = true,
    /** The large faded logo in the background of the card. */
    val showLogoWatermark: Boolean = true,
    val watermarkStyle: WatermarkStyle = WatermarkStyle.CIRCLE,
    val autoCheckUpdates: Boolean = true,
    /** Key info pills (amounts, tracking, codes...). */
    val showKeyInfo: Boolean = true,
    /** Swipe right to bin (towards the Bin in the bar); left archives. */
    val binOnRight: Boolean = true,
    /** Newest changelog version the user has seen, to show "What's new" once after an update. */
    val lastSeenChangelog: String = ""
)
