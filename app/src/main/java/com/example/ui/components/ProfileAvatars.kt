package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaWhite

data class FunnyAvatarOption(
    val key: String,
    val label: String,
    @DrawableRes val drawableRes: Int
)

object ProfileAvatars {
    val all: List<FunnyAvatarOption> = listOf(
        FunnyAvatarOption("bear", "Kino-Bär", R.drawable.img_avatar_bear),
        FunnyAvatarOption("cat", "Zocker-Katze", R.drawable.img_avatar_cat),
        FunnyAvatarOption("pug", "Schock-Mops", R.drawable.img_avatar_pug),
        FunnyAvatarOption("alien", "Popcorn-Alien", R.drawable.img_avatar_alien),
        FunnyAvatarOption("robot", "TV-Roboter", R.drawable.img_avatar_robot)
    )

    @DrawableRes
    fun drawableForKey(key: String?): Int {
        return all.firstOrNull { it.key.equals(key, ignoreCase = true) }?.drawableRes
            ?: R.drawable.img_avatar_bear
    }

    fun randomKey(): String = all.random().key
}

/**
 * Compact image-only profile avatar button (no name, no "Profile" label).
 */
@Composable
fun ProfileAvatarBadge(
    avatarKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String = "Profilbild",
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = spring(),
        label = "avatarScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HerthaWhite else HerthaFocusGlow.copy(alpha = 0.75f),
        label = "avatarBorder"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(size)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
                .onFocusChanged { isFocused = it.isFocused }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyUp &&
                        (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                    ) {
                        onClick()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, color = HerthaFocusGlow),
                    role = Role.Button,
                    onClick = onClick
                )
                .focusable(),
            shape = CircleShape,
            color = HerthaSurface,
            border = BorderStroke(if (isFocused) 2.dp else 1.5.dp, borderColor),
            shadowElevation = if (isFocused) 8.dp else 2.dp
        ) {
            Image(
                painter = painterResource(ProfileAvatars.drawableForKey(avatarKey)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}
