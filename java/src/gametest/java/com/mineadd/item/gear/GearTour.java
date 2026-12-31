package com.mineadd.item.gear;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.cooking.Cooking;
import com.mineadd.cooking.CookingPotBlockEntity;
import com.mineadd.magic.Vitals;
import com.mineadd.net.CutscenePayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Memotret semua perlengkapan di game asli: models/alat/item.sh. Aktif hanya dengan -Dmineadd.autopilot=item. */
public class GearTour implements ClientModInitializer {
	private static final Vec3 STAND = new Vec3(0.5, -60, 0.5);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;

	@Override
	public void onInitializeClient() {
		if ("item".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 200) {
			Mineadd.LOG.error("[item] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(4);
				Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS);
				mc.createWorldOpenFlows().createFreshLevel("item", new LevelSettings("item", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(10, () -> server(mc, p -> {
			p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 0, true);
			Cases.time(p.level(), 4000);
		}));
		pots(mc);
		if (System.getenv("PANCI") != null) { // hanya panci masak
			finish(mc);
			return;
		}
		Item[] hands = {Gear.STAFF_FROST, Gear.EMBER_GREATSWORD, Gear.UMBRA_SCYTHE, Gear.GRAVE_BLADE};
		List<List<GearArmorItem>> sets = List.of(Gear.AZURE_SET, Gear.EMBER_SET, Gear.UMBRA_SET, Gear.GRAVE_SET);
		for (int i = 0; i < sets.size(); i++) {
			int n = i;
			add(12, () -> server(mc, p -> dress(p, sets.get(n), hands[n])));
			for (int side = 0; side < 3; side++) {
				double a = Math.toRadians(new int[] {30, 150, 265}[side]);
				add(6, () -> look(STAND.add(Math.sin(a) * 2.9, 1.7, Math.cos(a) * 2.9), STAND.add(0, 1.05, 0)));
				String name = "zirah-" + n + "-" + side;
				add(1, () -> shot(mc, name));
			}
		}
		add(5, () -> {
			CutsceneCamera.stop();
			server(mc, p -> dress(p, sets.get(0), Gear.AZURE_DAGGER));
		});
		// Tiap senjata dari samping, siang lalu malam (bagian yang menyala harus tetap terang)
		Item[] all = {Gear.AZURE_DAGGER, Gear.THORN_SPEAR, Gear.EMBER_GREATSWORD, Gear.UMBRA_SCYTHE, Gear.WARDEN_HAMMER, Gear.CRYSTAL_BOW, Gear.STAFF_FROST, Gear.STAFF_EMBER, Gear.STAFF_STORM, Gear.STAFF_UMBRA,
				Gear.GOBLIN_KNIFE, Gear.MINER_PICK, Gear.CINDER_SPEAR, Gear.ORC_CLEAVER, Gear.GRAVE_BLADE};
		add(5, () -> server(mc, p -> {
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				p.setItemSlot(slot, ItemStack.EMPTY);
			}
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Gear.MINER_HELMET));
		}));
		for (int i = 0; i < all.length * 2; i++) {
			int n = i % all.length;
			boolean night = i >= all.length;
			// Jam baru sampai ke layar paling lambat 20 tick sesudah diubah
			add(i % all.length == 0 ? 30 : 8, () -> server(mc, p -> {
				Cases.time(p.level(), night ? 18000 : 4000);
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(all[n]));
			}));
			add(3, () -> look(STAND.add(-2.7, 1.4, 1.6), STAND.add(-0.2, 1.1, 0.4)));
			add(1, () -> shot(mc, (night ? "gelap-%02d" : "samping-%02d").formatted(n)));
			if (!night) {
				// Senjata lambat naik pelan ke layar, tunggu sampai penuh
				add(25, () -> {
					CutsceneCamera.stop();
					mc.options.setCameraType(CameraType.FIRST_PERSON);
				});
				add(1, () -> shot(mc, "mata-%02d".formatted(n)));
			}
		}
		// Perisai: diam, lalu menahan, dari depan dan dari mata pemain
		add(30, () -> server(mc, p -> {
			Cases.time(p.level(), 4000);
			p.removeAllEffects();
			dress(p, Gear.GRAVE_SET, Gear.GRAVE_BLADE);
			p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Gear.GRAVE_SHIELD));
		}));
		for (int i = 0; i < 2; i++) {
			int n = i;
			add(8, () -> {
				mc.options.keyUse.setDown(n == 1);
				look(STAND.add(1.6, 1.5, 2.6), STAND.add(0, 1.05, 0));
			});
			add(1, () -> shot(mc, "perisai-" + n + "-a"));
			add(8, CutsceneCamera::stop);
			add(1, () -> shot(mc, "perisai-" + n + "-b"));
		}
		add(5, () -> {
			mc.options.keyUse.setDown(false);
			server(mc, p -> p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
		});
		// Sihir dan hantaman ke barisan husk
		add(5, () -> server(mc, p -> {
			Cases.time(p.level(), 13500);
			dress(p, sets.get(2), Gear.STAFF_FROST);
			for (int i = 0; i < 5; i++) {
				Husk husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
				husk.setNoAi(true);
				husk.snapTo(STAND.x + new double[] {0, 1.4, -1.4, 0.8, -0.8}[i], STAND.y, STAND.z + new double[] {4, 4.4, 4.4, 5.8, 5.8}[i], 180, 0);
				husk.setYHeadRot(180);
				husk.setYBodyRot(180);
				husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900);
				husk.setHealth(900);
				p.level().addFreshEntity(husk);
			}
		}));
		add(10, () -> look(STAND.add(-5.5, 2.4, 1), STAND.add(0, 1, 3)));
		StaffItem[] staffs = {Gear.STAFF_FROST, Gear.STAFF_EMBER, Gear.STAFF_STORM, Gear.STAFF_UMBRA};
		for (int i = 0; i < 4; i++) {
			int n = i;
			add(10, () -> server(mc, p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(staffs[n]))));
			add(4, () -> server(mc, p -> {
				Vitals.of(p).refill();
				if (!staffs[n].cast(p)) {
					Mineadd.LOG.error("[item] GAGAL: {} tidak keluar", staffs[n]);
				}
			}));
			add(3, () -> shot(mc, "sihir-" + n + "-a"));
			add(25, () -> shot(mc, "sihir-" + n + "-b"));
		}
		add(10, () -> server(mc, p -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.WARDEN_HAMMER));
			p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z + 2, java.util.Set.of(), 0, 0, true);
		}));
		add(4, () -> server(mc, HammerItem::slam));
		add(3, () -> shot(mc, "sihir-4-a"));
		add(25, () -> shot(mc, "sihir-4-b"));
		// Tas: semua ikon, 36 sekali buka
		for (int page = 0; page * 36 < Gear.all().size(); page++) {
			int from = page * 36;
			add(10, () -> {
				CutsceneCamera.stop();
				mc.gui.setScreen(null);
				server(mc, p -> {
					p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40)).forEach(Entity::discard);
					for (int i = 0; i < 36; i++) {
						p.getInventory().setItem(i, from + i < Gear.all().size() ? new ItemStack(Gear.all().get(from + i)) : ItemStack.EMPTY);
					}
				});
			});
			add(15, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
			add(3, () -> mc.gui.toastManager().clear());
			add(5, () -> shot(mc, "tas-" + from));
		}
		finish(mc);
	}

	private void finish(Minecraft mc) {
		add(20, () -> {
			Mineadd.LOG.info("[item] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Empat panci: kosong di tanah, kari yang baru diisi, pesta yang mendidih, rebusan yang matang. */
	private void pots(Minecraft mc) {
		BlockPos at = BlockPos.containing(STAND).offset(0, 0, 12);
		Item[][] parts = {{}, {Gear.ORC_MEAT, Items.CARROT, Items.POTATO, Items.BLAZE_POWDER}, {Gear.ORC_MEAT, Items.RABBIT, Items.GOLDEN_CARROT, Items.POTATO}, {Gear.ORC_MEAT, Items.CARROT, Items.POTATO}};
		add(10, () -> server(mc, p -> {
			Cases.time(p.level(), 12800);
			for (int i = 0; i < 4; i++) {
				BlockPos fire = at.offset(4 - i * 3, 0, 0);
				if (i > 0) {
					p.level().setBlockAndUpdate(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, i > 1));
				}
				p.level().setBlockAndUpdate(i > 0 ? fire.above() : fire, Cooking.POT.defaultBlockState());
			}
		}));
		add(CookingPotBlockEntity.COOK_TIME + 10, () -> server(mc, p -> fill(p, at.offset(-5, 1, 0), parts[3])));
		add(30, () -> server(mc, p -> {
			fill(p, at.offset(1, 1, 0), parts[1]);
			fill(p, at.offset(-2, 1, 0), parts[2]);
			p.level().setBlockAndUpdate(at.offset(1, 0, 0), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		}));
		double[][] views = {{0, 2.6, -5.5, 0}, {4, 1.8, -1.9, 4}, {1, 2.9, -1.9, 1}, {-2, 2.9, -1.9, -2}, {-5, 2.9, -1.9, -5}, {-2, 1.3, -2.8, -2}};
		for (int i = 0; i < views.length; i++) {
			int n = i;
			add(8, () -> look(STAND.add(views[n][0], views[n][1], 12 + views[n][2]), STAND.add(views[n][3], n == 1 ? 0.4 : n == 0 ? 0.8 : 1.2, 12)));
			add(1, () -> shot(mc, "panci-" + n));
		}
		add(5, CutsceneCamera::stop);
	}

	private static void fill(ServerPlayer p, BlockPos pot, Item[] parts) {
		for (Item part : parts) {
			ItemStack one = new ItemStack(part);
			p.setItemInHand(InteractionHand.MAIN_HAND, one);
			p.level().getBlockState(pot).useItemOn(one, p.level(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pot), Direction.UP, pot, false));
		}
	}

	private static void dress(ServerPlayer p, List<GearArmorItem> set, Item held) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			p.setItemSlot(slots[i], new ItemStack(set.get(i)));
		}
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
	}

	private static void look(Vec3 from, Vec3 to) {
		CutsceneCamera.play(new CutscenePayload(2000, Component.empty(), Component.empty(), new CutscenePayload.Caption(5000, false),
				List.of(new CutscenePayload.Shot(0, 0, from, to)), List.of()));
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	private static void shot(Minecraft mc, String name) {
		mc.gui.toastManager().clear();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[item] {}", name));
	}
}
