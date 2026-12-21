// Night vision goggles: an image intensifier, with the flaws of one.
//  * it amplifies the picture and shows it as green monochrome, so colour is lost;
//  * bright things overload the sensor: a flare or a flashlight beam floods the view with white (see nv_bright.fsh);
//  * the view is a circle with black outside it (tunnel vision), and the image is grainy;
//  * where there is no light at all (True Darkness and the like) it can't amplify anything, so it falls back on a faint
//    "starlight" built from the depth buffer: geometry and outlines, no textures, fading out with distance.

uniform sampler2D DiffuseSampler0;
uniform sampler2D DiffuseDepthSampler;
uniform sampler2D NvBright2;
uniform sampler2D NvBright3;
uniform sampler2D NvBright4;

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

// The glare buffers are tiny, so read them through a 3x3 tent filter: plain bilinear would show their cell grid.
vec2 smoothRead(sampler2D tex) {
    vec2 t = 1.5 / vec2(textureSize(tex, 0));
    vec2 sum = vec2(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            float w = (2.0 - abs(float(x))) * (2.0 - abs(float(y)));
            sum += w * texture(tex, texCoord + vec2(float(x), float(y)) * t).rg;
        }
    }
    return sum / 16.0;
}

// How overloaded the sensors are at this pixel, from the blurred bright buffers (see nv_bright.fsh). Lit surfaces blind
// the area around them; a near-white core blinds far more, and out to a wide halo even from a small one.
float glare() {
    vec2 b2 = smoothRead(NvBright2);
    vec2 b3 = smoothRead(NvBright3);
    vec2 b4 = smoothRead(NvBright4);
    float lit = b2.r * 1.5 + b3.r * 2.5 + b4.r * 3.5;
    float core = b2.g * 16.0 + b3.g * 130.0 + b4.g * 1500.0;
    return lit + core;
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
    float overload = smoothstep(0.0, 0.5, (glare() + self * 1.2) * NvGlare);
    seen = mix(seen, max(seen, NvOverload), overload);

    float noise = hash(texCoord * NvResolution + fract(NvTime) * 97.0) - 0.5;
    seen = clamp(seen + noise * NvGrain * (1.0 - 0.6 * seen), 0.0, 1.0);

    vec2 d = (texCoord - 0.5) * vec2(NvResolution.x / NvResolution.y, 1.0);
    seen *= 1.0 - smoothstep(NvTunnel, NvTunnel + 0.2, length(d));

    vec3 phosphor = vec3(0.12, 1.0, 0.28) * seen;
    fragColor = vec4(mix(scene, phosphor, NvIntensity), 1.0);
}
