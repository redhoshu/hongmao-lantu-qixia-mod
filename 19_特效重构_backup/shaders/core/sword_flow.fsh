#version 150
uniform sampler2D Sampler0; // silk
uniform sampler2D Sampler1; // mist
uniform float FlowTime;
uniform float Pass; // 0: film/direct, 1: emitted light, 2: reflective cores only
in vec2 uv;
in vec4 tint;
out vec4 fragColor;

void main() {
    float t = FlowTime;
    float density = 1.0;
    float heat = 0.0;
    float seed = dot(tint.rgb, vec3(0.37, 0.67, 0.19));
    // UV bands: ribbons 0..1, billows 2..3, unlit solids 4, annuli 6..7.
    // 8..9: a stroke with a bright cutting edge and a frayed, receding inner rim.
    if (uv.y > 7.5) {
        float x = uv.x + seed;
        float y = clamp(uv.y - 8.0, 0.0, 1.0);
        float vapor = texture(Sampler1, vec2(x * 0.47 - t * 0.5, y * 0.8 + seed)).r;
        float thread = texture(Sampler0, vec2(x - t * 1.5, y + vapor * (1.0-y) * 0.3)).r;
        float h = y + (vapor - 0.48) * 0.42 * (1.0-y);
        float edge = 1.0 - smoothstep(0.012, 0.065 + min(0.08, fwidth(y)), abs(y-0.925));
        float cut = smoothstep(0.125, 0.94, h) * (1.0 - smoothstep(0.96, 1.0, y));
        float hair = exp2(-1950.0 * pow(abs(h-0.66-0.03*sin(x*11.0-t*7.0)),2.0));
        density = cut * (0.32 + thread * 0.84 + vapor * 0.46) + 0.84*edge + hair*0.52;
        heat = 0.87*edge + 0.2*hair;
    } else if (uv.y < 1.5 || uv.y > 5.5) {
        bool ring = uv.y > 5.5;
        float y = (uv.y - (ring ? 6.5 : 0.5)) * 2.0;
        float x = uv.x + seed;
        float mist = texture(Sampler1, vec2(x - t * 0.25, y * 0.48 + t * 0.125)).r;
        float bend = (mist - 0.5) * 0.22;
        float threads = texture(Sampler0, vec2(x - t * 1.25, y * 0.67 + bend + seed)).r;
        float d = abs(y + bend * 0.3);
        float core = exp2(-(ring ? 82.0 : 14.0) * d*d);
        float skirt = 1.0 - smoothstep(0.0, 1.0, abs(y));
        density = skirt * (0.17 + mist * 0.37 + threads * 1.42) + core * 0.53;
        heat = core * (0.18 + threads * 0.32);
        if (ring) {
            density *= 0.87 + 0.13 * sin(6.283185 * (x * 3.0 - t));
            heat += core * 0.42;
        }
    } else if (uv.y < 3.5) {
        vec2 p = (uv - vec2(0.5, 2.5)) * 2.0;
        float r = length(p);
        if (r >= 1.0) discard;
        float a = t * 0.785398 - r * 2.5;
        vec2 swirl = mat2(cos(a), sin(a), -sin(a), cos(a)) * p;
        float mist = texture(Sampler1, swirl * 0.64 + seed + t * 0.125).r;
        float rays = texture(Sampler0, vec2(r - t * 0.75, swirl.y + mist * 0.16)).r;
        density = (1.0 - smoothstep(0.0, 1.0, r)) * (0.28 + mist * 0.69 + rays * 0.51)
                + 0.55 * exp2(-18.0 * r*r);
        heat = 0.64 * exp2(-26.0 * r*r);
    }
    // Attenuate overlapping ribbons as the first-person camera crosses the emitter.
    if (Pass > 0.5) density *= smoothstep(0.18, 0.94, 1.0 / max(gl_FragCoord.w, 0.0001));
    float opacity = clamp(tint.a * density, 0.0, 1.0);
    if (opacity < (Pass > 1.5 ? 0.17 : 0.003)) discard;
    vec3 rgb = mix(tint.rgb, vec3(1.0), clamp(heat, 0.0, 1.0));
    fragColor = vec4(Pass > 0.5 ? rgb * opacity : rgb, opacity);
}
