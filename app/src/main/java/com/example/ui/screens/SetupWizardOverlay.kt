package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.IptvProviderEntity
import com.example.data.local.UserProfileEntity
import com.example.data.preferences.AppSettings
import com.example.system.AdGuardVpnStatus
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.ProfileAvatars
import com.example.ui.theme.HerthaSurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupWizardOverlay(
    settings: AppSettings,
    profiles: List<UserProfileEntity>,
    providers: List<IptvProviderEntity>,
    adGuardStatus: AdGuardVpnStatus,
    onCreateProfile: (name: String, pin: String, useTextureView: Boolean, avatarKey: String) -> Unit,
    onImportM3uUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onImportM3uFile: (name: String, uri: Uri) -> Unit,
    onImportXtream: (name: String, server: String, user: String, pass: String) -> Unit,
    onImportStalker: (name: String, portal: String, mac: String) -> Unit,
    onSaveAdGuardSettings: (autoLaunch: Boolean, packageName: String) -> Unit,
    onSaveAutoStartOnBoot: (Boolean) -> Unit,
    onLaunchAdGuard: () -> Unit,
    onFinish: () -> Unit
) {
    BackHandler { onFinish() }

    var activeStep by remember { mutableIntStateOf(0) } // 0 = Profil, 1 = IPTV-Daten, 2 = TV & AdGuard
    var profileName by remember { mutableStateOf("") }
    var profilePin by remember { mutableStateOf("") }
    var selectedAvatarKey by remember { mutableStateOf("bear") }
    var useTextureView by remember(settings.useTextureView) { mutableStateOf(settings.useTextureView) }

    var iptvMode by remember { mutableStateOf("Xtream") } // Xtream, M3U, Stalker
    var providerName by remember { mutableStateOf("Mein IPTV") }
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUser by remember { mutableStateOf("") }
    var xtreamPass by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpgUrl by remember { mutableStateOf("") }
    var stalkerUrl by remember { mutableStateOf("") }
    var stalkerMac by remember { mutableStateOf("00:1A:79:") }

    var autoAdGuard by remember(settings.autoLaunchAdGuard) { mutableStateOf(settings.autoLaunchAdGuard) }
    var autoStartOnBoot by remember(settings.autoStartOnBoot) { mutableStateOf(settings.autoStartOnBoot) }

    val m3uFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportM3uFile(providerName.ifBlank { "Lokale M3U" }, uri)
        }
    }

    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(activeStep) {
        runCatching { primaryFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(HerthaAbyss.copy(alpha = 0.97f), HerthaNavy.copy(alpha = 0.98f), HerthaAbyss)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HerthaSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlexibleSplitBar(
                    minSplitWidth = 520.dp,
                    startContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.hometv_logo),
                                contentDescription = "HomeTV",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column {
                                Text(
                                    text = "HomeTV · Schnell-Konfiguration",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = "Profil anlegen, IPTV-Daten verbinden & Fire-TV-Optionen festlegen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HerthaSkyAccent
                                )
                            }
                        }
                    },
                    endContent = {
                        TvActionButton(
                            label = "Überspringen",
                            onClick = onFinish,
                            testTag = "wizard_skip_btn"
                        )
                    }
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvFilterChip(
                        label = "1. Profil erstellen",
                        selected = activeStep == 0,
                        icon = Icons.Default.Person,
                        onClick = { activeStep = 0 },
                        modifier = Modifier.focusRequester(primaryFocus),
                        testTag = "wizard_step_profile"
                    )
                    TvFilterChip(
                        label = "2. IPTV-Daten (${providers.size})",
                        selected = activeStep == 1,
                        icon = Icons.Default.LiveTv,
                        onClick = { activeStep = 1 },
                        testTag = "wizard_step_iptv"
                    )
                    TvFilterChip(
                        label = "3. Fire TV & AdGuard",
                        selected = activeStep == 2,
                        icon = Icons.Default.Settings,
                        onClick = { activeStep = 2 },
                        testTag = "wizard_step_system"
                    )
                }

                when (activeStep) {
                    0 -> {
                        Text(
                            text = "Vorhandene Profile: ${profiles.joinToString(", ") { it.name }.ifBlank { "Standard" }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = HerthaSkyAccent
                        )
                        OutlinedTextField(
                            value = profileName,
                            onValueChange = { profileName = it },
                            label = { Text("Neuer Profilname (z. B. Wohnzimmer, Familie)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = profilePin,
                            onValueChange = { profilePin = it.filter(Char::isDigit).take(6) },
                            label = { Text("Optionale Profil-PIN (Ziffern)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Lustiges Profilbild wählen:",
                            style = MaterialTheme.typography.labelLarge,
                            color = HerthaSkyAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileAvatars.all.forEach { avatar ->
                                val chosen = selectedAvatarKey == avatar.key
                                Surface(
                                    onClick = { selectedAvatarKey = avatar.key },
                                    shape = CircleShape,
                                    color = HerthaSurfaceElevated,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .border(
                                            width = if (chosen) 2.5.dp else 1.dp,
                                            color = if (chosen) HerthaWhite else HerthaTextMuted.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                ) {
                                    Image(
                                        painter = painterResource(avatar.drawableRes),
                                        contentDescription = avatar.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Fire TV TextureView-Modus (kein Standbild)", color = HerthaWhite)
                            Switch(checked = useTextureView, onCheckedChange = { useTextureView = it })
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "Profil anlegen",
                                icon = Icons.Default.Check,
                                selected = true,
                                onClick = {
                                    if (profileName.isNotBlank()) {
                                        onCreateProfile(profileName, profilePin, useTextureView, selectedAvatarKey)
                                        profileName = ""
                                        profilePin = ""
                                    }
                                    activeStep = 1
                                },
                                testTag = "wizard_create_profile_btn"
                            )
                            TvActionButton(
                                label = "Weiter zu IPTV-Daten →",
                                onClick = { activeStep = 1 },
                                testTag = "wizard_next_to_iptv_btn"
                            )
                        }
                    }

                    1 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Xtream", "M3U URL", "Stalker").forEach { mode ->
                                TvFilterChip(
                                    label = mode,
                                    selected = iptvMode == mode,
                                    onClick = { iptvMode = mode }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = providerName,
                            onValueChange = { providerName = it },
                            label = { Text("Anbieter-Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (iptvMode) {
                            "Xtream" -> {
                                OutlinedTextField(
                                    value = xtreamServer,
                                    onValueChange = { xtreamServer = it },
                                    label = { Text("Server-URL (http://server:port)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TvActionButton(
                                        label = "Xtream laden",
                                        icon = Icons.Default.Check,
                                        selected = true,
                                        onClick = {
                                            if (xtreamServer.isNotBlank() && xtreamUser.isNotBlank()) {
                                                onImportXtream(providerName, xtreamServer, xtreamUser, xtreamPass)
                                            }
                                        },
                                        testTag = "wizard_import_xtream_btn"
                                    )
                                    TvActionButton(
                                        label = "Weiter →",
                                        onClick = { activeStep = 2 }
                                    )
                                }
                            }

                            "M3U URL" -> {
                                OutlinedTextField(
                                    value = m3uUrl,
                                    onValueChange = { m3uUrl = it },
                                    label = { Text("M3U / M3U8 Playlist-URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = m3uEpgUrl,
                                    onValueChange = { m3uEpgUrl = it },
                                    label = { Text("Optional: XMLTV EPG-URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TvActionButton(
                                        label = "M3U importieren",
                                        icon = Icons.Default.Check,
                                        selected = true,
                                        onClick = {
                                            if (m3uUrl.isNotBlank()) {
                                                onImportM3uUrl(providerName, m3uUrl, m3uEpgUrl)
                                            }
                                        },
                                        testTag = "wizard_import_m3u_btn"
                                    )
                                    TvActionButton(
                                        label = "Datei wählen",
                                        icon = Icons.Default.FolderOpen,
                                        onClick = { m3uFilePicker.launch(arrayOf("*/*")) }
                                    )
                                    TvActionButton(
                                        label = "Weiter →",
                                        onClick = { activeStep = 2 }
                                    )
                                }
                            }

                            else -> {
                                OutlinedTextField(
                                    value = stalkerUrl,
                                    onValueChange = { stalkerUrl = it },
                                    label = { Text("Stalker Portal URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = stalkerMac,
                                    onValueChange = { stalkerMac = it },
                                    label = { Text("MAC-Adresse (00:1A:79:...)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TvActionButton(
                                        label = "Portal verbinden",
                                        icon = Icons.Default.Check,
                                        selected = true,
                                        onClick = {
                                            if (stalkerUrl.isNotBlank()) {
                                                onImportStalker(providerName, stalkerUrl, stalkerMac)
                                            }
                                        }
                                    )
                                    TvActionButton(
                                        label = "Weiter →",
                                        onClick = { activeStep = 2 }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = if (adGuardStatus.isVpnActive) {
                                "AdGuard / VPN ist verbunden."
                            } else {
                                "AdGuard / VPN aktuell getrennt oder nicht installiert."
                            },
                            color = if (adGuardStatus.isVpnActive) PitchEmerald else LiveRed,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AdGuard beim App-Start automatisch prüfen/starten", color = HerthaWhite, modifier = Modifier.weight(1f))
                            Switch(checked = autoAdGuard, onCheckedChange = { autoAdGuard = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("HomeTV beim Einschalten des Fire TV automatisch starten", color = HerthaWhite, modifier = Modifier.weight(1f))
                            Switch(checked = autoStartOnBoot, onCheckedChange = { autoStartOnBoot = it })
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "AdGuard öffnen",
                                icon = Icons.Default.Shield,
                                onClick = onLaunchAdGuard
                            )
                            TvActionButton(
                                label = "Speichern & Starten",
                                icon = Icons.Default.Check,
                                selected = true,
                                onClick = {
                                    onSaveAdGuardSettings(autoAdGuard, settings.adGuardPackageName)
                                    onSaveAutoStartOnBoot(autoStartOnBoot)
                                    onFinish()
                                },
                                testTag = "wizard_finish_btn"
                            )
                        }
                    }
                }
            }
        }
    }
}
