#!/bin/bash
# Datangi semua tempat yang punya musik di game asli dan periksa lagunya. Suara gamenya direkam ke /tmp/musik.wav (container tidak punya pengeras suara).
# BAGIAN=alam hanya bioma, hujan, dan pergantian dua jenis lagu. BAGIAN=dungeon melewati itu semua, desa, malam, gua, piringan hitam, dan bos pertama.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-musik; mkdir -p build/autopilot-musik
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\nsoundCategory_master:1.0\nsoundCategory_music:1.0\n' > build/autopilot-musik/options.txt
printf '[general]\ndrivers=wave\n[wave]\nfile=/tmp/musik.wav\n' > /tmp/alsoft.conf
ALSOFT_CONF=/tmp/alsoft.conf JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotMusik --args="--width 1280 --height 720" > /tmp/musik-tur.log 2>&1
grep -E "\[musik\]|error:|ReportedException|Unable to play|Error starting SoundSystem" /tmp/musik-tur.log | cut -c1-220
