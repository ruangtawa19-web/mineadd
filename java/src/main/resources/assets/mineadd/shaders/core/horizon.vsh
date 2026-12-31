#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;

layout(location = 0) out vec3 fromCamera;
layout(location = 1) out vec3 place;
layout(location = 2) out vec4 vertexColor;

const float NEAR = 0.5;
const float FAR = 24000.0;
// Kedalaman 1 = dekat, 0 = langit. Seluruh cakrawala dimampatkan ke celah tipis tepat di depan langit, jadi selalu di belakang dunia
// sungguhan dan tidak terpotong batas jarak pandang.
const float SLIVER = 1e-6;

void main() {
    fromCamera = Position + ModelOffset;
    place = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(fromCamera, 1.0);
    gl_Position.z = SLIVER * NEAR * (FAR - gl_Position.w) / (FAR - NEAR);
    vertexColor = Color;
}
