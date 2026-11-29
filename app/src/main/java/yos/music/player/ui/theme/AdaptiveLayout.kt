package com.lyricsflow.player.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AdaptiveWindowInfo(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val isTablet: Boolean,
    val isLandscape: Boolean,
    val horizontalPadding: Dp,
    val topBarHeight: Dp,
    val miniPlayerBottomOffset: Dp
) {
    val isMobile: Boolean get() = !isTablet
}

val LocalAdaptiveWindowInfo = staticCompositionLocalOf {
    AdaptiveWindowInfo(
        screenWidthDp = 390,
        screenHeightDp = 844,
        isTablet = false,
        isLandscape = false,
        horizontalPadding = 16.dp,
        topBarHeight = 56.dp,
        miniPlayerBottomOffset = 70.dp
    )
}

@Composable
fun ProvideAdaptiveWindowInfo(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val width = config.screenWidthDp
    val height = config.screenHeightDp
    val isLandscape = width > height
    // Tablet threshold: width >= 600dp (standard Android/iPad breakpoint)
    val isTablet = width >= 600

    val info = AdaptiveWindowInfo(
        screenWidthDp = width,
        screenHeightDp = height,
        isTablet = isTablet,
        isLandscape = isLandscape,
        horizontalPadding = if (isTablet) 32.dp else 16.dp,
        topBarHeight = if (isTablet) 64.dp else 56.dp,
        miniPlayerBottomOffset = if (isTablet) 24.dp else 70.dp
    )

    CompositionLocalProvider(LocalAdaptiveWindowInfo provides info) {
        content()
    }
}
