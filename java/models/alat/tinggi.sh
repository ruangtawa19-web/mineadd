#!/bin/bash
# Batas bangun: buat dunia dengan tinggi bawaan Minecraft, lalu buka dunia yang sama dengan mod yang menaikkannya.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-tinggi; mkdir -p build/autopilot-tinggi
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-tinggi/options.txt
type=src/main/resources/data/minecraft/dimension_type/overworld.json; keep=$(mktemp); cp $type "$keep"; trap 'cp "$keep" $type' EXIT
for part in buat buka; do
	if [ $part = buat ]; then rm $type; else cp "$keep" $type; fi
	TINGGI=$part JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
		./gradlew runAutopilotTinggi --args="--width 1280 --height 720" > /tmp/tinggi-$part.log 2>&1
	grep -E "\[tinggi\]|error:|does not match" /tmp/tinggi-$part.log | cut -c1-200 | sort | uniq -c | head -12
done
