package com.lyricsflow.player.ui.widgets.solarium

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/**
 * Port of `resolveGlassOptics` from yourLyrics `src/renderer/solarium/glass-optics.js`.
 * Resolves high-level material properties (thickness, refractiveIndex, glare, dispersion)
 * into concrete shader parameters for the Solarium AGSL RuntimeShader pipeline.
 */
data class SolariumGlassOptics(
    val thickness: Float = 20f,
    val refractiveIndex: Float = 1.52f,
    val glareAngle: Float = 0.7853982f, // 45 degrees
    val glareIntensity: Float = 0.35f,
    val glareDistanceRange: Float = 14f,
    val glareAngleConvergence: Float = 0.85f,
    val glareEdgeSharpness: Float = 0.8f,
    val fresnelIntensity: Float = 0.22f,
    val fresnelDistanceRange: Float = 12f,
    val dispersionStrength: Float = 0.18f,
    val tint: Color = Color.Transparent,
    val saturation: Float = 1.0f,
    val brightness: Float = 1.0f,
    val blurRadius: Float = 8f,
    val cornerRadius: Float = 28f,
    val cornerRoundnessExponent: Float = 4.0f // 2 = circular, 4 = continuous squircle
) {
    fun resolveUniforms(viewportSize: Size, densityScale: Float): SolariumUniforms {
        val scale = densityScale.coerceAtLeast(0.001f)
        val cssWidth = viewportSize.width / scale
        val cssHeight = viewportSize.height / scale
        val effectiveThickness = (thickness * scale).coerceAtLeast(0.5f)

        val dirX = cos(glareAngle)
        val dirY = sin(glareAngle)

        val tintAlpha = tint.alpha.coerceIn(0f, 1f)
        val lumaWeights = floatArrayOf(0.2126f, 0.7152f, 0.0722f)

        // 3x4 affine color transform matrix
        val faceMatrix = FloatArray(12)
        for (row in 0..2) {
            for (col in 0..2) {
                val base = (1f - saturation) * lumaWeights[col] + (if (row == col) saturation else 0f)
                faceMatrix[row * 4 + col] = base * brightness * (1f - tintAlpha)
            }
            val tintChannel = when (row) {
                0 -> tint.red
                1 -> tint.green
                else -> tint.blue
            }
            faceMatrix[row * 4 + 3] = tintChannel * tintAlpha
        }

        val innerRefraction = -effectiveThickness * (refractiveIndex - 1f).coerceAtLeast(0f)
        val aberration = dispersionStrength.coerceAtLeast(0f) * 0.15f * scale

        return SolariumUniforms(
            resolution = floatArrayOf(viewportSize.width, viewportSize.height),
            contentsScale = scale,
            cornerRadius = cornerRadius * scale,
            cornerExponent = cornerRoundnessExponent,
            innerRefractionAmount = innerRefraction,
            innerRefractionInverseHeight = 1f / effectiveThickness,
            aberrationAmount = aberration,
            faceColorMatrix = faceMatrix,
            keyDirection = floatArrayOf(dirX, dirY),
            keyHeight = (glareDistanceRange * 0.05f * scale).coerceAtLeast(0.5f),
            keySpread = glareAngleConvergence.coerceIn(0.1f, 0.99f),
            keyAmount = (1f + glareEdgeSharpness).coerceAtLeast(0.1f),
            groupOpacity = (glareIntensity + fresnelIntensity).coerceIn(0f, 1f),
            blurRadius = blurRadius * scale
        )
    }
}

data class SolariumUniforms(
    val resolution: FloatArray,
    val contentsScale: Float,
    val cornerRadius: Float,
    val cornerExponent: Float,
    val innerRefractionAmount: Float,
    val innerRefractionInverseHeight: Float,
    val aberrationAmount: Float,
    val faceColorMatrix: FloatArray,
    val keyDirection: FloatArray,
    val keyHeight: Float,
    val keySpread: Float,
    val keyAmount: Float,
    val groupOpacity: Float,
    val blurRadius: Float
)
