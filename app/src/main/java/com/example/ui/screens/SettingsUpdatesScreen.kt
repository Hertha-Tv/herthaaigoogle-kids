package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.BuildConfig
import com.example.data.local.IptvProviderEntity
import com.example.data.local.UserProfileEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.BufferProfile
import com.example.system.AdGuardVpnStatus
import com.example.system.ReleaseInfo
import com.example.system.UpdateDownloadState
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.ProfileAvatars
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsUpdatesScreen(
    settings: AppSettings,
    activeProfile: UserProfileEntity?,
    providers: List<IptvProviderEntity>,
    adGuardStatus: AdGuardVpnStatus,
    releaseInfo: ReleaseInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    downloadState: UpdateDownloadState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onSaveUpdateChannel: (repo: String, manifestUrl: String, autoCheck: Boolean) -> Unit,
    onImportM3uUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onImportM3uFile: (name: String, uri: Uri) -> Unit,
    onImportXtream: (name: String, server: String, user: String, pass: String) -> Unit,
    onImportStalker: (name: String, portal: String, mac: String) -> Unit,
    onImportEpgUrl: (epgUrl: String) -> Unit,
    onRefreshProvider: (IptvProviderEntity) -> Unit,
    onDeleteProvider: (Long) -> Unit,
    onSavePlayerSettings: (useTextureView: Boolean, decoderFallback: Boolean, bufferProfile: BufferProfile) -> Unit,
    onSaveAdGuardSettings: (autoLaunch: Boolean, packageName: String) -> Unit,
    onLaunchAdGuard: () -> Unit,
    onOpenVpnSettings: () -> Unit,
    onSaveProfileSettings: (showPicker: Boolean, parentalPin: String) -> Unit,
    onSelectProfileAvatar: (String) -> Unit,
    onSaveAutoStartOnBoot: (Boolean) -> Unit,
    onOpenProfilePicker: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onReturnToFireTv: () -> Unit = {}
) {
    var activeSection by remember { mutableStateOf("Updates") }
    val settingsMenuFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { settingsMenuFocus.requestFocus() }
    }

    // Update Channel form states
    var repoInput by remember(settings.githubUpdateRepo) { mutableStateOf(settings.githubUpdateRepo) }
    var manifestInput by remember(settings.customManifestUrl) { mutableStateOf(settings.customManifestUrl) }
    var autoCheckUpdates by remember(settings.autoCheckUpdates) { mutableStateOf(settings.autoCheckUpdates) }
    var editingUpdateChannel by remember { mutableStateOf(false) }

    // IPTV import states
    var m3uName by remember { mutableStateOf("Mein IPTV") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpgUrl by remember { mutableStateOf("") }
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUser by remember { mutableStateOf("") }
    var xtreamPass by remember { mutableStateOf("") }
    var stalkerUrl by remember { mutableStateOf("") }
    var stalkerMac by remember { mutableStateOf("00:1A:79:") }
    var standaloneEpgUrl by remember { mutableStateOf("") }

    // Player & AdGuard & Profile states
    var useTextureView by remember(settings.useTextureView) { mutableStateOf(settings.useTextureView) }
    var decoderFallback by remember(settings.enableDecoderFallback) { mutableStateOf(settings.enableDecoderFallback) }
    var bufferProfile by remember(settings.bufferProfile) { mutableStateOf(settings.bufferProfile) }
    var autoAdGuard by remember(settings.autoLaunchAdGuard) { mutableStateOf(settings.autoLaunchAdGuard) }
    var adGuardPkg by remember(settings.adGuardPackageName) { mutableStateOf(settings.adGuardPackageName) }
    var showProfileOnBoot by remember(settings.showProfilePickerOnLaunch) { mutableStateOf(settings.showProfilePickerOnLaunch) }
    var autoStartOnBoot by remember(settings.autoStartOnBoot) { mutableStateOf(settings.autoStartOnBoot) }
    var parentalPin by remember(settings.parentalPin) { mutableStateOf(settings.parentalPin) }

    val m3uFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportM3uFile("Lokale M3U", uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Einstellungen, IPTV & Update-Kanal",
            subtitle = "HomeTV ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) · ABI: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM"}",
            actionLabel = "Konfigurationsmenü öffnen",
            onActionClick = onOpenSetupWizard
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvFilterChip(
                label = "Update-Kanal",
                selected = activeSection == "Updates",
                icon = Icons.Default.SystemUpdate,
                onClick = { activeSection = "Updates" },
                modifier = Modifier.focusRequester(settingsMenuFocus),
                testTag = "settings_tab_updates"
            )
            TvFilterChip(
                label = "IPTV & EPG",
                selected = activeSection == "IPTV",
                icon = Icons.Default.Add,
                onClick = { activeSection = "IPTV" },
                testTag = "settings_tab_iptv"
            )
            TvFilterChip(
                label = "Player (Fire TV)",
                selected = activeSection == "Player",
                onClick = { activeSection = "Player" },
                testTag = "settings_tab_player"
            )
            TvFilterChip(
                label = "Profilbild & AdGuard",
                selected = activeSection == "AdGuard",
                icon = Icons.Default.Person,
                onClick = { activeSection = "AdGuard" },
                testTag = "settings_tab_adguard"
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            when (activeSection) {
                "Updates" -> {
                    item {
                        SettingsCard(title = "Integrierter Update-Kanal (ohne Downloader-App)") {
                            Text(
                                text = "Installierte Version: HomeTV ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\nGeräte-Architektur: ${Build.SUPPORTED_ABIS.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = repoInput,
                                onValueChange = { repoInput = it },
                                label = { Text("GitHub Repository (owner/repo)") },
                                singleLine = true,
                                readOnly = !editingUpdateChannel,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = manifestInput,
                                onValueChange = { manifestInput = it },
                                label = { Text("Optional: Öffentliche update.json Manifest-URL") },
                                singleLine = true,
                                readOnly = !editingUpdateChannel,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!editingUpdateChannel) {
                                TvActionButton(label = "Update-Kanal bearbeiten", onClick = { editingUpdateChannel = true }, testTag = "btn_edit_update_channel")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Beim App-Start automatisch prüfen", color = HerthaWhite)
                                Switch(checked = autoCheckUpdates, onCheckedChange = { autoCheckUpdates = it })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(
                                    label = if (editingUpdateChannel) "Kanal speichern" else "Kanal gespeichert",
                                    onClick = {
                                        onSaveUpdateChannel(repoInput, manifestInput, autoCheckUpdates)
                                        editingUpdateChannel = false
                                    }
                                )
                                TvActionButton(
                                    label = if (isCheckingUpdate) "Prüfe…" else "Jetzt nach Updates suchen",
                                    icon = Icons.Default.Refresh,
                                    selected = true,
                                    onClick = onCheckUpdates,
                                    testTag = "btn_check_updates"
                                )
                            }

                            if (!updateStatusMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = updateStatusMessage,
                                    color = if (releaseInfo?.isUpdateAvailable == true) AmberGold else PitchEmerald,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            if (releaseInfo != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(color = HerthaNavy, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (releaseInfo.isUpdateAvailable) {
                                                "Neue Version verfügbar: v${releaseInfo.versionName} (${releaseInfo.sourceLabel})"
                                            } else {
                                                "HomeTV ${releaseInfo.versionName} ist bereits aktuell."
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HerthaWhite
                                        )
                                        Text(
                                            text = "APK: ${releaseInfo.apkFileName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HerthaSkyAccent
                                        )
                                        Text(
                                            text = releaseInfo.changelog.take(260),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaTextMuted
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        when (downloadState) {
                                            is UpdateDownloadState.Idle -> {
                                                if (releaseInfo.isUpdateAvailable) {
                                                    TvActionButton(
                                                        label = "Update laden und Installation starten",
                                                        icon = Icons.Default.Download,
                                                        selected = true,
                                                        onClick = onDownloadUpdate,
                                                        testTag = "btn_download_update"
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Deine App ist auf dem neuesten Stand.",
                                                        color = PitchEmerald,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                            }
                                            is UpdateDownloadState.Downloading -> {
                                                LinearProgressIndicator(
                                                    progress = { downloadState.percent / 100f },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    color = HerthaElectricBlue
                                                )
                                                Text(
                                                    text = "Download: ${downloadState.percent}% (${"%.1f".format(downloadState.downloadedMb)} MB)",
                                                    color = HerthaWhite,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            is UpdateDownloadState.ReadyToInstall -> {
                                                Text(
                                                    text = if (downloadState.checksumVerified) {
                                                        "SHA-256 verifiziert (${downloadState.sha256.take(12)}…)"
                                                    } else {
                                                        "Download abgeschlossen (${downloadState.sha256.take(12)}…)"
                                                    },
                                                    color = PitchEmerald,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                TvActionButton(
                                                    label = "Installationsdialog erneut öffnen",
                                                    icon = Icons.Default.InstallMobile,
                                                    selected = true,
                                                    onClick = onInstallUpdate,
                                                    testTag = "btn_install_update"
                                                )
                                            }
                                            is UpdateDownloadState.Failed -> {
                                                Text(downloadState.message, color = LiveRed)
                                                TvActionButton(
                                                    label = "Erneut herunterladen",
                                                    icon = Icons.Default.Download,
                                                    onClick = onDownloadUpdate
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "IPTV" -> {
                    item {
                        SettingsCard(title = "M3U / M3U8 Playlist importieren") {
                            OutlinedTextField(
                                value = m3uName,
                                onValueChange = { m3uName = it },
                                label = { Text("Anbietername") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = m3uUrl,
                                onValueChange = { m3uUrl = it },
                                label = { Text("M3U-URL (http:// oder https://)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = m3uEpgUrl,
                                onValueChange = { m3uEpgUrl = it },
                                label = { Text("Optional: XMLTV EPG-URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(
                                    label = "M3U-URL laden",
                                    icon = Icons.Default.Add,
                                    selected = true,
                                    onClick = { onImportM3uUrl(m3uName, m3uUrl, m3uEpgUrl) }
                                )
                                TvActionButton(
                                    label = "Lokale M3U wählen",
                                    icon = Icons.Default.FolderOpen,
                                    onClick = { m3uFilePicker.launch(arrayOf("*/*")) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Xtream Codes API Account") {
                            OutlinedTextField(
                                value = xtreamServer,
                                onValueChange = { xtreamServer = it },
                                label = { Text("Server-URL (z.B. http://provider.tld:8080)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = xtreamUser,
                                    onValueChange = { xtreamUser = it },
                                    label = { Text("Benutzername") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = xtreamPass,
                                    onValueChange = { xtreamPass = it },
                                    label = { Text("Passwort") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            TvActionButton(
                                label = "Xtream-Konto verbinden & importieren",
                                selected = true,
                                onClick = { onImportXtream("Xtream", xtreamServer, xtreamUser, xtreamPass) }
                            )
                        }
                    }

                    item {
                        SettingsCard(title = "Stalker Portal & Separates XMLTV EPG") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = stalkerUrl,
                                    onValueChange = { stalkerUrl = it },
                                    label = { Text("Portal-URL") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = stalkerMac,
                                    onValueChange = { stalkerMac = it },
                                    label = { Text("MAC-Adresse") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            TvActionButton(
                                label = "Stalker Portal verbinden",
                                onClick = { onImportStalker("Stalker", stalkerUrl, stalkerMac) }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = standaloneEpgUrl,
                                onValueChange = { standaloneEpgUrl = it },
                                label = { Text("XMLTV EPG-URL direkt laden") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TvActionButton(
                                label = "EPG jetzt aktualisieren",
                                onClick = { onImportEpgUrl(standaloneEpgUrl) }
                            )
                        }
                    }

                    items(providers, key = { it.id }) { p ->
                        Surface(shape = RoundedCornerShape(16.dp), color = HerthaSurface, modifier = Modifier.fillMaxWidth()) {
                            FlexibleSplitBar(
                                minSplitWidth = 500.dp,
                                modifier = Modifier.padding(14.dp),
                                startContent = {
                                    Column {
                                        Text("${p.name} (${p.type.name})", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                                        Text(
                                            text = "${p.channelCount} Live · ${p.vodCount} Filme · ${p.seriesCount} Serien",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HerthaSkyAccent
                                        )
                                    }
                                },
                                endContent = {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TvActionButton(label = "Sync", icon = Icons.Default.Refresh, compact = true, onClick = { onRefreshProvider(p) })
                                        TvActionButton(label = "Entfernen", icon = Icons.Default.Delete, compact = true, onClick = { onDeleteProvider(p.id) })
                                    }
                                }
                            )
                        }
                    }
                }

                "Player" -> {
                    item {
                        SettingsCard(title = "Fire TV Stick Video-Wiedergabe & Puffer") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("TextureView verwenden (Fire TV Fix)", color = HerthaWhite, style = MaterialTheme.typography.titleMedium)
                                    Text("Verhindert eingefrorenes Standbild bei laufendem Ton auf Fire OS.", color = HerthaTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = useTextureView, onCheckedChange = { useTextureView = it })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Decoder-Fallback aktivieren", color = HerthaWhite, style = MaterialTheme.typography.titleMedium)
                                    Text("Wechselt bei inkompatiblen Hardware-Streams automatisch auf Software-Decoder.", color = HerthaTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = decoderFallback, onCheckedChange = { decoderFallback = it })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Puffer-Profil:", color = HerthaSkyAccent, style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BufferProfile.entries.forEach { bp ->
                                    TvFilterChip(
                                        label = bp.label,
                                        selected = bufferProfile == bp,
                                        onClick = { bufferProfile = bp }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            TvActionButton(
                                label = "Player-Einstellungen speichern",
                                selected = true,
                                onClick = { onSavePlayerSettings(useTextureView, decoderFallback, bufferProfile) }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        SettingsCard(title = "Lustige Profilbilder auswählen") {
                            Text(
                                text = "Wähle ein lustiges Bild für dein Profil (${activeProfile?.name ?: "Standard"}) – erscheint kompakt ohne Text oben im Display.",
                                color = HerthaTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val currentKey = activeProfile?.avatarKey ?: "bear"
                                ProfileAvatars.all.forEach { avatar ->
                                    val isSelected = currentKey.equals(avatar.key, ignoreCase = true)
                                    TvFocusCard(
                                        onClick = { onSelectProfileAvatar(avatar.key) },
                                        modifier = Modifier.width(122.dp),
                                        containerColor = if (isSelected) HerthaRoyalBlue.copy(alpha = 0.45f) else HerthaNavy,
                                        testTag = "settings_avatar_${avatar.key}"
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.BottomEnd) {
                                                Image(
                                                    painter = painterResource(avatar.drawableRes),
                                                    contentDescription = avatar.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(CircleShape)
                                                        .border(
                                                            width = if (isSelected) 2.5.dp else 1.dp,
                                                            color = if (isSelected) PitchEmerald else HerthaSkyAccent.copy(alpha = 0.4f),
                                                            shape = CircleShape
                                                        )
                                                )
                                                if (isSelected) {
                                                    Surface(
                                                        color = PitchEmerald,
                                                        shape = CircleShape,
                                                        modifier = Modifier.size(20.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Aktiv",
                                                            tint = HerthaAbyss,
                                                            modifier = Modifier.padding(2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = avatar.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) HerthaWhite else HerthaSkyAccent,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "AdGuard & VPN-Status") {
                            Text(
                                text = "Aktueller Status: ${adGuardStatus.activeTransportLabel}",
                                color = if (adGuardStatus.isVpnActive) PitchEmerald else AmberGold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Erkanntes Paket: ${adGuardStatus.detectedPackage ?: "Keines installiert"}",
                                color = HerthaTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = adGuardPkg,
                                onValueChange = { adGuardPkg = it },
                                label = { Text("AdGuard Paketname") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AdGuard beim App-Start automatisch öffnen", color = HerthaWhite)
                                Switch(checked = autoAdGuard, onCheckedChange = { autoAdGuard = it })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(label = "Speichern", selected = true, onClick = { onSaveAdGuardSettings(autoAdGuard, adGuardPkg) })
                                TvActionButton(label = "AdGuard öffnen", icon = Icons.Default.Shield, onClick = onLaunchAdGuard)
                                TvActionButton(label = "Android VPN-Einstellungen", onClick = onOpenVpnSettings)
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Fire TV Autostart, Home-Launcher & Profile") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Beim Fire-TV-Start automatisch öffnen", color = HerthaWhite)
                                    Text("Startet HomeTV nach dem Booten automatisch als TV-Zentrale (inkl. HOME-Launcher-Kategorie).", color = HerthaTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = autoStartOnBoot, onCheckedChange = {
                                    autoStartOnBoot = it
                                    onSaveAutoStartOnBoot(it)
                                })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Profilauswahl beim App-Start anzeigen", color = HerthaWhite, modifier = Modifier.weight(1f))
                                Switch(checked = showProfileOnBoot, onCheckedChange = { showProfileOnBoot = it })
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = parentalPin,
                                onValueChange = { parentalPin = it.filter(Char::isDigit).take(6) },
                                label = { Text("Kindersicherungs-PIN (optional)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionButton(label = "Speichern", selected = true, onClick = { onSaveProfileSettings(showProfileOnBoot, parentalPin) })
                                TvActionButton(label = "Profilauswahl öffnen", icon = Icons.Default.Person, onClick = onOpenProfilePicker)
                                TvActionButton(
                                    label = "Fire TV Hauptmenü öffnen",
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    accentColor = HerthaElectricBlue,
                                    onClick = onReturnToFireTv,
                                    testTag = "settings_return_firetv_btn"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HerthaSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = HerthaWhite
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
