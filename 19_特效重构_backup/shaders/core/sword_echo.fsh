#version 150
uniform sampler2D Sampler0; // emitted light, full resolution
uniform sampler2D Sampler1; // terrain depth
uniform sampler2D Sampler2; // terrain + frontmost bright sword fragments
uniform sampler2D Sampler3; // scene colour
uniform mat4 Lens;
uniform mat4 InverseLens;
uniform float Reflections;
in vec2 uv;
out vec4 fragColor;

vec3 positionAt(vec2 coord, float z) {
    vec4 p = InverseLens * vec4(coord * 2.0 - 1.0, z * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}
vec3 surface(vec2 coord) {
    return positionAt(coord, texture(Sampler1, coord).r);
}
// Prefer the neighbour on the same face when a depth derivative crosses a silhouette.
vec3 tangent(vec3 p, vec2 delta) {
    vec3 a = surface(uv + delta) - p;
    vec3 b = p - surface(uv - delta);
    return abs(a.z) < abs(b.z) ? a : b;
}
float border(vec2 coord) {
    vec2 gap = min(coord, 1.0 - coord);
    return smoothstep(0.0, 0.065, min(gap.x, gap.y));
}
vec3 traceLight(vec2 texel) {
    float z = texture(Sampler1, uv).r;
    if (z >= 0.999999 || border(uv) <= 0.0) return vec3(0.0);
    vec3 p = positionAt(uv, z);
    float distanceToEye = length(p);
    if (distanceToEye > 84.0 || distanceToEye < 0.25) return vec3(0.0);
    vec3 n = cross(tangent(p, vec2(texel.x, 0.0)), tangent(p, vec2(0.0, texel.y)));
    if (dot(n,n) < 1e-16) return vec3(0.0);
    n = normalize(n);
    vec3 incident = normalize(p);
    float facing = -dot(incident,n);
    if (facing < 0.045) return vec3(0.0);
    vec3 dir = reflect(incident, n);
    vec3 origin = p + n * max(0.035, distanceToEye * 0.002);
    // Stagger the samples in adjacent half-resolution pixels so thin reflected
    // highlights do not disappear in horizontal bands between successive steps.
    float jitter = fract(52.982 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float stepSize = max(0.081, distanceToEye * 0.009);
    float travel = 0.0;
    stepSize *= 1.0 + (jitter - 0.5) * 0.095;
    for (int i=0; i<40; ++i) {
        travel += stepSize;
        vec3 ray = origin + dir * travel;
        if (ray.z > -0.07 || travel > 46.0) break;
        vec4 clip = Lens * vec4(ray, 1.0);
        vec2 q = clip.xy / clip.w * 0.5 + 0.5;
        float edge = border(q);
        if (edge <= 0.0) break;
        float floorDepth = texture(Sampler1, q).r;
        float lightDepth = texture(Sampler2, q).r;
        // A ray must meet luminous geometry at the corresponding view-space depth.
        // Widen the footprint at a distance for thin sword edges between steps.
        if (lightDepth < floorDepth) {
            float gap = abs(positionAt(q,lightDepth).z - ray.z);
            float thickness = 0.14 + 0.76 * stepSize;
            if (gap < thickness) {
                float fresnel = 0.25 + 0.46 * pow(1.0-clamp(facing,0.0,1.0), 3.0);
                float visibility = edge * border(uv) * (1.0-smoothstep(20.0,46.0,travel))
                    * (1.0-smoothstep(52.0,84.0,distanceToEye)) * (1.0-smoothstep(thickness*0.52,thickness,gap));
                vec3 albedo = texture(Sampler3, uv).rgb;
                vec3 hit = texture(Sampler0, q).rgb;
                return hit * (0.78+albedo*0.36) * fresnel * visibility;
            }
        }
        if (floorDepth < 1.0 && positionAt(q,floorDepth).z > ray.z + 0.035) break;
        stepSize *= 1.098;
    }
    return vec3(0.0);
}
void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec2 d = texel * max(1.4, 0.0028 / texel.y);
    vec3 bloom = texture(Sampler0, uv).rgb * 0.16;
    for (int i=0; i<4; ++i) {
        vec2 axis = vec2(cos(float(i)*1.57079633),sin(float(i)*1.57079633));
        vec2 diagonal = axis + vec2(-axis.y,axis.x);
        bloom += texture(Sampler0, uv + axis*d).rgb * 0.09;
        bloom += texture(Sampler0, uv + diagonal*d).rgb * 0.075;
        bloom += texture(Sampler0, uv + 2.0*axis*d).rgb * 0.045;
    }
    vec3 echo = Reflections > 0.5 ? traceLight(texel) : vec3(0.0);
    fragColor = vec4(bloom * 0.52 + echo, 1.0);
}
