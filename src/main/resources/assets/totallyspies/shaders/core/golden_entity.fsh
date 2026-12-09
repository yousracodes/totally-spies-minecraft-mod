#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler3;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float GameTime;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
in vec3 viewPos;
in vec3 viewNormal;
in vec3 viewLight0;
in vec3 viewLight1;

out vec4 fragColor;

vec3 safeNormalize(vec3 v, vec3 fallback) {
    float lenSq = dot(v, v);
    return lenSq > 1e-6 ? v * inversesqrt(lenSq) : fallback;
}

void main() {
    vec4 source = texture(Sampler3, texCoord0);
    if (source.a < 0.1) {
        discard;
    }

    // Tile Sampler0 for crisp metallic grain and blend in Sampler3 luminance
    // so entity features look engraved in cast gold (zero extra texture reads).
    vec3 material = texture(Sampler0, fract(texCoord0 * 3.0)).rgb;
    float goldGrain = dot(material, vec3(0.2126, 0.7152, 0.0722));
    float entityLuma = dot(source.rgb, vec3(0.299, 0.587, 0.114));
    float surfaceDetail = mix(goldGrain, entityLuma, 0.28);

    vec3 n = safeNormalize(viewNormal, vec3(0.0, 1.0, 0.0));
    vec3 v = safeNormalize(-viewPos, vec3(0.0, 0.0, 1.0));
    vec3 r = reflect(-v, n);

    // Procedural metallic environment reflection (sky gradient + bright horizon sheen)
    float skyBand = smoothstep(-0.45, 0.75, r.y);
    float horizonGlint = pow(1.0 - abs(r.y), 5.0);
    float envRefl = clamp(0.22 + 0.52 * skyBand + 0.45 * horizonGlint, 0.0, 1.25);

    // Blinn-Phong specular highlights from Minecraft's entity directional lights
    vec3 l0 = safeNormalize(viewLight0, vec3(0.2, 1.0, -0.7));
    vec3 l1 = safeNormalize(viewLight1, vec3(-0.2, 1.0, 0.7));
    float spec0 = pow(max(dot(n, safeNormalize(l0 + v, n)), 0.0), 28.0);
    float spec1 = pow(max(dot(n, safeNormalize(l1 + v, n)), 0.0), 18.0) * 0.45;
    float specular = spec0 + spec1;

    // Grazing-angle Fresnel rim and periodic diagonal golden shimmer
    float fresnel = pow(1.0 - max(dot(n, v), 0.0), 3.0);
    float timeSec = GameTime * 1200.0;
    float cycle = fract(timeSec * 0.28);
    float bandPos = mix(-1.4, 1.4, cycle);
    float sweepCoord = n.x * 0.60 + n.y * 0.90 + (surfaceDetail - 0.5) * 0.45;
    float shimmerSweep = exp(-16.0 * pow(sweepCoord - bandPos, 2.0))
            * smoothstep(0.0, 0.12, cycle) * smoothstep(1.0, 0.85, cycle);
    float edgePulse = 0.88 + 0.12 * sin(timeSec * 2.6 + n.y * 3.5);

    float directionalLight = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    float diffuse = clamp(directionalLight, 0.28, 1.0);
    float metalTone = clamp(diffuse * 0.55 + envRefl * 0.48, 0.0, 1.25) * mix(0.76, 1.18, surfaceDetail);

    // 3-stop metallic gold ramp: deep bronze shadows -> 24k midtones -> warm champagne highlights
    vec3 shadowGold = vec3(0.28, 0.13, 0.015);
    vec3 midGold = vec3(0.94, 0.63, 0.10);
    vec3 highlightGold = vec3(1.00, 0.86, 0.38);

    vec3 gold = mix(shadowGold, midGold, smoothstep(0.15, 0.78, metalTone));
    gold = mix(gold, highlightGold, smoothstep(0.76, 1.25, metalTone));

    float glint = clamp(specular * 0.65 + fresnel * 0.34 * edgePulse + shimmerSweep * 0.48, 0.0, 0.90);
    gold = mix(gold, highlightGold, glint * mix(0.55, 1.0, diffuse));
    gold += vec3(0.16, 0.11, 0.03) * specular * diffuse;

    gold *= ColorModulator.rgb;
    // Minecraft's overlay alpha is the entity's opacity (1.0 = no overlay).
    gold = mix(overlayColor.rgb, gold, overlayColor.a);
    gold *= lightMapColor.rgb;

    vec4 color = vec4(gold, source.a * vertexColor.a * ColorModulator.a);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
