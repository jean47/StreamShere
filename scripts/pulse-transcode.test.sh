#!/usr/bin/env bash
#
# Tests du pipeline de transcodage PULSE. Nécessite ffmpeg et ffprobe.
#   bash scripts/pulse-transcode.test.sh
#
# Chaque cas vérifie un code de sortie ou une propriété de la sortie HLS.

set -uo pipefail

SCRIPT="$(cd "$(dirname "$0")" && pwd)/pulse-transcode.sh"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

PASS=0
FAIL=0

ok() { PASS=$((PASS + 1)); echo "  ok   $1"; }
ko() { FAIL=$((FAIL + 1)); echo "  FAIL $1"; }

expect_code() {
    local label="$1" expected="$2"
    shift 2
    "$@" >"$WORK/log.txt" 2>&1
    local actual=$?
    if [[ "$actual" == "$expected" ]]; then ok "$label (code $actual)"; else
        ko "$label : code $actual, attendu $expected"
        sed 's/^/       /' "$WORK/log.txt" | head -3
    fi
}

make_video() {
    local path="$1" size="$2" duration="$3"
    ffmpeg -nostdin -hide_banner -loglevel error -y \
        -f lavfi -i "testsrc2=size=$size:rate=15:duration=$duration" \
        -c:v libx264 -preset ultrafast -pix_fmt yuv420p "$path"
}

echo "préparation des sources"
make_video "$WORK/vertical.mp4" 720x1280 2
make_video "$WORK/horizontal.mp4" 1280x720 2
make_video "$WORK/petit.mp4" 480x854 2
make_video "$WORK/long.mp4" 360x640 8
printf 'ceci n’est pas une vidéo' > "$WORK/corrompu.mp4"

echo "cas nominal — vertical 720x1280"
expect_code "transcodage vertical" 0 bash "$SCRIPT" "$WORK/vertical.mp4" "$WORK/out-vertical"
[[ -f "$WORK/out-vertical/master.m3u8" ]] && ok "master.m3u8 présent" || ko "master.m3u8 absent"
[[ -f "$WORK/out-vertical/thumb.jpg" ]] && ok "miniature présente" || ko "miniature absente"
for h in 720 540 360; do
    [[ -f "$WORK/out-vertical/v$h/index.m3u8" ]] && ok "rendu ${h}p présent" || ko "rendu ${h}p absent"
done
[[ ! -d "$WORK/out-vertical/v1080" ]] && ok "pas de rendu 1080p au-dessus de la source" || ko "rendu 1080p inutile créé"

echo "manifeste JSON"
bash "$SCRIPT" "$WORK/vertical.mp4" "$WORK/out-json" > "$WORK/manifest.json" 2>/dev/null
python3 - "$WORK/manifest.json" <<'PY' && ok "manifeste exploitable" || ko "manifeste invalide"
import json, sys
data = json.load(open(sys.argv[1]))
assert data["orientation"] == "vertical", data["orientation"]
assert data["sourceWidth"] == 720 and data["sourceHeight"] == 1280
assert len(data["renditions"]) == 3, data["renditions"]
first = data["renditions"][0]
assert first["name"] == "720p"
assert first["width"] == 720 and first["height"] == 1280, first
assert data["masterPlaylist"] == "master.m3u8"
PY

echo "orientation horizontale"
bash "$SCRIPT" "$WORK/horizontal.mp4" "$WORK/out-h" > "$WORK/h.json" 2>/dev/null
python3 - "$WORK/h.json" <<'PY' && ok "largeur calculée dans le bon sens" || ko "résolution horizontale incorrecte"
import json, sys
data = json.load(open(sys.argv[1]))
assert data["orientation"] == "horizontal"
top = data["renditions"][0]
assert top["height"] == 720 and top["width"] == 1280, top
PY

echo "source plus petite que l'échelle"
bash "$SCRIPT" "$WORK/petit.mp4" "$WORK/out-p" > "$WORK/p.json" 2>/dev/null
python3 - "$WORK/p.json" <<'PY' && ok "un seul rendu, à la hauteur de la source" || ko "échelle dégradée incorrecte"
import json, sys
data = json.load(open(sys.argv[1]))
assert len(data["renditions"]) == 1, data["renditions"]
only = data["renditions"][0]
assert only["name"] == "360p", only
assert only["width"] == 360 and only["height"] == 640, only
PY

echo "refus"
expect_code "source absente" 3 bash "$SCRIPT" "$WORK/absent.mp4" "$WORK/out-x"
expect_code "fichier corrompu" 5 bash "$SCRIPT" "$WORK/corrompu.mp4" "$WORK/out-x"
expect_code "fichier trop volumineux" 4 bash "$SCRIPT" --max-bytes 10 "$WORK/vertical.mp4" "$WORK/out-x"
expect_code "durée hors bornes" 6 bash "$SCRIPT" --max-duration 3 "$WORK/long.mp4" "$WORK/out-x"
expect_code "usage incomplet" 2 bash "$SCRIPT" "$WORK/vertical.mp4"

echo "lecture du résultat"
ffmpeg -nostdin -hide_banner -loglevel error -i "$WORK/out-vertical/master.m3u8" -t 1 -f null - \
    && ok "playlist maître décodable" || ko "playlist maître illisible"

echo
echo "$PASS réussis, $FAIL échoués"
[[ "$FAIL" == 0 ]]
