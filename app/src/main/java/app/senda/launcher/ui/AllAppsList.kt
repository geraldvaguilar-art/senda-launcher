package app.senda.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.notifications.AppNotification

/** Flattened A–Z list: a header per letter followed by its apps, the most used ones first. */
class Sections(apps: List<AppInfo>, usage: Map<String, Float>, favorites: Set<String>) {
    sealed interface Entry {
        val key: String
    }

    data class Header(val letter: Char) : Entry {
        override val key get() = "header-$letter"
    }

    data class App(val app: AppInfo) : Entry {
        override val key get() = app.key
    }

    val entries: List<Entry>
    val letters: List<Char>
    private val letterIndex: Map<Char, Int>

    init {
        val list = mutableListOf<Entry>()
        val index = linkedMapOf<Char, Int>()
        // The sort is stable: with the same use, favorites go first and the rest stay A–Z.
        val byUse = compareByDescending<AppInfo> { usage[it.key] ?: 0f }.thenByDescending { it.key in favorites }
        apps.groupBy { it.letter }.forEach { (letter, group) ->
            index[letter] = list.size
            list += Header(letter)
            group.sortedWith(byUse).mapTo(list) { App(it) }
        }
        entries = list
        letters = index.keys.toList()
        letterIndex = index
    }

    fun indexOf(letter: Char): Int? = letterIndex[letter]
}

@Composable
fun AllAppsList(
    sections: Sections,
    favoriteKeys: Set<String>,
    notifications: Map<String, AppNotification>,
    viewModel: LauncherViewModel,
    listState: LazyListState,
    onSearch: () -> Unit,
    onBackHome: () -> Unit,
) {
    val haptics = LocalHaptics.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .fadeTop()
                .nestedScroll(rememberOverscrollSwipe(up = false, onSwipe = onBackHome)),
            // The letter picked in the bar stops at a height that is easy to reach.
            contentPadding = PaddingValues(start = 40.dp, end = 4.dp, top = maxHeight * 0.22f, bottom = maxHeight * 0.3f),
        ) {
            items(sections.entries, key = { it.key }, contentType = { it::class }) { entry ->
                when (entry) {
                    is Sections.Header -> Text(
                        entry.letter.toString(),
                        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp),
                        fontSize = 20.sp,
                    )

                    is Sections.App -> DrawerRow(entry.app, notifications, favoriteKeys, viewModel)
                }
            }
        }
        FloatingActionButton(
            onClick = {
                haptics?.tick()
                onSearch()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 4.dp, bottom = 32.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Filled.Search, stringResource(R.string.search_apps))
        }
    }
}

@Composable
private fun DrawerRow(
    app: AppInfo,
    notifications: Map<String, AppNotification>,
    favoriteKeys: Set<String>,
    viewModel: LauncherViewModel,
) {
    AppRow(
        app = app,
        notification = notifications[app.notificationKey],
        place = RowPlace.AllApps(app.key in favoriteKeys),
        viewModel = viewModel,
        iconSize = 50.dp,
        labelSize = 18.sp,
    )
}

/** Search by name. The field sits on top of the keyboard and the best match right above it. */
@Composable
fun AppSearch(
    apps: List<AppInfo>,
    usage: Map<String, Float>,
    favoriteKeys: Set<String>,
    notifications: Map<String, AppNotification>,
    viewModel: LauncherViewModel,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val results = remember(query, apps, usage) {
        val text = AppInfo.plain(query)
        if (text.isEmpty()) {
            apps.filter { (usage[it.key] ?: 0f) > 0f }.sortedByDescending { usage[it.key] }.take(8)
        } else {
            apps.filter { text in it.searchText }.sortedWith(
                compareBy<AppInfo> { app ->
                    when {
                        app.searchText.startsWith(text) -> 0
                        " $text" in app.searchText -> 1
                        else -> 2
                    }
                }.thenByDescending { usage[it.key] ?: 0f }
            )
        }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().fadeTop(),
            reverseLayout = true,
            contentPadding = PaddingValues(start = 40.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        ) {
            items(results, key = { it.key }) { app -> DrawerRow(app, notifications, favoriteKeys, viewModel) }
            if (results.isEmpty() && query.isNotBlank()) {
                item { Text(stringResource(R.string.search_empty), Modifier.padding(8.dp), fontSize = 16.sp) }
            }
        }
        Row(
            Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(LocalContentColor.current.copy(alpha = 0.16f))
                .padding(start = 18.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, null, Modifier.size(22.dp))
            Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.search_apps), fontSize = 17.sp, color = LocalContentColor.current.copy(alpha = 0.65f))
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontSize = 17.sp, color = LocalContentColor.current),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = {
                        if (query.isNotBlank()) results.firstOrNull()?.let(viewModel::launch)
                    }),
                )
            }
            IconButton(onClick = { if (query.isEmpty()) onClose() else query = "" }) {
                Icon(Icons.Filled.Close, stringResource(R.string.search_close))
            }
        }
    }
}

/** Rows fade out at the top instead of being cut. */
private fun Modifier.fadeTop() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = 40.dp.toPx()),
            blendMode = BlendMode.DstIn,
        )
    }
