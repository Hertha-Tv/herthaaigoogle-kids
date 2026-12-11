package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.UserProfileEntity
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.components.TvKeyboardDialog
import com.example.ui.components.TvPinPad
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.components.ProfileAvatars

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePickerOverlay(
    profiles: List<UserProfileEntity>,
    onSelectProfile: (UserProfileEntity) -> Unit,
    onCreateProfile: (name: String, pin: String, useTextureView: Boolean, avatarKey: String, defaultLanguage: String) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateForm by remember(profiles.isEmpty()) { mutableStateOf(profiles.isEmpty()) }
    var newName by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newDefaultLanguage by remember { mutableStateOf("Alle") }
    var newTextureView by remember { mutableStateOf(true) }
    var showNameKeyboard by remember { mutableStateOf(false) }
    var selectedAvatarKey by remember { mutableStateOf("bear") }

    var pinChallengeProfile by remember { mutableStateOf<UserProfileEntity?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    val firstProfileFocus = remember { FocusRequester() }

    BackHandler {
        if (pinChallengeProfile == null && profiles.isNotEmpty()) {
            onDismiss()
        }
    }

    LaunchedEffect(profiles.size, showCreateForm, pinChallengeProfile) {
        if (!showCreateForm && pinChallengeProfile == null && profiles.isNotEmpty()) {
            runCatching { firstProfileFocus.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HerthaAbyss, HerthaNavy, HerthaAbyss)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.hometv_logo),
                    contentDescription = "HomeTV",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Text(
                    text = "HomeTV",
                    style = MaterialTheme.typography.displaySmall,
                    color = HerthaWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Wer schaut gerade?",
                style = MaterialTheme.typography.headlineSmall,
                color = HerthaTextMuted
            )
            Spacer(modifier = Modifier.height(28.dp))

            when {
                pinChallengeProfile != null -> {
                    val target = pinChallengeProfile!!
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HerthaSurface,
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "PIN für ${target.name}",
                                style = MaterialTheme.typography.titleLarge,
                                color = HerthaWhite
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Profil-PIN mit der Fernbedienung eingeben",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TvPinPad(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it.filter(Char::isDigit).take(6)
                                    pinError = false
                                },
                                onConfirm = {
                                    if (pinInput == target.pinCode) {
                                        pinChallengeProfile = null
                                        onSelectProfile(target)
                                    } else {
                                        pinError = true
                                    }
                                }
                            )
                            if (pinError) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Falsche PIN",
                                    color = LiveRed,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TvActionButton(
                                    label = "Abbrechen",
                                    onClick = {
                                        pinChallengeProfile = null
                                        pinInput = ""
                                    }
                                )
                                TvActionButton(
                                    label = "Entsperren",
                                    selected = true,
                                    onClick = {
                                        if (pinInput == target.pinCode) {
                                            pinChallengeProfile = null
                                            onSelectProfile(target)
                                        } else {
                                            pinError = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                showCreateForm -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HerthaSurface,
                        modifier = Modifier.widthIn(max = 480.dp)
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text(
                                text = "Neues TV-Profil anlegen",
                                style = MaterialTheme.typography.titleLarge,
                                color = HerthaWhite
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Profilname",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TvActionButton(
                                label = newName.ifBlank { "Profilname eingeben (z.B. Wohnzimmer, Gast)" },
                                icon = Icons.Default.Edit,
                                selected = newName.isNotBlank(),
                                onClick = { showNameKeyboard = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (showNameKeyboard) {
                                TvKeyboardDialog(
                                    initialValue = newName,
                                    label = "Profilname",
                                    maxLength = 24,
                                    onDone = { newName = it; showNameKeyboard = false },
                                    onCancel = { showNameKeyboard = false }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Optionaler PIN-Schutz",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TvPinPad(
                                value = newPin,
                                onValueChange = { newPin = it.filter(Char::isDigit).take(6) },
                                keySize = 52.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Standard-Sprache:",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvFilterChip(label = "🌍 Alle", selected = newDefaultLanguage == "Alle", onClick = { newDefaultLanguage = "Alle" })
                                TvFilterChip(label = "🇩🇪 Deutsch", selected = newDefaultLanguage == "Deutsch", onClick = { newDefaultLanguage = "Deutsch" })
                                TvFilterChip(label = "🇵🇱 Polnisch", selected = newDefaultLanguage == "Polnisch", onClick = { newDefaultLanguage = "Polnisch" })
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Lustiges Profilbild wählen:",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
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
                                            .size(54.dp)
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
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Fire-TV TextureView verwenden",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = HerthaWhite
                                )
                                Switch(
                                    checked = newTextureView,
                                    onCheckedChange = { newTextureView = it }
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TvActionButton(
                                    label = "Zurück",
                                    onClick = { showCreateForm = false }
                                )
                                TvActionButton(
                                    label = "Profil speichern",
                                    icon = Icons.Default.Check,
                                    selected = true,
                                    onClick = {
                                        if (newName.isNotBlank()) {
                                            onCreateProfile(newName, newPin, newTextureView, selectedAvatarKey, newDefaultLanguage)
                                            newName = ""
                                            newPin = ""
                                            newDefaultLanguage = "Alle"
                                            showCreateForm = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                else -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        profiles.forEachIndexed { index, profile ->
                            TvFocusCard(
                                onClick = {
                                    if (profile.pinCode.isNotBlank()) {
                                        pinChallengeProfile = profile
                                        pinInput = ""
                                        pinError = false
                                    } else {
                                        onSelectProfile(profile)
                                    }
                                },
                                modifier = Modifier
                                    .width(156.dp)
                                    .then(if (index == 0) Modifier.focusRequester(firstProfileFocus) else Modifier),
                                testTag = "profile_card_${profile.id}"
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(68.dp),
                                        contentAlignment = Alignment.BottomEnd
                                    ) {
                                        Image(
                                            painter = painterResource(ProfileAvatars.drawableForKey(profile.avatarKey)),
                                            contentDescription = profile.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .border(2.dp, Color(profile.avatarColorHex), CircleShape)
                                        )
                                        if (profile.pinCode.isNotBlank()) {
                                            Surface(
                                                color = HerthaAbyss,
                                                shape = CircleShape,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = "PIN-geschützt",
                                                    tint = HerthaWhite,
                                                    modifier = Modifier.padding(4.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (profile.isActive) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Aktiv",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HerthaRoyalBlue
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        onClick = { onDeleteProfile(profile.id) },
                                        color = LiveRed.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Löschen",
                                                tint = LiveRed,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Löschen",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveRed
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TvFocusCard(
                            onClick = { showCreateForm = true },
                            modifier = Modifier.width(156.dp),
                            containerColor = HerthaSurfaceElevated,
                            testTag = "add_profile_button"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(HerthaSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Neues Profil",
                                        tint = HerthaWhite,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Neues Profil",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
