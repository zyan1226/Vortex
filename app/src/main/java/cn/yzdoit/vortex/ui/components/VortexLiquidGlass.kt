package cn.yzdoit.vortex.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import cn.yzdoit.vortex.ui.theme.vortexColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow

@Stable
class VortexOffscreenLayerBackdrop internal constructor(
    val backdrop: LayerBackdrop,
    internal val contentLayer: GraphicsLayer
)

@Composable
fun rememberOffscreenLayerBackdrop(
    backgroundColor: Color
): VortexOffscreenLayerBackdrop {
    val contentLayer = rememberGraphicsLayer()
    contentLayer.compositingStrategy = CompositingStrategy.Offscreen
    val backdrop = rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawLayer(contentLayer)
    }
    return remember(backdrop, contentLayer) {
        VortexOffscreenLayerBackdrop(
            backdrop = backdrop,
            contentLayer = contentLayer
        )
    }
}

fun Modifier.offscreenLayerBackdrop(state: VortexOffscreenLayerBackdrop): Modifier =
    this
        .layerBackdrop(state.backdrop)
        .drawWithContent {
            state.contentLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(state.contentLayer)
        }

enum class VortexGlassStyle {
    Dock,
    SearchBar,
    Chip,
    Control,
    Card,
    Notice
}

private data class VortexGlassSpec(
    val blurRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val depthEffect: Boolean,
    val shadowRadius: Dp,
    val shadowOffsetY: Dp,
    val shadowAlphaLight: Float,
    val shadowAlphaDark: Float
)

private fun VortexGlassStyle.spec(): VortexGlassSpec = when (this) {
    VortexGlassStyle.Dock -> VortexGlassSpec(
        blurRadius = 10.dp,
        refractionHeight = 16.dp,
        refractionAmount = 24.dp,
        depthEffect = true,
        shadowRadius = 20.dp,
        shadowOffsetY = 6.dp,
        shadowAlphaLight = 0.14f,
        shadowAlphaDark = 0.34f
    )
    VortexGlassStyle.SearchBar -> VortexGlassSpec(
        blurRadius = 14.dp,
        refractionHeight = 14.dp,
        refractionAmount = 22.dp,
        depthEffect = true,
        shadowRadius = 18.dp,
        shadowOffsetY = 5.dp,
        shadowAlphaLight = 0.13f,
        shadowAlphaDark = 0.32f
    )
    VortexGlassStyle.Chip -> VortexGlassSpec(
        blurRadius = 10.dp,
        refractionHeight = 7.dp,
        refractionAmount = 14.dp,
        depthEffect = false,
        shadowRadius = 12.dp,
        shadowOffsetY = 3.dp,
        shadowAlphaLight = 0.11f,
        shadowAlphaDark = 0.28f
    )
    VortexGlassStyle.Control -> VortexGlassSpec(
        blurRadius = 12.dp,
        refractionHeight = 11.dp,
        refractionAmount = 20.dp,
        depthEffect = true,
        shadowRadius = 16.dp,
        shadowOffsetY = 4.dp,
        shadowAlphaLight = 0.13f,
        shadowAlphaDark = 0.32f
    )
    VortexGlassStyle.Card -> VortexGlassSpec(
        blurRadius = 20.dp,
        refractionHeight = 16.dp,
        refractionAmount = 26.dp,
        depthEffect = true,
        shadowRadius = 24.dp,
        shadowOffsetY = 8.dp,
        shadowAlphaLight = 0.15f,
        shadowAlphaDark = 0.36f
    )
    VortexGlassStyle.Notice -> VortexGlassSpec(
        blurRadius = 12.dp,
        refractionHeight = 7.dp,
        refractionAmount = 14.dp,
        depthEffect = false,
        shadowRadius = 14.dp,
        shadowOffsetY = 4.dp,
        shadowAlphaLight = 0.18f,
        shadowAlphaDark = 0.32f
    )
}

@Composable
internal fun rememberSupportsLiquidBlur(): Boolean {
    val isInEditMode = LocalView.current.isInEditMode
    return remember(isInEditMode) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isInEditMode
    }
}

@Composable
internal fun rememberSupportsLiquidLens(): Boolean {
    val isInEditMode = LocalView.current.isInEditMode
    return remember(isInEditMode) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isInEditMode
    }
}

internal fun vortexGlassHighlight(
    isDark: Boolean,
    supportsLens: Boolean,
    alpha: Float = 1f
): Highlight {
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    return if (supportsLens) {
        val baseColor = if (isDark) {
            Color.White.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.72f)
        }
        Highlight(
            width = 0.75.dp,
            blurRadius = 0.5.dp,
            alpha = clampedAlpha,
            style = HighlightStyle.Default(color = baseColor)
        )
    } else {
        val baseColor = if (isDark) {
            Color.White.copy(alpha = 0.22f)
        } else {
            Color.White.copy(alpha = 0.65f)
        }
        Highlight(
            width = 0.75.dp,
            blurRadius = 0.dp,
            alpha = clampedAlpha,
            style = HighlightStyle.Plain(color = baseColor)
        )
    }
}

internal fun vortexGlassShadow(
    style: VortexGlassStyle,
    isDark: Boolean,
    alpha: Float = 1f
): Shadow {
    val spec = style.spec()
    val baseAlpha = if (isDark) spec.shadowAlphaDark else spec.shadowAlphaLight
    return Shadow(
        radius = spec.shadowRadius,
        offset = DpOffset(0.dp, spec.shadowOffsetY),
        color = Color.Black.copy(alpha = baseAlpha),
        alpha = alpha.coerceIn(0f, 1f)
    )
}

@Composable
internal fun vortexGlassSurfaceTint(
    style: VortexGlassStyle,
    supportsBlur: Boolean
): Color {
    val colors = MaterialTheme.vortexColors
    return when (style) {
        VortexGlassStyle.Dock -> when {
            colors.isDark && supportsBlur -> Color(0xFF141820).copy(alpha = 0.48f)
            colors.isDark -> Color(0xFF141820).copy(alpha = 0.88f)
            supportsBlur -> Color(0xFFFAFAFA).copy(alpha = 0.42f)
            else -> Color(0xFFFAFAFA).copy(alpha = 0.88f)
        }
        VortexGlassStyle.SearchBar -> when {
            colors.isDark && supportsBlur -> Color(0xFF161A22).copy(alpha = 0.56f)
            colors.isDark -> Color(0xFF161A22).copy(alpha = 0.90f)
            supportsBlur -> Color.White.copy(alpha = 0.54f)
            else -> Color.White.copy(alpha = 0.90f)
        }
        VortexGlassStyle.Chip -> when {
            colors.isDark && supportsBlur -> Color(0xFF161A22).copy(alpha = 0.54f)
            colors.isDark -> Color(0xFF161A22).copy(alpha = 0.88f)
            supportsBlur -> Color.White.copy(alpha = 0.52f)
            else -> Color.White.copy(alpha = 0.88f)
        }
        VortexGlassStyle.Control -> when {
            colors.isDark && supportsBlur -> Color(0xFF161A22).copy(alpha = 0.54f)
            colors.isDark -> Color(0xFF161A22).copy(alpha = 0.90f)
            supportsBlur -> Color.White.copy(alpha = 0.52f)
            else -> Color.White.copy(alpha = 0.90f)
        }
        VortexGlassStyle.Card -> when {
            colors.isDark && supportsBlur -> Color(0xFF141820).copy(alpha = 0.68f)
            colors.isDark -> Color(0xFF141820).copy(alpha = 0.94f)
            supportsBlur -> Color.White.copy(alpha = 0.66f)
            else -> Color.White.copy(alpha = 0.94f)
        }
        VortexGlassStyle.Notice -> colors.darkPill.copy(
            alpha = if (supportsBlur) 0.74f else 0.92f
        )
    }
}

fun Modifier.vortexLiquidGlass(
    backdrop: Backdrop,
    shape: () -> Shape,
    style: VortexGlassStyle,
    tintColor: Color = Color.Unspecified,
    highlightAlpha: Float = 1f,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null
): Modifier = composed {
    val isDark = MaterialTheme.vortexColors.isDark
    val supportsBlur = rememberSupportsLiquidBlur()
    val supportsLens = rememberSupportsLiquidLens()
    val spec = remember(style) { style.spec() }
    val baseSurfaceColor = vortexGlassSurfaceTint(style = style, supportsBlur = supportsBlur)
    val highlight = remember(isDark, supportsLens, highlightAlpha) {
        vortexGlassHighlight(isDark = isDark, supportsLens = supportsLens, alpha = highlightAlpha)
    }
    val shadow = remember(style, isDark) {
        vortexGlassShadow(style = style, isDark = isDark)
    }

    this.drawBackdrop(
        backdrop = backdrop,
        shape = shape,
        effects = {
            if (supportsBlur) {
                vibrancy()
                blur(spec.blurRadius.toPx())
            }
            if (supportsLens) {
                lens(
                    refractionHeight = spec.refractionHeight.toPx(),
                    refractionAmount = spec.refractionAmount.toPx(),
                    depthEffect = spec.depthEffect
                )
            }
        },
        highlight = { highlight },
        shadow = { shadow },
        layerBlock = layerBlock,
        onDrawSurface = {
            drawRect(baseSurfaceColor)
            if (tintColor.isSpecified) {
                drawRect(tintColor)
            }
        }
    )
}

@Composable
fun VortexGlassSurface(
    backdrop: Backdrop,
    shape: Shape,
    style: VortexGlassStyle,
    modifier: Modifier = Modifier,
    tintColor: Color = Color.Unspecified,
    highlightAlpha: Float = 1f,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.vortexLiquidGlass(
            backdrop = backdrop,
            shape = { shape },
            style = style,
            tintColor = tintColor,
            highlightAlpha = highlightAlpha
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun VortexGlassButton(
    backdrop: Backdrop,
    shape: Shape,
    style: VortexGlassStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tintColor: Color = Color.Unspecified,
    highlightAlpha: Float = 1f,
    pressedScale: Float = 0.96f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "glassButtonPressScale"
    )

    Box(
        modifier = modifier
            .vortexLiquidGlass(
                backdrop = backdrop,
                shape = { shape },
                style = style,
                tintColor = tintColor,
                highlightAlpha = highlightAlpha,
                layerBlock = {
                    scaleX = scale
                    scaleY = scale
                }
            )
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}
