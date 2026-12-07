#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    if (texel.a < 0.1) {
        discard;
    }

    // Texture luminance retains markings and fabric/armor detail while removing hue.
    float detail = dot(texel.rgb, vec3(0.2126, 0.7152, 0.0722));
    float directionalLight = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    float worldLight = dot(lightMapColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 gold = vec3(1.0, 0.58, 0.075) * mix(0.30, 1.08, detail);
    gold *= directionalLight * worldLight;

    vec4 color = vec4(gold, texel.a * vertexColor.a * ColorModulator.a);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
