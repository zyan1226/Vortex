package cn.yzdoit.vortex.ui.components

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import cn.yzdoit.vortex.R
import cn.yzdoit.vortex.ui.theme.tabular
import cn.yzdoit.vortex.ui.theme.vortexColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun rememberReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view.isInEditMode) {
        if (view.isInEditMode) {
            false
        } else {
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            }.getOrDefault(false)
        }
    }
}

private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun VortexSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = MaterialTheme.vortexColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                ),
                color = colors.textSecondary
            )
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = colors.pillSurface
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ).tabular(),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (trailing != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing
            )
        }
    }
}

@Composable
fun VortexCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = MaterialTheme.vortexColors.cardSurface,
    borderColor: Color = MaterialTheme.vortexColors.borderSubtle,
    shadowElevation: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.vortexColors
    val border = if (shadowElevation == 0.dp || colors.isDark) {
        BorderStroke(1.dp, borderColor)
    } else {
        null
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = border,
        shadowElevation = shadowElevation,
        tonalElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun VortexIconTile(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.vortexColors.pillSurface,
    iconTint: Color = MaterialTheme.vortexColors.textSecondary,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 11.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun VortexCircleIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    containerColor: Color = MaterialTheme.vortexColors.cardSurface,
    borderColor: Color = MaterialTheme.vortexColors.borderSubtle,
    iconTint: Color = MaterialTheme.vortexColors.textPrimary,
    shadowElevation: Dp = 0.dp,
    showBadgeDot: Boolean = false,
    badgeColor: Color = MaterialTheme.vortexColors.statusAmber
) {
    val colors = MaterialTheme.vortexColors
    val interactionSource = remember { MutableInteractionSource() }
    val border = if (shadowElevation == 0.dp || colors.isDark) {
        BorderStroke(1.dp, borderColor)
    } else {
        null
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(size)) {
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = containerColor,
                border = border,
                shadowElevation = shadowElevation,
                tonalElevation = 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = contentDescription,
                        tint = iconTint,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(1.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.5.dp, colors.canvas, CircleShape)
                )
            }
        }
    }
}

@Composable
fun VortexPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    enabled: Boolean = true,
    shadowElevation: Dp = 0.dp,
    @DrawableRes leadingIconRes: Int? = null
) {
    val colors = MaterialTheme.vortexColors
    val interactionSource = remember { MutableInteractionSource() }
    val backgroundColor by animateColorAsState(
        targetValue = if (enabled) colors.brandBlue else colors.pillSurface,
        animationSpec = tween(durationMillis = 180),
        label = "primaryBtnBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) colors.onBrandBlue else colors.textMuted,
        animationSpec = tween(durationMillis = 180),
        label = "primaryBtnFg"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(height)
            .pressScale(interactionSource, enabled = enabled),
        shape = CircleShape,
        color = backgroundColor,
        shadowElevation = if (enabled) shadowElevation else 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIconRes != null) {
                Icon(
                    painter = painterResource(id = leadingIconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VortexSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    enabled: Boolean = true,
    shadowElevation: Dp = 0.dp,
    containerColor: Color = MaterialTheme.vortexColors.cardSurface,
    contentColor: Color = MaterialTheme.vortexColors.textPrimary,
    borderColor: Color = MaterialTheme.vortexColors.borderSubtle,
    @DrawableRes leadingIconRes: Int? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(durationMillis = 180),
        label = "secondaryBtnBg"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = if (enabled) contentColor else MaterialTheme.vortexColors.textMuted,
        animationSpec = tween(durationMillis = 180),
        label = "secondaryBtnFg"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(height)
            .pressScale(interactionSource, enabled = enabled),
        shape = CircleShape,
        color = animatedContainerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (enabled) shadowElevation else 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIconRes != null) {
                Icon(
                    painter = painterResource(id = leadingIconRes),
                    contentDescription = null,
                    tint = animatedContentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = animatedContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VortexCompactActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIconRes: Int? = null,
    containerColor: Color = MaterialTheme.vortexColors.cardSurface,
    contentColor: Color = MaterialTheme.vortexColors.textPrimary,
    borderColor: Color = MaterialTheme.vortexColors.borderSubtle,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(durationMillis = 160),
        label = "chipBg"
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) contentColor else MaterialTheme.vortexColors.textMuted,
        animationSpec = tween(durationMillis = 160),
        label = "chipFg"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource, enabled = enabled, pressedScale = 0.96f),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = animatedBg,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            modifier = Modifier.heightIn(min = 32.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIconRes != null) {
                    Icon(
                        painter = painterResource(id = leadingIconRes),
                        contentDescription = null,
                        tint = animatedFg,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = animatedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun VortexInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    monospace: Boolean = true,
    showClearButton: Boolean = true
) {
    val colors = MaterialTheme.vortexColors
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val clickInteractionSource = remember { MutableInteractionSource() }

    val hasError = !errorText.isNullOrBlank()
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) colors.cardSurface else colors.pillSurface,
        animationSpec = tween(durationMillis = 160),
        label = "inputBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            hasError -> colors.statusRed
            isFocused -> colors.brandBlue
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputBorder"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            hasError -> colors.statusRed
            isFocused -> colors.brandBlue
            else -> colors.textSecondary
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputLabel"
    )
    val borderWidth = if (hasError || isFocused) 1.5.dp else 1.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.padding(start = 2.dp)
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(
                    interactionSource = clickInteractionSource,
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = if (showClearButton) 6.dp else 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = if (monospace) {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace
                                ).tabular()
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = if (monospace) {
                            MaterialTheme.typography.bodyLarge.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Monospace
                            ).tabular()
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        cursorBrush = SolidColor(if (hasError) colors.statusRed else colors.brandBlue),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }

                if (showClearButton) {
                    AnimatedVisibility(
                        visible = isFocused && value.isNotEmpty(),
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(100))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onValueChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close),
                                contentDescription = "清除$label",
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
        if (hasError) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.statusRed,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
fun VortexStatusDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 7.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun VortexPulsingStatusDot(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val shouldAnimate = isPulsing && !reduceMotion

    Box(
        modifier = modifier.size(size * 2),
        contentAlignment = Alignment.Center
    ) {
        if (shouldAnimate) {
            val infiniteTransition = rememberInfiniteTransition(label = "statusDotPulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseScale"
            )
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseAlpha"
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun VortexBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Vortex",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = 1.65f, scaleY = 1.65f)
        )
    }
}

data class VortexBottomNavItem(
    val id: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val showActiveDot: Boolean = false
)

@Composable
fun VortexBottomNavBar(
    items: List<VortexBottomNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop()
) {
    if (items.isEmpty()) return

    val colors = MaterialTheme.vortexColors
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val reduceMotion = rememberReduceMotionEnabled()
    val supportsBlur = rememberSupportsLiquidBlur()
    val supportsLens = rememberSupportsLiquidLens()
    val animationScope = rememberCoroutineScope()

    val pillWidth = (112.dp * items.size + 10.dp).coerceAtMost(560.dp)
    val selectedIndex = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val latestItems by rememberUpdatedState(items)
    val latestOnSelect by rememberUpdatedState(onSelect)

    val dockSurfaceColor = vortexGlassSurfaceTint(
        style = VortexGlassStyle.Dock,
        supportsBlur = supportsBlur
    )
    val dockHighlight = remember(colors.isDark, supportsLens) {
        vortexGlassHighlight(isDark = colors.isDark, supportsLens = supportsLens, alpha = 1f)
    }
    val dockShadow = remember(colors.isDark) {
        vortexGlassShadow(style = VortexGlassStyle.Dock, isDark = colors.isDark)
    }
    val activePillTintOverlay = remember(colors.isDark) {
        if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)
    }
    val activeDotBorderColor = if (colors.isDark) Color(0xFF161A22) else Color(0xFFFAFAFA)

    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    val valueAnimation = remember { Animatable(selectedIndex.toFloat()) }
    val pressProgressAnimation = remember { Animatable(0f) }
    val offsetAnimation = remember { Animatable(0f) }
    val velocityAnimation = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, items.size) {
        val clampedTarget = selectedIndex.toFloat().coerceIn(0f, (items.size - 1).coerceAtLeast(0).toFloat())
        if (!isDragging) {
            if (reduceMotion) {
                valueAnimation.snapTo(clampedTarget)
            } else {
                valueAnimation.animateTo(
                    targetValue = clampedTarget,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .width(pillWidth)
                .height(62.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val horizontalPaddingPx = with(density) { 4.dp.toPx() }
            val tabWidthPx = ((maxWidthPx - horizontalPaddingPx * 2f) / items.size).coerceAtLeast(1f)
            val tabWidth = with(density) { tabWidthPx.toDp() }

            val panelOffset by remember(density, maxWidthPx, reduceMotion) {
                derivedStateOf {
                    if (reduceMotion) {
                        0f
                    } else {
                        val fraction = (offsetAnimation.value / maxWidthPx).fastCoerceIn(-1f, 1f)
                        with(density) {
                            4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                        }
                    }
                }
            }

            // Layer 1: Base visible Liquid Glass capsule + inactive tabs (selectable for tap & a11y)
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = panelOffset
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            if (supportsBlur) {
                                vibrancy()
                                blur(10.dp.toPx())
                            }
                            if (supportsLens) {
                                lens(
                                    refractionHeight = 16.dp.toPx(),
                                    refractionAmount = 24.dp.toPx(),
                                    depthEffect = true
                                )
                            }
                        },
                        highlight = { dockHighlight },
                        shadow = { dockShadow },
                        layerBlock = {
                            if (!reduceMotion && size.width > 0f) {
                                val progress = pressProgressAnimation.value
                                val scale = lerp(1f, 1f + 10.dp.toPx() / size.width, progress)
                                scaleX = scale
                                scaleY = scale
                            }
                        },
                        onDrawSurface = {
                            drawRect(dockSurfaceColor)
                        }
                    )
                    .height(62.dp)
                    .fillMaxWidth()
                    .padding(4.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selectedId
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { latestOnSelect(item.id) }
                            )
                            .pressScale(interactionSource, pressedScale = 0.95f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(width = 28.dp, height = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = item.iconRes),
                                    contentDescription = item.label,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (item.showActiveDot) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(colors.statusGreen)
                                            .border(1.5.dp, activeDotBorderColor, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Layer 2: Hidden accented tabs capture layer for the refracting active lens
            Row(
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer {
                        translationX = panelOffset
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            val progress = pressProgressAnimation.value
                            if (supportsBlur) {
                                vibrancy()
                                blur(10.dp.toPx())
                            }
                            if (supportsLens && progress > 0.01f) {
                                lens(
                                    refractionHeight = 16.dp.toPx() * progress,
                                    refractionAmount = 24.dp.toPx() * progress,
                                    depthEffect = true
                                )
                            }
                        },
                        highlight = {
                            val progress = pressProgressAnimation.value
                            if (progress > 0.01f) {
                                dockHighlight.copy(alpha = progress)
                            } else {
                                null
                            }
                        },
                        shadow = null,
                        onDrawSurface = {
                            drawRect(dockSurfaceColor)
                            drawRect(activePillTintOverlay)
                        }
                    )
                    .height(54.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(width = 28.dp, height = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = item.iconRes),
                                    contentDescription = null,
                                    tint = colors.brandBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.brandBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Layer 3: Sliding active Liquid Glass lens with press & drag physics
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        val value = valueAnimation.value
                        translationX = if (isLtr) {
                            value * tabWidthPx + panelOffset
                        } else {
                            size.width - (value + 1f) * tabWidthPx + panelOffset
                        }
                    }
                    .pointerInput(items.size, tabWidthPx, isLtr, reduceMotion) {
                        if (items.size <= 1) return@pointerInput
                        val maxIndex = (items.size - 1).toFloat()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            isDragging = true
                            if (!reduceMotion) {
                                animationScope.launch {
                                    pressProgressAnimation.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f)
                                    )
                                }
                            }

                            var moved = false
                            horizontalDrag(down.id) { change ->
                                val dragAmount = change.positionChange().x
                                if (dragAmount != 0f) {
                                    moved = true
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val deltaIndex = dragAmount / tabWidthPx * if (isLtr) 1f else -1f
                                    val nextVal = (valueAnimation.value + deltaIndex).fastCoerceIn(0f, maxIndex)
                                    val vx = velocityTracker.calculateVelocity().x / tabWidthPx
                                    animationScope.launch {
                                        valueAnimation.snapTo(nextVal)
                                        if (!reduceMotion) {
                                            offsetAnimation.snapTo(offsetAnimation.value + dragAmount)
                                            velocityAnimation.snapTo(vx.fastCoerceIn(-12f, 12f))
                                        }
                                    }
                                }
                            }

                            val targetIndex = valueAnimation.value
                                .fastRoundToInt()
                                .fastCoerceIn(0, items.lastIndex)
                            isDragging = false

                            animationScope.launch {
                                if (reduceMotion) {
                                    valueAnimation.snapTo(targetIndex.toFloat())
                                    pressProgressAnimation.snapTo(0f)
                                    offsetAnimation.snapTo(0f)
                                    velocityAnimation.snapTo(0f)
                                } else {
                                    launch {
                                        valueAnimation.animateTo(
                                            targetValue = targetIndex.toFloat(),
                                            animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f)
                                        )
                                    }
                                    launch {
                                        pressProgressAnimation.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f)
                                        )
                                    }
                                    launch {
                                        offsetAnimation.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 1f, stiffness = 300f)
                                        )
                                    }
                                    launch {
                                        velocityAnimation.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
                                        )
                                    }
                                }
                            }

                            if (moved) {
                                latestOnSelect(latestItems[targetIndex].id)
                            }
                        }
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { CircleShape },
                        effects = {
                            if (supportsLens) {
                                val p = pressProgressAnimation.value
                                lens(
                                    refractionHeight = lerp(4f, 10f, p).dp.toPx(),
                                    refractionAmount = lerp(6f, 16f, p).dp.toPx(),
                                    depthEffect = false,
                                    chromaticAberration = p > 0.05f
                                )
                            }
                        },
                        highlight = {
                            val p = pressProgressAnimation.value
                            if (supportsLens) {
                                Highlight(
                                    width = 0.75.dp,
                                    blurRadius = 0.5.dp,
                                    alpha = lerp(0.55f, 1f, p),
                                    style = HighlightStyle.Default(
                                        color = Color.White.copy(
                                            alpha = if (colors.isDark) 0.44f else 0.78f
                                        )
                                    )
                                )
                            } else {
                                Highlight(
                                    width = 0.75.dp,
                                    blurRadius = 0.dp,
                                    alpha = lerp(0.45f, 0.9f, p),
                                    style = HighlightStyle.Plain(
                                        color = Color.White.copy(
                                            alpha = if (colors.isDark) 0.24f else 0.70f
                                        )
                                    )
                                )
                            }
                        },
                        shadow = {
                            val p = pressProgressAnimation.value
                            Shadow(
                                radius = lerp(8f, 16f, p).dp,
                                offset = DpOffset(0.dp, lerp(2f, 4f, p).dp),
                                color = Color.Black.copy(alpha = if (colors.isDark) 0.28f else 0.10f),
                                alpha = lerp(0.4f, 1f, p)
                            )
                        },
                        innerShadow = {
                            val p = pressProgressAnimation.value
                            if (supportsBlur && p > 0.01f) {
                                InnerShadow(
                                    radius = (8f * p).dp,
                                    alpha = p
                                )
                            } else {
                                null
                            }
                        },
                        layerBlock = {
                            if (!reduceMotion) {
                                val p = pressProgressAnimation.value
                                val pressScale = lerp(1f, 1.12f, p)
                                val velocity = velocityAnimation.value / 10f
                                scaleX = pressScale / (1f - (velocity * 0.6f).fastCoerceIn(-0.18f, 0.18f))
                                scaleY = pressScale * (1f - (velocity * 0.2f).fastCoerceIn(-0.12f, 0.12f))
                            }
                        },
                        onDrawSurface = {
                            val p = pressProgressAnimation.value
                            val baseTint = if (colors.isDark) {
                                Color.White.copy(alpha = 0.07f)
                            } else {
                                Color.Black.copy(alpha = 0.05f)
                            }
                            drawRect(baseTint, alpha = 1f - p * 0.7f)
                        }
                    )
                    .width(tabWidth)
                    .height(54.dp)
            )
        }
    }
}
