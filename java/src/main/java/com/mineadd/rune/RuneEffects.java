package com.mineadd.rune;

import com.mineadd.Mineadd;
import com.mineadd.cooking.Supper;
import com.mineadd.item.gear.WeaponItem;
import com.mineadd.level.Levels;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Menjalankan efek rune dari senjata atau alat di tangan utama dan zirah yang dipakai, ditambah buff makanan. Hanya pemain, hanya di server. */
public final class RuneEffects {
	private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final Map<ServerPlayer, Worn> ALL = new WeakHashMap<>();
	/** Selain mayat hidup, yang ini juga kena damage cahaya. */
	private static final TagKey<EntityType<?>> DARK = TagKey.create(Registries.ENTITY_TYPE, Mineadd.id("lemah/suci"));
	/** Nyawa terbanyak per detik dari memukul, supaya jurus area tidak langsung memenuhi nyawa. */
	private static final float MOST_HEAL = 3;
	private static final int BURN_SECONDS = 3;
	/** Jurus katalis sedang berjalan: damagenya sudah jadi, dan tidak memicu rune lagi. */
	private static boolean bursting;

	/** Peluang satu katalis di satu benda. */
	private record Charm(Atom element, float chance, boolean armor) {}

	private static final class Worn {
		private List<List<Carved>> from = List.of();
		private RuneRules.Rules rules;
		/** Buff dari makanan; batasnya sama dan dihitung bersama rune. */
		private Map<Stat, Float> meal = Map.of();
		private final Map<Stat, Float> total = new EnumMap<>(Stat.class);
		private final List<Charm> charms = new ArrayList<>();
		private float healed;
	}

	private RuneEffects() {}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(RuneEffects::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ALL.clear());
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (context.hasParameter(LootContextParams.BLOCK_STATE)) {
				mined(context, drops);
			} else if (context.hasParameter(LootContextParams.ATTACKING_ENTITY)) {
				hunted(context, drops);
			}
		});
	}

	private static void tick(ServerPlayer player) {
		refresh(player);
		if (player.tickCount % 20 == 0) {
			Worn worn = ALL.get(player);
			worn.healed = 0;
			float regen = of(player, Stat.REGEN) + (player.isInWater() ? of(player, Stat.WATER_REGEN) : 0);
			if (regen > 0 && player.isAlive()) {
				player.heal(regen);
			}
		}
	}

	/** Hitung ulang kalau perlengkapannya berganti. */
	static void refresh(ServerPlayer player) {
		Worn worn = ALL.computeIfAbsent(player, p -> new Worn());
		List<List<Carved>> now = new ArrayList<>();
		for (EquipmentSlot slot : SLOTS) {
			now.add(active(player, slot));
		}
		Map<Stat, Float> meal = Supper.buff(player);
		if (now.equals(worn.from) && worn.rules == RuneRules.rules() && meal.equals(worn.meal)) {
			return;
		}
		worn.meal = meal;
		worn.from = now;
		worn.rules = RuneRules.rules();
		worn.total.clear();
		worn.charms.clear();
		for (int i = 0; i < SLOTS.size(); i++) {
			Place place = Place.of(player.getItemBySlot(SLOTS.get(i)));
			for (Carved carved : now.get(i)) {
				RuneRules.stats(carved, place).forEach((stat, value) -> worn.total.merge(stat, value, Float::sum));
				RuneRules.Catalyst catalyst = RuneRules.catalyst(carved.rune());
				if (catalyst != null) {
					worn.charms.add(new Charm(catalyst.element(), RuneRules.chance(carved), place.group == Place.Group.ARMOR));
				}
			}
		}
		meal.forEach((stat, value) -> worn.total.merge(stat, value, Float::sum));
		worn.total.replaceAll((stat, value) -> Math.min(value, worn.rules.most().getOrDefault(stat, Float.MAX_VALUE)));
		for (Stat stat : Stat.values()) {
			AttributeInstance own = stat.attribute == null ? null : player.getAttribute(stat.attribute);
			if (own != null) {
				own.removeModifier(Mineadd.id("rune/" + stat.id()));
				if (worn.total.containsKey(stat)) {
					own.addTransientModifier(new AttributeModifier(Mineadd.id("rune/" + stat.id()), worn.total.get(stat), stat.operation));
				}
			}
		}
	}

	/** Zirah di tangan tidak berefek, begitu juga rune yang melebihi slot bendanya. */
	private static List<Carved> active(ServerPlayer player, EquipmentSlot slot) {
		ItemStack stack = player.getItemBySlot(slot);
		List<Carved> runes = Runes.of(stack);
		Place place = runes.isEmpty() ? null : Place.of(stack);
		return place == null || (place.group == Place.Group.ARMOR) != slot.isArmor() ? List.of() : runes.subList(0, Math.min(runes.size(), Place.slots(stack)));
	}

	public static float of(ServerPlayer player, Stat stat) {
		Worn worn = ALL.get(player);
		return worn == null ? 0 : worn.total.getOrDefault(stat, 0f);
	}

	/** Pukulan ini dari jurus katalis, damagenya jangan dikali apa pun lagi. */
	public static boolean isBursting() {
		return bursting;
	}

	/** Pengali damage pemain, sebelum dikurangi armor. */
	public static float strike(ServerPlayer player, LivingEntity victim, DamageSource source) {
		Worn worn = ALL.get(player);
		if (worn == null || worn.total.isEmpty()) {
			return 1;
		}
		boolean magic = source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.MAGIC);
		float more = of(player, magic ? Stat.SPELL : Stat.POWER) + (victim.fireImmune() ? 0 : of(player, Stat.FIRE_DAMAGE)) + (victim.isInvertedHealAndHarm() || victim.is(DARK) ? of(player, Stat.SMITE) : 0);
		boolean crit = player.getRandom().nextFloat() < of(player, Stat.CRIT);
		return (1 + Math.min(more, worn.rules.damage())) * (crit ? worn.rules.crit() : 1);
	}

	/** Pukulan pemain mengurangi nyawa sebanyak lost. */
	public static void landed(ServerPlayer player, LivingEntity victim, float lost) {
		Worn worn = ALL.get(player);
		if (bursting || worn == null || worn.total.isEmpty() && worn.charms.isEmpty()) {
			return;
		}
		float heal = Math.min(of(player, Stat.SIPHON) + lost * of(player, Stat.LEECH), MOST_HEAL - worn.healed);
		if (heal > 0) {
			worn.healed += heal;
			player.heal(heal);
		}
		if (of(player, Stat.FIRE_DAMAGE) > 0) {
			victim.igniteForSeconds(BURN_SECONDS);
		}
		if (of(player, Stat.CHILL) > 0) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Math.round(of(player, Stat.CHILL) * 20), 0), player);
		}
		charms(player, victim, lost, false);
	}

	/** Bagian damage yang tetap masuk ke pemain. */
	public static float ward(ServerPlayer player, DamageSource source) {
		return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 1 : (1 - of(player, Stat.WARD)) * (source.is(DamageTypeTags.IS_FIRE) ? 1 - of(player, Stat.FIRE_WARD) : 1);
	}

	/** Pemain baru saja terluka oleh makhluk lain. */
	public static void wounded(ServerPlayer player, DamageSource source, float lost) {
		if (!bursting && ALL.containsKey(player) && source.getEntity() instanceof LivingEntity foe && foe != player && !(foe instanceof Player)) {
			charms(player, foe, lost, true);
		}
	}

	private static void charms(ServerPlayer player, LivingEntity target, float lost, boolean armor) {
		for (Charm charm : List.copyOf(ALL.get(player).charms)) {
			if (charm.armor == armor && player.getRandom().nextFloat() < charm.chance) {
				burst(player, target, charm.element, lost);
			}
		}
	}

	/** Jurus kecil di tempat sasaran. */
	static void burst(ServerPlayer player, LivingEntity target, Atom element, float lost) {
		RuneRules.Burst how = RuneRules.rules().burst();
		ServerLevel level = player.level();
		Vec3 at = target.getBoundingBox().getCenter();
		List<LivingEntity> foes = new ArrayList<>(WeaponItem.foes(level, at, how.radius(), target));
		foes.add(target);
		bursting = true;
		try {
			for (LivingEntity foe : foes) {
				if (foe.isAlive()) {
					foe.damageCooldownTime = 0; // kebal sesaat dari pukulan pemicunya
					foe.hurtOrSimulate(level.damageSources().indirectMagic(player, player), Math.min(how.most(), lost * how.share()));
				}
			}
		} finally {
			bursting = false;
		}
		Fx.hit(level, at, Cast.look(element), 1.2);
	}

	/** Meleleh berlaku untuk semua yang ditambang; tambahan hanya untuk bijih yang tidak menjatuhkan bloknya sendiri, supaya tidak bisa ditaruh dan digandakan terus. */
	private static void mined(LootContext context, List<ItemStack> drops) {
		if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) || of(player, Stat.FORTUNE) + of(player, Stat.SMELT) == 0) {
			return;
		}
		BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
		if (state.is(ConventionalBlockTags.ORES)) {
			more(context, drops, of(player, Stat.FORTUNE), state.getBlock().asItem().getDefaultInstance());
		}
		if (of(player, Stat.SMELT) > 0) {
			drops.replaceAll(stack -> smelted(context.getLevel(), stack));
		}
	}

	private static ItemStack smelted(ServerLevel level, ItemStack stack) {
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).map(recipe -> {
			ItemStack made = recipe.value().assemble(input);
			made.setCount(made.getCount() * stack.getCount());
			return made;
		}).orElse(stack);
	}

	private static void hunted(LootContext context, List<ItemStack> drops) {
		if (context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof ServerPlayer player && of(player, Stat.LOOT) > 0
				&& context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim && !(victim instanceof Player) && !Levels.isBoss(victim)) {
			more(context, drops, of(player, Stat.LOOT), ItemStack.EMPTY);
		}
	}

	/** Tiap jenis yang bisa ditumpuk berpeluang bertambah satu; senjata dan zirah tidak. */
	private static void more(LootContext context, List<ItemStack> drops, float chance, ItemStack except) {
		for (ItemStack stack : List.copyOf(drops)) {
			if (stack.isStackable() && stack.getCount() < stack.getMaxStackSize() && !ItemStack.isSameItem(stack, except) && context.getRandom().nextFloat() < chance) {
				stack.grow(1);
			}
		}
	}
}
