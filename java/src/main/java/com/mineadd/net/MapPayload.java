package com.mineadd.net;

import com.mineadd.Mineadd;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Peta lantai dungeon, dikirim sekali saat pemain tiba. Semua titik memakai koordinat dunia; centerX = pusat lantai di sumbu
 * x. cave = gua delapan lantai, bukan dungeon seratus lantai. goal = lubang turun atau pusat sarang, boss = tujuannya ruang bos. cells sesuai hydra.MapGrid.
 */
public record MapPayload(boolean cave, String goalName, int floor, int size, int centerX, int color, String name, boolean boss, BlockPos start, BlockPos goal,
		List<BlockPos> gates, byte[] cells, long[] explored) implements CustomPacketPayload {
	public static final Type<MapPayload> TYPE = new Type<>(Mineadd.id("map"));
	private static final int LIMIT = 1 << 18;
	private static final StreamCodec<net.minecraft.network.FriendlyByteBuf, List<BlockPos>> POINTS = BlockPos.STREAM_CODEC.<net.minecraft.network.FriendlyByteBuf>cast().apply(ByteBufCodecs.list());

	public static final StreamCodec<RegistryFriendlyByteBuf, MapPayload> CODEC = StreamCodec.of((buf, p) -> {
		buf.writeBoolean(p.cave);
		buf.writeUtf(p.goalName);
		buf.writeVarInt(p.floor).writeVarInt(p.size).writeInt(p.centerX);
		buf.writeInt(p.color);
		buf.writeUtf(p.name);
		buf.writeBoolean(p.boss);
		buf.writeBlockPos(p.start);
		buf.writeBlockPos(p.goal);
		POINTS.encode(buf, p.gates);
		buf.writeVarInt(p.cells.length);
		buf.writeByteArray(pack(p.cells));
		buf.writeLongArray(p.explored);
	}, buf -> new MapPayload(buf.readBoolean(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readUtf(), buf.readBoolean(), buf.readBlockPos(), buf.readBlockPos(),
			POINTS.decode(buf), unpack(Math.min(LIMIT, buf.readVarInt()), buf.readByteArray(LIMIT)), buf.readLongArray()));

	private static byte[] pack(byte[] cells) {
		Deflater deflater = new Deflater();
		try {
			deflater.setInput(cells);
			deflater.finish();
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] part = new byte[8192];
			while (!deflater.finished()) {
				out.write(part, 0, deflater.deflate(part));
			}
			return out.toByteArray();
		} finally {
			deflater.end();
		}
	}

	private static byte[] unpack(int length, byte[] packed) {
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(packed);
			byte[] out = new byte[length];
			int done = 0;
			while (done < length) {
				int n = inflater.inflate(out, done, length - done);
				if (n == 0) {
					break;
				}
				done += n;
			}
			return out;
		} catch (DataFormatException e) {
			throw new IllegalArgumentException("Peta rusak", e);
		} finally {
			inflater.end();
		}
	}

	@Override
	public Type<MapPayload> type() {
		return TYPE;
	}
}
