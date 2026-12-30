#!/bin/bash
# Empaqueta el APK sin Gradle: aapt2 + javac + d8 (como Padman/CTR).
set -euo pipefail
export JAVA_HOME=$HOME/workspace/frogatto-android/toolchain/jdk-17
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/workspace/frogatto-android/toolchain/android-sdk
BT=$SDK/build-tools/34.0.0
ROOT=$HOME/workspace/saintseiya-android
OUT=$ROOT/manual
rm -rf "$OUT"; mkdir -p "$OUT"/{compiled,gen,classes,dex,apk/lib/arm64-v8a}
cp "$ROOT/app/src/main/AndroidManifest.xml" "$OUT/AndroidManifest.xml"
$BT/aapt2 compile --dir "$ROOT/app/src/main/res" -o "$OUT/compiled/res.zip"
$BT/aapt2 link -o "$OUT/unsigned.apk" -I "$SDK/platforms/android-34/android.jar" \
  --manifest "$OUT/AndroidManifest.xml" --java "$OUT/gen" \
  --custom-package org.saintseiya.android \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 4 --version-name 1.0 "$OUT/compiled/res.zip"
find "$ROOT/app/src/main/java" \
     "$ROOT/sdl3/android-project/app/src/main/java" \
     "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$SDK/platforms/android-34/android.jar:$BT/core-lambda-stubs.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt"
$BT/d8 --min-api 26 --lib "$SDK/platforms/android-34/android.jar" \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
NDK=$SDK/ndk/27.3.13750724
STRIP=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip
cp "$ROOT/build/libmain.so" "$OUT/apk/lib/arm64-v8a/"
cp "$ROOT/build/sdl3/libSDL3.so" "$OUT/apk/lib/arm64-v8a/"
$STRIP "$OUT/apk/lib/arm64-v8a/libmain.so" "$OUT/apk/lib/arm64-v8a/libSDL3.so"
cp "$OUT/dex/classes.dex" "$OUT/apk/classes.dex"
cd "$OUT/apk" && zip -q -r "$OUT/unsigned.apk" classes.dex lib
$BT/zipalign -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
mkdir -p "$ROOT/signing"
if [ ! -f "$ROOT/signing/debug.keystore" ]; then
  keytool -genkeypair -keystore "$ROOT/signing/debug.keystore" \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname 'CN=Android Debug,O=Android,C=US' >/dev/null
fi
$BT/apksigner sign --ks "$ROOT/signing/debug.keystore" \
  --ks-pass pass:android --key-pass pass:android \
  --out "$ROOT/saintseiya-the-hades-v1.0-android.apk" "$OUT/aligned.apk"
$BT/apksigner verify --verbose "$ROOT/saintseiya-the-hades-v1.0-android.apk"
$BT/aapt dump badging "$ROOT/saintseiya-the-hades-v1.0-android.apk" | head -8
unzip -l "$ROOT/saintseiya-the-hades-v1.0-android.apk"
sha256sum "$ROOT/saintseiya-the-hades-v1.0-android.apk"
