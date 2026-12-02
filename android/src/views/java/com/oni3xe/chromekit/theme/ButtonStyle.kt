package com.oni3xe.chromekit.theme

/**
 * How kit buttons (and the tab chrome) draw. Stable wire id in [id]; [fromId] accepts only that
 * exact string. Unknown, blank or null is [Classic], so a missing launcher column and an old
 * stored value both fall back to today's controls. That is the *wire* fallback; the style an app
 * gets when nothing is stored and no launcher style applies is [WINDOW_FALLBACK] (Segmented).
 *
 * Framework-free (this folder is shared with Views apps). The launcher publishes [id] on
 * `ThemeSyncWire.row`; Compose reads the enum from the theme.
 */
enum class ButtonStyle(val id: String) {
    /** Today's bracket button and chamfered tab. Not the default since 1.5.0 (that is [WINDOW_FALLBACK], Segmented); still the fail-closed wire fallback. */
    Classic("classic"),

    /** `> LABEL` in JetBrains Mono over a 1dp underline. */
    Terminal("terminal"),

    /** One chamfered strip; a lone button is a single segment of that strip. */
    Segmented("segmented");

    companion object {
        fun fromId(id: String?): ButtonStyle = entries.firstOrNull { it.id == id } ?: Classic

        /**
         * Layout standard v2: the style of in-window buttons when no launcher style applies (the
         * launcher is absent, not trusted, or not followed) and the user never chose one locally.
         * [fromId] still maps an unknown or missing wire id to [Classic] (fail closed).
         */
        val WINDOW_FALLBACK: ButtonStyle = Segmented

        /**
         * The style a launcher row publishes, for in-window buttons: the exact wire [id], and
         * [WINDOW_FALLBACK] (Segmented) when the launcher published none or an unknown one.
         */
        fun fromLauncher(id: String?): ButtonStyle = entries.firstOrNull { it.id == id } ?: WINDOW_FALLBACK
    }
}

/**
 * Chrome size of kit buttons and tabs. [Regular] is today's size. [Compact] is a shorter chrome.
 * The 48dp touch target stays the floor. Unknown, blank or null is [Regular].
 */
enum class ButtonSize(val id: String) {
    Regular("regular"),
    Compact("compact");

    companion object {
        fun fromId(id: String?): ButtonSize = entries.firstOrNull { it.id == id } ?: Regular
    }
}
