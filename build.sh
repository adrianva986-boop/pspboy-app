#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

PROJECT_DIR="${PROJECT_DIR:-$HOME/pspboy_native}"
cd -- "$PROJECT_DIR"

NATIVE_SOURCE="native/pspboy_cores.c"
if [[ ! -f "$NATIVE_SOURCE" ]]; then
    echo "error: required native source not found: $PROJECT_DIR/$NATIVE_SOURCE" >&2
    exit 1
fi
if ! command -v clang >/dev/null 2>&1; then
    echo "error: clang is required (in Termux, install it with: pkg install clang)" >&2
    exit 1
fi

require_command() {
    if ! command -v "$1" >/dev/null 2>&1; then
        echo "error: required command not found: $1" >&2
        exit 1
    fi
}

for tool in aapt2 javac d8 zip zipalign apksigner keytool unzip; do
    require_command "$tool"
done

PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
ANDROID_JAR="${ANDROID_JAR:-}"
if [[ -z "$ANDROID_JAR" ]]; then
    for SDK_ROOT in "${ANDROID_SDK_ROOT:-}" "${ANDROID_HOME:-}" "$HOME" "$PREFIX"; do
        [[ -n "$SDK_ROOT" && -d "$SDK_ROOT" ]] || continue
        ANDROID_JAR="$(find "$SDK_ROOT" -name android.jar -type f -print -quit 2>/dev/null || true)"
        [[ -n "$ANDROID_JAR" ]] && break
    done
fi
if [[ -z "$ANDROID_JAR" || ! -f "$ANDROID_JAR" ]]; then
    echo "error: android.jar not found; set ANDROID_JAR to its full path" >&2
    exit 1
fi

JNI_HEADER=""
for JNI_ROOT in "${JAVA_HOME:-}/include" "$PREFIX/include"; do
    if [[ -f "$JNI_ROOT/jni.h" ]]; then
        JNI_HEADER="$JNI_ROOT/jni.h"
        break
    fi
done
if [[ -z "$JNI_HEADER" ]]; then
    JNI_HEADER="$(find "$PREFIX" -name jni.h -type f -print -quit 2>/dev/null || true)"
fi
if [[ -z "$JNI_HEADER" ]]; then
    echo "error: jni.h not found; install a JDK/NDK or set JAVA_HOME" >&2
    exit 1
fi
JNI_INCLUDE_DIR="$(dirname "$JNI_HEADER")"

if [[ "$(uname -m)" != "aarch64" && "$(uname -m)" != "arm64" ]]; then
    echo "error: build must run in an arm64 Termux environment; found $(uname -m)" >&2
    exit 1
fi

if [[ ! -f AndroidManifest.xml ]]; then
    echo "error: AndroidManifest.xml not found in $PROJECT_DIR" >&2
    exit 1
fi
if ! grep -Eq 'android:extractNativeLibs="true"' AndroidManifest.xml; then
    echo 'error: AndroidManifest.xml must set android:extractNativeLibs="true"' >&2
    exit 1
fi

BUILD_DIR="${BUILD_DIR:-$PROJECT_DIR/build}"
OUT_APK="${OUT_APK:-/storage/emulated/0/Download/PSPBoy.apk}"
KS="${KS:-$HOME/.android/debug.keystore}"
KEY_ALIAS="${KEY_ALIAS:-}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
SO_OUT="$BUILD_DIR/lib/arm64-v8a/libpspboy_cores.so"
BASE_APK="$BUILD_DIR/base.apk"
ALIGNED_APK="$BUILD_DIR/aligned16.apk"
SIGNED_APK="$BUILD_DIR/PSPBoy-signed.tmp.apk"

mkdir -p "$BUILD_DIR"
rm -rf "$BUILD_DIR/classes" "$BUILD_DIR/apk" "$BUILD_DIR/lib/arm64-v8a"
rm -f "$BASE_APK" "$ALIGNED_APK" "$SIGNED_APK"
mkdir -p "$BUILD_DIR/classes" "$BUILD_DIR/apk" "$(dirname "$SO_OUT")"

clang \
    --target=aarch64-linux-android24 \
    --sysroot="$PREFIX" \
    -std=c11 -shared -fPIC -O2 \
    -Wall -Wextra -Werror \
    -Wl,-z,max-page-size=16384 \
    -Wl,-z,common-page-size=16384 \
    -I"$PREFIX/include" \
    -I"$JNI_INCLUDE_DIR" \
    -I"$JNI_INCLUDE_DIR/linux" \
    "$NATIVE_SOURCE" \
    -ldl -pthread \
    -o "$SO_OUT"

READELF=""
if command -v llvm-readelf >/dev/null 2>&1; then
    READELF="$(command -v llvm-readelf)"
elif command -v readelf >/dev/null 2>&1; then
    READELF="$(command -v readelf)"
else
    echo "error: llvm-readelf or readelf is required to verify the native ABI" >&2
    exit 1
fi
if ! "$READELF" -h "$SO_OUT" | grep -Eq 'Machine:.*(AArch64|ARM aarch64)'; then
    echo "error: native library is not an AArch64 ELF: $SO_OUT" >&2
    exit 1
fi

KS_DIR="$(dirname "$KS")"
mkdir -p "$KS_DIR"
if [[ ! -f "$KS" ]]; then
    KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
    keytool -genkeypair -v \
        -keystore "$KS" -storepass "$KEYSTORE_PASS" \
        -alias "$KEY_ALIAS" -keypass "$KEY_PASS" \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=PSP Boy,O=Android,C=US"
fi
if [[ -z "$KEY_ALIAS" ]]; then
    KEY_ALIAS="$(keytool -list -keystore "$KS" -storepass "$KEYSTORE_PASS" 2>/dev/null \
        | awk -F, '/PrivateKeyEntry/ { gsub(/^[[:space:]]+|[[:space:]]+$/, "", $1); print $1; exit }')"
fi
if [[ -z "$KEY_ALIAS" ]]; then
    echo "error: no private-key alias found in keystore $KS; set KEY_ALIAS explicitly" >&2
    exit 1
fi

AAPT_ARGS=(
    link
    -o "$BASE_APK"
    -I "$ANDROID_JAR"
    --manifest AndroidManifest.xml
    --min-sdk-version 24
    --target-sdk-version 28
)
ASSETS_DIR="${ASSETS_DIR:-$PROJECT_DIR/assets}"
if [[ -d "$ASSETS_DIR" ]]; then
    AAPT_ARGS+=(-A "$ASSETS_DIR")
fi
aapt2 "${AAPT_ARGS[@]}"

javac -source 8 -target 8 -Xlint:-options \
    -cp "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    ./*.java

mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name '*.class' -type f -print)
if [[ ${#CLASS_FILES[@]} -eq 0 ]]; then
    echo "error: javac produced no class files" >&2
    exit 1
fi
d8 --release --min-api 24 --lib "$ANDROID_JAR" \
    --output "$BUILD_DIR/apk" "${CLASS_FILES[@]}"
if [[ ! -f "$BUILD_DIR/apk/classes.dex" ]]; then
    echo "error: d8 did not produce classes.dex" >&2
    exit 1
fi

mkdir -p "$BUILD_DIR/apk/lib/arm64-v8a"
cp "$SO_OUT" "$BUILD_DIR/apk/lib/arm64-v8a/libpspboy_cores.so"
(
    cd "$BUILD_DIR/apk"
    zip -q -0 -u "$BASE_APK" classes.dex lib/arm64-v8a/libpspboy_cores.so
)

zipalign -f -P 16 4 "$BASE_APK" "$ALIGNED_APK"
apksigner sign \
    --ks "$KS" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEYSTORE_PASS" \
    --key-pass "pass:$KEY_PASS" \
    --out "$SIGNED_APK" \
    "$ALIGNED_APK"

apksigner verify "$SIGNED_APK"
zipalign -c -P 16 -v 4 "$SIGNED_APK" >/dev/null
if ! unzip -lv "$SIGNED_APK" | awk '
    $NF == "lib/arm64-v8a/libpspboy_cores.so" {
        found = 1
        if ($2 != "Stored") exit 1
    }
    END { if (!found) exit 1 }
'; then
    echo "error: native library is missing or compressed in the APK" >&2
    exit 1
fi

mkdir -p "$(dirname "$OUT_APK")"
mv -f "$SIGNED_APK" "$OUT_APK"
ls -lh "$OUT_APK"
if command -v termux-open >/dev/null 2>&1; then
    termux-open "$OUT_APK"
fi