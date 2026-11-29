package com.lyricsflow.player.ui.widgets.solarium

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyricsflow.player.data.libraries.SettingsLibrary
import com.lyricsflow.player.ui.theme.isLyricsFlowInDarkMode
import com.lyricsflow.player.ui.widgets.glass.isGlassSupported

/**
 * Compose modifier applying Solarium Liquid Glass optics ported from yourLyrics
 * to Android Compose surfaces (e.g. tablet player controls, floating pills, lyrics toggle).
 */
@Composable
fun Modifier.solariumLiquidGlass(
    cornerRadius: Dp = 28.dp,
    optics: SolariumGlassOptics = SolariumGlassOptics(cornerRadius = cornerRadius.value),
    surfaceTint: Color? = null,
    borderStroke: BorderStroke? = null,
    elevation: Dp = 8.dp
): Modifier {
    val density = LocalDensity.current
    val isDark = isLyricsFlowInDarkMode()
    val blurEnabled = SettingsLibrary.BarBlurEffect
    val glassSupported = isGlassSupported() && blurEnabled

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val resolvedTint = surfaceTint ?: if (isDark) {
        Color(0xFF1E1E22).copy(alpha = 0.52f)
    } else {
        Color(0xFFF4F4F8).copy(alpha = 0.62f)
    }

    val resolvedBorder = borderStroke ?: BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.45f)
    )

    if (!glassSupported || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        // Fallback for Android < 13 or reduced effects
        return this
            .shadow(elevation, shape)
            .clip(shape)
            .background(resolvedTint)
            .border(resolvedBorder, shape)
    }

    val shader = remember { RuntimeShader(SolariumShaders.SOLARIUM_LIQUID_GLASS_SHADER) }

    return this
        .shadow(elevation, shape)
        .graphicsLayer {
            clip = true
            this.shape = shape

            val uniforms = optics.resolveUniforms(size, density.density)
            shader.setFloatUniform("u_resolution", uniforms.resolution[0], uniforms.resolution[1])
            shader.setFloatUniform("u_contentsScale", uniforms.contentsScale)
            shader.setFloatUniform("u_cornerRadius", uniforms.cornerRadius)
            shader.setFloatUniform("u_cornerRoundnessExponent", uniforms.cornerExponent)
            shader.setFloatUniform("u_innerRefractionAmount", uniforms.innerRefractionAmount)
            shader.setFloatUniform("u_innerRefractionInverseHeight", uniforms.innerRefractionInverseHeight)
            shader.setFloatUniform("u_aberrationAmount", uniforms.aberrationAmount)
            shader.setFloatUniform("u_keyDirection", uniforms.keyDirection[0], uniforms.keyDirection[1])
            shader.setFloatUniform("u_keyHeight", uniforms.keyHeight)
            shader.setFloatUniform("u_keySpread", uniforms.keySpread)
            shader.setFloatUniform("u_keyAmount", uniforms.keyAmount)
            shader.setFloatUniform("u_groupOpacity", uniforms.groupOpacity)

            val cm = uniforms.faceColorMatrix
            shader.setFloatUniform("u_faceCM0", cm[0], cm[1], cm[2], cm[3])
            shader.setFloatUniform("u_faceCM1", cm[4], cm[5], cm[6], cm[7])
            shader.setFloatUniform("u_faceCM2", cm[8], cm[9], cm[10], cm[11])

            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }
        .background(resolvedTint)
        .border(resolvedBorder, shape)
}
