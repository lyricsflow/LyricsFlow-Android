package com.lyricsflow.player.ui.widgets.solarium

import org.intellij.lang.annotations.Language

/**
 * Port of yourLyrics Solarium Liquid Glass shader stages:
 * - `CORNER_FIELD` polynomial squircle continuous corner field
 * - `BACKDROP_STAGE` optical displacement & chromatic aberration
 * - `HIGHLIGHT_STAGE` dual specular lobes (key & fill) with fresnel gain
 *
 * Translated from GLSL ES 3.00 (`temp/yourlyrics/src/renderer/solarium/shader-stages.js`)
 * to Android AGSL (SkSL) for API 33+ `RuntimeShader`.
 */
object SolariumShaders {

    @Language("AGSL")
    const val CORNER_FIELD = """
float saturateExact(float v) { return clamp(v, 0.0, 1.0); }

float3 continuousCornerField(float2 q, float2 shapeHalfExtent, float equalCornerRadius, float2 continuousCorner) {
    float2 a = abs(q);
    const float K = 1.5286649465560913;
    const float C1 = 0.9260540008544922;
    const float C2 = 3.1560099124908447;
    const float C3 = -3.6412200927734375;
    const float C4 = 1.268030047416687;
    const float C5 = 0.2685309946537018;
    const float C6 = -0.5286650061607361;
    const float C7 = 0.6541655659675598;
    const float C8 = 0.3458344340324402;

    float rho = abs(equalCornerRadius);
    float r0 = rho * K;
    float rc = mix(r0, rho, max(continuousCorner.x, continuousCorner.y));
    float2 d = a - shapeHalfExtent;
    float2 cq = d + rc;

    float2 uv = abs(max(float2(0.0), (d + r0) / max(r0, 0.0001)));
    float uvLength = length(uv);
    float maximum = max(uv.x, uv.y);
    float minimum = min(uv.x, uv.y);
    float t = maximum == 0.0 ? 0.0 : saturateExact(minimum / maximum);
    float polynomial = C2 - C1 * t;
    polynomial = polynomial * t + C3;
    polynomial = polynomial * t + C4;
    polynomial = polynomial * t + C5;
    float denominator = max(0.0001, 1.0 - t * t * saturateExact(uvLength) * polynomial);
    float d0 = uvLength + 1.0 - 1.0 / denominator;

    float2 v = max(float2(0.0), K * uv + C6);
    float d1 = C7 * length(v) + C8;
    float dx = mix(d0, d1, continuousCorner.x);
    float dy = mix(d0, d1, continuousCorner.y);
    float direction = uv.y > uv.x ? 1.0 : -1.0;
    float alpha = saturateExact(0.5 - direction + direction * t);
    float dn = float(mix(dx, dy, alpha) - 1.0);

    float2 gp = max(float2(0.0), cq);
    float gpLength = length(gp);
    float2 gradient;
    if (gpLength > 0.0) {
        gradient = float2(gp / gpLength);
    } else {
        gradient = cq.x > cq.y ? float2(1.0, 0.0) : float2(0.0, 1.0);
    }
    float dist = float(min(max(cq.x, cq.y), 0.0)) + float(r0 * float(dn));
    float2 signedGradient = gradient * float2(
        q.x >= 0.0 ? 1.0 : -1.0,
        q.y >= 0.0 ? 1.0 : -1.0
    );

    return float3(dist, signedGradient);
}
"""

    @Language("AGSL")
    const val SOLARIUM_LIQUID_GLASS_SHADER = """
uniform shader content;

uniform float2 u_resolution;
uniform float u_contentsScale;
uniform float u_cornerRadius;
uniform float u_cornerRoundnessExponent;
uniform float u_innerRefractionAmount;
uniform float u_innerRefractionInverseHeight;
uniform float u_aberrationAmount;
uniform float2 u_keyDirection;
uniform float u_keyHeight;
uniform float u_keySpread;
uniform float u_keyAmount;
uniform float u_groupOpacity;
uniform float4 u_faceCM0;
uniform float4 u_faceCM1;
uniform float4 u_faceCM2;

$CORNER_FIELD

float2 safeNormal(float2 v) {
    float m = dot(v, v);
    return m > 1e-12 ? v * inversesqrt(m) : float2(1.0, 0.0);
}

float refractionCurve(float dist, float amount, float invH) {
    float h = clamp((-dist) * invH, 0.0, 1.0);
    return amount * (1.0 - clamp(sqrt(max(0.0, h * (2.0 - h))), 0.0, 1.0));
}

half4 main(float2 coord) {
    float2 halfSize = u_resolution * 0.5;
    float2 q = coord - halfSize;
    float radius = clamp(u_cornerRadius, 0.0, min(halfSize.x, halfSize.y));

    float continuous = clamp((u_cornerRoundnessExponent - 2.0) * 0.5, 0.0, 1.0);
    float2 fits = clamp((float2(1.5286649) - halfSize / max(radius, 0.001)) / 0.528665, 0.0, 1.0);
    float3 field = continuousCornerField(q, halfSize, radius, mix(float2(1.0), fits, continuous));

    float dist = field.x;
    float2 normal = safeNormal(field.yz);
    float coverage = clamp(0.5 - dist, 0.0, 1.0);

    if (coverage <= 0.0) {
        return content.eval(coord);
    }

    // Solarium Optical Refraction Displacement
    float inner = refractionCurve(dist, u_innerRefractionAmount, u_innerRefractionInverseHeight);
    float2 displaced = coord + normal * inner;

    half4 sampleColor;
    if (u_aberrationAmount > 0.001) {
        // 3-tap spectral dispersion (Red displaced outward, Green at center, Blue inward)
        float2 redCoord = coord + normal * (inner + u_aberrationAmount);
        float2 greenCoord = displaced;
        float2 blueCoord = coord + normal * (inner - u_aberrationAmount);

        half4 r = content.eval(redCoord);
        half4 g = content.eval(greenCoord);
        half4 b = content.eval(blueCoord);

        sampleColor = half4(r.r, g.g, b.b, g.a);
    } else {
        sampleColor = content.eval(displaced);
    }

    // Affine color matrix grading (face tone & saturation/brightness)
    half3 rgb = sampleColor.rgb;
    half3 graded = half3(
        dot(rgb, half3(u_faceCM0.xyz)) + half(u_faceCM0.w),
        dot(rgb, half3(u_faceCM1.xyz)) + half(u_faceCM1.w),
        dot(rgb, half3(u_faceCM2.xyz)) + half(u_faceCM2.w)
    );

    // Dual specular key/fill glare highlight (HIGHLIGHT_STAGE)
    float directional = dot(u_keyDirection, normal);
    float lobe = clamp((directional - u_keySpread) / max(1.0 - u_keySpread, 0.001), 0.0, 1.0);
    float radial = clamp(-dist / max(u_keyHeight, 0.001), 0.0, 1.0);
    float highlightWeight = lobe * (1.0 - radial) * u_keyAmount;
    half3 highlight = half3(1.0, 1.0, 1.0) * half(highlightWeight * u_groupOpacity);

    half4 finalColor = half4(graded + highlight, sampleColor.a);
    return mix(content.eval(coord), finalColor, half(coverage));
}
"""
}
