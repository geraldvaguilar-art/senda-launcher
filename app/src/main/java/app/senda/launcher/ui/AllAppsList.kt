package app.senda.launcher.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.notifications.AppNotification

/** Flattened A–Z list: a title, then a header per letter followed by its apps. */
class Sections(apps: List<AppInfo>) {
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
        apps.groupBy { it.letter }.forEach { (letter, group) ->
            index[letter] = list.size + TITLE_ITEMS
            list += Header(letter)
            group.mapTo(list) { App(it) }
        }
        entries = list
        letters = index.keys.toList()
        letterIndex = index
    }

    fun indexOf(letter: Char): Int? = letterIndex[letter]

    companion object {
        const val TITLE_ITEMS = 1
    }
}

@Composable
fun AllAppsList(
    sections: Sections,
    appCount: Int,
    favoriteKeys: Set<String>,
    notifications: Map<String, AppNotification>,
    viewModel: LauncherViewModel,
    listState: LazyListState,
    onBackHome: () -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(rememberOverscrollSwipe(up = false, onSwipe = onBackHome)),
        contentPadding = PaddingValues(start = 20.dp, end = 4.dp, top = 20.dp, bottom = 40.dp),
    ) {
        item(key = "title") {
            Text(
                stringResource(R.string.all_apps_count, appCount),
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
            )
        }
        items(sections.entries, key = { it.key }, contentType = { it::class }) { entry ->
            when (entry) {
                is Sections.Header -> Text(
                    entry.letter.toString(),
                    modifier = Modifier.padding(start = 10.dp, top = 18.dp, bottom = 4.dp),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                is Sections.App -> AppRow(
                    app = entry.app,
                    notification = notifications[entry.app.notificationKey],
                    place = RowPlace.AllApps(entry.app.key in favoriteKeys),
                    viewModel = viewModel,
                    iconSize = 38.dp,
                    labelSize = 19.sp,
                )
            }
        }
    }
}

