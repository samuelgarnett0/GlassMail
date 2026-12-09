# GlassMail v2

Clean, optical-refraction glass email client for Android (phones, tablets, and foldables).

## Included Features
- **Adaptive Foldable & Tablet Grid**: two cards side by side on an open foldable or small tablet (600dp+), three on big tablets (840dp+). Choose Automatic, one, two or three columns in Settings → Cards & Gestures.
- **Clean Optical Glass UI**: Monochrome/ice-blue specular refraction without rainbow gradients.
- **Auto-Hiding Muted Filters**: Starred, Read, and Unread filters collapse automatically on scroll by default and toggle via a single filter icon; customizable in Settings (Icons, Text, or Both + scroll auto-hide toggle).
- **Bottom Navigation & Pull-Up Categories**: 4-item floating glass bar (**Inbox**, **Drafts/Sent**, **Spam**, **Bin**) with glowing highlight pill and upward swipe gesture to open Categories.
- **Dilated Day Stacks & Genie Crumple-to-Bin**: Multiple emails on the same day appear as a physical card deck; slight swipe cycles the stack, and once at the bottom card, slight pull triggers secondary action while a hard pull crumples the card into the opening bottom-bar Bin.
- **Stay signed in**: accounts and all settings are saved; passwords are encrypted with the Android Keystore.
- **Landing page & full-screen sign-in**: the sign-in checks your login before saving it (Gmail uses an App Password).
- **Flick through stacks**: flick up on a day stack for the sender's next email, flick down to go back. This only works while the list is standing still. Sensitivity is adjustable, and flicking can be turned off.
- **Sideways browsing**: optionally swipe sideways through a stack, either as a third pull strength (tiny = next email, medium = star/read, long = bin/archive) or replacing star/read (Settings → Cards & Gestures).
- **Day & night cycle**: light glass by day, dark at night, blending at dawn and dusk; or always day, always night, or follow the system. Seven colour themes (Glacier, Lagoon, Aurora, Sunset, Sakura, Forest, Mono), each with a day and night look, plus a separate accent colour.
- **Inbox layout**: the header is just your picture (centre or left) and slides away while scrolling down. Search and compose can go beside the bar, float above it, or use a search field at the top or bottom.
- **Card glow from the logo**: each card glows in the colour sampled from its sender's logo. Spam always glows red, with a warning.
- **Smarter key info**: pills say what an amount is, such as "Refund £12.50", "Pay £14.50/hr", "Due £120.00" or "£10 off". They also pick up interviews and appointments ("Interview Thu 10am") and due or renewal dates.
- **Card settings**: Compact, Comfortable or Spacious cards; hide the round logo, the background logo or the key info pills.
- **Smart actions**: tap a key info pill to track the parcel on the carrier's site, copy an amount or code, call a phone number, or add an appointment or due date to your calendar.
- **Bin on the right**: pull right to bin (the crumpled card drops into the Bin), left to archive. Swap sides in Settings.
- **Account names & switching**: name each account (e.g. "Gmail", "Main"); the name sits in a pill under your picture. Swipe the picture left or right to switch account.
- **Tiled logos** (white or coloured, square or rounded) fill their circle with the tile colour, and the faded card watermark has the tile cut away. The watermark can be an ambient circle or a big logo cut off by the card edge.
- **Mark as spam / Not spam** from an open email or the quick summary.
- **What's new**: a changelog in Settings, and a popup once after each update. Add entries at the top of `app/src/main/resources/changelog.json`.
- **In-app updates**: GlassMail checks this repository's GitHub releases. When a newer build exists, a pill at the top of the Inbox opens its changelog, with Update now to download and install it. CI publishes a release (tag `build-<versionCode>`) whenever `versionCode` goes up, signed with the key in the `GLASSMAIL_KEYSTORE_B64` repository secret.
- **Quick glance**: a carousel of the emails that most need you (unread, starred, deliveries, codes, bills) at the top of the Inbox. Can be turned off, and the count adjusted.
- **Collapsible date sections**: daily for the first week, then weekly, then monthly, then by year. Every step is adjustable, and older sections can start collapsed (Settings → Inbox Layout).
- **Refracting lens**: on Android 13+ the Liquid lens bends and splits the colour of what's under its rim, and it stretches, squashes and wobbles as it moves.
- **Bottom bar icon sets**: Outlined, Filled, Rounded, Sharp or Playful.
- **Liquid lens bottom bar**: a glass bubble magnifies the selected tab (default), or switch to the Classic pill. Label modes: Icons + text, Hybrid, Icons only, Text only (Settings → Bottom Bar). Hold Inbox, or pull up from it, for categories.
- **Real email rendering**: HTML emails render as designed in a sandboxed reader (no JavaScript, links open in your browser).
- **Sender logos**: looked up from Google's favicon service, the brand's own site icons, then DuckDuckGo, and cached on the device.
