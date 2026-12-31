package com.mineadd.rune;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Rune yang sudah diukir, dengan kekuatan 1 sampai 5 dari tingkat paduan lempengnya. Kekuatan bukan bagian dari identitasnya. */
public record Carved(Rune rune, int strength) {
	public static final Codec<Carved> CODEC = RecordCodecBuilder.create(i -> i.group(Rune.CODEC.fieldOf("id").forGetter(Carved::rune),
			Codec.intRange(1, 5).fieldOf("strength").forGetter(Carved::strength)).apply(i, Carved::new));
	public static final StreamCodec<ByteBuf, Carved> STREAM_CODEC = StreamCodec.composite(Rune.STREAM_CODEC, Carved::rune, ByteBufCodecs.VAR_INT, Carved::strength, Carved::new);

	/** Isi tooltip runenya: kekuatan, lalu efeknya di tiap golongan benda. */
	public List<Component> lines() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("mineadd.rune.strength", strength).withStyle(ChatFormatting.GOLD));
		for (Place place : List.of(Place.BLADE, Place.CHEST, Place.TOOL)) {
			lines.add(place.group.title().copy().withStyle(ChatFormatting.GRAY));
			effects(place).forEach(line -> lines.add(Component.literal(" ").append(line).withStyle(ChatFormatting.BLUE)));
		}
		return lines;
	}

	/** Efeknya di satu jenis benda. */
	public List<Component> effects(Place place) {
		List<Component> lines = new ArrayList<>();
		RuneRules.stats(this, place).forEach((stat, value) -> lines.add(stat.line(value)));
		RuneRules.Catalyst catalyst = RuneRules.catalyst(rune);
		if (catalyst != null) {
			lines.add(Component.translatable("mineadd.rune.catalyst." + (place.group == Place.Group.ARMOR ? "armor" : "weapon"), Math.max(1, Math.round(RuneRules.chance(this) * 100)) + "%",
					Component.translatable("mineadd.fuse." + catalyst.element().id())));
		}
		return lines;
	}
}
