"""Pembantu animasi yang dipakai semua model."""
import math


def hold(v):
	return [(0, v, "linear")]


def sway(seconds, base, amp, phase=0.0, steps=8):
	"""Ayunan sinus di sekitar sikap dasar; kunci pertama dan terakhir sama, jadi putarannya mulus."""
	return [(round(seconds * i / steps, 3), tuple(b + a * math.sin(2 * math.pi * ((i % steps) / steps + phase)) for b, a in zip(base, amp)), "linear")
		for i in range(steps + 1)]


def frames(stance, poses):
	"""poses: [(detik, kurva, {tulang: sudut})]; tulang yang tidak disebut kembali ke sikap berdiri."""
	bones = sorted({b for _, _, pose in poses for b in pose} | set(stance))
	return {b: [(t, pose.get(b, stance.get(b, (0, 0, 0))), c) for t, c, pose in poses] for b in bones}
