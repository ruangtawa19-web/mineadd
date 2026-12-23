package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mineadd.Mineadd;
import com.mineadd.mixin.RangedAttributeAccessor;
import com.mineadd.studio.skill.SkillWandItem;
import com.mineadd.studio.skill.StudioSkill;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Membaca paket Mineadd Studio dari folder "mineadd-studio" di folder game, lalu mendaftarkan isinya.
 * Paket atau entri yang rusak dilewati dan dilaporkan lewat chat, tidak membuat game gagal dibuka.
 */
public final class StudioContent {
	public static final String FOLDER = "mineadd-studio";
	private static final int MAX_CHAT_LINES = 5;

	private static final List<StudioPack> PACKS = new ArrayList<>();
	private static final Map<EntityType<?>, StudioMobDef> MOBS = new LinkedHashMap<>();
	private static final Map<ResourceLocation, StudioSkill> SKILLS = new LinkedHashMap<>();
	private static final List<Item> TAB_ITEMS = new ArrayList<>();
	private static final List<String> LOADED = new ArrayList<>();
	private static final List<String> PROBLEMS = new ArrayList<>();

	private StudioContent() {}

	public static StudioMobDef mob(EntityType<?> type) {
		return MOBS.get(type);
	}

	public static Map<EntityType<?>, StudioMobDef> mobs() {
		return Collections.unmodifiableMap(MOBS);
	}

	/** null kalau tidak ada. */
	public static StudioSkill skill(ResourceLocation id) {
		return SKILLS.get(id);
	}

	public static Path folder() {
		return FabricLoader.getInstance().getGameDir().resolve(FOLDER);
	}

	/** Ringkasan tiap paket yang terpasang, untuk ditampilkan. */
	public static List<String> loaded() {
		return Collections.unmodifiableList(LOADED);
	}

	public static List<String> problems() {
		return Collections.unmodifiableList(PROBLEMS);
	}

	public static RepositorySource repositorySource(PackType type) {
		return output -> PACKS.stream().filter(p -> !p.getNamespaces(type).isEmpty()).forEach(p -> output.accept(p.asPack()));
	}

	public static void register() {
		Path folder = folder();
		List<Path> found = List.of();
		try {
			Files.createDirectories(folder);
			try {
				StudioInstaller.applyStaged(folder);
			} catch (IOException e) {
				problem(FOLDER, "paket baru gagal dipasang: " + e.getMessage());
			}
			found = StudioInstaller.packs(folder);
		} catch (IOException e) {
			problem(FOLDER, "folder tidak bisa dibaca: " + e.getMessage());
		}
		// Batas bawaan Minecraft 1024, sedangkan bos dari Studio bisa sampai 100.000.
		if (Attributes.MAX_HEALTH.value() instanceof RangedAttribute health && health.getMaxValue() < StudioMobDef.MAX_HEALTH) {
			((RangedAttributeAccessor) health).mineadd$setMaxValue(StudioMobDef.MAX_HEALTH);
		}
		for (Path path : found) {
			String name = path.getFileName().toString();
			try {
				// Sengaja tidak ditutup: isinya dibaca ulang tiap resource dimuat selama game berjalan.
				load(name, StudioPack.open(path).pack());
			} catch (IOException | RuntimeException e) {
				problem(name, e.getMessage());
			}
		}
		if (!TAB_ITEMS.isEmpty()) {
			Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("studio"), FabricItemGroup.builder()
					.title(Component.translatable("itemGroup.mineadd.studio"))
					.icon(() -> new ItemStack(TAB_ITEMS.get(0)))
					.displayItems((params, output) -> TAB_ITEMS.forEach(output::accept))
					.build());
		}
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			var player = handler.player;
			if (!PROBLEMS.isEmpty() && (server.isSingleplayerOwner(player.getGameProfile()) || player.hasPermissions(2))) {
				PROBLEMS.stream().limit(MAX_CHAT_LINES).forEach(p ->
						player.sendSystemMessage(Component.literal("[Mineadd Studio] " + p).withStyle(ChatFormatting.YELLOW)));
				if (PROBLEMS.size() > MAX_CHAT_LINES) {
					player.sendSystemMessage(Component.literal("[Mineadd Studio] " + (PROBLEMS.size() - MAX_CHAT_LINES)
							+ " masalah lain ada di logs/latest.log").withStyle(ChatFormatting.YELLOW));
				}
			}
		});
	}

	private static void load(String name, StudioPack pack) throws IOException {
		JsonObject content = pack.content();
		PACKS.add(pack);
		int items = 0;
		int mobs = 0;
		int skills = 0;
		// Skill lebih dulu, karena tongkat dan mob merujuk ke sana.
		for (JsonElement e : GsonHelper.getAsJsonArray(content, "skills", new JsonArray())) {
			skills += entry(name, pack, e, (id, o, p) -> SKILLS.put(id, StudioSkill.parse(id, o)));
		}
		for (JsonElement e : GsonHelper.getAsJsonArray(content, "items", new JsonArray())) {
			items += entry(name, pack, e, (id, o, p) -> item(name, id, o));
		}
		for (JsonElement e : GsonHelper.getAsJsonArray(content, "mobs", new JsonArray())) {
			mobs += entry(name, pack, e, (id, o, p) -> mob(name, id, o, p));
		}
		LOADED.add(name + ": " + items + " item, " + mobs + " mob, " + skills + " skill");
		Mineadd.LOG.info("Paket Studio {}", LOADED.get(LOADED.size() - 1));
	}

	private interface Loader {
		void load(ResourceLocation id, JsonObject o, StudioPack pack);
	}

	/** @return 1 kalau berhasil */
	private static int entry(String name, StudioPack pack, JsonElement e, Loader loader) {
		String label = "entri tanpa id";
		try {
			JsonObject o = e.getAsJsonObject();
			label = GsonHelper.getAsString(o, "id");
			loader.load(ResourceLocation.fromNamespaceAndPath(pack.namespace(), label), o, pack);
			return 1;
		} catch (RuntimeException ex) {
			problem(name, label + " dilewati: " + ex.getMessage());
			return 0;
		}
	}

	private static void item(String name, ResourceLocation id, JsonObject o) {
		requireFree(BuiltInRegistries.ITEM, id);
		Item.Properties props = new Item.Properties().stacksTo((int) StudioJson.number(o, "stack", 64, 1, 99));
		if (GsonHelper.getAsBoolean(o, "glint", false)) {
			props.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}
		if (o.get("food") instanceof JsonObject f) {
			int nutrition = (int) StudioJson.number(f, "nutrition", 4, 0, 20);
			float saturation = FoodConstants.saturationByModifier(nutrition, (float) StudioJson.number(f, "saturation", 0.6, 0, 20));
			props.food(new FoodProperties(nutrition, saturation, GsonHelper.getAsBoolean(f, "alwaysEdible", false),
					(float) StudioJson.number(f, "eatSeconds", 1.6, 0.1, 10), Optional.empty(), List.of()));
		}
		String tab = GsonHelper.getAsString(o, "tab", "items");
		ResourceLocation skill = o.has("skill") && !o.get("skill").isJsonNull()
				? id.withPath(GsonHelper.getAsString(o, "skill")) : null;
		if (skill != null) {
			props.stacksTo(1);
			if (skill(skill) == null) {
				problem(name, id.getPath() + ": skill \"" + skill.getPath() + "\" tidak ada, tongkatnya jadi item biasa");
				skill = null;
			} else if (skill(skill).kind() == StudioSkill.Kind.SUMMON) {
				problem(name, id.getPath() + ": skill pemanggil hanya untuk mob, tongkatnya jadi item biasa");
				skill = null;
			}
		}
		// Item yang sudah dibuat wajib langsung terdaftar, jadi semua yang bisa gagal ada di atas baris ini.
		Item item = Registry.register(BuiltInRegistries.ITEM, id, skill == null ? new Item(props) : new SkillWandItem(props, skill));
		if (tab.equals("none")) {
			return;
		}
		TAB_ITEMS.add(item);
		ResourceKey<CreativeModeTab> vanilla = switch (tab) {
			case "construction" -> CreativeModeTabs.BUILDING_BLOCKS;
			case "equipment" -> CreativeModeTabs.COMBAT;
			case "nature" -> CreativeModeTabs.NATURAL_BLOCKS;
			default -> o.has("food") ? CreativeModeTabs.FOOD_AND_DRINKS : CreativeModeTabs.INGREDIENTS;
		};
		ItemGroupEvents.modifyEntriesEvent(vanilla).register(entries -> entries.accept(item));
	}

	private static void mob(String name, ResourceLocation id, JsonObject o, StudioPack pack) {
		ResourceLocation eggId = id.withSuffix("_spawn_egg");
		requireFree(BuiltInRegistries.ENTITY_TYPE, id);
		requireFree(BuiltInRegistries.ITEM, eggId);
		StudioMobDef def = StudioMobDef.parse(id, o, pack, text -> problem(name, text));
		Stream.concat(def.skills().always().stream(), def.skills().phases().stream().flatMap(p -> p.skills().stream()))
				.distinct().filter(skill -> skill(skill) == null)
				.forEach(skill -> problem(name, id.getPath() + ": skill \"" + skill.getPath() + "\" tidak ada"));

		EntityType.Builder<StudioMob> builder = EntityType.Builder.of(StudioMob::new, MobCategory.MONSTER)
				.sized(def.shape().width(), def.shape().height()).clientTrackingRange(10);
		if (def.fireImmune()) {
			builder.fireImmune();
		}
		EntityType<StudioMob> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(id.toString()));
		MOBS.put(type, def);
		FabricDefaultAttributeRegistry.register(type, StudioMob.attributes(def));

		Item egg = Registry.register(BuiltInRegistries.ITEM, eggId,
				new SpawnEggItem(type, def.eggBase(), def.eggOverlay(), new Item.Properties()));
		String eggModel = "assets/" + id.getNamespace() + "/models/item/" + eggId.getPath() + ".json";
		if (!pack.has(eggModel)) {
			pack.put(eggModel, () -> "{\"parent\":\"minecraft:item/template_spawn_egg\"}");
		}
		TAB_ITEMS.add(egg);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(egg));

		if (def.spawn() != null) {
			try {
				StudioSpawns.register(type, def.spawn());
			} catch (RuntimeException e) {
				problem(name, id.getPath() + ": " + e.getMessage());
			}
		}
	}

	private static void requireFree(Registry<?> registry, ResourceLocation id) {
		if (registry.containsKey(id)) {
			throw new IllegalArgumentException("id " + id + " sudah dipakai");
		}
	}

	private static void problem(String pack, String text) {
		PROBLEMS.add(pack + ": " + text);
		Mineadd.LOG.warn("Paket Studio \"{}\": {}", pack, text);
	}
}
