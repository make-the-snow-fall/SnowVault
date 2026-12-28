package io.github.make_the_snow_fall.snowvault.ui

import android.content.Intent
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.make_the_snow_fall.snowvault.R
import io.github.make_the_snow_fall.snowvault.SystemFilesActivity
import io.github.make_the_snow_fall.snowvault.diagnostics.AppLog
import io.github.make_the_snow_fall.snowvault.updates.BuildVersion
import io.github.make_the_snow_fall.snowvault.updates.UpdateChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActionLabel(id: Int) {
    Text(stringResource(id), modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE), maxLines = 1)
}

@Composable
internal fun SettingsAction(icon: ImageVector, label: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SystemFilesSettings() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var pinned by remember { mutableStateOf(SystemFilesActivity.isPinned(context)) }
    var result by remember { mutableStateOf<Int?>(null) }
    var awaitingSettings by rememberSaveable { mutableStateOf(false) }
    var editorShown by rememberSaveable { mutableStateOf(false) }

    fun requestPin() {
        pinned = SystemFilesActivity.isPinned(context)
        if (!pinned) result = SystemFilesActivity.pin(context)
    }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (awaitingSettings) {
            awaitingSettings = false
            requestPin()
        }
    }

    fun openPermissions(automatic: Boolean) {
        val editor = SystemFilesActivity.permissionEditor(context)
        val intents = if (automatic) listOfNotNull(editor)
            else listOfNotNull(editor, SystemFilesActivity.appSettings(context))
        for (intent in intents) {
            try {
                awaitingSettings = true
                permissions.launch(intent)
                if (intent == editor) Toast.makeText(context, R.string.pin_permission_hint, Toast.LENGTH_LONG).show()
                return
            } catch (_: ActivityNotFoundException) {
                awaitingSettings = false
            } catch (_: SecurityException) {
                awaitingSettings = false
            }
        }
        if (automatic) requestPin() else result = R.string.pin_failed
    }

    DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) pinned = SystemFilesActivity.isPinned(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(result, pinned) {
        if (pinned) result = null
        else if (result == R.string.pin_requested) {
            // Some launchers show their confirmation without pausing the activity.
            repeat(10) {
                delay(1000)
                if (SystemFilesActivity.isPinned(context)) {
                    pinned = true
                    return@LaunchedEffect
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        SettingsAction(Icons.Outlined.FolderOpen, R.string.open_files) {
            context.startActivity(SystemFilesActivity.intent(context))
        }
        HorizontalDivider(Modifier.padding(start = 54.dp))
        if (pinned) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.pin_done))
            }
        } else {
            SettingsAction(Icons.Outlined.AddToHomeScreen, R.string.pin_files) {
                if (!editorShown && SystemFilesActivity.permissionEditor(context) != null) {
                    editorShown = true
                    openPermissions(automatic = true)
                } else requestPin()
            }
        }
        Text(
            stringResource(result ?: R.string.files_hint),
            Modifier.padding(start = 54.dp, end = 16.dp, bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!pinned && result != null) {
            SettingsAction(Icons.Outlined.Settings, R.string.pin_settings) {
                openPermissions(automatic = false)
            }
        }
    }
}

@Composable
internal fun UpdateSettings(viewModel: VeraViewModel) {
    val context = LocalContext.current
    val state by viewModel.updateState.collectAsState()
    var showNotes by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.current_version, BuildVersion.current),
            style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.update_channel),
            style = MaterialTheme.typography.bodyLarge)
        UpdateChannel.entries.forEach { channel ->
            val label = if (channel == UpdateChannel.STABLE) R.string.update_stable else R.string.update_preview
            Row(
                Modifier.fillMaxWidth().clickable { viewModel.setUpdateChannel(channel) }.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = state.channel == channel,
                    onClick = { viewModel.setUpdateChannel(channel) })
                Spacer(Modifier.width(8.dp))
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(stringResource(R.string.update_channel_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { viewModel.checkForUpdates() }, enabled = !state.checking) {
            Icon(Icons.Outlined.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            ActionLabel(R.string.check_for_updates)
        }
        when {
            state.checking -> Text(stringResource(R.string.update_checking))
            state.failed -> Text(stringResource(R.string.update_check_failed),
                color = MaterialTheme.colorScheme.error)
            state.checked && state.latest == null -> Text(stringResource(R.string.update_no_release))
            state.latest?.isNewer == true -> {
                Text(stringResource(R.string.update_available, state.latest!!.tag),
                    style = MaterialTheme.typography.bodyMedium)
                Button(onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.latest!!.pageUrl)))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, state.latest!!.pageUrl, Toast.LENGTH_LONG).show()
                    }
                }) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    ActionLabel(R.string.open_github_release)
                }
            }
            state.checked -> Text(stringResource(R.string.update_up_to_date))
        }
        TextButton(onClick = { showNotes = true }) { ActionLabel(R.string.view_current_changelog) }
    }
    if (showNotes) {
        AlertDialog(
            onDismissRequest = { showNotes = false },
            title = { Text(stringResource(R.string.view_current_changelog)) },
            text = { Text(stringResource(R.string.current_release_notes),
                Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = { showNotes = false }) { ActionLabel(R.string.back) }
            }
        )
    }
}

@Composable
internal fun DiagnosticsSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(AppLog.isEnabled(context)) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = AppLog.snapshot(context)
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("No output stream")
                    }.isSuccess
                }
                Toast.makeText(context,
                    if (saved) R.string.diagnostics_saved else R.string.diagnostics_failed,
                    Toast.LENGTH_LONG).show()
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.logging_title), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.logging_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                AppLog.setEnabled(context, it)
            })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { export.launch("snowvault-diagnostics.txt") }, enabled = enabled) {
                ActionLabel(R.string.export_diagnostics)
            }
            TextButton(onClick = {
                AppLog.clear(context)
                Toast.makeText(context, R.string.diagnostics_cleared, Toast.LENGTH_SHORT).show()
            }, enabled = enabled) {
                ActionLabel(R.string.clear_diagnostics)
            }
        }
    }
}

@Composable
internal fun NoticesPage(back: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = back)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = back) { ActionLabel(R.string.back) }
        Text(stringResource(R.string.declarations), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.notice_text))
        OutlinedButton(onClick = {
            val url = Uri.parse("https://github.com/make-the-snow-fall/SnowVault")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url))
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, url.toString(), Toast.LENGTH_LONG).show()
            }
        }, modifier = Modifier.fillMaxWidth()) { ActionLabel(R.string.project_page) }
    }
}
