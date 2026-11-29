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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyricsflow.player.data.libraries.SettingsLibrary
import com.lyricsflow.player.ui.theme.isLyricsFlowInDarkMode
import com.lyricsflow.player.ui.widgets.glass.isGlassSupported

/**
 * Port of `variable-blur.js` from yourLyrics (`temp/yourlyrics/src/renderer/player/variable-blur.js`).
 *
 * Variable-radius Gaussian blur where blur intensity ramps continuously across the surface
 * along a direction vector (e.g. bottom-to-top for the artwork backdrop that stays sharp at
 * the cover and bleeds into full frost at the edges).
 *
 * Requires AGSL RuntimeShader (API 33+). Falls back to a standard fixed-radius blur below API 33.
 */
object VariableBlurShaders {

    const val VARIABLE_BLUR_SHADER = """
uniform shader content;

uniform float2 u_resolution;
uniform float2 u_direction;
uniform float u_minRadius;
uniform float u_maxRadius;
uniform float u_rampStart;
uniform float u_rampEnd;
uniform bool u_transparentBorder;

half4 main(float2 coord) {
    float2 halfSize = u_resolution * 0.5;
    float2 localUV = (coord - halfSize) / max(u_resolution, 0.001) + float2(0.5);

    float2 direction = normalize(u_direction);
    float projectionRange = abs(direction.x) + abs(direction.y);
    float position = projectionRange > 0.0
        ? dot(localUV - float2(0.5), direction) / projectionRange + 0.5
        : 0.5;

    float span = u_rampEnd - u_rampStart;
    float ramp = span > 0.000001
        ? clamp((position - u_rampStart) / span, 0.0, 1.0)
        : (position >= u_rampStart ? 1.0 : 0.0);

    // Smoothstep ease for radius so subpixel ramps don't show seams.
    float easedRamp = ramp * ramp * ramp * (ramp * (ramp * 6.0 - 15.0) + 10.0);
    float radius = mix(u_minRadius, u_maxRadius, easedRamp);

    if (radius < 0.25) {
        return content.eval(coord);
    }

    int loopRadius = max(1, int(ceil(radius * 2.0)));
    float sigma = max(radius * 0.5, 0.25);

    half4 colorSum = half4(0.0);
    float weightSum = 0.0;

    for (int i = -loopRadius; i <= loopRadius; ++i) {
        float offset = float(i);
        if (abs(offset) > radius * 2.0) continue;

        float weight = exp(-0.5 * offset * offset / (sigma * sigma));
        float2 sampleCoord = coord + u_direction * offset * 0.5;

        if (u_transparentBorder &&
            (sampleCoord.x < 0.0 || sampleCoord.x >= u_resolution.x ||
             sampleCoord.y < 0.0 || sampleCoord.y >= u_resolution.y)) {
            continue;
        }

        colorSum += content.eval(sampleCoord) * half(weight);
        weightSum += weight;
    }

    return colorSum / max(weightSum, 0.0001);
}
"""
}

@Composable
fun Modifier.variableBlur(
    direction: Pair<Float, Float> = (0f to 1f),
    minRadius: Dp = 0.dp,
    maxRadius: Dp = 24.dp,
    rampStart: Float = 0f,
    rampEnd: Float = 1f,
    transparentBorder: Boolean = true,
    surfaceTint: Color? = null,
    shape: Shape = RoundedCornerShape(28.dp)
): Modifier {
    val density = LocalDensity.current
    val isDark = isLyricsFlowInDarkMode()
    val glassSupported = isGlassSupported() && SettingsLibrary.BarBlurEffect

    val tint = surfaceTint ?: if (isDark) Color(0xFF1E1E22).copy(alpha = 0.52f) else Color(0xFFF4F4F8).copy(alpha = 0.62f)
    val stroke = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.45f)
    )

    if (!glassSupported || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
            .clip(shape)
            .background(tint)
            .border(stroke, shape)
    }

    val shader = remember(direction, minRadius, maxRadius, rampStart, rampEnd, transparentBorder) {
        RuntimeShader(VariableBlurShaders.VARIABLE_BLUR_SHADER)
    }

    return this
        .graphicsLayer {
            clip = true
            this.shape = shape

            shader.setFloatUniform("u_resolution", size.width, size.height)
            shader.setFloatUniform("u_direction", direction.first, direction.second)
            shader.setFloatUniform("u_minRadius", with(density) { minRadius.toPx() }.coerceAtLeast(0.5f))
            shader.setFloatUniform("u_maxRadius", with(density) { maxRadius.toPx() }.coerceAtLeast(0.5f))
            shader.setFloatUniform("u_rampStart", rampStart)
            shader.setFloatUniform("u_rampEnd", rampEnd)
            shader.setFloatUniform("u_transparentBorder", if (transparentBorder) 1f else 0f)

            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }
        .background(tint)
        .border(stroke, shape)
}
