#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
BUILD_DIR="${BUILD_DIR:-$PROJECT_DIR/build}"
if [[ "$BUILD_DIR" != /* ]]; then BUILD_DIR="$PROJECT_DIR/$BUILD_DIR"; fi
ABIS="${ABIS:-arm64-v8a armeabi-v7a}"
CLANG="${CLANG:-clang}"
ANDROID_API="${ANDROID_API:-24}"

if ! command -v "$CLANG" >/dev/null 2>&1; then
    echo "error: clang is required (in Termux, install it with: pkg install clang)" >&2
    exit 1
fi

JNI_HEADER=""
for JNI_ROOT in "${JAVA_HOME:-}/include" "$PREFIX/include"; do
    if [[ -f "$JNI_ROOT/jni.h" ]]; then JNI_HEADER="$JNI_ROOT/jni.h"; break; fi
done
if [[ -z "$JNI_HEADER" ]]; then
    JNI_HEADER="$(find "$PREFIX" -name jni.h -type f -print -quit 2>/dev/null || true)"
fi
if [[ -z "$JNI_HEADER" ]]; then
    echo "error: jni.h not found; install a JDK or set JAVA_HOME" >&2
    exit 1
fi
JNI_INCLUDE_DIR="$(dirname "$JNI_HEADER")"

NDK_SYSROOT="${ANDROID_NDK_SYSROOT:-}"
if [[ -z "$NDK_SYSROOT" ]]; then
    NDK_ROOT="${ANDROID_NDK_ROOT:-${ANDROID_NDK_HOME:-}}"
    if [[ -n "$NDK_ROOT" && -d "$NDK_ROOT" ]]; then
        NDK_SYSROOT="$(find "$NDK_ROOT/toolchains/llvm/prebuilt" -type d -name sysroot -print -quit 2>/dev/null || true)"
    fi
fi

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

mkdir -p "$BUILD_DIR/lib"
for ABI in $ABIS; do
    case "$ABI" in
        arm64-v8a)
            TARGET="aarch64-linux-android${ANDROID_API}"
            SYSROOT="${NDK_SYSROOT:-$PREFIX}"
            ;;
        armeabi-v7a)
            if [[ -z "$NDK_SYSROOT" || ! -d "$NDK_SYSROOT" ]]; then
    if [ -z "${ANDROID_NDK_SYSROOT:-}" ] && [ -z "${ANDROID_NDK_ROOT:-}" ]; then
      echo "Skipping armeabi-v7a (no Android NDK sysroot set in Termux)"
      continue
    fi
                echo "error: armeabi-v7a requires an Android NDK sysroot; set ANDROID_NDK_SYSROOT or ANDROID_NDK_ROOT" >&2
                exit 1
            fi
            TARGET="armv7a-linux-androideabi${ANDROID_API}"
            SYSROOT="$NDK_SYSROOT"
            ;;
        *)
            echo "error: unsupported ABI: $ABI" >&2
            exit 1
            ;;
    esac

    OUTPUT="$BUILD_DIR/lib/$ABI/libpspboy_cores.so"
    APK_OUTPUT="$BUILD_DIR/apk/lib/$ABI/libpspboy_cores.so"
    mkdir -p "$(dirname "$OUTPUT")"
    mkdir -p "$(dirname "$APK_OUTPUT")"
    "$CLANG" \
        --target="$TARGET" \
        --sysroot="$SYSROOT" \
        -std=c11 -shared -fPIC -O2 \
        -Wall -Wextra -Werror \
        -Wl,-z,max-page-size=16384 \
        -Wl,-z,common-page-size=16384 \
        -Wl,-soname,libpspboy_cores.so \
        -I"$JNI_INCLUDE_DIR" \
        -I"$JNI_INCLUDE_DIR/linux" \
        "$PROJECT_DIR/native/pspboy_cores.c" \
        -ldl -pthread \
        -o "$OUTPUT"

    if command -v llvm-strip >/dev/null 2>&1; then
        llvm-strip --strip-unneeded "$OUTPUT"
    fi
    verify_elf "$OUTPUT" "$ABI"
    cp "$OUTPUT" "$APK_OUTPUT"
    if [[ ! -s "$APK_OUTPUT" ]]; then
        echo "error: failed to stage lib/$ABI/libpspboy_cores.so" >&2
        exit 1
    fi
    verify_elf "$APK_OUTPUT" "$ABI"
    echo "OK: $OUTPUT -> lib/$ABI/libpspboy_cores.so"
done
