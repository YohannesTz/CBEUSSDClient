#!/usr/bin/env bash
# Builds the signed APK, publishes it as a GitHub release, and tells installed apps through docs/app.json.
#   tools/release.sh            needs docs/releases/<version>.json with the notes: {"en": "...", "am": "..."}
#   tools/release.sh --dry-run  builds and checks only
set -euo pipefail
cd "$(dirname "$0")/.."
REPO=YohannesTz/CBEUSSDClient
VERSION=$(sed -n "s/.*findProperty('versionName') ?: '\([0-9.]*\)'.*/\1/p" app/build.gradle)
CODE=$(sed -n "s/.*findProperty('versionCode') ?: '\([0-9]*\)'.*/\1/p" app/build.gradle)
[ -n "$VERSION" ] && [ -n "$CODE" ] || { echo "Couldn't read the version from app/build.gradle"; exit 1; }
TAG=v$VERSION; NOTES=docs/releases/$VERSION.json; APK=dist/CBE-USSD-$VERSION.apk
[ -f keystore.properties ] || { echo "keystore.properties is missing: the APK would be unsigned"; exit 1; }
[ -f "$NOTES" ] || { echo "Write the notes first: $NOTES"; exit 1; }
if [ "${1:-}" != --dry-run ]; then
    [ -z "$(git status --porcelain)" ] || { echo "Commit your changes first"; exit 1; }
    git fetch -q origin main
    [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || { echo "Push main first"; exit 1; }
    ! gh release view "$TAG" -R "$REPO" >/dev/null 2>&1 || { echo "$TAG is already released: raise the version"; exit 1; }
fi
export JAVA_HOME=${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}
./gradlew -q testDebugUnitTest assembleRelease
BT=$(ls -d "${ANDROID_HOME:-$HOME/Library/Android/sdk}"/build-tools/* | sort -V | tail -1)
OUT=app/build/outputs/apk/release/app-release.apk
"$BT/apksigner" verify "$OUT"
BADGE=$("$BT/aapt2" dump badging "$OUT" | grep "^package:")
echo "$BADGE" | grep -q "versionCode='$CODE' versionName='$VERSION'" || { echo "Wrong version in the APK: $BADGE"; exit 1; }
mkdir -p dist
cp "$OUT" "$APK"
python3 - "$APK" "$NOTES" "$VERSION" "$CODE" "https://github.com/$REPO/releases/download/$TAG/$(basename "$APK")" > dist/app.json <<'P'
import hashlib, json, sys
apk, notes, version, code, url = sys.argv[1:]
data = open(apk, 'rb').read()
notes = json.load(open(notes, encoding='utf-8'))
print(json.dumps({'version': version, 'code': int(code), 'url': url, 'size': len(data), 'sha256': hashlib.sha256(data).hexdigest(), 'notes': {'en': notes['en'], 'am': notes['am']}}, ensure_ascii=False))
P
echo "Built $APK"
[ "${1:-}" != --dry-run ] || exit 0
python3 -c "import json,sys; print(json.load(open(sys.argv[1]))['en'])" "$NOTES" > dist/notes.md
gh release create "$TAG" "$APK" -R "$REPO" --target main --title "CBE USSD $VERSION" --notes-file dist/notes.md --latest
# Only after the APK can be downloaded.
python3 tools/sign.py dist/app.json docs/app.json
git add docs/app.json
git commit -q -m "Offer version $VERSION to installed apps"
git push -q origin main
echo "Published $TAG"
