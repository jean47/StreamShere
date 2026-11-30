#!/usr/bin/env bash
#
# Pipeline de transcodage PULSE : une source vidéo → HLS multi-débit + miniature.
#
#   scripts/pulse-transcode.sh <source> <dossier-de-sortie> [options]
#
# Options :
#   --max-duration <secondes>   durée maximale acceptée (défaut : 180)
#   --max-bytes <octets>        taille maximale acceptée (défaut : 524288000, soit 500 Mo)
#   --thumb-at <secondes>       instant de la miniature (défaut : 10 % de la durée, plafonné à 2 s)
#
# Produit :
#   <sortie>/master.m3u8        playlist maître
#   <sortie>/v<hauteur>/…       rendus HLS (segments de 4 s)
#   <sortie>/thumb.jpg          miniature 720 px de large
#   manifeste JSON sur stdout   (durée, dimensions, rendus, octets) — lisible par le serveur
#
# Codes de sortie : 2 usage, 3 source absente, 4 fichier trop gros, 5 fichier illisible,
#                   6 durée hors bornes, 7 ffmpeg a échoué.
#
# Ce script ne dépend que de ffmpeg, ffprobe et python3 : aucun service payant, aucun réseau.

set -euo pipefail

MAX_DURATION=180
MAX_BYTES=524288000
THUMB_AT=""

usage() {
    sed -n '2,20p' "$0" | sed 's/^# \{0,1\}//'
}

INPUT=""
OUT=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --max-duration) MAX_DURATION="$2"; shift 2 ;;
        --max-bytes) MAX_BYTES="$2"; shift 2 ;;
        --thumb-at) THUMB_AT="$2"; shift 2 ;;
        -h|--help) usage; exit 0 ;;
        -*) echo "option inconnue : $1" >&2; exit 2 ;;
        *)
            if [[ -z "$INPUT" ]]; then INPUT="$1"
            elif [[ -z "$OUT" ]]; then OUT="$1"
            else echo "argument en trop : $1" >&2; exit 2
            fi
            shift
            ;;
    esac
done

if [[ -z "$INPUT" || -z "$OUT" ]]; then
    usage >&2
    exit 2
fi

[[ -f "$INPUT" ]] || { echo "source introuvable : $INPUT" >&2; exit 3; }

command -v ffmpeg >/dev/null || { echo "ffmpeg est requis" >&2; exit 1; }
command -v ffprobe >/dev/null || { echo "ffprobe est requis" >&2; exit 1; }

BYTES=$(stat -c%s "$INPUT" 2>/dev/null || stat -f%z "$INPUT")
if (( BYTES > MAX_BYTES )); then
    echo "fichier trop volumineux : $BYTES octets (max $MAX_BYTES)" >&2
    exit 4
fi

DURATION=$(ffprobe -v error -show_entries format=duration -of default=nw=1:nk=1 "$INPUT" 2>/dev/null || true)
WIDTH=$(ffprobe -v error -select_streams v:0 -show_entries stream=width -of default=nw=1:nk=1 "$INPUT" 2>/dev/null || true)
HEIGHT=$(ffprobe -v error -select_streams v:0 -show_entries stream=height -of default=nw=1:nk=1 "$INPUT" 2>/dev/null || true)

if [[ -z "$WIDTH" || -z "$HEIGHT" || -z "$DURATION" || "$DURATION" == "N/A" ]]; then
    echo "fichier illisible : pas de flux vidéo exploitable (corrompu ou format inconnu)" >&2
    exit 5
fi

DURATION_INT=$(awk -v d="$DURATION" 'BEGIN { printf "%d", d }')
if (( DURATION_INT > MAX_DURATION )); then
    echo "durée hors bornes : ${DURATION_INT}s (max ${MAX_DURATION}s)" >&2
    exit 6
fi

mkdir -p "$OUT"

# L'échelle se raisonne sur le petit côté : « 720p » désigne 1280x720 comme 720x1280.
SHORT=$(( WIDTH < HEIGHT ? WIDTH : HEIGHT ))
LONG=$(( WIDTH > HEIGHT ? WIDTH : HEIGHT ))
PORTRAIT=0
(( HEIGHT > WIDTH )) && PORTRAIT=1

LADDER=()
for t in 1080 720 540 360; do
    if (( t <= SHORT )); then
        LADDER+=("$t")
    fi
done
if (( ${#LADDER[@]} == 0 )); then
    LADDER+=($(( SHORT - SHORT % 2 )))
fi

bitrate_for() {
    case "$1" in
        1080) echo 5000 ;;
        720) echo 2800 ;;
        540) echo 1400 ;;
        360) echo 800 ;;
        *) echo 700 ;;
    esac
}

if [[ -z "$THUMB_AT" ]]; then
    THUMB_AT=$(awk -v d="$DURATION" 'BEGIN { t = d * 0.1; if (t > 2) t = 2; if (t < 0) t = 0; printf "%.2f", t }')
fi

ffmpeg -nostdin -hide_banner -loglevel error -y -i "$INPUT" \
    -frames:v 1 -vf "scale=720:-2:flags=lanczos" -q:v 3 "$OUT/thumb.jpg" || {
        echo "échec de la miniature" >&2
        exit 7
    }

MASTER="$OUT/master.m3u8"
{
    echo "#EXTM3U"
    echo "#EXT-X-VERSION:3"
    echo "#EXT-X-INDEPENDENT-SEGMENTS"
} > "$MASTER"

RENDITIONS_JSON="[]"

for t in "${LADDER[@]}"; do
    vb=$(bitrate_for "$t")
    dir="$OUT/v$t"
    mkdir -p "$dir"

    out_long=$(awk -v t="$t" -v l="$LONG" -v s="$SHORT" \
        'BEGIN { v = t * l / s; v = v - (v % 2); printf "%d", v }')
    if (( PORTRAIT )); then
        out_w="$t"
        out_h="$out_long"
    else
        out_w="$out_long"
        out_h="$t"
    fi

    ffmpeg -nostdin -hide_banner -loglevel error -y -i "$INPUT" \
        -vf "scale=${out_w}:${out_h}:flags=lanczos" \
        -c:v libx264 -profile:v main -preset veryfast -crf 21 \
        -maxrate "${vb}k" -bufsize "$(( vb * 2 ))k" \
        -g 48 -keyint_min 48 -sc_threshold 0 \
        -force_key_frames "expr:gte(t,n_forced*4)" \
        -c:a aac -b:a 128k -ac 2 \
        -f hls -hls_time 4 -hls_playlist_type vod -hls_flags independent_segments \
        -hls_segment_filename "$dir/seg_%05d.ts" \
        "$dir/index.m3u8" || {
            echo "échec du transcodage en ${t}p" >&2
            exit 7
        }

    bandwidth=$(( vb * 1000 + 128000 ))

    {
        echo "#EXT-X-STREAM-INF:BANDWIDTH=$bandwidth,RESOLUTION=${out_w}x${out_h},CODECS=\"avc1.4d401f,mp4a.40.2\""
        echo "v$t/index.m3u8"
    } >> "$MASTER"

    RENDITIONS_JSON=$(python3 - "$RENDITIONS_JSON" "$t" "$out_w" "$out_h" "$vb" "$bandwidth" <<'PY'
import json, sys
current, tier, width, height, vb, bandwidth = (
    sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]), int(sys.argv[5]), int(sys.argv[6])
)
items = json.loads(current)
items.append({
    "name": f"{tier}p",
    "shortEdge": tier,
    "height": height,
    "width": width,
    "videoBitrateKbps": vb,
    "bandwidthBps": bandwidth,
    "playlist": f"v{tier}/index.m3u8",
})
print(json.dumps(items))
PY
)
done

TOTAL_BYTES=$(du -sb "$OUT" | awk '{ print $1 }')

python3 - "$INPUT" "$DURATION" "$WIDTH" "$HEIGHT" "$RENDITIONS_JSON" "$TOTAL_BYTES" <<'PY'
import json, sys
source, duration, width, height, renditions, total = sys.argv[1:7]
print(json.dumps({
    "source": source,
    "durationSeconds": round(float(duration), 3),
    "sourceWidth": int(width),
    "sourceHeight": int(height),
    "orientation": "vertical" if int(height) > int(width) else ("carre" if int(height) == int(width) else "horizontal"),
    "masterPlaylist": "master.m3u8",
    "thumbnail": "thumb.jpg",
    "renditions": json.loads(renditions),
    "outputBytes": int(total),
}, ensure_ascii=False, indent=2))
PY
