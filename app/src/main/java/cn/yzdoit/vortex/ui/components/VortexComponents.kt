package cn.yzdoit.vortex.ui.components

import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.yzdoit.vortex.R
import cn.yzdoit.vortex.ui.theme.tabular
import cn.yzdoit.vortex.ui.theme.vortexColors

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
    backdropLayer: GraphicsLayer? = null,
    backdropRootOffset: Offset = Offset.Zero,
    backdropInvalidation: () -> Int = { 0 }
) {
    if (items.isEmpty()) return

    val colors = MaterialTheme.vortexColors
    val density = LocalDensity.current
    val isInEditMode = LocalView.current.isInEditMode
    val reduceMotion = rememberReduceMotionEnabled()
    val useLiveBlur = backdropLayer != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !isInEditMode

    var pillRootOffset by remember { mutableStateOf(Offset.Unspecified) }

    val pillWidth = (112.dp * items.size + 10.dp).coerceAtMost(560.dp)
    val blurRadiusPx = remember(density) { with(density) { 24.dp.toPx() } }

    val selectedIndex = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val indicatorFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.78f, stiffness = 420f)
        },
        label = "glassNavIndicator"
    )

    val glassBaseColor = when {
        colors.isDark && useLiveBlur -> Color(0xFF1C2028).copy(alpha = 0.64f)
        colors.isDark -> Color(0xFF181C24).copy(alpha = 0.82f)
        useLiveBlur -> Color(0xFFFDFEFF).copy(alpha = 0.66f)
        else -> Color(0xFFFBFCFE).copy(alpha = 0.84f)
    }

    val glassSheenBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.14f),
                0.42f to Color.White.copy(alpha = 0.04f),
                1f to Color.Black.copy(alpha = 0.16f)
            )
        } else {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.58f),
                0.45f to Color.White.copy(alpha = 0.14f),
                1f to Color(0xFFCBD5E1).copy(alpha = 0.16f)
            )
        }
    }

    val rimBorderBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.28f),
                0.5f to Color.White.copy(alpha = 0.10f),
                1f to Color.White.copy(alpha = 0.18f)
            )
        } else {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.94f),
                0.55f to Color.White.copy(alpha = 0.42f),
                1f to Color(0xFF0F172A).copy(alpha = 0.10f)
            )
        }
    }

    val activeLensBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.16f),
                1f to Color.White.copy(alpha = 0.09f)
            )
        } else {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.92f),
                1f to Color(0xFFF1F5FB).copy(alpha = 0.78f)
            )
        }
    }

    val activeLensBorderBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.28f),
                1f to Color.White.copy(alpha = 0.08f)
            )
        } else {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.98f),
                1f to Color(0xFF0F172A).copy(alpha = 0.06f)
            )
        }
    }

    val dockAmbientShadow = if (colors.isDark) Color(0x66000000) else Color(0x140F172A)
    val dockSpotShadow = if (colors.isDark) Color(0x80000000) else Color(0x220F172A)
    val lensAmbientShadow = if (colors.isDark) Color.Transparent else Color(0x0D0F172A)
    val lensSpotShadow = if (colors.isDark) Color.Transparent else Color(0x1A2866C8)
    val activeDotBorderColor = if (colors.isDark) {
        Color(0xFF1C2028)
    } else {
        Color(0xFFFDFEFF)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(60.dp)
                .onGloballyPositioned { pillRootOffset = it.positionInRoot() }
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = dockAmbientShadow,
                    spotColor = dockSpotShadow
                )
                .clip(CircleShape)
        ) {
            // Layer 1: Live GPU backdrop blur (API 31+ over Compose content only)
            if (useLiveBlur) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = BlurEffect(blurRadiusPx, blurRadiusPx, TileMode.Clamp)
                            clip = true
                            shape = CircleShape
                        }
                        .drawBehind {
                            backdropInvalidation()
                            if (backdropLayer.size.width > 0 &&
                                backdropLayer.size.height > 0 &&
                                pillRootOffset != Offset.Unspecified
                            ) {
                                val delta = pillRootOffset - backdropRootOffset
                                translate(left = -delta.x, top = -delta.y) {
                                    drawLayer(backdropLayer)
                                }
                            }
                        }
                )
            }

            // Layer 2 & 3: Translucent glass tint + Liquid Glass specular sheen
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glassBaseColor)
                    .background(glassSheenBrush)
            )

            // Interactive track with spring-animated sliding glass active lens
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val tabWidth = maxWidth / items.size
                val tabWidthPx = with(density) { tabWidth.toPx() }

                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = indicatorFraction * tabWidthPx
                        }
                        .shadow(
                            elevation = if (colors.isDark) 0.dp else 2.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = lensAmbientShadow,
                            spotColor = lensSpotShadow
                        )
                        .clip(CircleShape)
                        .background(activeLensBrush)
                        .border(0.75.dp, activeLensBorderBrush, CircleShape)
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        val interactionSource = remember { MutableInteractionSource() }
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) colors.brandBlue else colors.textSecondary,
                            animationSpec = tween(durationMillis = 180),
                            label = "glassNavContentColor"
                        )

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
                                    onClick = { onSelect(item.id) }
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
                                        tint = contentColor,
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
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Layer 4: Outer luminous specular rim border
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(1.dp, rimBorderBrush, CircleShape)
            )
        }
    }
}
