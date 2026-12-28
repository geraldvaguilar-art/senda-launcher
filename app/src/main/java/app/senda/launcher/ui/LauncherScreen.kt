package app.senda.launcher.ui

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.R
import app.senda.launcher.notifications.SendaNotificationListener

/** Things the screen can ask the system to open. */
class SystemActions(
    val openAlarms: () -> Unit,
    val openHomeSettings: () -> Unit,
    val requestDefaultLauncher: () -> Unit,
    val openNotificationAccess: () -> Unit,
    val pickWallpaper: () -> Unit,
    /** Offers one of Senda's pictures as the wallpaper; the system asks for confirmation. */
    val setWallpaper: (Int) -> Unit,
    val openSystemSettings: () -> Unit,
)

@Composable
fun rememberSystemActions(viewModel: LauncherViewModel): SystemActions {
    val context = LocalContext.current
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemState()
    }
    return remember(context) {
        SystemActions(
            openAlarms = { context.tryStart(Intent(AlarmClock.ACTION_SHOW_ALARMS)) },
            openHomeSettings = { context.tryStart(Intent(Settings.ACTION_HOME_SETTINGS)) },
            requestDefaultLauncher = {
                val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.getSystemService(RoleManager::class.java)
                } else null
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    runCatching { roleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                        .onFailure { context.tryStart(Intent(Settings.ACTION_HOME_SETTINGS)) }
                } else {
                    context.tryStart(Intent(Settings.ACTION_HOME_SETTINGS))
                }
            },
            openNotificationAccess = {
                val component = ComponentName(context, SendaNotificationListener::class.java)
                val opened = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && context.tryStart(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
                )
                if (!opened) context.tryStart(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            pickWallpaper = {
                context.tryStart(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))
            },
            setWallpaper = { picture ->
                if (!context.offerWallpaper(picture)) {
                    context.tryStart(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))
                }
            },
            openSystemSettings = { context.tryStart(Intent(Settings.ACTION_SETTINGS)) },
        )
    }
}

enum class Page { Home, AllApps, Settings, EditFavorites, HiddenApps, SimpleMode, AddWidget }

const val FAVORITES_MARK = '☆'

@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val settings = LocalSettings.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteKeys by viewModel.favoriteKeys.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val hasNotificationAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val hideNotificationBanner by viewModel.hideNotificationBanner.collectAsStateWithLifecycle()
    val hideDefaultBanner by viewModel.hideDefaultBanner.collectAsStateWithLifecycle()
    val offerSimple by viewModel.offerSimple.collectAsStateWithLifecycle()
    val homePresses by viewModel.homePresses.collectAsStateWithLifecycle()
    val media by viewModel.media.collectAsStateWithLifecycle()
    val nextEvent by viewModel.nextEvent.collectAsStateWithLifecycle()
    var customizing by remember { mutableStateOf(false) }
    var openSheet by remember { mutableStateOf<CustomizeSheet?>(null) }

    var page by remember { mutableStateOf(Page.Home) }
    var scrubLetter by remember { mutableStateOf<Char?>(null) }
    var lastScrubLetter by remember { mutableStateOf(' ') }
    var previousPageWasSettings by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val usage by viewModel.usage.collectAsStateWithLifecycle()
    val favoriteKeySet = remember(favoriteKeys) { favoriteKeys.toSet() }
    val sections = remember(apps, usage, favoriteKeySet, settings.sortByUse) {
        if (settings.sortByUse) Sections(apps, usage, favoriteKeySet) else Sections(apps, emptyMap(), emptySet())
    }
    var searching by remember { mutableStateOf(false) }
    val railLetters = remember(sections) { listOf(FAVORITES_MARK) + sections.letters }

    LaunchedEffect(homePresses) {
        page = Page.Home
        customizing = false
        searching = false
        openSheet = null
        viewModel.stopEditing()
    }
    val widgetsAdded by viewModel.widgets.added.collectAsStateWithLifecycle()
    LaunchedEffect(widgetsAdded) { if (page == Page.AddWidget) page = Page.Home }
    LaunchedEffect(page) {
        if (page != Page.AllApps) {
            listState.requestScrollToItem(0)
            searching = false
        }
    }
    BackHandler(enabled = true) {
        if (customizing && page == Page.Home) {
            customizing = false
            return@BackHandler
        }
        if (searching) {
            searching = false
            return@BackHandler
        }
        page = when {
            page == Page.HiddenApps -> Page.Settings
            (page == Page.EditFavorites || page == Page.SimpleMode) && previousPageWasSettings -> Page.Settings
            else -> Page.Home
        }
    }

    val actions = rememberSystemActions(viewModel)

    val askWallpaper by viewModel.askWallpaper.collectAsStateWithLifecycle()
    if (askWallpaper) {
        BackHandler { viewModel.wallpaperAnswered() }
        WallpaperQuestion(
            onKeep = viewModel::wallpaperAnswered,
            onSenda = {
                viewModel.wallpaperAnswered()
                actions.setWallpaper(R.drawable.wallpaper_senda_dark)
            },
        )
        return
    }

    val scrim by animateFloatAsState(
        when (page) {
            Page.Home -> settings.dimming
            Page.AllApps -> maxOf(if (searching) 0.74f else 0.56f, settings.dimming)
            else -> 0.86f
        },
        label = "scrim",
    )
    // Dark letters need a light layer behind the list.
    val lightLayer = settings.textColor.isDark && page == Page.AllApps
    val scrimColor by animateColorAsState(if (lightLayer) Color(0xFFF1ECE4) else Color.Black, label = "scrimColor")
    val showRail = (page == Page.Home || page == Page.AllApps) && !customizing && !searching
    val homeScale by animateFloatAsState(if (customizing && page == Page.Home) 0.84f else 1f, label = "homeScale")
    val rail: @Composable () -> Unit = {
        if (showRail) {
            AlphabetRail(
                letters = railLetters,
                onScrub = { letter ->
                    scrubLetter = letter
                    lastScrubLetter = letter
                    if (letter == FAVORITES_MARK) {
                        // The star at the top of the rail goes back to the favorites.
                        page = Page.Home
                    } else {
                        page = Page.AllApps
                        sections.indexOf(letter)?.let { listState.requestScrollToItem(it) }
                    }
                },
                onScrubEnd = { scrubLetter = null },
                onLeftEdge = settings.leftHanded,
            )
        }
    }

    LightSystemBars(settings.textColor.isDark && (page == Page.Home || page == Page.AllApps) && openSheet == null)

    Box(
        Modifier
            .fillMaxSize()
            .background(scrimColor.copy(alpha = scrim))
    ) {
        Row(
            Modifier
                .fillMaxSize()
                // The lists run behind the navigation bar; each page keeps its last items above it.
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        ) {
            if (settings.leftHanded) rail()
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = homeScale
                        scaleY = homeScale
                    }
                    .then(
                        if (homeScale < 0.99f) {
                            Modifier.border(
                                BorderStroke(3.dp, MaterialTheme.colorScheme.primaryContainer),
                                RoundedCornerShape(36.dp),
                            )
                        } else Modifier
                    )
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        (fadeIn() + slideInVertically { if (forward) it / 8 else -it / 8 }) togetherWith fadeOut()
                    },
                    label = "page",
                ) { current ->
                    when (current) {
                    Page.AllApps -> {
                        if (searching) AppSearch(
                            apps = apps,
                            usage = usage,
                            favoriteKeys = favoriteKeySet,
                            notifications = notifications,
                            viewModel = viewModel,
                            onClose = { searching = false },
                        ) else AllAppsList(
                            sections = sections,
                            favoriteKeys = favoriteKeySet,
                            notifications = notifications,
                            viewModel = viewModel,
                            listState = listState,
                            onSearch = { searching = true },
                            onBackHome = { page = Page.Home },
                        )
                    }
                    Page.Home -> {
                        HomeContent(
                            favorites = favorites,
                            notifications = notifications,
                            event = nextEvent,
                            media = media,
                            viewModel = viewModel,
                            showDefaultBanner = !isDefaultLauncher && !hideDefaultBanner,
                            showNotificationBanner = !hasNotificationAccess && !hideNotificationBanner && !offerSimple,
                            showSimpleBanner = offerSimple,
                            customizing = customizing,
                            homePresses = homePresses,
                            actions = actions,
                            onOpenAllApps = { if (!customizing) page = Page.AllApps },
                            onCustomize = { customizing = true },
                            onSimpleMode = {
                                previousPageWasSettings = false
                                page = Page.SimpleMode
                            },
                            onEditFavorites = {
                                previousPageWasSettings = false
                                page = Page.EditFavorites
                            },
                        )
                    }
                    Page.Settings -> Box(Modifier.navigationBarsPadding()) { OnDarkPanel { SettingsScreen(
                        settings = settings,
                        viewModel = viewModel,
                        actions = actions,
                        onEditFavorites = {
                            previousPageWasSettings = true
                            page = Page.EditFavorites
                        },
                        onHiddenApps = { page = Page.HiddenApps },
                        onSimpleMode = {
                            previousPageWasSettings = true
                            page = Page.SimpleMode
                        },
                        onClose = { page = Page.Home },
                    ) } }
                    Page.SimpleMode -> Box(Modifier.navigationBarsPadding()) {
                        SimpleModeScreen(viewModel, onClose = { page = if (previousPageWasSettings) Page.Settings else Page.Home })
                    }
                    Page.AddWidget -> Box(Modifier.navigationBarsPadding()) {
                        WidgetPicker(viewModel, apps, onClose = { page = Page.Home })
                    }
                    Page.HiddenApps -> Box(Modifier.navigationBarsPadding()) {
                        val allApps by viewModel.allApps.collectAsStateWithLifecycle()
                        val hidden by viewModel.hiddenKeys.collectAsStateWithLifecycle()
                        HiddenAppsScreen(viewModel, allApps, hidden, onClose = { page = Page.Settings })
                    }
                    Page.EditFavorites -> Box(Modifier.navigationBarsPadding()) { OnDarkPanel { FavoritesEditor(
                        apps = apps,
                        favorites = favorites,
                        favoriteKeys = favoriteKeySet,
                        viewModel = viewModel,
                        onClose = { page = if (previousPageWasSettings) Page.Settings else Page.Home },
                    ) } }
                    }
                }

                // Big letter shown while the thumb slides over the rail.
                androidx.compose.animation.AnimatedVisibility(
                    visible = scrubLetter != null,
                    modifier = Modifier.align(Alignment.Center),
                    enter = fadeIn() + scaleIn(initialScale = 0.7f),
                    exit = fadeOut() + scaleOut(targetScale = 0.7f),
                ) {
                    Box(
                        Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            lastScrubLetter.toString(),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (!settings.leftHanded) rail()
        }

        if (customizing && page == Page.Home) {
            CustomizeDoneButton(
                onDone = { customizing = false },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .systemBarsPadding()
                    .padding(start = 16.dp, top = 8.dp),
            )
            CustomizeBar(
                onOpen = { openSheet = it },
                onMore = {
                    customizing = false
                    page = Page.Settings
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        val editing by viewModel.editing.collectAsStateWithLifecycle()
        editing?.let { AppEditor(it, viewModel, onDismiss = viewModel::stopEditing) }
        openSheet?.let { sheet ->
            CustomizeSheetHost(
                sheet = sheet,
                settings = settings,
                viewModel = viewModel,
                hasNotificationAccess = hasNotificationAccess,
                actions = actions,
                onEditFavorites = {
                    customizing = false
                    previousPageWasSettings = false
                    page = Page.EditFavorites
                },
                onAddWidget = {
                    customizing = false
                    page = Page.AddWidget
                },
                onDismiss = { openSheet = null },
            )
        }
    }
}

/**
 * Turns a drag that the list can no longer scroll into a page change: pulling up past the end of
 * the home screen opens all apps, pulling down past the top of the list goes back home.
 */
@Composable
fun rememberOverscrollSwipe(up: Boolean, onSwipe: () -> Unit): NestedScrollConnection {
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val latestOnSwipe by androidx.compose.runtime.rememberUpdatedState(onSwipe)
    return remember(up, threshold) {
        object : NestedScrollConnection {
            private var pulled = 0f
            private var fired = false

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || fired) return Offset.Zero
                val leftover = if (up) -available.y else available.y
                if (leftover > 0f) {
                    pulled += leftover
                    if (pulled > threshold) {
                        fired = true
                        latestOnSwipe()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pulled = 0f
                fired = false
                return Velocity.Zero
            }
        }
    }
}

private fun Context.tryStart(intent: Intent): Boolean = runCatching {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}.isSuccess
