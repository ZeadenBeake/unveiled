// Night vision goggles: an image intensifier, with the flaws of one.
//  * it amplifies the picture and shows it as green monochrome, so colour is lost;
//  * bright things clip to white and bloom into a halo, so a flare or a flashlight beam washes the view out;
//  * the view is a circle with black outside it (tunnel vision), and the image is grainy.

uniform sampler2D DiffuseSampler0;

uniform float NvIntensity; // 0..1, how far the goggles have spooled up
uniform float NvGain;
uniform float NvTunnel;
uniform float NvGlare;
uniform float NvGrain;
uniform float NvTime;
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
            sum += smoothstep(0.55, 1.0, s) * weight;
        }
    }
    return sum / 36.0;
}

void main() {
    vec3 scene = texture(DiffuseSampler0, texCoord).rgb;
    float seen = 1.0 - exp(-luma(scene) * NvGain);

    float wash = clamp(glare() * 3.0 * NvGlare, 0.0, 1.0);
    seen = clamp(seen + wash * 0.8, 0.0, 1.0);

    float noise = hash(texCoord * NvResolution + fract(NvTime) * 97.0) - 0.5;
    seen = clamp(seen + noise * NvGrain * (1.0 - 0.6 * seen), 0.0, 1.0);

    vec2 d = (texCoord - 0.5) * vec2(NvResolution.x / NvResolution.y, 1.0);
    seen *= 1.0 - smoothstep(NvTunnel, NvTunnel + 0.2, length(d));

    vec3 phosphor = vec3(0.12, 1.0, 0.28) * seen;
    fragColor = vec4(mix(scene, phosphor, NvIntensity), 1.0);
}
