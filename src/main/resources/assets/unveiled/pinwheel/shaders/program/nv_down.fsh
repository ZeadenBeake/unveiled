// Shrink the glare buffer to a quarter of its size per step, averaging the 4x4 texels each new cell covers.

uniform sampler2D DiffuseSampler0;
uniform vec2 OutSize;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 texel = 0.25 / OutSize;
    vec4 sum = vec4(0.0);
    for (int y = 0; y < 2; y++) {
        for (int x = 0; x < 2; x++) {
            sum += texture(DiffuseSampler0, texCoord + (vec2(float(x), float(y)) * 2.0 - 1.0) * texel * 1.0);
        }
    }
    fragColor = vec4(sum.rgb / 4.0, 1.0);
}
