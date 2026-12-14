#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
bt=${BT:-${ANDROID_HOME:?}/build-tools/35.0.0}
platform=${PLATFORM:-${ANDROID_HOME:?}/platforms/android-35/android.jar}
mkdir -p out
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes"
compiler=(javac -source 8 -target 8)
if [[ -n ${ECJ:-} ]]; then compiler=(java -jar "$ECJ" -proc:none -1.8); fi
"${compiler[@]}" -classpath "$platform" -d "$tmp/classes" src/*.java
"$bt/d8" --min-api 28 --lib "$platform" --output "$tmp" "$tmp"/classes/tv/stile/home/*.class
"$bt/aapt2" link -I "$platform" --manifest AndroidManifest.xml -o "$tmp/base.apk"
python3 - "$tmp" <<'PY'
import sys, zipfile
from pathlib import Path
root = Path(sys.argv[1])
with zipfile.ZipFile(root/'base.apk', 'a') as apk:
    apk.write(root/'classes.dex', 'classes.dex')
PY
"$bt/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
if [[ ! -f out/debug.jks ]]; then
    keytool -genkeypair -keystore out/debug.jks -storepass android -keypass android \
        -alias stile -keyalg RSA -validity 3650 -dname "CN=StileOS Development"
fi
"$bt/apksigner" sign --ks out/debug.jks --ks-pass pass:android --out out/StileOS-TV.apk "$tmp/aligned.apk"
"$bt/apksigner" verify --verbose out/StileOS-TV.apk
"$bt/aapt2" dump badging out/StileOS-TV.apk | grep "^package: name='tv.stile.home'"
