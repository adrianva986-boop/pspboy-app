#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

if ! cmp -s "assets/index.html" "app/src/main/assets/index.html"; then
    echo "error: assets/index.html and app/src/main/assets/index.html differ. They must be byte-identical." >&2
    exit 1
fi

if ls *.java 1> /dev/null 2>&1; then
    echo "error: root-level .java files found. All active source files must be under src/." >&2
    exit 1
fi

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="${PROJECT_DIR:-$SCRIPT_DIR}"
cd -- "$PROJECT_DIR"
PROJECT_DIR="$(pwd)"

if [[ ! -f native/pspboy_cores.c ]]; then
    echo "error: native/pspboy_cores.c not found in $PROJECT_DIR" >&2
    exit 1
fi

require_command() {
    if ! command -v "$1" >/dev/null 2>&1; then
        echo "error: required command not found: $1" >&2
        exit 1
    fi
}

for tool in clang aapt2 javac d8 zip zipalign apksigner keytool unzip awk grep find sort tail cmp; do
    require_command "$tool"
done

PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
ABIS="${ABIS:-arm64-v8a armeabi-v7a}"
ANDROID_JAR="${ANDROID_JAR:-}"
if [[ -z "$ANDROID_JAR" ]]; then
    for SDK_ROOT in "${ANDROID_SDK_ROOT:-}" "${ANDROID_HOME:-}" "$HOME" "$PREFIX"; do
        [[ -n "$SDK_ROOT" && -d "$SDK_ROOT" ]] || continue
        ANDROID_JAR="$(find "$SDK_ROOT" -type f -path '*/platforms/android-*/android.jar' -print 2>/dev/null | sort -V | tail -n 1)"
        if [[ -z "$ANDROID_JAR" ]]; then
            ANDROID_JAR="$(find "$SDK_ROOT" -name android.jar -type f -print -quit 2>/dev/null || true)"
        fi
        [[ -n "$ANDROID_JAR" ]] && break
    done
fi
if [[ -z "$ANDROID_JAR" || ! -f "$ANDROID_JAR" ]]; then
    echo "error: android.jar not found; set ANDROID_JAR to its full path" >&2
    exit 1
fi
if [[ "$ANDROID_JAR" =~ /android-([0-9]+)/android.jar ]] && (( BASH_REMATCH[1] < 30 )); then
    echo "error: android.jar API 30 or newer is required for WindowInsetsController" >&2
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
if [[ "$BUILD_DIR" != /* ]]; then BUILD_DIR="$PROJECT_DIR/$BUILD_DIR"; fi
case "$BUILD_DIR" in
    /|"$PROJECT_DIR"|"$HOME"|"$PREFIX")
        echo "error: refusing unsafe BUILD_DIR: $BUILD_DIR" >&2
        exit 1
        ;;
esac
CORE_LIBS_DIR="${CORE_LIBS_DIR:-$BUILD_DIR/cores}"
if [[ "$CORE_LIBS_DIR" != /* ]]; then CORE_LIBS_DIR="$PROJECT_DIR/$CORE_LIBS_DIR"; fi
OUT_APK="${OUT_APK:-/storage/emulated/0/Download/PSPBoy.apk}"
KS="${KS:-$HOME/.android/debug.keystore}"
KEY_ALIAS="${KEY_ALIAS:-}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_PASS="${KEY_PASS:-$KEYSTORE_PASS}"
BASE_APK="$BUILD_DIR/base.apk"
ALIGNED_APK="$BUILD_DIR/aligned16.apk"
SIGNED_APK="$BUILD_DIR/PSPBoy-signed.tmp.apk"

mkdir -p "$BUILD_DIR"
rm -rf "$BUILD_DIR/classes" "$BUILD_DIR/apk" "$BUILD_DIR/lib"
rm -f "$BASE_APK" "$ALIGNED_APK" "$SIGNED_APK"
mkdir -p "$BUILD_DIR/classes" "$BUILD_DIR/apk" "$BUILD_DIR/lib"

BUILD_DIR="$BUILD_DIR" ABIS="$ABIS" bash "$PROJECT_DIR/scripts/build_native.sh"

READELF=""
if command -v llvm-readelf >/dev/null 2>&1; then
    READELF="$(command -v llvm-readelf)"
elif command -v readelf >/dev/null 2>&1; then
    READELF="$(command -v readelf)"
else
    echo "error: llvm-readelf or readelf is required to verify native libraries" >&2
    exit 1
fi

verify_elf() {
    local file="$1"
    local abi="$2"
    local header="$("$READELF" -h "$file")"
    if [[ "$abi" == "arm64-v8a" ]]; then
        if ! grep -Eq 'Class:.*ELF64' <<<"$header" || ! grep -Eq 'Machine:.*AArch64' <<<"$header"; then
            echo "error: $file is not an AArch64 ELF" >&2
            return 1
        fi
    else
        if ! grep -Eq 'Class:.*ELF32' <<<"$header" || ! grep -Eq 'Machine:.*ARM' <<<"$header"; then
            echo "error: $file is not an ARM32 ELF" >&2
            return 1
        fi
    fi
    if ! "$READELF" -lW "$file" | awk '
        $1 == "LOAD" {
            alignment = tolower($NF)
            sub(/^0x/, "", alignment)
            sub(/^0+/, "", alignment)
            if (alignment !~ /^[1248]0*$/ || length(alignment) < 4 ||
                    (length(alignment) == 4 && alignment !~ /^[48]/)) bad = 1
            loads++
        }
        END { exit !(loads > 0 && !bad) }
    '; then
        echo "error: $file does not have 16 KB-aligned LOAD segments" >&2
        return 1
    fi
}

for ABI in $ABIS; do
    SO_OUT="$BUILD_DIR/lib/$ABI/libpspboy_cores.so"
    APK_SO="$BUILD_DIR/apk/lib/$ABI/libpspboy_cores.so"
    if [[ ! -s "$SO_OUT" ]]; then
        echo "error: native bridge was not built for $ABI" >&2
        exit 1
    fi
    verify_elf "$SO_OUT" "$ABI"
    if [[ ! -s "$APK_SO" ]]; then
        echo "error: native bridge was not staged at lib/$ABI/libpspboy_cores.so" >&2
        exit 1
    fi
    verify_elf "$APK_SO" "$ABI"

    if [[ -d "$CORE_LIBS_DIR/$ABI" ]]; then
        for CORE_SO in "$CORE_LIBS_DIR/$ABI"/libretro_*.so; do
            [[ -f "$CORE_SO" ]] || continue
            verify_elf "$CORE_SO" "$ABI"
            cp "$CORE_SO" "$BUILD_DIR/apk/lib/$ABI/$(basename "$CORE_SO")"
        done
    fi
done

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
if [[ -d "$ASSETS_DIR" ]]; then AAPT_ARGS+=(-A "$ASSETS_DIR"); fi
aapt2 "${AAPT_ARGS[@]}"

mapfile -d '' JAVA_SOURCES < <(find "$PROJECT_DIR" -maxdepth 1 -type f -name '*.java' -print0)
if [[ -d "$PROJECT_DIR/src" ]]; then
    mapfile -d '' EXTRA_JAVA_SOURCES < <(find "$PROJECT_DIR/src" -type f -name '*.java' -print0)
    JAVA_SOURCES+=("${EXTRA_JAVA_SOURCES[@]}")
fi
if [[ ${#JAVA_SOURCES[@]} -eq 0 ]]; then
    echo "error: no Java sources found" >&2
    exit 1
fi

javac -source 8 -target 8 -Xlint:-options \
    -cp "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    "${JAVA_SOURCES[@]}"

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

(
    cd "$BUILD_DIR/apk"
    mapfile -d '' APK_LIBS < <(find lib -type f -name '*.so' -print0)
    if [[ ${#APK_LIBS[@]} -eq 0 ]]; then
        echo "error: no native libraries were staged" >&2
        exit 1
    fi
    zip -q -0 -u "$BASE_APK" classes.dex "${APK_LIBS[@]}"
)

verify_bridge_entries() {
    local apk="$1"
    local entries
    entries="$(unzip -Z1 "$apk")"
    for ABI in $ABIS; do
        local entry="lib/$ABI/libpspboy_cores.so"
        if ! grep -Fxq "$entry" <<<"$entries"; then
            echo "error: $entry is missing from $apk; refusing to sign" >&2
            return 1
        fi
        if ! unzip -p "$apk" "$entry" >/dev/null; then
            echo "error: unable to read $entry from $apk; refusing to sign" >&2
            return 1
        fi
    done
}

verify_bridge_entries "$BASE_APK"
zipalign -f -P 16 4 "$BASE_APK" "$ALIGNED_APK"
verify_bridge_entries "$ALIGNED_APK"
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
    $NF ~ /^lib\/(arm64-v8a|armeabi-v7a)\/[^/]+\.so$/ {
        count++
        if ($2 != "Stored") bad = 1
    }
    END { exit !(count > 0 && !bad) }
'; then
    echo "error: native libraries are missing or compressed in the APK" >&2
    exit 1
fi
SIGNED_ENTRIES="$(unzip -Z1 "$SIGNED_APK")"
for ABI in $ABIS; do
    if ! grep -Fxq "lib/$ABI/libpspboy_cores.so" <<<"$SIGNED_ENTRIES"; then
        echo "error: native bridge missing from APK for $ABI" >&2
        exit 1
    fi
done

mkdir -p "$(dirname "$OUT_APK")"
mv -f "$SIGNED_APK" "$OUT_APK"
ls -lh "$OUT_APK"
if command -v termux-open >/dev/null 2>&1; then termux-open "$OUT_APK"; fi
