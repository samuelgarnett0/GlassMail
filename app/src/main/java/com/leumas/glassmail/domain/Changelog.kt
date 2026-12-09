package com.leumas.glassmail.domain

data class Release(val version: String, val date: String, val title: String, val changes: List<String>)

/**
 * Everything that's changed, newest first. Shown in Settings → What's new, and once as a popup after an update.
 * Add a new [Release] at the top with every update.
 */
object Changelog {
    val releases: List<Release> = listOf(
        Release(
            "0.6.1", "9 Dec 2026", "Cleaner logos",
            listOf(
                "Any logo on a tile (white like Amazon's, or coloured) now fills its circle with the tile's colour. This includes tiles with rounded corners.",
                "The faded logo behind each card no longer shows a white box: the tile is cut away and only the logo stays.",
                "New \"Big logo\" style: a large faded logo cut off by the card's edge (Settings → Cards & Gestures).",
                "Your profile picture is now solid, so the account name pill under it looks clean."
            )
        ),
        Release(
            "0.6.0", "9 Dec 2026", "Wide screens, smart actions & account names",
            listOf(
                "Two or three columns of cards on an open foldable or a tablet (Settings → Cards & Gestures → Columns).",
                "New card options: Compact / Comfortable / Spacious, hide the round logo, the background logo or the key info.",
                "Smart actions on key info: track a parcel on the carrier's site, copy amounts and codes, call phone numbers, add appointments and due dates to your calendar.",
                "Pull right to bin, so the crumpled card drops straight into the Bin. Pull left to archive. You can swap sides in Settings.",
                "Swipe your picture left or right to jump between email accounts.",
                "Give each account a name (e.g. \"Gmail\", \"Main\"). It shows in a pill under your picture.",
                "Square logos (like Hotel Chocolat's) now fill their circle with their own background colour.",
                "Mark as spam (and Not spam) from an open email or the quick summary.",
                "This changelog, plus a \"What's new\" popup after each update."
            )
        ),
        Release(
            "0.5.1", "9 Dec 2026", "Quick glance is back",
            listOf(
                "Quick glance carousel of important mail at the top of the Inbox.",
                "Collapsible date sections: daily, then weekly, monthly and yearly. All adjustable.",
                "Flicking through a stack works even when the flick starts gently.",
                "The Liquid lens refracts like real glass on Android 13+, and wobbles like liquid as it moves."
            )
        ),
        Release(
            "0.5.0", "9 Dec 2026", "Day & night",
            listOf(
                "Day & night cycle with seven colour themes, each with a day and night look.",
                "Bottom bar icon sets: Outlined, Filled, Rounded, Sharp, Playful.",
                "Cleaner header: just your picture, centred or left, hiding as you scroll.",
                "Choose where search and compose go.",
                "Optional sideways browsing through stacks, and an adjustable flick sensitivity.",
                "Cards glow in the colour of the sender's logo; spam glows red with a warning.",
                "Key info says what an amount is: refund, pay per hour, amount due, total, discount."
            )
        ),
        Release(
            "0.4.1", "9 Dec 2026", "Liquid lens",
            listOf("New default bottom bar: a glass bubble that magnifies the selected tab. The old pill is still in Settings.")
        ),
        Release(
            "0.4.0", "9 Dec 2026", "Stay signed in",
            listOf(
                "You stay signed in when you leave the app.",
                "Welcome page, full-screen sign-in and settings, profile photo.",
                "Sender logos from several sources, cached on your phone.",
                "Emails render properly: no more big gaps or giant icons.",
                "Flick up and down through a sender's stack.",
                "Hold or pull up Inbox for categories; bottom bar label options.",
                "The crumple-into-the-Bin animation is back."
            )
        )
    )

    val latest: Release get() = releases.first()
}
