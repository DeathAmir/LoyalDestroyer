#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in float viewDepth;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    float n = noise(texCoord0 * 18.0 + vec2(GameTime * 90.0, -GameTime * 55.0));
    float detail = noise(texCoord0 * 43.0 - vec2(GameTime * 38.0, GameTime * 22.0));
    float turbulence = smoothstep(0.12, 0.88, n * 0.72 + detail * 0.28);
    float alpha = texel.a * turbulence * vertexColor.a * ColorModulator.a;
    vec3 smoke = mix(vec3(0.16, 0.17, 0.18), vec3(0.48, 0.46, 0.42), turbulence);
    vec3 ember = vec3(1.0, 0.34, 0.07) * smoothstep(0.72, 1.0, 1.0 - texCoord0.y) * 0.34;
    fragColor = vec4((smoke + ember) * vertexColor.rgb * ColorModulator.rgb, alpha);
}
