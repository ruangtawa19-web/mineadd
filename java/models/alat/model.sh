#!/bin/bash
# Bangun satu model dan lihat posenya.  model.sh garran hasil.jpg "idle@0@30@10,cast@0.4@30@10" [kolom] [zoom]
# Tiap pose: animasi@detik@putar@tunduk. Butuh Node 24 di PATH dan ASHFOX (lihat PANDUAN.md).
set -e
here=$(cd "$(dirname "$0")" && pwd); name=$1
(cd "$here/.." && python3 "$name.py")
[ -z "$2" ] && exit
bundle=$(ls -d /tmp/ashfox/$name/dist/$name/exports/bundles/*/ | head -1)
node "$here/lihat.cjs" "$bundle/models/entity/entity/$name.geo.json" "$bundle/textures/entity/entity/$name.png" \
	"$bundle/animations/entity/$name.animation.json" "$2" "$3" "${4:-4}" "${5:-2.2}"
