// How blinded the sensors are, as one smooth number per area of the screen. It comes from how much of the view is lit or
// near-white (the coarser buffers see a wider area), and it is eased over time: it jumps up quickly when a light appears
// and drains away slowly, like an overloaded sensor recovering, which also keeps it from flickering with every pixel.

uniform sampler2D DiffuseSampler0; // bright2
uniform sampler2D NvBright3;
uniform sampler2D NvBright4;
uniform sampler2D NvHist;          // this buffer as it was last frame
uniform float NvAttack;            // 0..1 how far to move toward a brighter value this frame
uniform float NvRelease;           // ... and toward a darker one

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

    float prev = texture(NvHist, texCoord).r;
    float level = mix(prev, target, target > prev ? NvAttack : NvRelease);
    fragColor = vec4(level, 0.0, 0.0, 1.0);
}
