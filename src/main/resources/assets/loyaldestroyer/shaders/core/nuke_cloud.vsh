#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 uv;
out vec3 nView;
out vec3 viewPos;
out vec3 upView;

void main() {
    vec4 vp = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * vp;
    vertexColor = Color;
    uv = UV0;
    viewPos = vp.xyz;
    nView = mat3(ModelViewMat) * Normal;
    upView = mat3(ModelViewMat) * vec3(0.0, 1.0, 0.0);
}
