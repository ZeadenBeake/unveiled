// Shrink the glare buffer to a quarter of its size per step. Each new texel gathers an 8x8 area of the old one through a
// bell-shaped kernel (a 4x4 grid of bilinear taps, weighted 1-3-3-1 on each axis), so a single bright texel spreads into
// one smooth blob with no echoes or cell edges.

uniform sampler2D DiffuseSampler0;
uniform vec2 OutSize;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 texel = 0.25 / OutSize; // one texel of the buffer being read
    vec3 sum = vec3(0.0);
    for (int y = 0; y < 4; y++) {
        float wy = (y == 0 || y == 3) ? 1.0 : 3.0;
        for (int x = 0; x < 4; x++) {
            float wx = (x == 0 || x == 3) ? 1.0 : 3.0;
            vec2 offset = (vec2(float(x), float(y)) - 1.5) * 2.0 * texel;
            sum += wx * wy * texture(DiffuseSampler0, texCoord + offset).rgb;
        }
    }
    fragColor = vec4(sum / 64.0, 1.0);
}
