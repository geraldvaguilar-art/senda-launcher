package app.senda.launcher.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppEdit
import app.senda.launcher.data.AppEditsStore
import app.senda.launcher.data.AppIcons
import app.senda.launcher.data.AppInfo
import kotlinx.coroutines.launch

/** Changes the name and icon of one app. Nothing is saved until the button is pressed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppEditor(app: AppInfo, viewModel: LauncherViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(app.label) }
    var icon by remember { mutableStateOf(app.icon) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val picked = viewModel.importIcon(uri)
            if (picked != null) icon = picked
            else Toast.makeText(context, R.string.icon_invalid, Toast.LENGTH_LONG).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
            Column(Modifier.imePadding().padding(horizontal = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.edit_app_title),
                        Modifier.weight(1f),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Button(onClick = {
                        haptics?.click()
                        viewModel.saveEdit(app, name, icon)
                        onDismiss()
                    }) { Text(stringResource(R.string.save), style = LocalTextStyle.current.copy(shadow = null)) }
                }
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app.edited(AppEdit(icon = icon)), viewModel, 56.dp)
                    Spacer(Modifier.width(16.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(AppEditsStore.MAX_NAME) },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.edit_name)) },
                        placeholder = { Text(app.originalLabel) },
                        singleLine = true,
                    )
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(icon == null, { haptics?.tick(); icon = null }, { Text(stringResource(R.string.icon_auto)) })
                    FilterChip(
                        icon == AppIcons.ORIGINAL,
                        { haptics?.tick(); icon = AppIcons.ORIGINAL },
                        { Text(stringResource(R.string.icon_original)) },
                    )
                    FilterChip(
                        AppIcons.imageOf(icon) != null,
                        { haptics?.tick(); picker.launch(arrayOf("image/*")) },
                        { Text(stringResource(R.string.icon_image)) },
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(64.dp),
                    modifier = Modifier.weight(1f, fill = false).heightIn(max = 380.dp).padding(top = 8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(AppIcons.drawings, key = { it }) { drawing ->
                        val border = if (drawing == icon) MaterialTheme.colorScheme.primary else Color.Transparent
                        Box(
                            Modifier
                                .height(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(BorderStroke(2.dp, border), RoundedCornerShape(18.dp))
                                .clickable { haptics?.tick(); icon = drawing },
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(app.edited(AppEdit(icon = drawing)), viewModel, 46.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Picks which apps stay out of the list, the search and the home screen. */
@Composable
fun HiddenAppsScreen(viewModel: LauncherViewModel, apps: List<AppInfo>, hidden: Set<String>, onClose: () -> Unit) {
    val haptics = LocalHaptics.current
    // The ones already hidden go first. The order stays put while boxes are ticked.
    val first = remember { hidden }
    val ordered = remember(apps) { apps.sortedByDescending { it.key in first } }
    fun toggle(app: AppInfo) {
        haptics?.tick()
        viewModel.setHidden(app, app.key !in hidden)
    }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
        ) {
            item { PageHeader(stringResource(R.string.hidden_apps), onClose) }
            item {
                Text(
                    stringResource(R.string.hidden_apps_explain),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
            items(ordered, key = { it.key }) { app ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { toggle(app) }
                        .padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app, viewModel, 36.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(app.label, modifier = Modifier.weight(1f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Checkbox(
                        checked = app.key in hidden,
                        onCheckedChange = { toggle(app) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            uncheckedColor = Color.White.copy(alpha = 0.6f),
                        ),
                    )
                }
            }
        }
    }
}
