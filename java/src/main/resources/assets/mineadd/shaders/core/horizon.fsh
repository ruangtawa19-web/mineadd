#version 150

// Tanah jauh berwarna polos. Drawn = satu titik per potongan dunia, terang kalau Minecraft sudah menggambarnya sendiri.
uniform sampler2D Drawn;
uniform vec2 DrawnCorner;
// 1 = alas yang diturunkan, digambar di mana saja
uniform float Under;
uniform float Daylight;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 fromCamera;
in vec3 place;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
	ivec2 chunk = ivec2(floor((fromCamera.xz + DrawnCorner) / 16.0));
	ivec2 size = textureSize(Drawn, 0);
	bool drawn = all(greaterThanEqual(chunk, ivec2(0))) && all(lessThan(chunk, size)) && texelFetch(Drawn, chunk, 0).r > 0.5;
	if (drawn && Under < 0.5) {
		discard;
	}
	float far = length(fromCamera);
	// Terang tiap blok sedikit berbeda seperti tekstur; menghilang di kejauhan supaya tidak berkedip. Alpha 0 = tanpa ini (air)
	vec3 block = floor(place + 0.01);
	float grain = fract(sin(dot(block, vec3(12.9898, 78.233, 37.719))) * 43758.5453) - 0.5;
	vec3 color = vertexColor.rgb * (1.0 + 0.09 * grain * vertexColor.a * clamp(1.0 - far / 700.0, 0.0, 1.0));
	float haze = smoothstep(FogStart, FogEnd, far) * FogColor.a;
	fragColor = vec4(mix(color * Daylight, FogColor.rgb, haze), 1.0);
}
