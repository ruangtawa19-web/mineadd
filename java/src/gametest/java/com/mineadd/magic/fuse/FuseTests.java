package com.mineadd.magic.fuse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;

/** Gabung dan temukan: aturan dari prompt-infinite-craft.md bagian 2 dan tabel contohnya di bagian 7. */
public class FuseTests {
	private static Thing thing(String id) {
		Thing thing = Thing.byId(id);
		if (thing == null) {
			throw new IllegalArgumentException(id);
		}
		return thing;
	}

	private static String text(Component part, JsonObject lang) {
		if (!(part.getContents() instanceof TranslatableContents text)) {
			return part.getString();
		}
		if (!lang.has(text.getKey())) {
			throw new IllegalStateException("Tidak ada terjemahan " + text.getKey());
		}
		Object[] args = Arrays.stream(text.getArgs()).map(a -> a instanceof Component c ? text(c, lang) : a).toArray();
		return String.format(lang.get(text.getKey()).getAsString(), args);
	}

	private static JsonObject lang(String code) throws IOException {
		try (var in = new InputStreamReader(FuseTests.class.getResourceAsStream("/assets/mineadd/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	@GameTest
	public void theExamplesHold(GameTestHelper helper) throws IOException {
		JsonObject lang = lang("id_id");
		String[][] table = {
				{"api", "air", "Uap"}, {"air", "api", "Uap"}, {"api", "tanah", "Magma"}, {"angin", "cahaya", "Listrik"}, {"air", "tanah", "Tanaman"},
				{"air+tanah", "angin", "Daun"}, {"air+tanah", "tanah", "Pohon"}, {"air", "air+tanah", "Lumpur"}, {"api+tanah", "api+air", "Uap Magma"},
				{"air+tanah+tanah", "air+tanah", "Hutan"}, {"api+api+api+api", "api", "Inti Api V"}, {"air+air+tanah+tanah+tanah", "api", "UNSTABLE"},
				{"lesat", "lompat", "Lesat Pantul"}, {"lesat+lompat", "api", "Lesat Pantul × Api"}, {"lesat+api", "api", "INERT"}, {"lesat+api", "lompat", "INERT"},
				{"lesat+lompat+putar", "tebas+tebas", "UNSTABLE"}, {"lesat+lompat", "api+air+tanah", "UNSTABLE"}};
		for (String[] row : table) {
			Thing a = thing(row[0]), b = thing(row[1]);
			Thing.Problem problem = a.problem(b);
			String got = problem != null ? problem.name() : text(a.join(b).name(), lang);
			helper.assertTrue(got.equals(row[2]), row[0] + " dan " + row[1] + " jadi " + got + ", harusnya " + row[2]);
		}
		helper.assertTrue(thing("air+tanah+tanah+air+tanah").isUltimate() && !thing("api+api+api+api").isUltimate(), "hanya lima elemen yang ultimate");
		helper.succeed();
	}

	/** Isi yang sama lewat jalan mana pun menghasilkan benda yang sama. */
	@GameTest
	public void orderAndGroupingDoNotMatter(GameTestHelper helper) {
		List<Thing> small = Stream.concat(Thing.all(true).stream(), Thing.all(false).stream()).filter(t -> t.atoms().size() <= 2).toList();
		int checked = 0;
		for (Thing a : small) {
			for (Thing b : small) {
				helper.assertTrue(a.problem(b) == b.problem(a), a.id() + " dan " + b.id() + " beda kalau dibalik");
				if (a.problem(b) != null) {
					continue;
				}
				helper.assertTrue(a.join(b).equals(b.join(a)), a.id() + " dan " + b.id() + " beda kalau dibalik");
				for (Thing c : small) {
					if (b.problem(c) == null && a.join(b).problem(c) == null && a.problem(b.join(c)) == null) {
						helper.assertTrue(a.join(b).join(c).equals(a.join(b.join(c))), "pengelompokan " + a.id() + ", " + b.id() + ", " + c.id());
						checked++;
					}
				}
			}
		}
		helper.assertTrue(checked > 1000, "hanya " + checked + " yang diperiksa");
		helper.succeed();
	}

	/** Jumlahnya sesuai berkas Zero, semuanya bisa disimpan dan dibaca lagi, dan tidak ada dua nama yang sama. */
	@GameTest
	public void everythingHasItsOwnIdAndName(GameTestHelper helper) throws IOException {
		List<Thing> spells = Thing.all(true), skills = Thing.all(false), combos = Thing.combos();
		helper.assertTrue(spells.size() == 461 && spells.stream().filter(Thing::isUltimate).count() == 252, "sihir " + spells.size());
		helper.assertTrue(skills.size() == 494, "skill " + skills.size());
		helper.assertTrue(combos.size() == 2356, "combo " + combos.size());
		for (String code : List.of("id_id", "en_us")) {
			JsonObject lang = lang(code);
			Map<String, String> names = new HashMap<>();
			for (Thing thing : Stream.of(spells, skills, combos).flatMap(List::stream).toList()) {
				helper.assertTrue(thing.equals(Thing.byId(thing.id())), thing.id() + " berubah sesudah disimpan");
				String before = names.put(text(thing.name(), lang), thing.id());
				helper.assertTrue(before == null, code + ": nama " + text(thing.name(), lang) + " dipakai " + before + " dan " + thing.id());
			}
		}
		helper.succeed();
	}

	/** Id tersimpan di dunia pemain. Kalau tes ini gagal, urutan atau nama Atom berubah dan temuan pemain akan hilang. */
	@GameTest
	public void savedIdsNeverChange(GameTestHelper helper) {
		String elements = "fire+water+earth+wind+light", rest = "dark", first = "dash+leap+spin+slash", last = "thrust+slam+pull+dodge";
		for (String id : List.of(elements, rest, first, last)) {
			String[] parts = id.split("\\+");
			for (int i = 0; i < parts.length / 2; i++) {
				String swap = parts[i];
				parts[i] = parts[parts.length - 1 - i];
				parts[parts.length - 1 - i] = swap;
			}
			Thing thing = Thing.byId(String.join("+", parts));
			helper.assertTrue(thing != null && thing.id().equals(id), "id " + id + " berubah");
		}
		helper.assertTrue(Thing.byId("fire+dash").id().equals("fire+dash"), "id combo berubah");
		for (String bad : List.of("", "+", "fire+", "fire+lava", "fire+fire+fire+fire+fire+fire", "dash+dash+dash+dash+dash", "fire+fire+dash+dash+dash")) {
			helper.assertTrue(Thing.byId(bad) == null, "id salah diterima: " + bad);
		}
		helper.succeed();
	}

	@GameTest
	public void onlyWhatThePlayerHasCanBeFused(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Thing fire = thing("fire"), water = thing("water"), steam = thing("fire+water"), magma = thing("fire+earth");
		helper.assertTrue(Grimoire.fuse(player, steam, fire) == null && Grimoire.fuse(player, fire, steam) == null, "bahan yang belum ditemukan diterima");
		helper.assertTrue(Grimoire.found(player).isEmpty(), "gagal tapi tercatat");
		Grimoire.Outcome first = Grimoire.fuse(player, water, fire), again = Grimoire.fuse(player, fire, water);
		helper.assertTrue(first.isNew() && first.thing().equals(steam) && !again.isNew() && again.thing().equals(steam), "Uap harus baru sekali saja");
		Grimoire.Found found = Grimoire.found(player).get("fire+water");
		helper.assertTrue(found.a().equals("water") && found.b().equals("fire") && found.at() > 0, "resep pertama salah: " + found);
		Grimoire.fuse(player, fire, thing("earth"));
		helper.assertTrue(Grimoire.fuse(player, steam, magma).isNew() && Grimoire.knows(player, steam) && Grimoire.knows(player, magma), "bahan habis dipakai");
		int before = Grimoire.found(player).size();
		Grimoire.fuse(player, thing("fire+fire+water+earth"), fire);
		Grimoire.Outcome over = Grimoire.fuse(player, thing("fire+fire+fire+water+earth"), fire);
		helper.assertTrue(over.problem() == Thing.Problem.UNSTABLE && over.thing() == null, "enam elemen tidak ditolak");
		helper.assertTrue(Grimoire.found(player).size() == before + 1, "yang gagal ikut tercatat");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void hintsCostAndHelp(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			var vitals = com.mineadd.magic.Vitals.of(player);
			vitals.refill();
			Hints.Hint hint = Hints.ask(player, Hints.Of.SPELL);
			Thing part = Thing.byId(hint.part()), result = Thing.byId(hint.result());
			helper.assertTrue(hint.reply() == Hints.Reply.TOLD && !Grimoire.knows(player, result) && Grimoire.knows(player, part) && result.atoms().containsAll(part.atoms()), "petunjuk " + hint);
			helper.assertTrue(vitals.mana() < 61 && Hints.used(player).count() == 1, "mana " + vitals.mana());
			helper.assertTrue(Hints.ask(player, Hints.Of.SKILL).reply() == Hints.Reply.RESTING && Hints.used(player).count() == 1, "jedanya dilewati");
			// Ultimate belum bisa dibuat dari bahan dasar saja
			ServerPlayer other = helper.makeMockServerPlayerInLevel();
			try {
				helper.assertTrue(Hints.ask(other, Hints.Of.ULTIMATE).reply() == Hints.Reply.NOTHING && Hints.used(other).count() == 0, "petunjuk tanpa isi tetap dibayar");
			} finally {
				other.discard();
			}
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest
	public void firstInThisWorld(GameTestHelper helper) {
		ServerPlayer one = helper.makeMockServerPlayerInLevel(), two = helper.makeMockServerPlayerInLevel();
		try {
			Thing a = thing("lompat+lompat"), b = thing("tarik+tarik");
			for (ServerPlayer p : List.of(one, two)) {
				Grimoire.fuse(p, thing("lompat"), thing("lompat"));
				Grimoire.fuse(p, thing("tarik"), thing("tarik"));
			}
			boolean first = Grimoire.fuse(one, a, b).first();
			Grimoire.Outcome second = Grimoire.fuse(two, a, b);
			helper.assertTrue(first && second.isNew() && !second.first(), "penemuan pertama " + first + ", " + second);
		} finally {
			one.discard();
			two.discard();
		}
		helper.succeed();
	}
}
