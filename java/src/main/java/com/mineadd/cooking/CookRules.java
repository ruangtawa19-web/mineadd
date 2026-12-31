package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.rune.RuneRules;
import com.mineadd.rune.Stat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;

/** Semua angka masakan: data/mineadd/masak/aturan.json, bisa dicoba ulang dengan /reload. Dikirim ke client untuk ditulis di layar. */
public final class CookRules {
	/** min dan max = derajat yang dibutuhkan alatnya dan batas gosongnya; burn = tick sampai gosong. time, saturation, restore, buff = pengali. over = lama pemulihannya, 0 = seketika. */
	public record Way(int min, int max, int burn, float time, float saturation, float restore, int over, float buff) {
		static final Codec<Way> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("min", 0).forGetter(Way::min), Codec.INT.optionalFieldOf("max", 0).forGetter(Way::max),
				Codec.intRange(0, 72000).optionalFieldOf("burn", 0).forGetter(Way::burn), Codec.floatRange(0.01f, 100).fieldOf("time").forGetter(Way::time),
				Codec.floatRange(0, 10).fieldOf("saturation").forGetter(Way::saturation), Codec.floatRange(0, 10).fieldOf("restore").forGetter(Way::restore),
				Codec.intRange(0, 72000).fieldOf("over").forGetter(Way::over), Codec.floatRange(0, 10).fieldOf("buff").forGetter(Way::buff)).apply(i, Way::new));
	}

	/** Sumbangan satu bahan: kenyang, persen darah, mana, dan energi, dan buff sementaranya. */
	record Worth(float hunger, float health, float mana, float energy, Map<Stat, Float> buff) {
		static final Codec<Worth> CODEC = RecordCodecBuilder.create(i -> i.group(amount("hunger").forGetter(Worth::hunger), amount("health").forGetter(Worth::health), amount("mana").forGetter(Worth::mana),
				amount("energy").forGetter(Worth::energy), RuneRules.STATS.optionalFieldOf("buff", Map.of()).forGetter(Worth::buff)).apply(i, Worth::new));

		private static com.mojang.serialization.MapCodec<Float> amount(String name) {
			return Codec.floatRange(0, 100).optionalFieldOf(name, 0f);
		}
	}

	/** chance = peluang jatuh tiap bagian; rare = pengali buff bagian anomali, rareBuff = tambahannya. */
	record Mobs(Map<Part.Kind, Float> chance, Map<Atom, Map<Stat, Float>> element, float rare, Map<Stat, Float> rareBuff, int poison) {
		static final Codec<Mobs> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Part.Kind.CODEC, Codec.floatRange(0, 1)).fieldOf("chance").forGetter(Mobs::chance),
				Codec.unboundedMap(named(Atom::of, Atom::id), RuneRules.STATS).fieldOf("element").forGetter(Mobs::element), Codec.floatRange(1, 10).fieldOf("rare").forGetter(Mobs::rare),
				RuneRules.STATS.fieldOf("rare_buff").forGetter(Mobs::rareBuff), Codec.intRange(0, 72000).fieldOf("poison").forGetter(Mobs::poison)).apply(i, Mobs::new));
	}

	/** buff = lama buff, longer = tambahan lamanya per garam, cleanse = bagian efek buruk yang hilang per kunyit, risk = peluang sakit dari irisan mentah. */
	record Table(int buff, float longer, float cleanse, float risk) {
		static final Codec<Table> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, 72000).fieldOf("buff").forGetter(Table::buff), Codec.floatRange(0, 10).fieldOf("longer").forGetter(Table::longer),
				Codec.floatRange(0, 1).fieldOf("cleanse").forGetter(Table::cleanse), Codec.floatRange(0, 1).fieldOf("risk").forGetter(Table::risk)).apply(i, Table::new));
	}

	/** rise dan fall = derajat per tick; hotter = tambahan kecepatan memasak tiap 1.000 derajat di atas kebutuhan alatnya. scorch = tiap sekian derajat di atas batas alatnya, hitungan gosongnya bertambah cepat satu kali lipat. portion = tambahan waktu tiap porsi sesudah yang pertama. */
	record Stove(float rise, float fall, float hotter, float scorch, int time, int timeEach, float portion) {
		static final Codec<Stove> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0.01f, 100).fieldOf("rise").forGetter(Stove::rise), Codec.floatRange(0.01f, 100).fieldOf("fall").forGetter(Stove::fall),
				Codec.floatRange(0, 10).fieldOf("hotter").forGetter(Stove::hotter), Codec.floatRange(1, 10000).fieldOf("scorch").forGetter(Stove::scorch),
				Codec.intRange(1, 72000).fieldOf("time").forGetter(Stove::time), Codec.intRange(0, 72000).fieldOf("time_each").forGetter(Stove::timeEach),
				Codec.floatRange(0, 1).fieldOf("portion").forGetter(Stove::portion)).apply(i, Stove::new));
	}

	/** repeat = nilai bahan ke-1 sampai ke-4 yang sama. */
	record Rules(Stove stove, Map<Method, Way> methods, Map<Food, Worth> foods, Map<Part.Kind, Worth> parts, Mobs mobs, List<Float> repeat, Table table) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(Stove.CODEC.fieldOf("stove").forGetter(Rules::stove), Codec.unboundedMap(Method.CODEC, Way.CODEC).fieldOf("methods").forGetter(Rules::methods),
				Codec.unboundedMap(named(Food::byId, Food::id), Worth.CODEC).fieldOf("foods").forGetter(Rules::foods), Codec.unboundedMap(Part.Kind.CODEC, Worth.CODEC).fieldOf("parts").forGetter(Rules::parts),
				Mobs.CODEC.fieldOf("mobs").forGetter(Rules::mobs), Codec.FLOAT.listOf(Dish.MOST, Dish.MOST).fieldOf("repeat").forGetter(Rules::repeat), Table.CODEC.fieldOf("table").forGetter(Rules::table)).apply(i, Rules::new));
	}

	/** Isi satu hidangan sesudah dihitung. health, mana, energy dalam persen dari maksimal, dibagi rata selama over tick. */
	public record Served(int hunger, float saturation, float health, float mana, float energy, int over, Map<Stat, Float> buff, int buffTicks, float cleanse, boolean warm, float risk, boolean poison) {}

	record Sync(Rules rules, Map<Identifier, Body> bodies) implements CustomPacketPayload {
		static final Type<Sync> TYPE = new Type<>(Mineadd.id("cook_rules"));
		static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(ByteBufCodecs.fromCodecWithRegistries(Rules.CODEC), Sync::rules,
				ByteBufCodecs.fromCodecWithRegistries(Codec.unboundedMap(Identifier.CODEC, Body.CODEC)), Sync::bodies, Sync::new);

		@Override
		public Type<Sync> type() {
			return TYPE;
		}
	}

	private static final Identifier FILE = Mineadd.id("masak/aturan.json");
	/** Warna bagian dari mob yang sudah tidak ada di daftar. */
	private static final int PLAIN = 0xB06A5A;
	private static Rules rules;
	private static Map<Identifier, Body> bodies = Map.of();

	private CookRules() {}

	private static <T> Codec<T> named(Function<String, T> read, Function<T, String> write) {
		return Codec.STRING.comapFlatMap(id -> {
			T made = read.apply(id);
			return made == null ? DataResult.error(() -> "tidak dikenal: " + id) : DataResult.success(made);
		}, write);
	}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("cooking"), (ResourceManagerReloadListener) CookRules::load);
		PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE, Sync.CODEC);
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			if (ServerPlayNetworking.canSend(player, Sync.TYPE)) {
				ServerPlayNetworking.send(player, new Sync(rules, bodies));
			}
		});
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			full(next.methods, Method.values());
			full(next.foods, Food.values());
			full(next.parts, Part.Kind.values());
			full(next.mobs.chance, Part.Kind.values());
			full(next.mobs.element, Atom.ELEMENTS.toArray());
			rules = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	private static void full(Map<?, ?> map, Object[] all) {
		for (Object key : all) {
			if (!map.containsKey(key)) {
				throw new IllegalArgumentException("tanpa angka: " + key);
			}
		}
	}

	static Rules rules() {
		return rules;
	}

	/** Dipanggil client saat angkanya datang dari server. */
	public static void accept(CustomPacketPayload payload) {
		rules = ((Sync) payload).rules;
		bodies = ((Sync) payload).bodies;
	}

	public static CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return Sync.TYPE;
	}

	/** Dipanggil saat daftar mob dibaca: tiap bagian langsung jadi bahan masak. */
	public static void bodies(Map<Identifier, Body> all) {
		bodies = Map.copyOf(all);
	}

	/** Mob yang bagian tubuhnya bisa dimasak. */
	public static Map<Identifier, Body> bodies() {
		return bodies;
	}

	public static int color(Identifier mob) {
		return bodies.containsKey(mob) ? bodies.get(mob).color() : PLAIN;
	}

	/** Banyaknya hidangan yang ada sekarang; bagian biasa dan bagian anomali dihitung sendiri-sendiri. */
	public static int count() {
		return Dish.count(2 * bodies.values().stream().mapToInt(b -> b.parts().size()).sum());
	}

	/** Makin panas dari yang dibutuhkan alatnya, makin cepat matang. */
	public static float speed(Method method, float heat) {
		return method.hot() ? 1 + rules().stove().hotter() * Math.max(0, heat - way(method).min()) / 1000 : 1;
	}

	public static Way way(Method method) {
		return rules.methods.get(method);
	}

	/** Lama memasak hidangan tanpa resep, dalam tick. */
	static int time(Dish dish) {
		return Math.round((rules.stove.time + rules.stove.timeEach * (dish.foods().size() + (dish.part() == null ? 0 : 1) - 1)) * way(dish.method()).time);
	}

	private static void add(Map<Stat, Float> sum, Map<Stat, Float> more, float times) {
		more.forEach((stat, value) -> sum.merge(stat, value * times, Float::sum));
	}

	/** Semua efek hidangan dari rumus. */
	public static Served served(Dish dish) {
		Way way = way(dish.method());
		float hunger = 0, health = 0, mana = 0, energy = 0;
		Map<Stat, Float> buff = new EnumMap<>(Stat.class);
		for (Food food : dish.foods().stream().distinct().toList()) {
			Worth worth = rules.foods.get(food);
			float times = 0;
			for (int i = 0; i < dish.count(food); i++) {
				times += rules.repeat.get(i);
			}
			hunger += worth.hunger * times;
			health += worth.health * times;
			mana += worth.mana * times;
			energy += worth.energy * times;
			add(buff, worth.buff, times);
		}
		boolean poison = false;
		if (dish.part() != null) {
			Worth worth = rules.parts.get(dish.part().kind());
			hunger += worth.hunger;
			health += worth.health;
			mana += worth.mana;
			energy += worth.energy;
			add(buff, worth.buff, 1);
			Body body = bodies.get(dish.part().mob());
			float times = dish.part().rare() ? rules.mobs.rare : 1;
			if (body != null) {
				add(buff, rules.mobs.element.get(body.element()), times);
				poison = body.toxic() && dish.count(Food.TURMERIC) + dish.count(Food.GINGER) == 0;
			}
			if (dish.part().rare()) {
				add(buff, rules.mobs.rareBuff, 1);
			}
		}
		buff.replaceAll((stat, value) -> value * way.buff);
		boolean raw = dish.method() == Method.CUT && (dish.count(Food.MEAT) + dish.count(Food.EGG) > 0 || dish.part() != null);
		int eaten = Math.clamp(Math.round(hunger), 1, 20);
		return new Served(eaten, eaten * way.saturation, health * way.restore, mana * way.restore, energy * way.restore, way.over, Map.copyOf(buff),
				buff.isEmpty() ? 0 : Math.round(rules.table.buff * (1 + rules.table.longer * dish.count(Food.SALT))), Math.min(1, rules.table.cleanse * dish.count(Food.TURMERIC)), dish.count(Food.GINGER) > 0,
				raw ? rules.table.risk : 0, poison);
	}
}
