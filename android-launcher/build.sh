#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
: "${PLATFORM_JAR:?Set PLATFORM_JAR to Android SDK platform 19 android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android SDK build-tools 35.0.0 directory}"
dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/classes" "$dir/dex" out
if [ -n "${ECJ_JAR:-}" ]; then
    java -jar "$ECJ_JAR" -encoding UTF-8 -source 1.7 -target 1.7 -bootclasspath "$PLATFORM_JAR" -d "$dir/classes" src/kr/drive/home/*.java
else
    javac -encoding UTF-8 -source 7 -target 7 -bootclasspath "$PLATFORM_JAR" -d "$dir/classes" src/kr/drive/home/*.java
fi
(cd "$dir/classes" && zip -q -r "$dir/classes.jar" .)
"$BUILD_TOOLS/d8" --min-api 19 --lib "$PLATFORM_JAR" --output "$dir/dex" "$dir/classes.jar"
"$BUILD_TOOLS/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$PLATFORM_JAR" -F "$dir/resources.apk"
(cd "$dir/dex" && zip -q "$dir/resources.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$dir/resources.apk" "$dir/aligned.apk"
key="${DEBUG_KEYSTORE:-${XDG_CACHE_HOME:-$HOME/.cache}/drive-home/debug.keystore}"
if [ ! -f "$key" ]; then
    mkdir -p "$(dirname "$key")"
    keytool -genkeypair -keystore "$key" -storepass android -keypass android -alias androiddebugkey -dname "CN=Drive Home Debug" -keyalg RSA -keysize 2048 -validity 3650
fi
"$BUILD_TOOLS/apksigner" sign --ks "$key" --ks-key-alias androiddebugkey --ks-pass pass:android --v4-signing-enabled false --out out/DriveHome-debug.apk "$dir/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --verbose --min-sdk-version 19 out/DriveHome-debug.apk
"$BUILD_TOOLS/aapt" dump badging out/DriveHome-debug.apk
