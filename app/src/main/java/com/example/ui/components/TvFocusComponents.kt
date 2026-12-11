package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceBright
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite

/**
 * Single-target Fire TV / D-Pad + Touch focusable card.
 * Uses subtle elevation + glowing gradient outline with zIndex isolation so neighboring items never overlap.
 */
@Composable
fun TvFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    containerColor: Color = HerthaSurface,
    focusedContainerColor: Color = HerthaSurfaceElevated,
    shape: Shape = RoundedCornerShape(18.dp),
    focusScale: Float = 1.015f,
    content: @Composable ColumnScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1f,
        animationSpec = spring(),
        label = "tvCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) focusedContainerColor else containerColor,
        label = "tvCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HerthaFocusGlow else HerthaBorderSubtle.copy(alpha = 0.75f),
        label = "tvCardBorder"
    )
    val borderWidth: Dp = if (isFocused) 2.dp else 1.dp

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                indication = ripple(color = HerthaFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable(),
        shape = shape,
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isFocused) 10.dp else 3.dp,
        shadowElevation = if (isFocused) 12.dp else 2.dp
    ) {
        Column(content = { content(isFocused) })
    }
}

/**
 * Fully flexible Fire TV / Touch button that avoids overlap & truncation across compact and wide screens.
 */
@Composable
fun TvActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accentColor: Color = HerthaRoyalBlue,
    compact: Boolean = false,
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isFocused -> 1.05f
            else -> 1f
        },
        animationSpec = spring(),
        label = "tvButtonScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isPressed -> HerthaElectricBlue
            isFocused && selected -> HerthaElectricBlue
            isFocused -> HerthaSurfaceBright
            selected -> accentColor
            else -> HerthaSurfaceElevated.copy(alpha = 0.92f)
        },
        label = "tvButtonBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HerthaWhite else if (selected) HerthaFocusGlow else HerthaBorderSubtle,
        label = "tvButtonBorder"
    )

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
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
                interactionSource = interactionSource,
                indication = ripple(color = HerthaFocusGlow),
                role = Role.Button,
                onClick = onClick
            )
            .focusable()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isFocused || selected) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 9.dp else 11.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (label.isBlank()) "Aktion" else null,
                    tint = HerthaWhite,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                if (label.isNotBlank()) {
                    Spacer(modifier = Modifier.width(7.dp))
                }
            }
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = HerthaWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
fun TvFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isFocused -> 1.05f
            else -> 1f
        },
        animationSpec = spring(),
        label = "chipScale"
    )
    val bg by animateColorAsState(
        targetValue = when {
            selected -> HerthaRoyalBlue
            isPressed || isFocused -> HerthaSurfaceBright
            else -> HerthaSurfaceElevated
        },
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isFocused -> HerthaWhite
            selected -> HerthaFocusGlow
            else -> HerthaBorderSubtle
        },
        label = "chipBorder"
    )

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 42.dp)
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
                interactionSource = interactionSource,
                indication = ripple(color = HerthaFocusGlow),
                role = Role.Tab,
                onClick = onClick
            )
            .focusable()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, border),
        tonalElevation = if (selected || isFocused) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HerthaWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = HerthaWhite,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
fun SectionTitleRow(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val wideHeader = maxWidth >= 540.dp
        if (wideHeader || actionLabel == null || onActionClick == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 24.dp)
                            .background(
                                Brush.verticalGradient(listOf(HerthaFocusGlow, HerthaRoyalBlue)),
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = HerthaWhite
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HerthaTextMuted
                            )
                        }
                    }
                }
                if (actionLabel != null && onActionClick != null) {
                    TvActionButton(
                        label = actionLabel,
                        onClick = onActionClick
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 24.dp)
                            .background(
                                Brush.verticalGradient(listOf(HerthaFocusGlow, HerthaRoyalBlue)),
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = HerthaWhite
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HerthaTextMuted
                            )
                        }
                    }
                }
                TvActionButton(
                    label = actionLabel,
                    onClick = onActionClick
                )
            }
        }
    }
}

/**
 * Responsive split layout: side-by-side (left weighted, right sized cleanly) on wide screens,
 * stacked vertically on narrow screens so buttons and titles never overlap or clip.
 */
@Composable
fun FlexibleSplitBar(
    modifier: Modifier = Modifier,
    minSplitWidth: Dp = 540.dp,
    startContent: @Composable () -> Unit,
    endContent: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= minSplitWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) { startContent() }
                endContent()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                startContent()
                endContent()
            }
        }
    }
}

/**
 * Animated HomeTV startup splash screen ("Startbild mit Logo").
 * Can be skipped immediately via D-Pad OK / Tap.
 */
@Composable
fun HomeTvSplashOverlay(
    onDismiss: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "splashPulse")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .clickable { onDismiss() }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_hometv_splash),
            contentDescription = "HomeTV Startbild",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.72f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            HerthaRoyalBlue.copy(alpha = 0.22f),
                            HerthaAbyss.copy(alpha = 0.72f),
                            HerthaAbyss.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = HerthaNavy.copy(alpha = 0.75f),
                border = BorderStroke(1.5.dp, HerthaFocusGlow.copy(alpha = glowAlpha)),
                shadowElevation = 24.dp
            ) {
                Image(
                    painter = painterResource(R.drawable.hometv_family_logo),
                    contentDescription = "HomeTV Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(124.dp)
                        .clip(RoundedCornerShape(28.dp))
                )
            }

            Text(
                text = "HomeTV",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 42.sp,
                    letterSpacing = (-0.8).sp
                ),
                color = HerthaWhite,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Smart IPTV · Mediathek · YouTube · Live DVR",
                style = MaterialTheme.typography.titleMedium,
                color = HerthaSkyAccent
            )

            LinearProgressIndicator(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = HerthaFocusGlow,
                trackColor = HerthaSurfaceElevated
            )

            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = HerthaTextMuted
            )
        }
    }
}
