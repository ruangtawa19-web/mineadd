#!/bin/bash
# Kamera awal world baru (masuk, F5, masuk lagi) dan kamera blok di ruang sempit serta saat dimatikan, di game asli.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-kamera; mkdir -p build/autopilot-kamera
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-kamera/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotKamera --args="--width $W --height $H" > /tmp/kamera.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong|Couldn't parse" /tmp/kamera.log | cut -c1-250
