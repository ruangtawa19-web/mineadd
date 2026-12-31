#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

// Tanah jauh berwarna polos. Drawn = satu titik per potongan dunia, terang kalau Minecraft sudah menggambarnya sendiri.
uniform sampler2D Drawn;

layout(location = 0) in vec3 fromCamera;
layout(location = 1) in vec3 place;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in float realZ;

layout(location = 0) out vec4 fragColor;

void main() {
    // Titipan dari Horizon.place: x = terang siang, y = 1 untuk alas yang diturunkan (digambar di mana saja), zw = sudut peta Drawn
    float daylight = ColorModulator.x;
    ivec2 chunk = ivec2(floor((fromCamera.xz + ColorModulator.zw) / 16.0));
    ivec2 size = textureSize(Drawn, 0);
    bool drawn = all(greaterThanEqual(chunk, ivec2(0))) && all(lessThan(chunk, size)) && texelFetch(Drawn, chunk, 0).r > 0.5;
    if (drawn && ColorModulator.y < 0.5) {
        discard;
    }
    // 0,2% lebih jauh dari yang sebenarnya, supaya dinding sungguhan di tempat yang sama selalu menang. Alas tetap di belakang segalanya.
    gl_FragDepth = ColorModulator.y < 0.5 ? max(realZ * gl_FragCoord.w * 0.998, gl_FragCoord.z) : gl_FragCoord.z;
    float far = length(fromCamera);
    // Terang tiap blok sedikit berbeda seperti tekstur; menghilang di kejauhan supaya tidak berkedip. Alpha 0 = tanpa ini (air)
    vec3 block = floor(place + 0.01);
    float grain = fract(sin(dot(block, vec3(12.9898, 78.233, 37.719))) * 43758.5453) - 0.5;
    vec3 color = vertexColor.rgb * (1.0 + 0.09 * grain * vertexColor.a * clamp(1.0 - far / 700.0, 0.0, 1.0));
    float haze = smoothstep(FogEnvironmentalStart, FogEnvironmentalEnd, far) * FogColor.a;
    fragColor = vec4(mix(color * daylight, FogColor.rgb, haze), 1.0);
}
