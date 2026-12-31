#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 PassData;
out vec2 uv;
out vec3 normal;
out vec3 pos;
void main(){
    vec4 p=ModelViewMat*vec4(Position,1.);
    gl_Position=ProjMat*p;
    if(PassData.x==3. && gl_Position.w>0.)
        gl_Position.z=min(gl_Position.z,.999997*gl_Position.w);
    pos=p.xyz;
    normal=Color.rgb*2.-1.;
    uv=UV0;
}
