#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Pass;
out vec2 uv;
out vec4 tint;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    // Only the high sky layer can extend beyond a short client render distance.
    // Preserve perspective and terrain occlusion, even if its actor is not tracked.
    if (UV0.x >= 64.0) {
        uv.x -= 128.0;
        if (gl_Position.w > 0.) gl_Position.z = min(gl_Position.z, .999997*gl_Position.w);
    }
    if(Pass>2.5 && (UV0.y<17.5||(UV0.y>21.5&&UV0.y<39.5)))gl_Position=vec4(0.,0.,2.,1.);
    tint = Color;
}
