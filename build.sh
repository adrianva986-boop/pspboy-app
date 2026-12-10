#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

cd "$HOME/pspboy_native"

ANDROID_JAR="${ANDROID_JAR:-$(find /data/data/com.termux -name "android.jar" 2>/dev/null | head -n 1)}"
if [ -z "${ANDROID_JAR:-}" ] || [ ! -f "$ANDROID_JAR" ]; then
  echo "android.jar not found. Set ANDROID_JAR to your android.jar path." >&2
  exit 1
fi

AAPT2="/data/data/com.termux/files/usr/bin/aapt2"
OUT_APK="/storage/emulated/0/Download/PSPBoy.apk"
KS="$HOME/.android/debug.keystore"
mkdir -p "$HOME/.android" build/classes build/apk build/lib/arm64-v8a native

if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -storepass android \
    -alias androiddebugkey -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=PSP Boy,O=Android,C=US"
fi

ALIAS=$(keytool -list -keystore "$KS" -storepass android 2>/dev/null \
  | awk -F',' '/PrivateKeyEntry/ {print $1; exit}' | sed 's/^[[:space:]]*//')
ALIAS="${ALIAS:-androiddebugkey}"

rm -rf build/classes/* build/apk/* build/base.apk build/aligned16.apk "$OUT_APK" "${OUT_APK}.idsig"

LINK="$AAPT2 link -o build/base.apk -I \"$ANDROID_JAR\" --manifest AndroidManifest.xml --min-sdk-version 24 --target-sdk-version 28"
[ -d assets ] && LINK="$LINK -A assets"
eval "$LINK"

javac -source 8 -target 8 -Xlint:-options -cp "$ANDROID_JAR" -d build/classes *.java
d8 --release --min-api 24 --lib "$ANDROID_JAR" --output build/apk $(find build/classes -name '*.class')

SO_OUT="build/lib/arm64-v8a/libpspboy_cores.so"
if command -v clang >/dev/null 2>&1 && [ -f "native/pspboy_cores.c" ]; then
  clang -shared -fPIC -O2 -Wall -Wextra \
    -I"$PREFIX/include" \
    native/pspboy_cores.c \
    -o "$SO_OUT"
fi

if [ ! -f "$SO_OUT" ]; then
  FOUND_SO="$(find . -path "./build/apk" -prune -o -name "libpspboy_cores.so" -print 2>/dev/null | head -n 1 || true)"
  if [ -n "${FOUND_SO:-}" ] && [ -f "$FOUND_SO" ]; then
    cp -f "$FOUND_SO" "$SO_OUT"
  fi
fi

mkdir -p build/apk/lib/arm64-v8a
if [ -f "$SO_OUT" ]; then
  cp -f "$SO_OUT" build/apk/lib/arm64-v8a/libpspboy_cores.so
  (cd build/apk && zip -q -u "$HOME/pspboy_native/build/base.apk" classes.dex lib)
else
  echo "Warning: libpspboy_cores.so could not be built (install 'clang' in Termux: pkg install clang)." >&2
  (cd build/apk && zip -q -u "$HOME/pspboy_native/build/base.apk" classes.dex)
fi

zipalign -f -P 16 4 build/base.apk build/aligned16.apk
apksigner sign --ks "$KS" --ks-key-alias "$ALIAS" \
  --ks-pass pass:android --key-pass pass:android \
  --out "$OUT_APK" build/aligned16.apk

apksigner verify "$OUT_APK"
zipalign -c -P 16 -v 4 "$OUT_APK" >/dev/null
ls -lh "$OUT_APK"
termux-open "$OUT_APK"