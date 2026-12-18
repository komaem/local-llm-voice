#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$PWD/tools/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$PWD/tools/android-sdk}}"
BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
KOTLINC="${KOTLINC:-$PWD/tools/kotlinc/bin/kotlinc}"
STDLIB="${KOTLIN_STDLIB:-$PWD/tools/kotlinc/lib/kotlin-stdlib.jar}"
ZXING_JAR="$PWD/libs/zxing-core-3.5.3.jar"
OUT="$PWD/build"
rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/dex"

mkdir -p "$OUT/res"
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJAR" \
  --manifest app/src/main/AndroidManifest.xml -R "$OUT/res.zip" --auto-add-overlay \
  -A app/src/main/assets \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 100 --version-name 1.00

"$KOTLINC" -cp "$AJAR:$ZXING_JAR" -d "$OUT/classes" \
  $(find app/src/main/java -name '*.kt')

"$BT/d8" --lib "$AJAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class') "$STDLIB" "$ZXING_JAR"

cd "$OUT"
cp base.apk unsigned.apk
zip -q -j unsigned.apk dex/classes.dex
"$BT/zipalign" -f 4 unsigned.apk aligned.apk

if [ -n "$UNSIGNED" ]; then
  cp aligned.apk "$PWD/../${OUT_APK:-local-llm-voice-unsigned.apk}"
  ls -lh "$PWD/../${OUT_APK:-local-llm-voice-unsigned.apk}"
  exit 0
fi
if [ -n "$RELEASE_KEYSTORE" ]; then
  # 公開版: 専用鍵で署名する。パスワードは環境変数で渡す
  "$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" \
    --ks-pass "pass:$RELEASE_STORE_PASS" \
    --ks-key-alias "${RELEASE_KEY_ALIAS:-local-llm-voice}" \
    --key-pass "pass:${RELEASE_KEY_PASS:-$RELEASE_STORE_PASS}" \
    --out "$PWD/../${OUT_APK:-voicechat-release.apk}" aligned.apk
  "$BT/apksigner" verify --verbose "$PWD/../${OUT_APK:-voicechat-release.apk}"
  "$BT/aapt2" dump badging "$PWD/../${OUT_APK:-voicechat-release.apk}" | head -5
  ls -lh "$PWD/../${OUT_APK:-voicechat-release.apk}"
  exit 0
fi
if [ ! -f "$PWD/../debug.keystore" ]; then
  keytool -genkeypair -keystore "$PWD/../debug.keystore" -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
"$BT/apksigner" sign --ks "$PWD/../debug.keystore" --ks-pass pass:android \
  --ks-key-alias androiddebugkey --key-pass pass:android \
  --out "$PWD/../${OUT_APK:-voicechat-debug.apk}" aligned.apk
"$BT/apksigner" verify --verbose "$PWD/../${OUT_APK:-voicechat-debug.apk}"
"$BT/aapt2" dump badging "$PWD/../${OUT_APK:-voicechat-debug.apk}" | head -5
ls -lh "$PWD/../${OUT_APK:-voicechat-debug.apk}"
