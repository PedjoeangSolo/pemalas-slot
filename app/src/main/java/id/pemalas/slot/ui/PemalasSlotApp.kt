package id.pemalas.slot.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pemalas.slot.R
import java.text.DateFormat
import java.util.Date

private val AVATAR_CHOICES = listOf("🐯", "😼", "🦊", "🐼", "🦉", "🐙", "⭐", "🔥")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PemalasSlotApp(
    slots: List<SlotUi>,
    vpnProfiles: List<VpnProfileUi>,
    vpnBusy: Boolean,
    languageCode: String,
    actions: SlotActions,
) {
    var tab by remember { mutableStateOf(SlotTab.ACCOUNTS) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == SlotTab.ACCOUNTS,
                    onClick = { tab = SlotTab.ACCOUNTS },
                    icon = { Text("👤") },
                    label = { Text(stringResource(R.string.tab_accounts)) },
                )
                NavigationBarItem(
                    selected = tab == SlotTab.SESSIONS,
                    onClick = { tab = SlotTab.SESSIONS },
                    icon = { Text("🗂️") },
                    label = { Text(stringResource(R.string.tab_sessions)) },
                )
                NavigationBarItem(
                    selected = tab == SlotTab.VPN,
                    onClick = { tab = SlotTab.VPN },
                    icon = { Text("🛡️") },
                    label = { Text(stringResource(R.string.tab_vpn)) },
                )
                NavigationBarItem(
                    selected = tab == SlotTab.SETTINGS,
                    onClick = { tab = SlotTab.SETTINGS },
                    icon = { Text("⚙️") },
                    label = { Text(stringResource(R.string.tab_settings)) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                SlotTab.ACCOUNTS -> AccountsScreen(slots, actions)
                SlotTab.SESSIONS -> SessionsScreen(slots, actions)
                SlotTab.VPN -> VpnScreen(vpnProfiles, vpnBusy, actions)
                SlotTab.SETTINGS -> SettingsScreen(languageCode, actions)
            }
        }
    }
}

@Composable
private fun AccountsScreen(slots: List<SlotUi>, actions: SlotActions) {
    var showAdd by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.add_slot))
        }
        Spacer(Modifier.height(12.dp))
        if (slots.isEmpty()) {
            Text(stringResource(R.string.no_slots), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(slots, key = { it.id }) { slot -> SlotCard(slot, actions) }
        }
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.add_slot)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.slot_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) actions.onAddSlot(newName.trim())
                        newName = ""
                        showAdd = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SlotCard(slot: SlotUi, actions: SlotActions) {
    var showAvatarPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(slot.avatar, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.padding(horizontal = 8.dp))
                Column(Modifier.weight(1f)) {
                    Text(slot.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            slot.isWorking -> stringResource(R.string.status_working)
                            slot.isLoggedIn -> stringResource(R.string.status_active)
                            else -> stringResource(R.string.status_not_logged_in)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { actions.onOpenSlot(slot.id) }) {
                    Text(stringResource(R.string.open_slot))
                }
                OutlinedButton(onClick = { showAvatarPicker = true }) {
                    Text(stringResource(R.string.change_avatar))
                }
                OutlinedButton(onClick = { showDeleteConfirm = true }) {
                    Text(stringResource(R.string.delete_slot))
                }
            }
        }
    }
    if (showAvatarPicker) {
        AlertDialog(
            onDismissRequest = { showAvatarPicker = false },
            title = { Text(stringResource(R.string.change_avatar)) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AVATAR_CHOICES.forEach { choice ->
                        TextButton(onClick = {
                            actions.onAvatarChanged(slot.id, choice)
                            showAvatarPicker = false
                        }) { Text(choice, style = MaterialTheme.typography.headlineSmall) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAvatarPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_slot)) },
            text = { Text(stringResource(R.string.delete_slot_confirm, slot.name)) },
            confirmButton = {
                TextButton(onClick = {
                    actions.onDeleteSlot(slot.id)
                    showDeleteConfirm = false
                }) { Text(stringResource(R.string.delete_slot)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SessionsScreen(slots: List<SlotUi>, actions: SlotActions) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (slots.isEmpty()) {
            Text(stringResource(R.string.no_slots), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(slots, key = { it.id }) { slot ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${slot.avatar} ${slot.name}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        val lastOpened = slot.lastOpenedAtMillis?.let {
                            DateFormat.getDateTimeInstance().format(Date(it))
                        } ?: stringResource(R.string.never_opened)
                        Text(
                            stringResource(R.string.last_opened, lastOpened),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.keep_alive),
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = slot.keepAlive,
                                onCheckedChange = { actions.onKeepAliveChanged(slot.id, it) },
                            )
                        }
                        Text(
                            stringResource(R.string.keep_alive_note),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(languageCode: String, actions: SlotActions) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        listOf("id" to R.string.language_indonesian, "en" to R.string.language_english)
            .forEach { (code, labelRes) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = languageCode == code,
                        onClick = { actions.onLanguageChanged(code) },
                    )
                    Text(stringResource(labelRes))
                }
            }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.about), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.about_text),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun VpnScreen(profiles: List<VpnProfileUi>, busy: Boolean, actions: SlotActions) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            stringResource(R.string.vpn_note),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        if (busy) {
            Text(
                stringResource(R.string.vpn_busy),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(profiles, key = { it.code }) { profile ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.flag, style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.padding(horizontal = 8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(profile.nameRes),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    when {
                                        profile.isActive -> stringResource(R.string.vpn_status_active)
                                        profile.hasConfig -> stringResource(R.string.vpn_status_ready)
                                        else -> stringResource(R.string.vpn_status_no_config)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (profile.isActive) {
                                Text("●", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (profile.isActive) {
                                Button(
                                    onClick = { actions.onToggleVpn(profile.code) },
                                    enabled = !busy,
                                ) { Text(stringResource(R.string.vpn_disconnect)) }
                            } else {
                                Button(
                                    onClick = { actions.onToggleVpn(profile.code) },
                                    enabled = !busy && profile.hasConfig,
                                ) { Text(stringResource(R.string.vpn_connect)) }
                            }
                            OutlinedButton(
                                onClick = { actions.onImportVpnConfig(profile.code) },
                                enabled = !busy && !profile.isActive,
                            ) {
                                Text(
                                    stringResource(
                                        if (profile.hasConfig) R.string.vpn_replace_config
                                        else R.string.vpn_import_config
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
