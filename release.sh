#!/usr/bin/env bash
# Builds, copies the APK into release/, and rewrites release/latest.json (what the in-app updater reads).
# Usage: bash release.sh "What changed"      then commit and push to main.
set -euo pipefail
cd "$(dirname "$0")"
bash build.sh
VER=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | cut -d'"' -f2)
CODE=$(grep -o 'versionCode="[^"]*"' AndroidManifest.xml | cut -d'"' -f2)
APK=RefreshSwitcher-$VER.apk
cp "build/$APK" release/
SHA=$(sha256sum "release/$APK" | cut -d' ' -f1)
NOTES=${1:-}
python - "$CODE" "$VER" "$APK" "$SHA" "$NOTES" <<'PY'
import json, sys
c, v, a, s, n = sys.argv[1:]
json.dump({"versionCode": int(c), "versionName": v, "apk": a, "sha256": s, "notes": n},
          open("release/latest.json", "w", newline="\n"), indent=2)
PY
cat release/latest.json
