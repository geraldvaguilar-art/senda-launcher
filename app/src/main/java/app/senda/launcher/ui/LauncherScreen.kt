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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import app.senda.launcher.notifications.SendaNotificationListener

/** Things the screen can ask the system to open. */
class SystemActions(
    val openAlarms: () -> Unit,
    val openHomeSettings: () -> Unit,
    val requestDefaultLauncher: () -> Unit,
    val openNotificationAccess: () -> Unit,
    val pickWallpaper: () -> Unit,
    val openSystemSettings: () -> Unit,
)

@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteKeys by viewModel.favoriteKeys.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val hasNotificationAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val hideNotificationBanner by viewModel.hideNotificationBanner.collectAsStateWithLifecycle()
    val hideDefaultBanner by viewModel.hideDefaultBanner.collectAsStateWithLifecycle()
    val homePresses by viewModel.homePresses.collectAsStateWithLifecycle()

    var showAll by remember { mutableStateOf(false) }
    var scrubLetter by remember { mutableStateOf<Char?>(null) }
    var lastScrubLetter by remember { mutableStateOf(' ') }
    val listState = rememberLazyListState()
    val sections = remember(apps) { Sections(apps) }
    val favoriteKeySet = remember(favoriteKeys) { favoriteKeys.toSet() }

    LaunchedEffect(homePresses) { showAll = false }
    LaunchedEffect(showAll) { if (!showAll) listState.requestScrollToItem(0) }
    BackHandler(enabled = true) { showAll = false }

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemState()
    }
    val actions = remember(context) {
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
            openSystemSettings = { context.tryStart(Intent(Settings.ACTION_SETTINGS)) },
        )
    }

    val scrim by animateFloatAsState(if (showAll) 0.74f else 0.28f, label = "scrim")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrim))
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                AnimatedContent(
                    targetState = showAll,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { if (targetState) it / 8 else -it / 8 }) togetherWith fadeOut()
                    },
                    label = "page",
                ) { all ->
                    if (all) {
                        AllAppsList(
                            sections = sections,
                            appCount = apps.size,
                            favoriteKeys = favoriteKeySet,
                            notifications = notifications,
                            viewModel = viewModel,
                            listState = listState,
                            onBackHome = { showAll = false },
                        )
                    } else {
                        HomeContent(
                            favorites = favorites,
                            notifications = notifications,
                            viewModel = viewModel,
                            showDefaultBanner = !isDefaultLauncher && !hideDefaultBanner,
                            showNotificationBanner = !hasNotificationAccess && !hideNotificationBanner,
                            actions = actions,
                            onOpenAllApps = { showAll = true },
                        )
                    }
                }

                // Big letter shown while the thumb slides over the rail.
                AnimatedVisibility(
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

            AlphabetRail(
                letters = sections.letters,
                onScrub = { letter ->
                    showAll = true
                    scrubLetter = letter
                    lastScrubLetter = letter
                    sections.indexOf(letter)?.let { listState.requestScrollToItem(it) }
                },
                onScrubEnd = { scrubLetter = null },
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
