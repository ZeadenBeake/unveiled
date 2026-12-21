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
    float lit = b2.r * 0.5 + b3.r * 0.9 + b4.r * 1.3;
    float core = b2.b * 4.0 + b3.b * 14.0 + b4.b * 40.0;
    float target = lit + core;

    float prev = texture(NvHist, texCoord).r;
    float level = mix(prev, target, target > prev ? NvAttack : NvRelease);
    fragColor = vec4(level, 0.0, 0.0, 1.0);
}
