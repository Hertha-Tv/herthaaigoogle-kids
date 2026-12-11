package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.data.preferences.LocalReduceAnimations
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
    val reduceAnimations = LocalReduceAnimations.current
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reduceAnimations) focusScale else 1f,
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) focusedContainerColor else containerColor,
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HerthaFocusGlow else HerthaBorderSubtle.copy(alpha = 0.75f),
        animationSpec = if (reduceAnimations) snap() else spring(),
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
    val reduceAnimations = LocalReduceAnimations.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            reduceAnimations -> 1f
            isPressed -> 0.96f
            isFocused -> 1.05f
            else -> 1f
        },
        animationSpec = if (reduceAnimations) snap() else spring(),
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
        animationSpec = if (reduceAnimations) snap() else spring(),
        label = "tvButtonBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HerthaWhite else if (selected) HerthaFocusGlow else HerthaBorderSubtle,
        animationSpec = if (reduceAnimations) snap() else spring(),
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

/** QR code dialog (e.g. for the phone-based setup server). */
@Composable
fun TvQrDialog(url: String, title: String, hint: String, onClose: () -> Unit) {
    val bitmap = remember(url) {
        runCatching {
            val size = 512
            val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, size, size)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bmp.asImageBitmap()
        }.getOrNull()
    }
    BackHandler { onClose() }
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(20.dp), color = HerthaSurface) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = HerthaWhite, fontWeight = FontWeight.Bold)
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "QR-Code",
                        modifier = Modifier.size(260.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    )
                }
                Text(url, style = MaterialTheme.typography.bodyMedium, color = HerthaSkyAccent)
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                TvActionButton(label = "Schließen", selected = true, onClick = onClose)
            }
        }
    }
}

/**
 * D-pad friendly PIN pad for Fire TV: on-screen digit grid (1-9, delete, 0, OK),
 * because Fire TV remotes have no keyboard for text fields. Also accepts
 * hardware number keys when a keyboard is attached.
 */
@Composable
fun TvPinPad(
    value: String,
    onValueChange: (String) -> Unit,
    maxLength: Int = 6,
    onConfirm: (() -> Unit)? = null,
    keySize: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val firstKeyFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstKeyFocus.requestFocus() } }

    fun digitPressed(digit: String) {
        if (value.length < maxLength) onValueChange(value + digit)
    }

    Column(
        modifier = modifier.onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) {
                false
            } else {
                val digit = when (event.key) {
                    Key.One -> "1"
                    Key.Two -> "2"
                    Key.Three -> "3"
                    Key.Four -> "4"
                    Key.Five -> "5"
                    Key.Six -> "6"
                    Key.Seven -> "7"
                    Key.Eight -> "8"
                    Key.Nine -> "9"
                    Key.Zero -> "0"
                    else -> null
                }
                when {
                    digit != null -> {
                        digitPressed(digit)
                        true
                    }
                    event.key == Key.Backspace -> {
                        onValueChange(value.dropLast(1))
                        true
                    }
                    event.key == Key.Enter || event.key == Key.DirectionCenter -> {
                        onConfirm?.invoke()
                        true
                    }
                    else -> false
                }
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(maxLength) { index ->
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (index < value.length) HerthaWhite else HerthaTextMuted.copy(alpha = 0.35f))
                )
            }
        }
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("DEL", "0", "OK")
        )
        rows.forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { colIndex, key ->
                    TvPinKey(
                        label = key,
                        size = keySize,
                        modifier = if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstKeyFocus) else Modifier,
                        onClick = {
                            when (key) {
                                "DEL" -> onValueChange(value.dropLast(1))
                                "OK" -> onConfirm?.invoke()
                                else -> digitPressed(key)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvPinKey(label: String, size: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .size(size)
            .onFocusChanged { focused = it.isFocused }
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
        shape = RoundedCornerShape(14.dp),
        color = if (focused) HerthaSurfaceElevated else HerthaSurface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) HerthaFocusGlow else HerthaBorderSubtle.copy(alpha = 0.75f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (label) {
                "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Löschen", tint = HerthaWhite, modifier = Modifier.size(22.dp))
                "OK" -> Icon(Icons.Default.Check, contentDescription = "Bestätigen", tint = HerthaWhite, modifier = Modifier.size(24.dp))
                else -> Text(label, style = MaterialTheme.typography.titleLarge, color = HerthaWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * D-pad on-screen keyboard for text entry on Fire TV (search, profile names):
 * letter grid plus space/delete/confirm keys, a shift toggle and hardware
 * keyboard support (letters, space, backspace and enter).
 */
@Composable
fun TvKeyboardDialog(
    initialValue: String = "",
    label: String = "",
    maxLength: Int = 40,
    onDone: (String) -> Unit,
    onCancel: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    var shifted by remember { mutableStateOf(true) }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    BackHandler { onCancel() }

    val rows = if (shifted) {
        listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    } else {
        listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm")
    }

    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = HerthaSurface,
            modifier = Modifier.widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (label.isNotBlank()) {
                    Text(label, style = MaterialTheme.typography.titleLarge, color = HerthaWhite, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HerthaAbyss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = text.ifBlank { "…" },
                        style = MaterialTheme.typography.titleMedium,
                        color = HerthaWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                rows.forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEachIndexed { colIndex, ch ->
                            TvKeyboardKey(
                                label = ch.toString(),
                                width = 56.dp,
                                modifier = if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstFocus) else Modifier,
                                onClick = { if (text.length < maxLength) text += ch }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TvKeyboardKey(label = if (shifted) "abc" else "ABC", width = 80.dp) { shifted = !shifted }
                    TvKeyboardKey(label = "Leertaste", width = 200.dp) { if (text.length < maxLength) text += " " }
                    TvKeyboardKey(label = "DEL", width = 80.dp, isDelete = true) { text = text.dropLast(1) }
                    TvKeyboardKey(label = "OK", width = 76.dp, isConfirm = true) { onDone(text.trim()) }
                    TvKeyboardKey(label = "Abbrechen", width = 120.dp) { onCancel() }
                }
            }
        }
    }
}

@Composable
private fun TvKeyboardKey(
    label: String,
    width: Dp,
    modifier: Modifier = Modifier,
    isDelete: Boolean = false,
    isConfirm: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .width(width)
            .height(52.dp)
            .onFocusChanged { focused = it.isFocused }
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
        shape = RoundedCornerShape(10.dp),
        color = if (focused) HerthaSurfaceElevated else HerthaSurface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) HerthaFocusGlow else HerthaBorderSubtle.copy(alpha = 0.75f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                isDelete -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Löschen", tint = HerthaWhite, modifier = Modifier.size(22.dp))
                isConfirm -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = "Bestätigen", tint = HerthaWhite, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OK", style = MaterialTheme.typography.titleMedium, color = HerthaWhite, fontWeight = FontWeight.Bold)
                }
                else -> Text(label, style = MaterialTheme.typography.titleMedium, color = HerthaWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}
