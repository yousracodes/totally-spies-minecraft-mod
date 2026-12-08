#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler3;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 source = texture(Sampler3, texCoord0);
    if (source.a < 0.1) {
        discard;
    }

    // Sampler0 is one shared gold-block material. Sampler3 contributes alpha only,
    // preserving cutouts without tinting the original mob texture yellow.
    vec3 material = texture(Sampler0, texCoord0).rgb;
    float detail = dot(material, vec3(0.2126, 0.7152, 0.0722));
    float directionalLight = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    float worldLight = dot(lightMapColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 gold = vec3(1.0, 0.62, 0.10) * mix(0.55, 1.20, detail);
    gold *= directionalLight * ColorModulator.rgb;
    // Minecraft's overlay alpha is the entity's opacity (1.0 = no overlay).
    gold = mix(overlayColor.rgb, gold, overlayColor.a);
    gold *= worldLight;

    vec4 color = vec4(gold, source.a * vertexColor.a * ColorModulator.a);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
