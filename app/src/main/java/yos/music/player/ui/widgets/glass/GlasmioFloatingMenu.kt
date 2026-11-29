package com.lyricsflow.player.ui.widgets.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricsflow.player.code.utils.others.Vibrator
import com.lyricsflow.player.ui.theme.SFProDisplay
import com.lyricsflow.player.ui.theme.isLyricsFlowInDarkMode
import com.lyricsflow.player.ui.theme.withNight
import com.lyricsflow.player.ui.widgets.solarium.solariumLiquidGlass

/**
 * Glasmio-style iOS 27 floating menu ported from Glasmio's `GlasmioMenu` / `GlasmioContextMenu`.
 * Liquid glass panel with morph-scale entrance, continuous rounded corners, and grouped rows.
 */
@Composable
fun GlasmioFloatingMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    buttonPosition: Offset = Offset.Zero,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = isLyricsFlowInDarkMode()
    val panelColor = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.92f) else Color(0xFFF2F2F7).copy(alpha = 0.94f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

    var keepPopup by remember { mutableStateOf(false) }
    var showPopup by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) {
            keepPopup = true
            showPopup = true
        } else {
            showPopup = false
        }
    }

    if (!keepPopup) return

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopStart
    ) {
        Popup(
            onDismissRequest = { onExpandedChange(false) },
            properties = PopupProperties(focusable = true),
        ) {
            Box(
                Modifier
                    .padding(
                        top = buttonPosition.y.dp.plus(10.dp),
                        start = buttonPosition.x.dp
                    )
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = { onExpandedChange(false) }
                    ),
                contentAlignment = Alignment.TopStart
            ) {
                val animationSpec = spring(dampingRatio = 0.7f, stiffness = 340f, visibilityThreshold = 0.0001f)
                AnimatedVisibility(
                    modifier = Modifier.fillMaxWidth(),
                    visible = showPopup,
                    enter = fadeIn(animationSpec = animationSpec) + scaleIn(
                        initialScale = 0.88f,
                        animationSpec = animationSpec,
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    ),
                    exit = fadeOut(animationSpec = animationSpec) + scaleOut(
                        targetScale = 0.88f,
                        animationSpec = animationSpec,
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    )
                ) {
                    val shape = RoundedCornerShape(20.dp)
                    val shadowColor = Color.Black.copy(alpha = 0.22f)
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp, bottom = 12.dp)
                            .clip(shape)
                            .graphicsLayer {
                                this.shape = shape
                                this.shadowElevation = with(density) { 24.dp.toPx() }
                                this.spotShadowColor = shadowColor
                            },
                        contentAlignment = Alignment.TopStart
                    ) {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .clip(shape)
                                .solariumLiquidGlass(
                                    cornerRadius = 20.dp,
                                    surfaceTint = panelColor,
                                    borderStroke = BorderStroke(0.5.dp, borderColor),
                                    elevation = 24.dp
                                ),
                            color = Color.Transparent,
                            contentColor = Color.Black withNight Color.White
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                content()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Glasmio-style menu row: left icon + label + optional right chevron / trailing icon.
 * Matches `GlasmioMenuItem` geometry: 44dp height, continuous corner, icon + label.
 */
@Composable
fun GlasmioMenuItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    painter: androidx.compose.ui.graphics.painter.Painter? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val isDark = isLyricsFlowInDarkMode()
    val resolvedTint = tint ?: (Color.Black withNight Color.White)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                enabled = enabled,
                onClick = { if (enabled) { Vibrator.click(context); onClick() } },
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .background(Color.Transparent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }
            if (painter != null) {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                fontFamily = SFProDisplay,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            trailingIcon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = if (enabled) resolvedTint.copy(alpha = 0.6f) else resolvedTint.copy(alpha = 0.2f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Glasmio-style menu divider: thin separator between groups.
 */
@Composable
fun GlasmioMenuDivider() {
    val isDark = isLyricsFlowInDarkMode()
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp)
            .height(12.dp)
    )
}

/**
 * Glasmio-style labeled grouped section header inside a menu.
 */
@Composable
fun GlasmioMenuGroupHeader(label: String) {
    val isDark = isLyricsFlowInDarkMode()
    Text(
        text = label,
        fontFamily = SFProDisplay,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = (Color.Black withNight Color.White).copy(alpha = 0.5f),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth()
    )
}

/**
 * Backward-compatible wrapper so existing FloatingMenu call sites keep working.
 * Delegates to GlasmioFloatingMenu with Glasmio styling.
 */
@Composable
fun FloatingMenu(
    expandedLambda: () -> Boolean,
    expandedOnChanged: (Boolean) -> Unit,
    buttonPosition: Offset = Offset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(expandedLambda()) }
    LaunchedEffect(expandedLambda()) {
        expanded = expandedLambda()
    }
    GlasmioFloatingMenu(
        expanded = expanded,
        onExpandedChange = { expandedOnChanged(it) },
        buttonPosition = buttonPosition,
        content = { content() }
    )
}
