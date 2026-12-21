// Night vision goggles: an image intensifier, with the flaws of one.
//  * it amplifies the picture and shows it as green monochrome, so colour is lost;
//  * bright things clip to white and bloom into a halo, so a flare or a flashlight beam washes the view out;
//  * the view is a circle with black outside it (tunnel vision), and the image is grainy;
//  * where there is no light at all (True Darkness and the like) it can't amplify anything, so it falls back on a faint
//    "starlight" built from the depth buffer: geometry and outlines, no textures, fading out with distance.

uniform sampler2D DiffuseSampler0;
uniform sampler2D DiffuseDepthSampler;

uniform float NvIntensity; // 0..1, how far the goggles have spooled up
uniform float NvGain;
uniform float NvTunnel;
uniform float NvGlare;
uniform float NvOverload; // brightness the overloaded sensors whiteout reaches, 1 = pure white
uniform float NvGrain;
uniform float NvTime;
uniform float NvStarlight; // strength of the depth based fallback, 0 disables it
uniform float NvStarRange; // blocks over which it fades
uniform float NvNear;
uniform float NvFar;
uniform vec2 NvResolution;

in vec2 texCoord;

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

// Halo from bright pixels around this one, gathered on three rings: nearby light bleeds a little, a big light bleeds far.
float glare() {
    vec2 px = 1.0 / NvResolution;
    float sum = 0.0;
    for (int ring = 0; ring < 3; ring++) {
        float radius = (ring == 0) ? 6.0 : ((ring == 1) ? 18.0 : 42.0);
        float weight = (ring == 0) ? 1.0 : ((ring == 1) ? 0.8 : 0.6);
        for (int i = 0; i < 12; i++) {
            float angle = float(i) * 0.5235988 + float(ring) * 0.26;
            vec2 offset = vec2(cos(angle), sin(angle)) * radius * px;
            float s = luma(texture(DiffuseSampler0, texCoord + offset).rgb);
            sum += smoothstep(0.18, 0.55, s) * weight;
        }
    }
    return sum / 36.0;
}

// Distance to the surface in blocks, or -1 for sky (nothing there to light).
float viewDistance(vec2 uv) {
    float d = texture(DiffuseDepthSampler, uv).r;
    if (d >= 1.0) {
        return -1.0;
    }
    float z = d * 2.0 - 1.0;
    return 2.0 * NvNear * NvFar / (NvFar + NvNear - z * (NvFar - NvNear));
}

// A dim signal for surfaces the lightmap left black: brighter near, with the outlines of anything that juts out.
float starlight() {
    float c = viewDistance(texCoord);
    if (c < 0.0) {
        return 0.0;
    }
    vec2 px = 2.0 / NvResolution;
    float r = viewDistance(texCoord + vec2(px.x, 0.0));
    float u = viewDistance(texCoord + vec2(0.0, px.y));
    r = (r < 0.0) ? c * 2.0 : r;
    u = (u < 0.0) ? c * 2.0 : u;
    float edge = smoothstep(0.02, 0.3, (abs(r - c) + abs(u - c)) / c);
    return exp(-c / NvStarRange) * (0.5 + 0.9 * edge);
}

void main() {
    vec3 scene = texture(DiffuseSampler0, texCoord).rgb;
    float seen = 1.0 - exp(-luma(scene) * NvGain);

    float star = clamp(starlight() * NvStarlight, 0.0, 1.0);
    seen = 1.0 - (1.0 - seen) * (1.0 - star);

    // Overload: looking at (or next to) something bright floods the sensor, and the picture whites out toward the cap.
    float self = smoothstep(0.2, 0.55, luma(scene));
    float overload = smoothstep(0.0, 0.5, (glare() * 4.0 + self * 1.2) * NvGlare);
    seen = mix(seen, max(seen, NvOverload), overload);

    float noise = hash(texCoord * NvResolution + fract(NvTime) * 97.0) - 0.5;
    seen = clamp(seen + noise * NvGrain * (1.0 - 0.6 * seen), 0.0, 1.0);

    vec2 d = (texCoord - 0.5) * vec2(NvResolution.x / NvResolution.y, 1.0);
    seen *= 1.0 - smoothstep(NvTunnel, NvTunnel + 0.2, length(d));

    vec3 phosphor = vec3(0.12, 1.0, 0.28) * seen;
    fragColor = vec4(mix(scene, phosphor, NvIntensity), 1.0);
}
