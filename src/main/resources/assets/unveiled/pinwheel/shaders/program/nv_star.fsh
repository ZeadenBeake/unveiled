// Diffraction spikes, drawn at quarter size (the arms are long, so they are expensive per pixel, and smooth anyway).
// A bright core throws long thin streaks along the axes and shorter ones along the diagonals. Each pixel looks outward
// along the eight directions for a core and takes it, dimmer the further away it is. How far a core's arms reach depends
// on how overloaded the sensors are around it (nv_glare.fsh), which grows as the light gets closer and bigger: a distant
// flare gets a small star and one in your face gets arms across the whole view.

uniform sampler2D DiffuseSampler0; // bright1: red lit, green core presence
uniform sampler2D NvOverloadBuf;
uniform vec2 OutSize;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 px = 1.0 / (OutSize * 4.0); // one screen pixel
    float best = 0.0;
    for (int d = 0; d < 8; d++) {
        float a = float(d) * 0.7853982;
        vec2 dir = vec2(cos(a), sin(a));
        float armScale = (d % 2 == 0) ? 1.0 : 0.55;
        for (int i = 1; i <= 60; i++) {
            float dist = 7.0 * float(i) + 0.1 * float(i) * float(i);
            if (dist > 800.0 * armScale) {
                break;
            }
            vec2 p = texCoord + dir * dist * px;
            if (p.x < 0.0 || p.y < 0.0 || p.x > 1.0 || p.y > 1.0) {
                break;
            }
            // The steps get longer the further out, so take three samples along the ray to keep a thin arm unbroken.
            vec2 along = dir * 6.0 * px;
            float core = max(texture(DiffuseSampler0, p).g, max(texture(DiffuseSampler0, p - along).g, texture(DiffuseSampler0, p + along).g));
            if (core < 0.02) {
                continue;
            }
            float size = texture(NvOverloadBuf, p).r;
            float reach = clamp(150.0 + 150.0 * size, 150.0, 800.0) * armScale;
            float f = max(1.0 - dist / reach, 0.0);
            best = max(best, core * f * f);
        }
    }
    fragColor = vec4(best, 0.0, 0.0, 1.0);
}
