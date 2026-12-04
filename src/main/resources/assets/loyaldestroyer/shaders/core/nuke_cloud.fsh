#version 150

// Procedural volumetric-looking smoke / fire / shockwave for the mushroom cloud.
// Vertex colour channels: R = heat, G = mode (smoke 0, fire ~0.47, shock ~0.75, dust 1), B = dissolve, A = opacity.

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 uv;
in vec3 nView;
in vec3 viewPos;
in vec3 upView;

out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.1, 0.2, 0.3));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float vnoise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(hash(i + vec3(0.0, 0.0, 0.0)), hash(i + vec3(1.0, 0.0, 0.0)), f.x);
    float b = mix(hash(i + vec3(0.0, 1.0, 0.0)), hash(i + vec3(1.0, 1.0, 0.0)), f.x);
    float c = mix(hash(i + vec3(0.0, 0.0, 1.0)), hash(i + vec3(1.0, 0.0, 1.0)), f.x);
    float d = mix(hash(i + vec3(0.0, 1.0, 1.0)), hash(i + vec3(1.0, 1.0, 1.0)), f.x);
    return mix(mix(a, b, f.y), mix(c, d, f.y), f.z);
}

float fbm(vec3 p) {
    float a = 0.5;
    float s = 0.0;
    for (int i = 0; i < 5; i++) {
        s += a * vnoise(p);
        p = p * 2.03 + vec3(1.7, 9.2, 3.1);
        a *= 0.5;
    }
    return s;
}

vec3 ramp(float h) {
    h = clamp(h, 0.0, 1.0);
    vec3 c = mix(vec3(0.0), vec3(0.45, 0.04, 0.0), smoothstep(0.0, 0.25, h));
    c = mix(c, vec3(1.0, 0.38, 0.04), smoothstep(0.2, 0.55, h));
    c = mix(c, vec3(1.0, 0.85, 0.45), smoothstep(0.5, 0.85, h));
    c = mix(c, vec3(1.0, 0.97, 0.9), smoothstep(0.8, 1.0, h));
    return c;
}

void main() {
    float heat = vertexColor.r;
    float mode = vertexColor.g;
    float diss = vertexColor.b;
    float alpha = vertexColor.a;

    float T = GameTime * 24000.0;
    vec3 N = normalize(nView);
    vec3 V = normalize(-viewPos);
    float ndv = abs(dot(N, V));
    float rim = 1.0 - ndv;

    // seamless around the surface of revolution: uv.x is the angle in radians
    vec3 p = vec3(cos(uv.x) * 1.4, sin(uv.x) * 1.4, uv.y * 2.6);
    float n1 = fbm(p * 2.2 + vec3(0.0, 0.0, -T * 0.02));
    float n2 = fbm(p * 5.5 + vec3(T * 0.012, -T * 0.01, -T * 0.045));
    float n = n1 * 0.65 + n2 * 0.35;
    float lightUp = clamp(dot(N, normalize(upView)) * 0.5 + 0.5, 0.0, 1.0);

    vec3 col;
    float a;
    if (mode < 0.2) {
        vec3 soot = mix(vec3(0.07, 0.065, 0.06), vec3(0.5, 0.45, 0.4), n);
        soot *= 0.35 + 0.75 * lightUp;
        float glow = clamp(heat * (0.55 + 0.9 * n2), 0.0, 1.0);
        col = mix(soot, ramp(glow) * 1.25, smoothstep(0.08, 0.5, glow));
        float cover = n + (1.0 - rim) * 0.6 - diss * 1.15 + heat * 0.25;
        a = alpha * smoothstep(0.34, 0.62, cover);
    } else if (mode < 0.6) {
        float g = clamp(heat * (0.65 + 0.7 * n), 0.0, 1.0);
        col = ramp(g) * 1.4;
        a = alpha * smoothstep(0.1, 0.5, ndv * 0.9 + n * 0.6 - diss);
    } else if (mode < 0.82) {
        float band = 0.35 + 0.65 * n;
        col = mix(vec3(0.85, 0.92, 1.0), vec3(1.0, 0.75, 0.45), heat);
        a = alpha * band * (0.25 + 0.75 * rim);
    } else if (mode < 0.94) {
        float depth = clamp(0.35 + n * 0.45 + lightUp * 0.25, 0.0, 1.0);
        float fresnel = pow(1.0 - ndv, 2.2);
        vec3 deepWater = vec3(0.015, 0.19, 0.31);
        vec3 shallowWater = vec3(0.10, 0.58, 0.72);
        vec3 foam = vec3(0.78, 0.94, 1.0);
        col = mix(deepWater, shallowWater, depth);
        col = mix(col, foam, clamp(fresnel * 0.8 + n * 0.24, 0.0, 0.72));
        float body = smoothstep(0.22, 0.58, n + ndv * 0.45 - diss * 0.6);
        a = alpha * body * (0.58 + 0.42 * fresnel);
    } else {
        vec3 dust = mix(vec3(0.25, 0.19, 0.13), vec3(0.62, 0.52, 0.4), n) * (0.4 + 0.7 * lightUp);
        float glow = clamp(heat * (0.6 + n2), 0.0, 1.0);
        col = mix(dust, ramp(glow) * 1.2, smoothstep(0.1, 0.6, glow));
        float cover = n + (1.0 - rim) * 0.5 - diss * 1.1;
        a = alpha * smoothstep(0.32, 0.6, cover);
    }
    fragColor = vec4(col, a) * ColorModulator;
}
