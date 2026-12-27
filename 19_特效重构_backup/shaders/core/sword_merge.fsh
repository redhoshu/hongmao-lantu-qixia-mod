#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
in vec2 uv;
out vec4 fragColor;
void main() {
    vec3 core = texture(Sampler0, uv).rgb;
    vec2 pixel = 1.0 / vec2(textureSize(Sampler1, 0));
    vec2 d = pixel * max(1.0, 0.0038 / pixel.y);
    vec3 nearGlow = texture(Sampler1, uv).rgb * 0.36;
    vec3 farGlow = vec3(0.0);
    for (int i=0; i<4; ++i) {
        vec2 axis = vec2(cos(float(i)*1.57079633),sin(float(i)*1.57079633));
        vec2 diag = axis + vec2(-axis.y,axis.x);
        nearGlow += texture(Sampler1, uv + axis*d*0.68).rgb * 0.16;
        farGlow += texture(Sampler1, uv + diag*d*1.65).rgb * 0.15;
        farGlow += texture(Sampler1, uv + axis*d*3.3).rgb * 0.1;
    }
    vec3 light = 1.0 - (1.0-core) * (1.0 - min(nearGlow * 0.89 + farGlow * 0.52, vec3(1.0)));
    fragColor = vec4(light, 0.0);
}
