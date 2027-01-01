// Menggambar model mob Bedrock/GeckoLib (.geo.json) ke canvas, dipakai untuk potret mob di halaman paket.
"use strict";

const Model = (() => {
	const SIZE = 480;
	let gl, program, canvas;

	const multiply = (a, b) => {
		const out = new Array(16).fill(0);
		for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) for (let k = 0; k < 4; k++) out[c * 4 + r] += a[k * 4 + r] * b[c * 4 + k];
		return out;
	};
	const move = (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1];
	const turn = (axis, degrees) => {
		const s = Math.sin(degrees * Math.PI / 180), c = Math.cos(degrees * Math.PI / 180);
		return axis === 0 ? [1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]
			: axis === 1 ? [c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]
			: [c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1];
	};
	const apply = (m, [x, y, z], w = 1) => [0, 1, 2].map(i => m[i] * x + m[4 + i] * y + m[8 + i] * z + m[12 + i] * w);

	// Format Bedrock mencerminkan sumbu X, jadi pivot X dan putaran X/Y dibalik.
	function pivoted(matrix, pivot = [0, 0, 0], rotation = [0, 0, 0]) {
		const [x, y, z] = [-pivot[0], pivot[1], pivot[2]];
		let m = multiply(matrix, move(x, y, z));
		m = multiply(multiply(multiply(m, turn(2, rotation[2])), turn(1, -rotation[1])), turn(0, -rotation[0]));
		return multiply(m, move(-x, -y, -z));
	}

	// Tiap sisi: arah hadap, lalu sudut kiri-atas, kanan-atas, kanan-bawah, kiri-bawah gambar (0 = sisi kecil, 1 = sisi besar).
	const FACES = {
		north: [[0, 0, -1], [1, 1, 0], [0, 1, 0], [0, 0, 0], [1, 0, 0]],
		south: [[0, 0, 1], [0, 1, 1], [1, 1, 1], [1, 0, 1], [0, 0, 1]],
		east: [[1, 0, 0], [1, 1, 1], [1, 1, 0], [1, 0, 0], [1, 0, 1]],
		west: [[-1, 0, 0], [0, 1, 0], [0, 1, 1], [0, 0, 1], [0, 0, 0]],
		up: [[0, 1, 0], [0, 1, 0], [1, 1, 0], [1, 1, 1], [0, 1, 1]],
		down: [[0, -1, 0], [0, 0, 1], [1, 0, 1], [1, 0, 0], [0, 0, 0]],
	};

	function faceUv(cube, face) {
		if (!Array.isArray(cube.uv)) {
			const f = cube.uv && cube.uv[face];
			if (!f) return null;
			const [u, v] = f.uv, [w, h] = f.uv_size;
			return face === "up" || face === "down" ? [u + w, v + h, u, v] : [u, v, u + w, v + h];
		}
		const [u, v] = cube.uv, [w, h, d] = cube.size.map(Math.floor);
		const box = {
			east: [0, d, d, d + h], north: [d, d, d + w, d + h], west: [d + w, d, 2 * d + w, d + h], south: [2 * d + w, d, 2 * d + 2 * w, d + h],
			up: [d + w, d, d, 0], down: [d + 2 * w, 0, d + w, d],
		};
		const side = cube.mirror && face === "east" ? "west" : cube.mirror && face === "west" ? "east" : face;
		let [a, b, c, e] = box[side];
		if (cube.mirror) [a, c] = [c, a];
		return [u + a, v + b, u + c, v + e];
	}

	/** Mengubah geometri jadi daftar segitiga: posisi (3), arah hadap (3), uv (2) per titik. */
	function build(geo) {
		const model = geo["minecraft:geometry"][0];
		const width = model.description.texture_width, height = model.description.texture_height;
		const bones = new Map(model.bones.map(b => [b.name, b])), cache = new Map();
		const matrixOf = (bone, depth = 0) => {
			if (!cache.has(bone.name)) {
				const parent = depth < 64 && bones.get(bone.parent);
				cache.set(bone.name, pivoted(parent ? matrixOf(parent, depth + 1) : move(0, 0, 0), bone.pivot, bone.rotation));
			}
			return cache.get(bone.name);
		};
		const out = [], min = [1e9, 1e9, 1e9], max = [-1e9, -1e9, -1e9];
		for (const bone of model.bones) for (const cube of bone.cubes || []) {
			const grow = cube.inflate || 0, size = cube.size;
			const low = [-(cube.origin[0] + size[0]), cube.origin[1], cube.origin[2]].map(v => v - grow);
			const high = low.map((v, i) => v + size[i] + 2 * grow);
			const matrix = cube.rotation ? pivoted(matrixOf(bone), cube.pivot, cube.rotation) : matrixOf(bone);
			for (const face in FACES) {
				const uv = faceUv(cube, face);
				if (!uv) continue;
				const [facing, ...corners] = FACES[face];
				const normal = apply(matrix, facing, 0);
				const points = corners.map((corner, i) => {
					const p = apply(matrix, corner.map((c, axis) => c ? high[axis] : low[axis]));
					p.forEach((v, axis) => { min[axis] = Math.min(min[axis], v); max[axis] = Math.max(max[axis], v); });
					return [...p, ...normal, uv[i === 1 || i === 2 ? 2 : 0] / width, uv[i >= 2 ? 3 : 1] / height];
				});
				for (const i of [0, 1, 2, 0, 2, 3]) out.push(...points[i]);
			}
		}
		const center = min.map((v, i) => (v + max[i]) / 2);
		let radius = 1;
		for (let i = 0; i < out.length; i += 8) radius = Math.max(radius, Math.hypot(out[i] - center[0], out[i + 1] - center[1], out[i + 2] - center[2]));
		return { data: new Float32Array(out), count: out.length / 8, center, radius };
	}

	function start() {
		canvas = document.createElement("canvas");
		canvas.width = canvas.height = SIZE;
		gl = canvas.getContext("webgl", { alpha: true, antialias: true, preserveDrawingBuffer: true });
		if (!gl) throw new Error("WebGL tidak tersedia");
		program = gl.createProgram();
		const shader = (type, source) => {
			const s = gl.createShader(type);
			gl.shaderSource(s, source);
			gl.compileShader(s);
			gl.attachShader(program, s);
		};
		shader(gl.VERTEX_SHADER, `attribute vec3 p, n; attribute vec2 t; uniform mat4 m; uniform vec3 c; uniform float s; varying vec2 uv; varying float light;
			void main() {
				vec4 q = m * vec4(p - c, 1.0); vec3 d = (m * vec4(n, 0.0)).xyz;
				gl_Position = vec4(q.xy * s, -q.z * s * 0.5, 1.0);
				uv = t; light = 0.62 + 0.38 * max(0.0, dot(normalize(d), normalize(vec3(-0.5, 0.8, 0.6))));
			}`);
		// Alpha kecil di tekstur Studio berarti piksel menyala, jadi hanya alpha 0 yang bolong.
		shader(gl.FRAGMENT_SHADER, `precision mediump float; uniform sampler2D tex; varying vec2 uv; varying float light;
			void main() {
				vec4 c = texture2D(tex, uv);
				if (c.a < 0.02) discard;
				gl_FragColor = vec4(c.rgb * (c.a < 0.2 ? 1.15 : light * 1.15), 1.0);
			}`);
		gl.linkProgram(program);
		gl.useProgram(program);
		gl.enable(gl.DEPTH_TEST);
		gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
	}

	/** Memuat model sekali; hasilnya bisa digambar berkali-kali dengan sudut berbeda. */
	function load(geo, image) {
		if (!gl) start();
		const mesh = build(geo);
		mesh.buffer = gl.createBuffer();
		gl.bindBuffer(gl.ARRAY_BUFFER, mesh.buffer);
		gl.bufferData(gl.ARRAY_BUFFER, mesh.data, gl.STATIC_DRAW);
		mesh.texture = gl.createTexture();
		gl.bindTexture(gl.TEXTURE_2D, mesh.texture);
		gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, image);
		for (const [key, value] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) {
			gl.texParameteri(gl.TEXTURE_2D, key, value);
		}
		return mesh;
	}

	/** Skala dari kotak hasil proyeksi, supaya mob memenuhi bingkai di semua sudut putar. */
	function draw(mesh, target, angle, fixed) {
		const view = multiply(turn(0, 18), turn(1, angle));
		let reach = 0;
		if (fixed) reach = mesh.radius * 0.92;
		else for (let i = 0; i < mesh.data.length; i += 8) {
			const q = apply(view, [0, 1, 2].map(k => mesh.data[i + k] - mesh.center[k]));
			reach = Math.max(reach, Math.abs(q[0]), Math.abs(q[1]));
		}
		gl.viewport(0, 0, SIZE, SIZE);
		gl.clearColor(0, 0, 0, 0);
		gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
		gl.bindBuffer(gl.ARRAY_BUFFER, mesh.buffer);
		gl.bindTexture(gl.TEXTURE_2D, mesh.texture);
		for (const [name, size, offset] of [["p", 3, 0], ["n", 3, 12], ["t", 2, 24]]) {
			const at = gl.getAttribLocation(program, name);
			gl.enableVertexAttribArray(at);
			gl.vertexAttribPointer(at, size, gl.FLOAT, false, 32, offset);
		}
		gl.uniformMatrix4fv(gl.getUniformLocation(program, "m"), false, view);
		gl.uniform3fv(gl.getUniformLocation(program, "c"), mesh.center);
		gl.uniform1f(gl.getUniformLocation(program, "s"), 0.94 / reach);
		gl.drawArrays(gl.TRIANGLES, 0, mesh.count);
		const context = target.getContext("2d");
		context.clearRect(0, 0, target.width, target.height);
		context.imageSmoothingQuality = "high";
		context.drawImage(canvas, 0, 0, target.width, target.height);
	}

	return { load, draw };
})();
