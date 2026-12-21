// Shrink the glare buffer to a quarter of its size per step with a soft, overlapping blur (the same shape as Veil's own
// bloom downsample) so the result has no visible cell edges.

uniform sampler2D DiffuseSampler0;
uniform vec2 OutSize;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 h = 0.5 / OutSize * 3.0;
    vec4 sum = texture(DiffuseSampler0, texCoord) * 4.0;
    sum += texture(DiffuseSampler0, texCoord - h);
    sum += texture(DiffuseSampler0, texCoord + h);
    sum += texture(DiffuseSampler0, texCoord + vec2(h.x, -h.y));
    sum += texture(DiffuseSampler0, texCoord - vec2(h.x, -h.y));
    fragColor = vec4(sum.rgb / 8.0, 1.0);
}
