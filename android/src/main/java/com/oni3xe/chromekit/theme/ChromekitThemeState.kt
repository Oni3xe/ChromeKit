package com.oni3xe.chromekit.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.Executors

/**
 * Runtime theme state for one app: the persisted local choice, whether it follows the launcher, and
 * the launcher's shared theme (read off the main thread, refreshed on start and on provider change).
 * Changing anything recomposes [ChromekitTheme] at once; no restart.
 */
@Stable
class ChromekitThemeState internal constructor(
    private val settings: ThemeSettings,
    private var client: LauncherThemeClient?,
    /** Launcher only: tells readers its provider changed (ContentResolver.notifyChange). */
    private val notifyShared: () -> Unit = {},
) {
    var localThemeId by mutableStateOf(settings.localThemeId); private set
    var followLauncher by mutableStateOf(settings.followLauncher); private set
    var shareToAllApps by mutableStateOf(settings.shareToAllApps); private set
    /** This app's own glass and Shadow toggles (the launcher's apply while following it). */
    var localGlass by mutableStateOf(settings.glass); private set
    var localShadow by mutableStateOf(settings.shadow); private set
    /** This app's own glass blur style (the launcher's applies while following it). */
    var localBlurStyle by mutableStateOf(settings.blurStyle); private set
    /** This app's own button style and size (the launcher's apply while following it). */
    var localButtonStyle by mutableStateOf(settings.buttonStyle); private set
    var localButtonSize by mutableStateOf(settings.buttonSize); private set

    /** The trusted launcher's shared look (theme, glass, Shadow, wallpaper, button style and size), or null. */
    var shared by mutableStateOf<SharedTheme?>(null); private set

    /** True in the launcher itself: it shares its theme instead of following one. */
    val isLauncher: Boolean get() = client == null

    val resolved: ResolvedTheme get() = resolveTheme(
        localThemeId, followLauncher && !isLauncher, shared, localGlass, localShadow, localBlurStyle,
        localButtonStyle, localButtonSize,
    )
    val active: ChromekitThemeInfo get() = resolved.theme
    val glass: Boolean get() = resolved.glass
    val shadow: Boolean get() = resolved.shadow
    /** The glass blur style in use (the launcher's while following it). */
    val blurStyle: com.oni3xe.chromekit.views.BlurStyle get() = resolved.blurStyle
    /** The button style in use (the launcher's while following it). */
    val buttonStyle: ButtonStyle get() = resolved.buttonStyle
    /** The button size in use (the launcher's while following it). */
    val buttonSize: ButtonSize get() = resolved.buttonSize
    /**
     * The background in use: the launcher's mode while following it (NONE black, THEME the theme
     * bg, DEFAULT the theme wallpaper, IMPORT [wallpaperUri]), else [BackgroundMode.DEFAULT].
     */
    val background: BackgroundMode get() = resolved.background

    /** The launcher's validated wallpaper URI while following it, else null; open with [openSharedWallpaper]. */
    val wallpaperUri: String? get() = resolved.wallpaperUri

    /** True when the launcher's shared theme is in use ("Following launcher"). */
    val followingLauncher: Boolean get() = resolved.source == ThemeSource.Launcher

    /** Picks a local theme. While following the launcher this also breaks away, so the pick shows at once. */
    fun selectTheme(id: String) {
        settings.localThemeId = id
        localThemeId = settings.localThemeId
        if (followingLauncher) useLauncherTheme(false)
        if (isLauncher) notifyShared()
    }

    fun useLauncherTheme(follow: Boolean) {
        settings.followLauncher = follow
        followLauncher = follow
        if (follow) refresh()
    }

    /** Turns glass on or off for this app (any theme); breaks away from the launcher like a theme pick. */
    fun useGlass(on: Boolean) {
        if (followingLauncher) { keepLauncherLook(); useLauncherTheme(false) }
        settings.glass = on
        localGlass = on
        if (isLauncher) notifyShared()
    }

    /** Turns Shadow on or off for this app (independent of glass); breaks away like [useGlass]. */
    fun useShadow(on: Boolean) {
        if (followingLauncher) { keepLauncherLook(); useLauncherTheme(false) }
        settings.shadow = on
        localShadow = on
        if (isLauncher) notifyShared()
    }

    /** Picks this app's glass blur style; breaks away from the launcher like [useGlass]. */
    fun useBlurStyle(style: com.oni3xe.chromekit.views.BlurStyle) {
        if (followingLauncher) { keepLauncherLook(); useLauncherTheme(false) }
        settings.blurStyle = style
        localBlurStyle = style
        if (isLauncher) notifyShared()
    }

    /** Picks this app's button style; breaks away from the launcher like [useGlass]. */
    fun useButtonStyle(style: ButtonStyle) {
        if (followingLauncher) { keepLauncherLook(); useLauncherTheme(false) }
        settings.buttonStyle = style
        localButtonStyle = style
        if (isLauncher) notifyShared()
    }

    /** Picks this app's button size; breaks away from the launcher like [useGlass]. */
    fun useButtonSize(size: ButtonSize) {
        if (followingLauncher) { keepLauncherLook(); useLauncherTheme(false) }
        settings.buttonSize = size
        localButtonSize = size
        if (isLauncher) notifyShared()
    }

    /**
     * A later [get] may name a non-default style or size. It applies only while that key is still
     * unstored, and a call that passes the kit default does not clear a non-default already noted.
     * A stored choice is left alone.
     */
    internal fun noteAppDefault(style: ButtonStyle, size: ButtonSize) {
        if (style != ButtonStyle.WINDOW_FALLBACK) settings.defaultButtonStyle = style
        if (size != ButtonSize.Regular) settings.defaultButtonSize = size
        localButtonStyle = settings.buttonStyle
        localButtonSize = settings.buttonSize
    }

    /** Copies the launcher's current look into the local settings before breaking away, so only the toggled value changes. */
    private fun keepLauncherLook() {
        val r = resolved
        settings.localThemeId = r.theme.id; localThemeId = r.theme.id
        settings.glass = r.glass; localGlass = r.glass
        settings.shadow = r.shadow; localShadow = r.shadow
        settings.blurStyle = r.blurStyle; localBlurStyle = r.blurStyle
        settings.buttonStyle = r.buttonStyle; localButtonStyle = r.buttonStyle
        settings.buttonSize = r.buttonSize; localButtonSize = r.buttonSize
    }

    /** The active token set, glass and Shadow applied when on. */
    val tokens: CybrTokens get() = resolved.tokens

    /** Opens the launcher's shared wallpaper (validated, trust re-checked), or null. Off the main thread. */
    fun openSharedWallpaper(): java.io.InputStream? = client?.openWallpaper(wallpaperUri)

    /** Launcher only: the "Apply this theme to all cybr apps" checkbox, read by its provider. */
    fun shareWithAllApps(share: Boolean) {
        settings.shareToAllApps = share
        shareToAllApps = share
        notifyShared()
    }

    private val main = Handler(Looper.getMainLooper())
    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = refresh()
    }
    private var started = false

    /** Re-reads the launcher's shared theme in the background. */
    fun refresh() {
        val c = client ?: return
        io.execute {
            val s = c.readShared()
            main.post { shared = s }
        }
    }

    internal fun start(context: Context) {
        if (started || client == null) return
        started = true
        runCatching { context.contentResolver.registerContentObserver(LauncherThemeContract.URI, false, observer) }
        refresh()
    }

    internal fun stop(context: Context) {
        if (!started) return
        started = false
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
    }

    companion object {
        private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "chromekit-theme").apply { isDaemon = true } }

        /**
         * One state per process. Apps call this (or [rememberChromekitThemeState]); the launcher itself
         * never reads a provider.
         */
        @Volatile private var instance: ChromekitThemeState? = null
        @Volatile private var debugAllowed = false

        /**
         * The process's state. Pass [allowDebug] = `BuildConfig.DEBUG` (the same value everywhere):
         * debug builds then also trust a launcher signed with the box debug key
         * ([LAUNCHER_DEBUG_CERT_SHA256]); release builds only the release pin. Once any call passes
         * true the state keeps trusting the debug key; false never downgrades it.
         *
         * [defaultButtonStyle] and [defaultButtonSize] are the unstored local choice (kit default
         * Segmented and Regular). The launcher passes [ButtonStyle.Segmented] for itself. A non-default
         * sticks if a later call passes the kit default; a stored id always wins.
         */
        fun get(
            context: Context,
            allowDebug: Boolean = false,
            defaultButtonStyle: ButtonStyle = ButtonStyle.WINDOW_FALLBACK,
            defaultButtonSize: ButtonSize = ButtonSize.Regular,
        ): ChromekitThemeState = synchronized(this) {
            val app = context.applicationContext
            val isLauncher = app.packageName == LauncherThemeContract.LAUNCHER_PACKAGE
            val upgrade = allowDebug && !debugAllowed
            if (allowDebug) debugAllowed = true
            val current = instance
            if (current != null) {
                if (upgrade && !isLauncher) { current.client = LauncherThemeClient(app, allowDebug = true); current.refresh() }
                current.noteAppDefault(defaultButtonStyle, defaultButtonSize)
                return current
            }
            ChromekitThemeState(
                ThemeSettings(SharedPreferencesThemePrefs.of(app), defaultButtonStyle, defaultButtonSize),
                if (isLauncher) null else LauncherThemeClient(app, allowDebug = debugAllowed),
            ) { runCatching { app.contentResolver.notifyChange(LauncherThemeContract.URI, null) } }.also { instance = it }
        }
    }
}

/**
 * [ChromekitThemeState.get] for Compose; pass [allowDebug] = `BuildConfig.DEBUG`.
 * [defaultButtonStyle] and [defaultButtonSize] are this app's unstored defaults (the launcher passes
 * [ButtonStyle.Segmented]). The kit-wide default is Segmented and Regular (layout standard v2). A stored choice wins,
 * and a later call that passes the kit default does not clear a non-default already noted.
 */
@Composable
fun rememberChromekitThemeState(
    allowDebug: Boolean = false,
    defaultButtonStyle: ButtonStyle = ButtonStyle.WINDOW_FALLBACK,
    defaultButtonSize: ButtonSize = ButtonSize.Regular,
): ChromekitThemeState {
    val context = LocalContext.current
    return remember(allowDebug, defaultButtonStyle, defaultButtonSize) {
        ChromekitThemeState.get(context, allowDebug, defaultButtonStyle, defaultButtonSize)
    }
}

/**
 * [CybrTheme] driven by the runtime theme: wrap an app's content in this instead of CybrTheme to get
 * theme switching and launcher sync. Listens for launcher changes while in composition.
 */
@Composable
fun ChromekitTheme(state: ChromekitThemeState = rememberChromekitThemeState(), content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    DisposableEffect(state) {
        state.start(context)
        onDispose { state.stop(context) }
    }
    CybrTheme(tokens = state.tokens, buttonStyle = state.buttonStyle, buttonSize = state.buttonSize, content = content)
}

/**
 * [ChromekitTheme] whose unstored button default is not the kit default. The launcher uses
 * `ChromekitTheme(defaultButtonStyle = ButtonStyle.Segmented) { }`. Call this (or [ChromekitThemeState.get]
 * with the same arguments) before any other `get` if you can; a later call still applies a non-default
 * while the choice is unstored.
 */
@Composable
fun ChromekitTheme(
    defaultButtonStyle: ButtonStyle,
    defaultButtonSize: ButtonSize = ButtonSize.Regular,
    allowDebug: Boolean = false,
    content: @Composable () -> Unit,
) {
    ChromekitTheme(rememberChromekitThemeState(allowDebug, defaultButtonStyle, defaultButtonSize), content)
}
