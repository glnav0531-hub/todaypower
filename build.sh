#!/usr/bin/env bash
# 今日用电 APK 构建脚本（aapt2 → javac → d8 → zipalign → apksigner）
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="$HOME/android/jdk-17.0.21.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$HOME/android/sdk/build-tools/34.0.0"
ANDROID_JAR="$HOME/android/sdk/platforms/android-34/android.jar"
LIBS="$HOME/work/libs"
OUT="$ROOT/build2"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/res"

echo "==> aapt2 compile"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res/resources.zip"

echo "==> aapt2 link"
"$BT/aapt2" link \
  -I "$ANDROID_JAR" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --java "$OUT/gen" \
  -R "$OUT/res/resources.zip" \
  --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 21 --version-name 3.7 \
  -o "$OUT/base.apk"

echo "==> javac"
find "$ROOT/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -nowarn -source 17 -target 17 \
  -cp "$ANDROID_JAR:$LIBS/json.jar:$LIBS/bcprov.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt" 2>&1 | grep -v "bootstrap class path" || true

echo "==> d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --release \
  --output "$OUT/dex" @"$OUT/classes.txt" "$LIBS/bcprov.jar"

echo "==> package dex"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes.dex)

echo "==> zipalign"
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "==> apksigner"
"$BT/apksigner" sign \
  --ks "$ROOT/todaypower.jks" --ks-key-alias todaypower \
  --ks-pass pass:todaypower123 --key-pass pass:todaypower123 \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out "$ROOT/todaypower-v3.7.apk" "$OUT/aligned.apk"

"$BT/apksigner" verify --print-certs "$ROOT/todaypower-v3.7.apk" | head -5
ls -l "$ROOT/todaypower-v3.7.apk"