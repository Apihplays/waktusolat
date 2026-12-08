package dev.hayyan.waktusolat.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.hayyan.waktusolat.R
import dev.hayyan.waktusolat.data.PrayerStore
import dev.hayyan.waktusolat.data.PrayerSync
import dev.hayyan.waktusolat.data.ZoneInfo
import dev.hayyan.waktusolat.data.Zones
import dev.hayyan.waktusolat.widget.PrayerWidget
import dev.hayyan.waktusolat.widget.WidgetAlarms
import dev.hayyan.waktusolat.widget.WidgetOptions
import dev.hayyan.waktusolat.widget.WidgetSettingsStore
import dev.hayyan.waktusolat.work.SyncScheduler
import kotlinx.coroutines.launch

/**
 * The only app screen: pick a zone.
 *
 * Switching zones is confirmed first, then applied as one unit — the zone is stored, the
 * widget is repainted, and the new zone's times are fetched before the dialog closes, so
 * the widget never sits on another zone's times.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZonePickerScreen() {
    val context = LocalContext.current
    val store = remember { PrayerStore(context) }
    val settingsStore = remember { WidgetSettingsStore(context) }
    val selected by store.zoneFlow.collectAsState(initial = Zones.DEFAULT)
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var pendingZone by remember { mutableStateOf<ZoneInfo?>(null) }
    var switching by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val groups = remember(query) { filterGroups(query) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = { showSettings = true }) {
                        Text(stringResource(R.string.settings))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                groups.forEach { (negeri, zones) ->
                    item(key = "negeri-$negeri") {
                        Text(
                            text = negeri,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(zones, key = { it.code }) { zone ->
                        ZoneRow(
                            zone = zone,
                            selected = zone.code == selected,
                            onClick = { if (zone.code != selected) pendingZone = zone },
                        )
                    }
                }
            }
        }
    }

    pendingZone?.let { zone ->
        AlertDialog(
            onDismissRequest = { if (!switching) pendingZone = null },
            title = { Text(stringResource(R.string.zone_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.zone_dialog_message, zone.code, zone.daerah))
                    if (switching) {
                        Row(
                            modifier = Modifier.padding(top = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.zone_switching))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !switching,
                    onClick = {
                        switching = true
                        scope.launch {
                            store.setZone(zone.code)
                            // Durable work survives Activity/process destruction during fetch.
                            SyncScheduler.syncNow(context)
                            // Repaint at once so the header shows the new zone, then again
                            // with real times once the fetch returns.
                            PrayerWidget.refreshAll(context)
                            val result = PrayerSync.fetchAndCache(store, zone.code)
                            PrayerWidget.refreshAll(context)
                            WidgetAlarms.scheduleNext(context)
                            if (result.isFailure) {
                                SyncScheduler.syncNow(context)
                                Toast.makeText(
                                    context,
                                    R.string.zone_sync_failed,
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                            switching = false
                            pendingZone = null
                        }
                    },
                ) {
                    Text(stringResource(R.string.zone_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(enabled = !switching, onClick = { pendingZone = null }) {
                    Text(stringResource(R.string.zone_dialog_cancel))
                }
            },
        )
    }

    if (showSettings) {
        WidgetSettingsDialog(
            store = settingsStore,
            onDismiss = { showSettings = false },
            onShowMosqueChange = { enabled ->
                scope.launch {
                    settingsStore.setShowMosque(enabled)
                    PrayerWidget.refreshAll(context)
                }
            },
            onShowTintChange = { enabled ->
                scope.launch {
                    settingsStore.setShowTint(enabled)
                    PrayerWidget.refreshAll(context)
                }
            },
            onUse12HourChange = { enabled ->
                scope.launch {
                    settingsStore.setUse12Hour(enabled)
                    PrayerWidget.refreshAll(context)
                }
            },
        )
    }
}

@Composable
private fun WidgetSettingsDialog(
    store: WidgetSettingsStore,
    onDismiss: () -> Unit,
    onShowMosqueChange: (Boolean) -> Unit,
    onShowTintChange: (Boolean) -> Unit,
    onUse12HourChange: (Boolean) -> Unit,
) {
    val options by store.optionsFlow.collectAsState(initial = WidgetOptions())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.widget_settings_title)) },
        text = {
            Column {
                SettingsSwitch(
                    title = stringResource(R.string.settings_mosque),
                    description = stringResource(R.string.settings_mosque_desc),
                    checked = options.showMosque,
                    onCheckedChange = onShowMosqueChange,
                )
                SettingsSwitch(
                    title = stringResource(R.string.settings_tint),
                    description = stringResource(R.string.settings_tint_desc),
                    checked = options.showTint,
                    onCheckedChange = onShowTintChange,
                )
                SettingsSwitch(
                    title = stringResource(R.string.settings_12h),
                    description = stringResource(R.string.settings_12h_desc),
                    checked = options.use12Hour,
                    onCheckedChange = onUse12HourChange,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_close))
            }
        },
    )
}

@Composable
private fun SettingsSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ZoneRow(zone: ZoneInfo, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = zone.code,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
        Text(
            text = zone.daerah,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
        )
    }
}

private fun filterGroups(query: String): List<Pair<String, List<ZoneInfo>>> {
    val q = query.trim().lowercase()
    return Zones.grouped()
        .map { (negeri, zones) ->
            negeri to zones.filter {
                q.isEmpty() ||
                    it.code.lowercase().contains(q) ||
                    it.daerah.lowercase().contains(q) ||
                    it.negeri.lowercase().contains(q)
            }
        }
        .filter { it.second.isNotEmpty() }
}
