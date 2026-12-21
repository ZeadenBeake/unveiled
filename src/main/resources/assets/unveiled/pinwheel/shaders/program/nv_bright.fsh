// First step of the goggles' glare: shrink the screen to a quarter and keep only what is bright.
// Red: how much of each cell is lit (a surface a flare or a beam is shining on). Green: how much of it is a near-white
// core (the flare itself, a lamp, the sun). They are averaged over the 4x4 pixels each cell covers, so even a tiny
// bright dot registers instead of being skipped between samples.

uniform sampler2D DiffuseSampler0;
uniform vec2 OutSize;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 texel = 0.25 / OutSize;
    float lit = 0.0;
    float core = 0.0;
    for (int y = 0; y < 4; y++) {
        for (int x = 0; x < 4; x++) {
            vec3 c = texture(DiffuseSampler0, texCoord + (vec2(float(x), float(y)) - 1.5) * texel).rgb;
            float l = dot(c, vec3(0.299, 0.587, 0.114));
            lit += smoothstep(0.3, 0.6, l);
            core += smoothstep(0.88, 0.98, l);
        }
    }
    fragColor = vec4(lit / 16.0, core / 16.0, 0.0, 1.0);
}
