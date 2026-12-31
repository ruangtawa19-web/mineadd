#!/bin/bash
# World lama tetap utuh sesudah update: buat world dengan rilis lama (NAIK_DARI, bawaan mod 0.7.14, Minecraft 1.21.1), lalu buka dengan kode sekarang.
# NAIK_DI=the_nether (atau the_end): pemainnya disimpan di dimensi yang sekarang ditutup dan harus dipulangkan. Pakai rilis yang belum
# menutupnya (NAIK_DARI=c87078c, rilis 3.7); 0.7.14 langsung memulangkan pemainnya sendiri, jadi world ujinya gagal dibuat.
cd "$(dirname "$0")/../.."; here=$PWD; old=${NAIK_DARI:-84e565a}; tree=/tmp/naik-$old
[ -d "$tree" ] || git worktree add --detach "$tree" "$old" > /dev/null 2>&1
test=src/gametest/java/com/mineadd/test; mod=src/gametest/resources/fabric.mod.json
# Rilis 1.21.1 memakai tes dari versi 1.21.1 yang terakhir, karena nama kelas Minecraft-nya lain
for f in WorldUpgrade HeightAutopilot; do
	if grep -q "minecraft_version=1.21" "$tree/java/gradle.properties"; then git show 84e565a:java/$test/$f.java | sed 's/)\.toggle(p);/).enter(p);/; s/next(260)/next(700)/' > "$tree/java/$test/$f.java"; else cp $test/$f.java "$tree/java/$test/"; fi
done
cp $test/UpgradeProgress.java "$tree/java/$test/"
# Level, jurus, dan racikan belum ada di 3.7, jadi kemajuannya tidak dicocokkan
[ "$old" = c87078c ] || grep -q UpgradeProgress "$tree/java/$mod" || python3 - "$tree/java/$mod" <<'P'
import json, sys
m = json.load(open(sys.argv[1])); m["entrypoints"].setdefault("main", []).append("com.mineadd.test.UpgradeProgress"); json.dump(m, open(sys.argv[1], "w"), indent="\t")
P
grep -q WorldUpgrade "$tree/java/$mod" || sed -i 's/"com.mineadd.test.HeightAutopilot"/"com.mineadd.test.HeightAutopilot", "com.mineadd.test.WorldUpgrade"/' "$tree/java/$mod"
rm -rf {"$tree/java",.}/build/autopilot-tinggi
play() {
	mkdir -p build/autopilot-tinggi
	printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-tinggi/options.txt
	NAIK=$1 JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
		./gradlew $GRADLE_TAMBAHAN runAutopilotTinggi --args="--width 1280 --height 720" $NAIK_GRADLE > /tmp/naik-$1.log 2>&1
	grep -E "\[naik\]|error:|Failed to load|Unknown registry|Missing data pack|Skipping" /tmp/naik-$1.log | cut -c1-300 | sort | uniq -c | head -20
}
(cd "$tree/java" && play buat)
mkdir -p build/autopilot-tinggi; cp -r "$tree/java/build/autopilot-tinggi/saves" "$tree/java/build/autopilot-tinggi/"naik*.{txt,json} build/autopilot-tinggi/
cd "$here" && play buka
