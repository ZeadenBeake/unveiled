// Night vision goggles: an image intensifier, with the flaws of one.
//  * it amplifies the picture and shows it as green monochrome, so colour is lost;
//  * bright things overload the sensor: a flare or a flashlight beam floods the view with white, and a bright core throws
//    star spikes (see nv_bright.fsh and nv_glare.fsh);
//  * the view is a circle with black outside it (tunnel vision), and the image is grainy;
//  * where there is no light at all (True Darkness and the like) it can't amplify anything, so it falls back on a faint
//    "starlight" built from the depth buffer: geometry and outlines, no textures, fading out with distance.

uniform sampler2D DiffuseSampler0;
uniform sampler2D DiffuseDepthSampler;
uniform sampler2D NvBright1;   // near-white cores, quarter size (the star spikes grow from these)
uniform sampler2D NvOverloadBuf; // smoothed blindness level (see nv_glare.fsh)

uniform float NvIntensity; // 0..1, how far the goggles have spooled up
uniform float NvGain;
uniform float NvTunnel;
uniform float NvGlare;
uniform float NvStar;     // strength of the star spikes, 0 disables them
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

// Read the blindness buffer through a 3x3 tent filter: plain bilinear on a buffer this small would show its cell grid.
float overloadLevel() {
    vec2 t = 1.0 / vec2(textureSize(NvOverloadBuf, 0));
    float sum = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            float w = (2.0 - abs(float(x))) * (2.0 - abs(float(y)));
            sum += w * texture(NvOverloadBuf, texCoord + vec2(float(x), float(y)) * t).r;
        }
    }
    return sum / 16.0;
}

// Diffraction spikes: a bright core throws long thin streaks along the axes and shorter ones along the diagonals.
// Each pixel looks outward along the eight directions for a core and takes it, dimmer the further away it is, so the
// spikes show up even for a flare a few pixels across.
float spikes() {
    vec2 px = 1.0 / NvResolution;
    float best = 0.0;
    for (int d = 0; d < 8; d++) {
        float a = float(d) * 0.7853982;
        vec2 dir = vec2(cos(a), sin(a));
        int steps = (d % 2 == 0) ? 44 : 22;
        for (int i = 1; i <= 44; i++) {
            if (i > steps) {
                break;
            }
            float f = float(i) / float(steps);
            float core = texture(NvBright1, texCoord + dir * float(i) * 5.0 * px).g;
            best = max(best, core * (1.0 - f) * (1.0 - f));
        }
    }
    return best;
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

    // Overload: bright things flood the sensor, and the picture whites out toward the cap. Cores also throw star spikes.
    // 1 - exp keeps climbing instead of clipping, so a small light is a soft glow and a close one a blinding wash.
    float overload = 1.0 - exp(-overloadLevel() * NvGlare * 1.9);
    overload = max(overload, clamp(spikes() * 4.0, 0.0, 1.0) * NvStar);
    seen = mix(seen, max(seen, NvOverload), overload);

    float noise = hash(texCoord * NvResolution + fract(NvTime) * 97.0) - 0.5;
    seen = clamp(seen + noise * NvGrain * (1.0 - 0.6 * seen), 0.0, 1.0);

    vec2 d = (texCoord - 0.5) * vec2(NvResolution.x / NvResolution.y, 1.0);
    seen *= 1.0 - smoothstep(NvTunnel, NvTunnel + 0.2, length(d));

    // The green washes out toward a pale white where the sensors are overloaded.
    vec3 phosphor = mix(vec3(0.12, 1.0, 0.28), vec3(0.85, 1.0, 0.88), overload * overload) * seen;
    fragColor = vec4(mix(scene, phosphor, NvIntensity), 1.0);
}
