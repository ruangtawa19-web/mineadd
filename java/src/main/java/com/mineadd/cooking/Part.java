package com.mineadd.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** Satu bagian tubuh mob. rare = dari anomali. Mob mana punya bagian apa ada di data/mineadd/fuse/mob.json; mob yang sudah tidak ada di sana tetap terbaca. */
public record Part(Identifier mob, Kind kind, boolean rare) {
	/** Namanya tersimpan di item pemain: boleh menambah di akhir, jangan menghapus atau mengganti nama. */
	public enum Kind {
		MEAT, LIVER, HEART, BONE, FAT;

		public static final Codec<Kind> CODEC = Codec.STRING.comapFlatMap(id -> byId(id) == null ? DataResult.error(() -> "bagian tidak dikenal: " + id) : DataResult.success(byId(id)), Kind::id);

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		static Kind byId(String id) {
			return Arrays.stream(values()).filter(k -> k.id().equals(id)).findFirst().orElse(null);
		}
	}

	private static final String RARE = "rare";
	public static final Codec<Part> CODEC = Codec.STRING.comapFlatMap(id -> {
		Part part = byId(id);
		return part == null ? DataResult.error(() -> "bagian mob tidak dikenal: " + id) : DataResult.success(part);
	}, Part::id);
	public static final StreamCodec<ByteBuf, Part> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Part::byId, Part::id);

	/** Seperti "mineadd:orc#liver" atau "mineadd:orc#liver#rare". */
	public String id() {
		return mob + "#" + kind.id() + (rare ? "#" + RARE : "");
	}

	/** @return null kalau tulisannya salah */
	static Part byId(String id) {
		String[] cut = id.split("#", -1);
		Identifier mob = Identifier.tryParse(cut[0]);
		Kind kind = cut.length < 2 ? null : Kind.byId(cut[1]);
		boolean rare = cut.length == 3 && cut[2].equals(RARE);
		return mob == null || kind == null || cut.length > 2 && !rare ? null : new Part(mob, kind, rare);
	}

	/** Seperti "Hati Orc" atau "Hati Orc Anomali". */
	public Component name() {
		Component of = BuiltInRegistries.ENTITY_TYPE.getOptional(mob).map(t -> (Component) Component.translatable(t.getDescriptionId())).orElse(Component.literal(mob.getPath()));
		Component plain = Component.translatable("mineadd.part." + kind.id(), of);
		return rare ? Component.translatable("mineadd.part.rare", plain) : plain;
	}
}
