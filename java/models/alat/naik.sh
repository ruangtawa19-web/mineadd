#!/bin/bash
# World lama tetap utuh sesudah update: buat world dengan rilis lama (NAIK_DARI, bawaan mod 0.6.1), lalu buka dengan kode sekarang.
# NAIK_DI=the_nether (atau the_end): pemainnya disimpan di dimensi yang sekarang ditutup dan harus dipulangkan.
cd "$(dirname "$0")/../.."; here=$PWD; old=${NAIK_DARI:-342fcb0}; tree=/tmp/naik-$old
[ -d "$tree" ] || git worktree add --detach "$tree" "$old" > /dev/null 2>&1
test=src/gametest/java/com/mineadd/test; mod=src/gametest/resources/fabric.mod.json
cp $test/WorldUpgrade.java $test/HeightAutopilot.java "$tree/java/$test/"
grep -q WorldUpgrade "$tree/java/$mod" || sed -i 's/"com.mineadd.test.HeightAutopilot"/"com.mineadd.test.HeightAutopilot", "com.mineadd.test.WorldUpgrade"/' "$tree/java/$mod"
rm -rf {"$tree/java",.}/build/autopilot-tinggi
play() {
	mkdir -p build/autopilot-tinggi
	printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-tinggi/options.txt
	NAIK=$1 JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
		./gradlew runAutopilotTinggi --args="--width 1280 --height 720" $NAIK_GRADLE > /tmp/naik-$1.log 2>&1
	grep -E "\[naik\]|error:|Failed to load|Unknown registry|Missing data pack|Skipping" /tmp/naik-$1.log | cut -c1-300 | sort | uniq -c | head -20
}
(cd "$tree/java" && play buat)
mkdir -p build/autopilot-tinggi; cp -r "$tree/java/build/autopilot-tinggi/saves" "$tree/java/build/autopilot-tinggi/naik.txt" build/autopilot-tinggi/
cd "$here" && play buka
