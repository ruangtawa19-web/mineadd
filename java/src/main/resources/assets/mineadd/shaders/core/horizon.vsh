#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;

layout(location = 0) out vec3 fromCamera;
layout(location = 1) out vec3 place;
layout(location = 2) out vec4 vertexColor;
layout(location = 3) out float realZ;

const float NEAR = 0.5;
const float FAR = 24000.0;
// Kedalaman 1 = dekat, 0 = langit. Posisinya dimampatkan ke celah tipis tepat di depan langit supaya tidak terpotong batas jarak pandang.
// Kedalaman sebenarnya (realZ) dipasang lagi di horizon.fsh selama masih di dalam batas itu, kalau tidak awan tampil di depan kastil.
const float SLIVER = 1e-6;

void main() {
    fromCamera = Position + ModelOffset;
    place = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(fromCamera, 1.0);
    realZ = gl_Position.z;
    gl_Position.z = SLIVER * NEAR * (FAR - gl_Position.w) / (FAR - NEAR);
    vertexColor = Color;
}
