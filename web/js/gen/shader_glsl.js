// Isi shader yang sama untuk semua paket. Yang berbeda tiap paket hanya lib/settings.glsl (lihat shader.js).
//
// Kode ini dijalankan di dua tempat: di Minecraft lewat Iris, dan di pratinjau Studio lewat WebGL2
// (shader_preview.js). Karena itu ditulis dengan GLSL yang berlaku di GLSL 330 maupun GLSL ES 300:
// tidak ada angka bulat yang dicampur pecahan (tulis 2.0, bukan 2).
//
// Semua warna dihitung di ruang linear, lalu diubah ke sRGB di final.
// colortex0 = gambar, colortex3 = normal air + tanda air dan tanaman, colortex4 = cahaya berpendar (seperempat ukuran).

export const LIB = {
  "lib/look.glsl": `// Langit, cahaya, dan kabut.
#define saturate(x) clamp(x, 0.0, 1.0)

float lum(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 toSrgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }

struct Sky {
	vec3 sun;    // arah matahari
	vec3 light;  // arah sumber cahaya (matahari atau bulan)
	float day;   // 0 malam, 1 siang
	float dusk;  // 1 saat terbit atau terbenam
	float rain;
};

Sky skyAt(vec3 sun, float rain) {
	Sky s;
	s.sun = sun;
	s.light = sun.y > 0.0 ? sun : -sun;
	s.day = smoothstep(-0.12, 0.18, sun.y);
	s.dusk = (1.0 - smoothstep(0.08, 0.42, sun.y)) * smoothstep(-0.26, -0.02, sun.y);
	s.rain = rain;
	return s;
}

vec3 skyColor(Sky s, vec3 dir) {
	float low = pow(1.0 - saturate(dir.y), 3.0);
	vec3 top = mix(NIGHT_COLOR * 0.05, SKY_TOP, s.day);
	vec3 horizon = mix(NIGHT_COLOR * 0.12, SKY_HORIZON, s.day);
	vec3 c = mix(top, horizon, low);
	float toward = 0.5 + 0.5 * dot(dir, s.sun);
	c = mix(c, DUSK_COLOR * (0.25 + 0.85 * toward * toward), s.dusk * (0.15 + 0.85 * low) * (0.25 + 0.75 * toward));
	return mix(c, vec3(lum(c)) * 0.55, s.rain * 0.85);
}

/** Cahaya langsung. Diredupkan saat matahari dan bulan berganti, supaya bayangan tidak melompat. */
vec3 sunLight(Sky s) {
	vec3 day = mix(SUN_COLOR, DUSK_COLOR, s.dusk * 0.75) * SUN_POWER * 1.9;
	vec3 night = NIGHT_COLOR * NIGHT_POWER * 0.16;
	return (s.sun.y > 0.0 ? day : night) * smoothstep(0.01, 0.13, abs(s.sun.y)) * (1.0 - s.rain * 0.8);
}

/** Cahaya langit di tempat teduh. */
vec3 skyLight(Sky s) {
	vec3 day = mix(vec3(lum(SKY_HORIZON)), mix(SKY_TOP, SKY_HORIZON, 0.6), 0.55) * 0.75;
	vec3 night = NIGHT_COLOR * NIGHT_POWER * 0.1;
	vec3 c = mix(night, mix(day, day * 0.55 + DUSK_COLOR * 0.14, s.dusk), s.day);
	return c * AMBIENT * (1.0 - s.rain * 0.35);
}

/** Cahaya obor dan blok menyala dari peta cahaya Minecraft (0-1). */
vec3 torchLight(float level) {
	return TORCH_COLOR * TORCH_POWER * 2.2 * level * level * (0.25 + 0.75 * level * level);
}

float steps(float x) {
	return LIGHT_STEPS > 0.5 ? ceil(x * LIGHT_STEPS - 0.01) / LIGHT_STEPS : x;
}

/** Riak air mengikuti piksel 1/16 blok. */
vec3 waterNormal(vec2 p, float time) {
	p = floor(p * 16.0) / 16.0;
	vec2 slope = vec2(0.0);
	slope += vec2(0.8, 0.5) * cos(dot(p, vec2(0.8, 0.5)) * 1.7 + time * 1.3);
	slope += vec2(-0.6, 0.9) * cos(dot(p, vec2(-0.6, 0.9)) * 2.9 + time * 1.7) * 0.7;
	slope += vec2(0.3, -1.0) * cos(dot(p, vec2(0.3, -1.0)) * 5.3 + time * 2.3) * 0.45;
	slope += vec2(-1.0, -0.2) * cos(dot(p, vec2(-1.0, -0.2)) * 8.1 + time * 2.9) * 0.3;
	return normalize(vec3(slope.x * 0.07 * WATER_WAVE, 1.0, slope.y * 0.07 * WATER_WAVE));
}

/** Goyangan angin, sama di gambar dan di bayangannya. */
vec3 wind(vec3 world, float time) {
	float gust = 0.6 + 0.4 * sin(time * 0.7 + (world.x + world.z) * 0.12);
	return vec3(sin(time * 2.1 + world.x * 0.9 + world.y * 0.6 + world.z * 0.4), 0.0, cos(time * 1.7 + world.z * 0.9 + world.x * 0.5)) * 0.06 * gust * WIND;
}
`,

  "lib/shadow.glsl": `// Peta bayangan. Bagian dekat pemain mendapat piksel lebih banyak.
vec3 shadowWarp(vec3 p) {
	p.xy /= mix(1.0, length(p.xy), 0.86);
	p.z *= 0.4;
	return p;
}
`,

  "lib/fog.glsl": `// Kabut jarak, bawah air, lava, dan salju bubuk.
uniform float far;
uniform float fogStart;
uniform float fogEnd;
uniform vec3 fogColor;
uniform int isEyeInWater;
uniform ivec2 eyeBrightnessSmooth;

vec3 deepWater(Sky s) {
	return WATER_COLOR * (0.04 + 0.32 * s.day) * (0.25 + 0.75 * float(eyeBrightnessSmooth.y) / 240.0);
}

/** @return warna kabut dan tebalnya untuk titik sejauh pos dari kamera */
vec4 fogAt(Sky s, vec3 pos) {
	float dist = length(pos);
	if (isEyeInWater == 1) return vec4(deepWater(s), 1.0 - exp(-dist * 0.055));
	if (isEyeInWater > 1) return vec4(toLinear(fogColor), 1.0 - exp(-dist * 1.6));
#ifdef NO_SKY
	return vec4(toLinear(fogColor), smoothstep(fogStart, fogEnd, dist));
#else
	float open = 0.1 + 0.9 * float(eyeBrightnessSmooth.y) / 240.0;
	float haze = 1.0 - exp(-pow(dist * FOG * (1.0 + s.rain * 1.5) * 0.008, 1.4));
	float edge = smoothstep(far * 0.72, far * 0.98, max(length(pos.xz), abs(pos.y)));
	vec3 dir = pos / max(dist, 0.001);
	return vec4(skyColor(s, vec3(dir.x, max(dir.y, 0.0), dir.z)) * mix(open, 1.0, edge), max(haze * open, edge));
#endif
}
`,
};

const WORLD_VERTEX = `#include "/lib/settings.glsl"
#include "/lib/look.glsl"

uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferModelView;
uniform vec3 cameraPosition;
uniform float frameTimeCounter;

in vec4 mc_Entity;
in vec4 mc_midTexCoord;

out vec2 uv;
out vec2 light;
out vec4 tint;
out vec3 pos;
out vec3 normal;
flat out float block;

void main() {
	uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	light = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 0.03125) * 1.0667, 0.0, 1.0);
	tint = gl_Color;
	block = 0.0;
	vec3 view = (gl_ModelViewMatrix * gl_Vertex).xyz;
	pos = (gbufferModelViewInverse * vec4(view, 1.0)).xyz;
	vec3 n = gl_NormalMatrix * gl_Normal;
	normal = dot(n, n) < 0.0001 ? vec3(0.0, 1.0, 0.0) : mat3(gbufferModelViewInverse) * normalize(n);
	gl_Position = gl_ProjectionMatrix * vec4(view, 1.0);
#ifdef TERRAIN
	block = mc_Entity.x;
	bool top = gl_MultiTexCoord0.y < mc_midTexCoord.y;
	if (light.y > 0.3 && ((block > 10001.5 && block < 10002.5 && top) || (block > 10002.5 && block < 10003.5))) {
		pos += wind(pos + cameraPosition, frameTimeCounter) * light.y;
		gl_Position = gl_ProjectionMatrix * gbufferModelView * vec4(pos, 1.0);
	}
#endif
}
`;

const WORLD_FRAGMENT = `#include "/lib/settings.glsl"
#include "/lib/look.glsl"
#include "/lib/shadow.glsl"
#include "/lib/fog.glsl"

uniform sampler2D gtexture;
uniform float alphaTestRef;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;
uniform vec3 sunPosition;
uniform float rainStrength;
uniform float frameTimeCounter;
uniform float nightVision;
uniform float darknessLightFactor;
uniform float ambientLight;
uniform int heldBlockLightValue;
uniform int heldBlockLightValue2;
uniform vec4 entityColor;
#ifndef NO_SKY
uniform bool hasSkylight;
#ifdef SHADOWS
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform sampler2DShadow shadowtex0;
uniform sampler2DShadow shadowtex1;
uniform sampler2D shadowcolor0;
#endif
#endif

in vec2 uv;
in vec2 light;
in vec4 tint;
in vec3 pos;
in vec3 normal;
flat in float block;

#ifdef TERRAIN
/* RENDERTARGETS: 0,3 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outMark; // normal air; alpha di atas 0.5 = air, 0.25 = tanaman
#else
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
#endif

#ifndef NO_SKY
/** Bagian cahaya matahari yang sampai ke titik ini. */
vec3 shadowAt(vec3 n) {
	float open = smoothstep(0.75, 0.95, light.y);
#ifndef SHADOWS
	return vec3(open);
#else
	float dist = length(pos.xz);
	if (dist > shadowDistance) return vec3(open);
	vec3 p = pos + n * 0.012;
#if defined SHADOW_PIXELS && defined TERRAIN
	// Bayangan ditarik ke tengah piksel tekstur, jadi tepinya ikut kotak-kotak.
	vec3 offset = fract(cameraPosition);
	p = (floor((p + offset) * 16.0) + 0.5) / 16.0 - offset;
#endif
	p += n * (0.05 + dist * 0.0035);
	vec3 s = shadowWarp((shadowProjection * (shadowModelView * vec4(p, 1.0))).xyz) * 0.5 + 0.5;
	s.z -= 0.0002;
	float radius = (0.4 + SHADOW_SOFT * 2.5) / float(shadowMapResolution), all = 0.0, solid = 0.0;
	for (int x = -1; x <= 1; x++) {
		for (int y = -1; y <= 1; y++) {
			vec3 q = s + vec3(vec2(float(x), float(y)) * radius, 0.0);
			all += texture(shadowtex0, q);
			solid += texture(shadowtex1, q);
		}
	}
	vec3 lit = vec3(all / 9.0);
	// Kaca berwarna dan air meneruskan cahaya dengan warnanya.
	if (solid > all + 0.01) lit += toLinear(texture(shadowcolor0, s.xy).rgb) * (solid - all) / 9.0;
	lit = mix(vec3(1.0), lit, SHADOW_STRENGTH) * smoothstep(0.0, 0.25, light.y);
	return mix(lit, vec3(open), smoothstep(shadowDistance * 0.8, shadowDistance, dist));
#endif
}
#endif

void main() {
#ifdef UNTEXTURED
	vec4 color = tint;
#else
	vec4 color = texture(gtexture, uv) * tint;
#endif
#ifndef GLINT
	if (color.a < alphaTestRef) discard;
#endif
#ifdef ENTITY
	color.rgb = mix(color.rgb, entityColor.rgb, entityColor.a);
#endif
	Sky s = skyAt(normalize(mat3(gbufferModelViewInverse) * sunPosition), rainStrength);
	vec3 albedo = toLinear(color.rgb), n = normalize(normal);
	bool water = block > 10000.5 && block < 10001.5;

#if defined UNLIT
	color.rgb = albedo * UNLIT;
#elif defined CLOUDS
	color.rgb = albedo * (skyLight(s) * 1.1 + sunLight(s) * (0.35 + 0.25 * n.y));
#else
	bool plant = block > 10001.5 && block < 10003.5;
	float torch = light.x;
#ifdef HAND_LIGHT
	torch = max(torch, float(max(heldBlockLightValue, heldBlockLightValue2)) / 15.0 - length(pos) / 15.0);
#endif
	vec3 total = torchLight(torch) + CAVE_LIGHT * vec3(0.17, 0.18, 0.2) + nightVision * 0.7;
#ifdef NO_SKY
	vec3 air = toLinear(fogColor);
	total += mix(vec3(1.0), air / max(lum(air), 0.02), 0.25) * (0.09 + ambientLight * 0.65) * (0.7 + 0.3 * n.y) * AMBIENT;
	vec3 direct = vec3(0.0);
#else
	total += skyLight(s) * light.y * light.y * (0.78 + 0.22 * n.y);
	if (!hasSkylight) total += ambientLight * 0.6 + 0.05;
#if defined PARTICLE
	float facing = 0.6;
#else
	float facing = plant ? 0.45 + 0.35 * max(dot(n, s.light), 0.0) : max(dot(n, s.light), 0.0);
#endif
	vec3 direct = vec3(0.0);
	if (hasSkylight && facing > 0.0) direct = sunLight(s) * shadowAt(plant ? vec3(0.0, 1.0, 0.0) : n);
	total += direct * steps(facing);
#endif
	total *= 1.0 - darknessLightFactor * 0.8;
	float glow = 0.0;
	if (block > 10003.5 && block < 10004.5) glow = smoothstep(0.12, 0.7, max(albedo.r, max(albedo.g, albedo.b))) * GLOW * 2.4;
#ifdef WATER
	if (water) {
		vec3 dir = normalize(pos);
		vec3 ripple = n.y > 0.5 ? waterNormal((pos + cameraPosition).xz, frameTimeCounter) : n;
		float grazing = pow(1.0 - saturate(dot(-dir, ripple)), 4.0);
		albedo = WATER_COLOR * (0.75 + 0.5 * lum(texture(gtexture, uv).rgb));
		float shine = pow(saturate(dot(reflect(dir, ripple), s.light)), 260.0) * 2.5;
		color.rgb = albedo * total + direct * shine;
		color.a = saturate(mix(WATER_ALPHA, 1.0, grazing * 0.6) + shine);
		outMark = vec4(ripple * 0.5 + 0.5, isEyeInWater == 1 ? 0.0 : 0.5 + 0.5 * light.y);
	} else {
		color.rgb = albedo * (total + glow);
		outMark = vec4(0.0);
	}
#else
	color.rgb = albedo * (total + glow);
#ifdef TERRAIN
	outMark = vec4(0.0, 0.0, 0.0, plant ? 0.25 : 0.0);
#endif
#endif
#endif

#ifndef GLINT
	vec4 fog = fogAt(s, pos);
#if defined CLOUDS
	color.a *= 1.0 - smoothstep(far * 0.9, max(far * 2.0, 260.0), length(pos.xz));
#elif defined ADDITIVE
	color.rgb *= 1.0 - fog.a;
#else
	color.rgb = mix(color.rgb, fog.rgb, fog.a);
#endif
#endif
	outColor = color;
}
`;

export const PROGRAMS = {
  world: { vsh: WORLD_VERTEX, fsh: WORLD_FRAGMENT },

  shadow: {
    vsh: `#include "/lib/settings.glsl"
#include "/lib/look.glsl"
#include "/lib/shadow.glsl"

uniform mat4 shadowModelViewInverse;
uniform mat4 shadowModelView;
uniform vec3 cameraPosition;
uniform float frameTimeCounter;

in vec4 mc_Entity;
in vec4 mc_midTexCoord;

out vec2 uv;
out vec4 tint;
flat out float block;

void main() {
	uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	float sky = (gl_TextureMatrix[1] * gl_MultiTexCoord1).y;
	tint = gl_Color;
	block = mc_Entity.x;
	vec4 view = gl_ModelViewMatrix * gl_Vertex;
	bool top = gl_MultiTexCoord0.y < mc_midTexCoord.y;
	if (sky > 0.3 && ((block > 10001.5 && block < 10002.5 && top) || (block > 10002.5 && block < 10003.5))) {
		vec3 pos = (shadowModelViewInverse * view).xyz;
		view = shadowModelView * vec4(pos + wind(pos + cameraPosition, frameTimeCounter) * sky, 1.0);
	}
	gl_Position = gl_ProjectionMatrix * view;
	gl_Position.xyz = shadowWarp(gl_Position.xyz);
}
`,
    fsh: `#include "/lib/settings.glsl"
uniform sampler2D gtexture;

in vec2 uv;
in vec4 tint;
flat in float block;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
	vec4 color = texture(gtexture, uv) * tint;
	if (color.a < 0.1) discard;
	if (block > 10000.5 && block < 10001.5) color = vec4(0.75, 0.88, 0.95, 1.0);
	outColor = vec4(mix(vec3(1.0), color.rgb, min(color.a * 1.5, 1.0)), 1.0);
}
`,
  },

  // Hanya bintang; warna langitnya dibuat di deferred.
  stars: {
    vsh: `out vec4 tint;
void main() {
	tint = gl_Color;
	gl_Position = gl_ProjectionMatrix * (gl_ModelViewMatrix * gl_Vertex);
}
`,
    fsh: `#include "/lib/settings.glsl"
uniform int renderStage;
in vec4 tint;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
void main() {
	if (renderStage != MC_RENDER_STAGE_STARS) discard;
	outColor = vec4(tint.rgb * STARS, tint.a);
}
`,
  },

  sun: {
    vsh: `out vec2 uv;
out vec4 tint;
void main() {
	uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	tint = gl_Color;
	gl_Position = gl_ProjectionMatrix * (gl_ModelViewMatrix * gl_Vertex);
}
`,
    fsh: `#include "/lib/settings.glsl"
#include "/lib/look.glsl"
uniform sampler2D gtexture;
uniform int renderStage;
in vec2 uv;
in vec4 tint;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
void main() {
	vec4 color = texture(gtexture, uv) * tint;
	vec3 c = toLinear(color.rgb);
	if (renderStage == MC_RENDER_STAGE_SUN) c *= SUN_COLOR * 4.0;
	else if (renderStage == MC_RENDER_STAGE_MOON) c *= mix(vec3(1.0), NIGHT_COLOR, 0.5) * 2.0;
	outColor = vec4(c, color.a);
}
`,
  },

  screen: {
    vsh: `out vec2 uv;
void main() {
	uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	gl_Position = gl_ProjectionMatrix * (gl_ModelViewMatrix * gl_Vertex);
}
`,
  },

  deferred: {
    fsh: `// Warna langit di belakang semua benda.
#include "/lib/settings.glsl"
#include "/lib/look.glsl"
#include "/lib/fog.glsl"

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform vec3 sunPosition;
uniform float rainStrength;

in vec2 uv;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
	vec3 color = texture(colortex0, uv).rgb;
	if (texture(depthtex0, uv).r >= 1.0) {
		Sky s = skyAt(normalize(mat3(gbufferModelViewInverse) * sunPosition), rainStrength);
		vec4 view = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
		vec3 dir = normalize(mat3(gbufferModelViewInverse) * (view.xyz / view.w));
		if (isEyeInWater == 1) color = deepWater(s);
		else if (isEyeInWater > 1) color = toLinear(fogColor);
#ifdef NO_SKY
		else color += toLinear(fogColor);
#else
		else color = color * smoothstep(-0.05, 0.1, dir.y) + skyColor(s, dir);
#endif
	}
	outColor = vec4(color, 1.0);
}
`,
  },

  composite: {
    fsh: `// Pantulan air, garis tepi, sinar matahari, dan efek buta.
#include "/lib/settings.glsl"
#include "/lib/look.glsl"
#include "/lib/fog.glsl"

uniform sampler2D colortex0;
uniform sampler2D colortex3;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform vec3 sunPosition;
uniform vec3 shadowLightPosition;
uniform float rainStrength;
uniform float blindness;
uniform float darknessFactor;
uniform float viewWidth;
uniform float viewHeight;

in vec2 uv;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 toScreen(vec3 view) {
	vec4 p = gbufferProjection * vec4(view, 1.0);
	return p.xyz / p.w * 0.5 + 0.5;
}

vec3 toView(vec2 at, float depth) {
	vec4 p = gbufferProjectionInverse * (vec4(at, depth, 1.0) * 2.0 - 1.0);
	return p.xyz / p.w;
}

float noise(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

/** Menelusuri pantulan di gambar. @return titik di layar, z = 0 kalau tidak kena apa-apa */
vec3 trace(vec3 from, vec3 dir) {
	float len = 0.6 + 0.4 * noise(gl_FragCoord.xy);
	vec3 p = from;
	for (int i = 0; i < 26; i++) {
		vec3 last = p;
		p += dir * len;
		vec3 at = toScreen(p);
		if (p.z > -0.05 || at.x < 0.0 || at.x > 1.0 || at.y < 0.0 || at.y > 1.0) return vec3(0.0);
		float depth = texture(depthtex1, at.xy).r;
		float behind = toView(at.xy, depth).z - p.z;
		if (depth < 1.0 && behind > 0.0 && behind < len * 2.0 + 0.5) {
			for (int j = 0; j < 5; j++) {
				vec3 mid = (last + p) * 0.5;
				at = toScreen(mid);
				if (toView(at.xy, texture(depthtex1, at.xy).r).z > mid.z) p = mid; else last = mid;
			}
			vec2 edge = smoothstep(0.0, 0.12, at.xy) * smoothstep(0.0, 0.12, 1.0 - at.xy);
			return vec3(at.xy, edge.x * edge.y);
		}
		len *= 1.22;
	}
	return vec3(0.0);
}

void main() {
	vec3 color = texture(colortex0, uv).rgb;
	float depth = texture(depthtex0, uv).r;
	vec3 view = toView(uv, depth);
	Sky s = skyAt(normalize(mat3(gbufferModelViewInverse) * sunPosition), rainStrength);

#if WATER_REFLECT > 0
	vec4 water = texture(colortex3, uv);
	if (water.a > 0.4) {
		vec3 n = mat3(gbufferModelView) * normalize(water.rgb * 2.0 - 1.0);
		vec3 dir = normalize(view), ray = reflect(dir, n);
		vec3 worldRay = mat3(gbufferModelViewInverse) * ray;
		float open = smoothstep(0.55, 1.0, water.a);
#ifdef NO_SKY
		vec3 mirror = toLinear(fogColor);
#else
		vec3 mirror = skyColor(s, vec3(worldRay.x, abs(worldRay.y), worldRay.z)) * open;
#endif
#if WATER_REFLECT > 1
		vec3 hit = trace(view, ray);
		if (hit.z > 0.0) mirror = mix(mirror, texture(colortex0, hit.xy).rgb, hit.z);
#endif
		float fresnel = 0.06 + 0.94 * pow(1.0 - saturate(dot(-dir, n)), 5.0);
		vec4 fog = fogAt(s, mat3(gbufferModelViewInverse) * view);
		color = mix(color, mirror, fresnel * (1.0 - fog.a));
	}
#endif

#ifdef OUTLINE
	// Tangan (kedalaman di bawah 0.56) dilewati karena skalanya berbeda, tanaman karena helainya jadi hitam semua.
	float mark = texture(colortex3, uv).a;
	if (depth < 1.0 && depth > 0.56 && (mark < 0.1 || mark > 0.4)) {
		vec2 px = max(1.0, floor(viewHeight / 700.0)) / vec2(viewWidth, viewHeight);
		float sum = toView(uv + vec2(px.x, 0.0), texture(depthtex0, uv + vec2(px.x, 0.0)).r).z + toView(uv - vec2(px.x, 0.0), texture(depthtex0, uv - vec2(px.x, 0.0)).r).z
			+ toView(uv + vec2(0.0, px.y), texture(depthtex0, uv + vec2(0.0, px.y)).r).z + toView(uv - vec2(0.0, px.y), texture(depthtex0, uv - vec2(0.0, px.y)).r).z;
		float edge = smoothstep(0.03, 0.09, abs(sum - 4.0 * view.z) / -view.z);
		color *= 1.0 - edge * OUTLINE_POWER * (1.0 - smoothstep(40.0, 90.0, -view.z));
	}
#endif

#if defined GOD_RAYS && !defined NO_SKY
	vec3 sun = normalize(shadowLightPosition);
	if (sun.z < -0.1 && isEyeInWater == 0) {
		vec2 at = toScreen(sun * 100.0).xy;
		vec2 stride = (at - uv) / 14.0;
		vec2 p = uv + stride * noise(gl_FragCoord.xy);
		float open = 0.0;
		for (int i = 0; i < 14; i++) {
			if (p.x > 0.0 && p.x < 1.0 && p.y > 0.0 && p.y < 1.0) open += step(1.0, texture(depthtex0, p).r);
			p += stride;
		}
		float near = pow(saturate(dot(normalize(view), sun)), 6.0);
		color += sunLight(s) * open / 14.0 * near * RAYS * 0.22 * smoothstep(-0.1, -0.4, sun.z) * (0.4 + 0.6 * s.dusk);
	}
#endif

	color *= exp(-length(view) * (blindness * 0.7 + darknessFactor * 0.12));
	outColor = vec4(color, 1.0);
}
`,
  },

  // Cahaya berpendar: ambil bagian terang, lalu kaburkan mendatar dan menurun.
  composite1: {
    fsh: `#include "/lib/settings.glsl"
#include "/lib/look.glsl"
uniform sampler2D colortex0;
uniform float viewWidth;
uniform float viewHeight;
in vec2 uv;
/* RENDERTARGETS: 4 */
layout(location = 0) out vec4 outColor;
void main() {
	vec2 px = 1.0 / vec2(viewWidth, viewHeight);
	vec3 sum = texture(colortex0, uv + px * vec2(-1.0, -1.0)).rgb + texture(colortex0, uv + px * vec2(1.0, -1.0)).rgb
		+ texture(colortex0, uv + px * vec2(-1.0, 1.0)).rgb + texture(colortex0, uv + px * vec2(1.0, 1.0)).rgb;
	sum = min(sum * 0.25, vec3(8.0));
	outColor = vec4(sum * smoothstep(0.7, 2.2, lum(sum) + 0.35 * max(sum.r, max(sum.g, sum.b))), 1.0);
}
`,
  },
  blur: {
    fsh: `#include "/lib/settings.glsl"
uniform sampler2D colortex4;
uniform float viewWidth;
uniform float viewHeight;
in vec2 uv;
/* RENDERTARGETS: 4 */
layout(location = 0) out vec4 outColor;
void main() {
	vec2 px = BLUR * 4.0 * max(1.0, viewHeight / 900.0) / vec2(viewWidth, viewHeight);
	vec3 sum = vec3(0.0);
	float weight = 0.0;
	for (int i = -10; i <= 10; i++) {
		float x = float(i), w = exp(-x * x / 34.0);
		sum += texture(colortex4, uv + px * x * 1.4).rgb * w;
		weight += w;
	}
	outColor = vec4(sum / weight, 1.0);
}
`,
  },

  final: {
    fsh: `// Warna akhir.
#include "/lib/settings.glsl"
#include "/lib/look.glsl"
uniform sampler2D colortex0;
#ifdef BLOOM
uniform sampler2D colortex4;
#endif
in vec2 uv;
layout(location = 0) out vec4 outColor;
void main() {
	vec3 color = texture(colortex0, uv).rgb;
#ifdef BLOOM
	color += texture(colortex4, uv).rgb * BLOOM_POWER * 0.7;
#endif
	color *= EXPOSURE * vec3(1.0 + WARMTH * 0.22, 1.0 + WARMTH * 0.03, 1.0 - WARMTH * 0.22);
	color = toSrgb(1.0 - exp(-1.25 * color));
	color = mix(color, color * color * (3.0 - 2.0 * color), CONTRAST);
	color = mix(vec3(lum(color)), color, SATURATION);
	color *= 1.0 - VIGNETTE * smoothstep(0.35, 0.95, length(uv - 0.5) * 1.25);
	// Sedikit bintik halus supaya langit tidak bergaris-garis.
	color += (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
	outColor = vec4(color, 1.0);
}
`,
  },
};
