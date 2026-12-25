#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;

out vec3 fromCamera;
out vec3 place;
out vec4 vertexColor;

void main() {
	fromCamera = Position + ChunkOffset;
	place = Position;
	gl_Position = ProjMat * ModelViewMat * vec4(fromCamera, 1.0);
	vertexColor = Color;
}
