package com.smarak.uniland.feature.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import com.smarak.core.common.IslandDisplayState
import com.smarak.core.common.IslandThemeMode
import com.smarak.core.common.UnilandSettings
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniMotion
import com.smarak.core.rust.UnilandNative
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IslandOverlayContent(
    settings: UnilandSettings,
    primary: IslandActivityItem?,
    secondary: IslandActivityItem?,
    allActivities: List<IslandActivityItem>,
    displayState: IslandDisplayState,
    powerSaveActive: Boolean,
    onDisplayStateChange: (IslandDisplayState) -> Unit,
    onRequestFocusable: (Boolean) -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMediaOutput: () -> Unit,
    onOpenApp: (IslandActivityItem) -> Unit,
    onDismiss: (String) -> Unit,
    onQuickReply: (String, String) -> Boolean,
    onAction: (String, String) -> Unit,
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    var isReplying by remember { mutableStateOf(false) }

    val activeItem = remember(allActivities, primary, selectedIdx) {
        if (allActivities.isEmpty()) primary
        else allActivities[selectedIdx.coerceIn(0, allActivities.lastIndex)]
    }

    // Event-driven state transition (never polls when idle!)
    LaunchedEffect(primary?.id, secondary?.id, isReplying) {
        if (isReplying) return@LaunchedEffect
        if (displayState == IslandDisplayState.EXPANDED && primary != null) return@LaunchedEffect
        val target = when {
            primary == null -> IslandDisplayState.IDLE
            secondary != null -> IslandDisplayState.SPLIT_DUAL
            else -> IslandDisplayState.COMPACT
        }
        onDisplayStateChange(target)
    }

    // Release focus whenever collapsed or reply closes
    LaunchedEffect(displayState, isReplying) {
        onRequestFocusable(displayState == IslandDisplayState.EXPANDED && isReplying)
    }

    // Auto-hide transient device status after configurable delay
    LaunchedEffect(primary?.id, settings.autoHideDelaySeconds) {
        if (primary?.type == IslandActivityType.DEVICE_STATUS && settings.autoHideDelaySeconds > 0) {
            delay(settings.autoHideDelaySeconds * 1000L)
            onDismiss(primary.id)
        }
    }

    val accent = UniDesign.colors.accent
    val (surfaceColor, borderColor, contentPrimary, contentSecondary) = remember(
        settings.themeMode,
        settings.customOpacity,
        accent,
    ) {
        when (settings.themeMode) {
            IslandThemeMode.PURE_BLACK_OLED -> IslandPalette(
                bg = Color.Black.copy(alpha = settings.customOpacity),
                border = Color.White.copy(alpha = 0.14f),
                fg = Color.White,
                fgMuted = Color(0xFFB5BDCB),
            )
            IslandThemeMode.RETRO_DARK -> IslandPalette(
                bg = Color(0xFF17130E).copy(alpha = settings.customOpacity),
                border = Color(0xFFF59E0B).copy(alpha = 0.35f),
                fg = Color(0xFFFFF1D6),
                fgMuted = Color(0xFFD6B982),
            )
            IslandThemeMode.FROSTED_GLASS -> IslandPalette(
                bg = Color(0xFF151923).copy(alpha = (settings.customOpacity * 0.78f).coerceAtLeast(0.55f)),
                border = Color.White.copy(alpha = 0.24f),
                fg = Color.White,
                fgMuted = Color(0xFFC5CEE0),
            )
            IslandThemeMode.DYNAMIC_MATERIAL_YOU -> IslandPalette(
                bg = Color(0xFF0E131D).copy(alpha = settings.customOpacity),
                border = accent.copy(alpha = 0.45f),
                fg = Color.White,
                fgMuted = Color(0xFFBFD1EC),
            )
        }
    }

    val animSpeed = settings.shared.animationSpeed
    val cornerDp = settings.cornerRadiusDp.dp

    if (displayState == IslandDisplayState.IDLE || activeItem == null) {
        // Minimal invisible/ambient idle pill around punch-hole with zero background animation
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(cornerDp))
                .background(Color.Black.copy(alpha = 0.01f))
                .clickable { onDisplayStateChange(IslandDisplayState.COMPACT) },
        )
        return
    }

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .animateContentSize(
                animationSpec = if (powerSaveActive) {
                    UniMotion.smoothTween(160, animSpeed)
                } else {
                    UniMotion.bouncySpring(animSpeed)
                },
            )
            .pointerInput(settings.dragToReposition) {
                if (settings.dragToReposition && displayState != IslandDisplayState.EXPANDED) {
                    detectDragGestures { _, dragAmount ->
                        onDragDelta(dragAmount.x / density, dragAmount.y / density)
                    }
                }
            },
    ) {
        Surface(
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(if (displayState == IslandDisplayState.EXPANDED) 30.dp else cornerDp),
            shadowElevation = if (displayState == IslandDisplayState.EXPANDED) 18.dp else 6.dp,
            modifier = Modifier
                .combinedClickable(
                    onClick = {
                        if (displayState == IslandDisplayState.EXPANDED) {
                            isReplying = false
                            onDisplayStateChange(
                                if (secondary != null) IslandDisplayState.SPLIT_DUAL
                                else IslandDisplayState.COMPACT,
                            )
                        } else {
                            onDisplayStateChange(IslandDisplayState.EXPANDED)
                        }
                    },
                    onLongClick = { onOpenApp(activeItem) },
                )
                .pointerInput(allActivities.size, displayState) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (allActivities.size > 1 && dragAmount < -18f) {
                            selectedIdx = (selectedIdx + 1) % allActivities.size
                        } else if (allActivities.size > 1 && dragAmount > 18f) {
                            selectedIdx = if (selectedIdx == 0) allActivities.lastIndex else selectedIdx - 1
                        }
                    }
                }
                .pointerInput(displayState, activeItem.id) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 20f && displayState != IslandDisplayState.EXPANDED) {
                            onDisplayStateChange(IslandDisplayState.EXPANDED)
                        } else if (dragAmount < -22f) {
                            if (displayState == IslandDisplayState.EXPANDED) {
                                isReplying = false
                                onDisplayStateChange(
                                    if (secondary != null) IslandDisplayState.SPLIT_DUAL
                                    else IslandDisplayState.COMPACT,
                                )
                            } else if (activeItem.type == IslandActivityType.NOTIFICATION ||
                                activeItem.type == IslandActivityType.DEVICE_STATUS
                            ) {
                                onDismiss(activeItem.id)
                            }
                        }
                    }
                },
        ) {
            AnimatedContent(
                targetState = displayState == IslandDisplayState.EXPANDED,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "islandState",
            ) { expanded ->
                if (!expanded) {
                    CompactPillContent(
                        item = activeItem,
                        settings = settings,
                        fg = contentPrimary,
                        fgMuted = contentSecondary,
                        powerSaveActive = powerSaveActive,
                    )
                } else {
                    ExpandedCardContent(
                        item = activeItem,
                        fg = contentPrimary,
                        fgMuted = contentSecondary,
                        powerSaveActive = powerSaveActive,
                        isReplying = isReplying,
                        onToggleReply = { isReplying = it },
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrev = onMediaPrev,
                        onMediaSeek = onMediaSeek,
                        onOpenMediaOutput = onOpenMediaOutput,
                        onOpenApp = { onOpenApp(activeItem) },
                        onDismiss = {
                            isReplying = false
                            onDismiss(activeItem.id)
                            onDisplayStateChange(IslandDisplayState.IDLE)
                        },
                        onQuickReply = { text ->
                            val ok = onQuickReply(activeItem.id, text)
                            isReplying = false
                            ok
                        },
                        onAction = { actionId -> onAction(activeItem.id, actionId) },
                    )
                }
            }
        }

        // Split Dual-Island Secondary Circular Bubble
        if (displayState == IslandDisplayState.SPLIT_DUAL && secondary != null) {
            Spacer(Modifier.width(settings.secondaryBubbleOffsetDp.dp))
            Surface(
                color = surfaceColor,
                border = BorderStroke(1.dp, borderColor),
                shape = CircleShape,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(settings.pillHeightDp.dp.coerceIn(32.dp, 46.dp))
                    .clickable {
                        val idx = allActivities.indexOfFirst { it.id == secondary.id }
                        if (idx >= 0) selectedIdx = idx
                        onDisplayStateChange(IslandDisplayState.EXPANDED)
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = activityIcon(secondary.type),
                        contentDescription = secondary.title,
                        tint = activityTint(secondary.type),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPillContent(
    item: IslandActivityItem,
    settings: UnilandSettings,
    fg: Color,
    fgMuted: Color,
    powerSaveActive: Boolean,
) {
    val label = remember(item.type, item.title, item.subtitle, item.progress, item.startTimeMs) {
        when (item.type) {
            IslandActivityType.CHARGING -> item.subtitle
            IslandActivityType.DOWNLOAD -> item.progress?.let { "${(it * 100).toInt()}%" } ?: "…"
            IslandActivityType.CALL -> "Call"
            IslandActivityType.CAMERA_RECORDING -> "REC"
            else -> item.title.take(10)
        }
    }
    val targetWidth = UnilandNative.pillWidthDp(
        baseWidthDp = settings.pillWidthDp,
        charCount = label.length,
        hasSecondaryIcon = item.type == IslandActivityType.MEDIA,
    ).dp

    Row(
        modifier = Modifier
            .widthIn(min = 112.dp, max = targetWidth)
            .height(settings.pillHeightDp.dp.coerceIn(30.dp, 48.dp))
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Leading thumbnail or icon
        if (item.artwork != null) {
            Image(
                bitmap = item.artwork!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = activityIcon(item.type),
                contentDescription = null,
                tint = activityTint(item.type),
                modifier = Modifier.size(17.dp),
            )
        }

        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))

        if (item.type == IslandActivityType.MEDIA) {
            RustWaveformBars(
                playing = item.isPlaying && !powerSaveActive,
                color = UniDesign.colors.accent,
                barCount = 4,
            )
        } else if (item.type == IslandActivityType.CALL || item.type == IslandActivityType.CAMERA_RECORDING) {
            LiveElapsedChip(startTimeMs = item.startTimeMs, color = activityTint(item.type))
        } else if (item.progress != null) {
            Text(
                text = "${(item.progress!! * 100).toInt()}%",
                color = fgMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ExpandedCardContent(
    item: IslandActivityItem,
    fg: Color,
    fgMuted: Color,
    powerSaveActive: Boolean,
    isReplying: Boolean,
    onToggleReply: (Boolean) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMediaOutput: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onQuickReply: (String) -> Boolean,
    onAction: (String) -> Unit,
) {
    var replyText by remember { mutableStateOf("") }
    var sliderPos by remember(item.positionMs, item.durationMs) {
        mutableFloatStateOf(
            if (item.durationMs > 0) (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f) else 0f,
        )
    }

    Column(
        modifier = Modifier
            .width(344.dp)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.artwork != null) {
                Image(
                    bitmap = item.artwork!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenApp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(activityTint(item.type).copy(alpha = 0.2f))
                        .clickable(onClick = onOpenApp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = activityIcon(item.type),
                        contentDescription = null,
                        tint = activityTint(item.type),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenApp)) {
                Text(
                    text = item.title,
                    color = fg,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        color = fgMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.type == IslandActivityType.MEDIA) {
                RustWaveformBars(
                    playing = item.isPlaying && !powerSaveActive,
                    color = UniDesign.colors.accent,
                    barCount = 5,
                )
            } else {
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = fgMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Media controls & scrubber
        if (item.type == IslandActivityType.MEDIA) {
            Spacer(Modifier.height(10.dp))
            if (item.durationMs > 0) {
                Slider(
                    value = sliderPos,
                    onValueChange = { sliderPos = it },
                    onValueChangeFinished = {
                        if (item.canSeek) onMediaSeek((sliderPos * item.durationMs).toLong())
                    },
                    enabled = item.canSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = fg,
                        activeTrackColor = UniDesign.colors.accent,
                        inactiveTrackColor = fg.copy(alpha = 0.2f),
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = UnilandNative.formatDuration((sliderPos * item.durationMs).toLong()),
                        color = fgMuted,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = UnilandNative.formatDuration(item.durationMs),
                        color = fgMuted,
                        fontSize = 11.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMediaPrev) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = fg)
                }
                Surface(
                    shape = CircleShape,
                    color = UniDesign.colors.accent,
                    modifier = Modifier.size(46.dp),
                    onClick = onMediaPlayPause,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (item.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Color.White,
                        )
                    }
                }
                IconButton(onClick = onMediaNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = fg)
                }
                IconButton(onClick = onOpenMediaOutput) {
                    Icon(Icons.Rounded.SpeakerGroup, contentDescription = "Audio output", tint = fgMuted)
                }
            }
        }

        // Progress bar for downloads / charging
        if (item.type != IslandActivityType.MEDIA && item.progress != null) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { item.progress!!.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = activityTint(item.type),
                trackColor = fg.copy(alpha = 0.16f),
            )
        }

        // Notification actions & inline RemoteInput quick reply
        if (item.actions.isNotEmpty() || item.canQuickReply) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item.actions.forEach { act ->
                    Surface(
                        color = if (act.isReply) UniDesign.colors.accent else fg.copy(alpha = 0.14f),
                        shape = CircleShape,
                        onClick = {
                            if (act.isReply) onToggleReply(!isReplying)
                            else onAction(act.id)
                        },
                    ) {
                        Text(
                            text = act.label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (isReplying && item.canQuickReply) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("Quick reply…", color = fgMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = fg,
                        unfocusedTextColor = fg,
                        focusedBorderColor = UniDesign.colors.accent,
                        unfocusedBorderColor = fg.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = UniDesign.colors.accent,
                    modifier = Modifier.size(42.dp),
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onQuickReply(replyText)
                            replyText = ""
                        }
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RustWaveformBars(
    playing: Boolean,
    color: Color,
    barCount: Int,
) {
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "wave")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
        p
    } else 0f

    val bars = UnilandNative.waveform(phase, barCount, playing, 0.92f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp),
    ) {
        bars.forEach { amp ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * amp).dp.coerceAtLeast(3.dp))
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun LiveElapsedChip(startTimeMs: Long, color: Color) {
    var elapsed by remember(startTimeMs) {
        mutableLongStateOf((System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L))
    }
    LaunchedEffect(startTimeMs) {
        while (true) {
            delay(1000L)
            elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        }
    }
    Text(
        text = UnilandNative.formatDuration(elapsed),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )
}

private data class IslandPalette(
    val bg: Color,
    val border: Color,
    val fg: Color,
    val fgMuted: Color,
)

private fun activityIcon(type: IslandActivityType): ImageVector = when (type) {
    IslandActivityType.CALL -> Icons.Rounded.Call
    IslandActivityType.TIMER -> Icons.Rounded.Timer
    IslandActivityType.ALARM -> Icons.Rounded.Alarm
    IslandActivityType.CAMERA_RECORDING -> Icons.Rounded.Videocam
    IslandActivityType.MEDIA -> Icons.Rounded.GraphicEq
    IslandActivityType.DOWNLOAD -> Icons.Rounded.Download
    IslandActivityType.CHARGING -> Icons.Rounded.BatteryChargingFull
    IslandActivityType.NOTIFICATION, IslandActivityType.DEVICE_STATUS, IslandActivityType.IDLE ->
        Icons.Rounded.Notifications
}

private fun activityTint(type: IslandActivityType): Color = when (type) {
    IslandActivityType.CALL -> Color(0xFF10B981)
    IslandActivityType.TIMER -> Color(0xFFF59E0B)
    IslandActivityType.ALARM -> Color(0xFFFF6B57)
    IslandActivityType.CAMERA_RECORDING -> Color(0xFFEF4444)
    IslandActivityType.MEDIA -> Color(0xFF38BDF8)
    IslandActivityType.DOWNLOAD -> Color(0xFF8B5CF6)
    IslandActivityType.CHARGING -> Color(0xFF22C55E)
    else -> Color(0xFF60A5FA)
}
