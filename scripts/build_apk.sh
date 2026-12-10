#!/data/data/com.termux/files/usr/bin/bash
# Builds and signs PSPBoy.apk without Android Studio.
# Needs: pkg install openjdk-17 aapt2 d8 apksigner zip  (zipalign optional)
# Needs an android.jar (API 34+) at $ANDROID_JAR (default ~/android.jar).
# Layout: AndroidManifest.xml, res/ (optional), src/com/pspboy/*.java, build/lib/arm64-v8a/*.so
set -euo pipefail
cd "$(dirname "$0")/.."
ANDROID_JAR="${ANDROID_JAR:-$HOME/android.jar}"
KS="${KS:-$HOME/pspboy.jks}"
[ -f "$ANDROID_JAR" ] || { echo "android.jar missing: $ANDROID_JAR"; exit 1; }
[ -f build/lib/arm64-v8a/libpspboy_cores.so ] || bash scripts/build_native.sh

rm -rf build/classes build/gen build/dex build/res.zip build/base.apk build/stage
mkdir -p build/classes build/gen build/dex

RES_ARGS=()
if [ -d res ]; then
  aapt2 compile --dir res -o build/res.zip
  RES_ARGS=(build/res.zip)
fi
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml --java build/gen \
  --min-sdk-version 24 --target-sdk-version 28 -o build/base.apk "${RES_ARGS[@]}"

find src build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -Xlint:-options -cp "$ANDROID_JAR" -d build/classes @build/sources.txt
d8 --lib "$ANDROID_JAR" --min-api 24 --output build/dex $(find build/classes -name '*.class')

# assemble: base.apk + classes.dex + lib/
mkdir -p build/stage/lib
cp build/dex/classes.dex build/stage/
cp -r build/lib/arm64-v8a build/stage/lib/
if ls jniLibs/arm64-v8a/*.so >/dev/null 2>&1; then cp jniLibs/arm64-v8a/*.so build/stage/lib/arm64-v8a/; fi
cp build/base.apk build/unsigned.apk
( cd build/stage && zip -qr ../unsigned.apk classes.dex lib )

OUT=build/unsigned.apk
if command -v zipalign >/dev/null 2>&1; then
  zipalign -f -p 4 build/unsigned.apk build/aligned.apk && OUT=build/aligned.apk
fi
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
  -alias pspboy -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=PSP Boy"
apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out PSPBoy.apk "$OUT"
echo "OK: PSPBoy.apk  (install: termux-open PSPBoy.apk  or  adb install -r PSPBoy.apk)"
