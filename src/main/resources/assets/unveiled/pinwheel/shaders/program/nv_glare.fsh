// How blinded the sensors are, as one smooth number per area of the screen. It comes from how much of the view is lit or
// near-white (the coarser buffers see a wider area), and it is eased over time: it jumps up quickly when a light appears
// and drains away slowly (more slowly the harder it was hit), like an overloaded sensor burning, which also keeps it
// from flickering with every pixel.

uniform sampler2D DiffuseSampler0; // bright2
uniform sampler2D NvBright3;
uniform sampler2D NvBright4;
uniform sampler2D NvHist;          // this buffer as it was last frame
uniform float NvAttack;            // 0..1 how far to move toward a brighter value this frame
uniform float NvDt;                // seconds since the last frame
uniform float NvRecovery;          // seconds a full overload takes to fade (the time constant); lighter ones recover faster

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 b2 = texture(DiffuseSampler0, texCoord).rgb;
    vec3 b3 = texture(NvBright3, texCoord).rgb;
    vec3 b4 = texture(NvBright4, texCoord).rgb;
    float lit = b2.r * 0.8 + b3.r * 1.4 + b4.r * 2.0;
    // Presence of a core (green) rather than its area (blue), so a small far-off flare still blooms; the coarse levels
    // spread it wide, and a nearer, bigger flare fills more cells and blooms harder.
    float core = b2.g * 3.0 + b3.g * 45.0 + b4.g * 600.0;
    float target = lit + core;

    // The remembered level also spreads out a little each frame, so the afterimage swells and softens as it fades
    // instead of just shrinking back to a point.
    vec2 t = 1.0 / vec2(textureSize(NvHist, 0));
    float here = texture(NvHist, texCoord).r;
    float around = 0.25 * (texture(NvHist, texCoord + vec2(t.x, 0.0)).r + texture(NvHist, texCoord - vec2(t.x, 0.0)).r
            + texture(NvHist, texCoord + vec2(0.0, t.y)).r + texture(NvHist, texCoord - vec2(0.0, t.y)).r);
    float prev = mix(here, around, clamp(NvDt * 4.0, 0.0, 0.5));
    // The harder the sensors were hit the longer they take to come back, as if they were burning. Bright light that's
    // still there keeps the level up regardless (target above prev); this only governs how fast it drains after.
    float tau = NvRecovery * clamp(0.5 + prev / 0.9, 0.5, 1.0);
    float release = 1.0 - exp(-NvDt / max(tau, 0.001));
    float level = mix(prev, target, target > prev ? NvAttack : release);
    fragColor = vec4(level, 0.0, 0.0, 1.0);
}
