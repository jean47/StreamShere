#!/usr/bin/env bash
# Vérifie que l'APK et l'AAB sont signés avec la clé de release attendue.
#
# Usage : scripts/verify-signature.sh <app-release.apk> <app-release.aab>
# Empreinte attendue surchargeable par EXPECTED_FINGERPRINT (sans deux-points, insensible à la casse).
set -u

EXPECTED="${EXPECTED_FINGERPRINT:-E6:94:53:E4:5F:19:42:44:59:94:0B:24:D8:9D:8D:B2:E4:6E:17:8D:F1:62:BE:FE:80:24:82:EE:1F:3B:2D:32}"
EXPECTED="$(printf '%s' "$EXPECTED" | tr -d ':' | tr 'a-f' 'A-F')"

APK="${1:-}"
AAB="${2:-}"
if [ -z "$APK" ] || [ -z "$AAB" ]; then
    echo "usage : scripts/verify-signature.sh <app-release.apk> <app-release.aab>" >&2
    exit 2
fi

normalize() { tr -d ':' | tr 'a-f' 'A-F'; }

find_apksigner() {
    if [ -n "${ANDROID_HOME:-}" ]; then
        ls -1 "$ANDROID_HOME"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1
    fi
}

find_keytool() {
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/keytool" ]; then
        printf '%s\n' "$JAVA_HOME/bin/keytool"
    else
        command -v keytool
    fi
}

status=0

APKSIGNER="$(find_apksigner)"
if [ -z "$APKSIGNER" ]; then
    echo "apksigner introuvable : définir ANDROID_HOME" >&2
    exit 2
fi

apk_print="$("$APKSIGNER" verify --verbose --print-certs "$APK" 2>&1)" || {
    echo "APK rejetée par apksigner :" >&2
    printf '%s\n' "$apk_print" >&2
    exit 1
}
apk_fingerprint="$(printf '%s\n' "$apk_print" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1 | normalize)"

if [ "$apk_fingerprint" = "$EXPECTED" ]; then
    echo "APK  : signature conforme ($apk_fingerprint)"
else
    echo "APK  : empreinte inattendue" >&2
    echo "       attendu : $EXPECTED" >&2
    echo "       obtenu  : ${apk_fingerprint:-aucune}" >&2
    status=1
fi

for scheme in v2 v3; do
    if printf '%s\n' "$apk_print" | grep -q "Verified using $scheme scheme.*: true"; then
        echo "       signature $scheme : valide"
    else
        echo "APK  : signature $scheme absente" >&2
        status=1
    fi
done

KEYTOOL="$(find_keytool)"
aab_print="$("$KEYTOOL" -printcert -jarfile "$AAB" 2>&1)"
aab_fingerprint="$(printf '%s\n' "$aab_print" | sed -n 's/^[[:space:]]*SHA256: //p' | head -1 | normalize)"

if [ "$aab_fingerprint" = "$EXPECTED" ]; then
    echo "AAB  : signature conforme ($aab_fingerprint)"
else
    echo "AAB  : empreinte inattendue" >&2
    echo "       attendu : $EXPECTED" >&2
    echo "       obtenu  : ${aab_fingerprint:-aucune}" >&2
    status=1
fi

exit "$status"
