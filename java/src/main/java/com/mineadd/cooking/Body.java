package com.mineadd.cooking;

import com.mineadd.magic.fuse.Atom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Yang bisa dimasak dari satu jenis mob. toxic = hidangannya meracuni kecuali dibumbui penawar. color = warna gambar bagiannya, element = elemen ultimate mobnya. */
public record Body(List<Part.Kind> parts, boolean toxic, int color, Atom element) {
	static final Codec<Body> CODEC = RecordCodecBuilder.create(i -> i.group(Part.Kind.CODEC.listOf().fieldOf("parts").forGetter(Body::parts), Codec.BOOL.fieldOf("toxic").forGetter(Body::toxic),
			Codec.INT.fieldOf("color").forGetter(Body::color), Codec.STRING.xmap(Atom::of, Atom::id).fieldOf("element").forGetter(Body::element)).apply(i, Body::new));
}
