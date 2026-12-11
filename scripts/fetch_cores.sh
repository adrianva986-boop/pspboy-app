#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
BASE_URL="${CORE_BASE_URL:-https://buildbot.libretro.com/nightly/android/latest}"
DEST="${CORE_DEST:-/storage/emulated/0/PSP BOY FILES/Cores}"
CORE_OUTPUT_DIR="${CORE_OUTPUT_DIR:-$PROJECT_DIR/build/cores}"
if [[ "$CORE_OUTPUT_DIR" != /* ]]; then CORE_OUTPUT_DIR="$PROJECT_DIR/$CORE_OUTPUT_DIR"; fi
ABIS="${ABIS:-arm64-v8a armeabi-v7a}"
CORE_IDS="${CORE_IDS:-mgba gambatte fceumm pcsx_rearmed ppsspp}"

for tool in curl unzip; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "error: required command not found: $tool" >&2
        exit 1
    fi
done

READELF=""
if command -v llvm-readelf >/dev/null 2>&1; then
    READELF="$(command -v llvm-readelf)"
elif command -v readelf >/dev/null 2>&1; then
    READELF="$(command -v readelf)"
else
    echo "error: llvm-readelf or readelf is required to verify downloaded cores" >&2
    exit 1
fi

verify_elf() {
    local file="$1"
    local abi="$2"
    local header="$("$READELF" -h "$file")"
    if [[ "$abi" == "arm64-v8a" ]]; then
        grep -Eq 'Class:.*ELF64' <<<"$header" && grep -Eq 'Machine:.*AArch64' <<<"$header" || return 1
    else
        grep -Eq 'Class:.*ELF32' <<<"$header" && grep -Eq 'Machine:.*ARM' <<<"$header" || return 1
    fi
    "$READELF" -lW "$file" | awk '
        $1 == "LOAD" {
            alignment = tolower($NF)
            sub(/^0x/, "", alignment)
            sub(/^0+/, "", alignment)
            if (alignment !~ /^[1248]0*$/ || length(alignment) < 4 ||
                    (length(alignment) == 4 && alignment !~ /^[48]/)) bad = 1
            loads++
        }
        END { exit !(loads > 0 && !bad) }
    '
}

mkdir -p "$DEST" "$CORE_OUTPUT_DIR"
downloaded=0
unavailable=""
tmp=""
trap 'if [[ -n "$tmp" ]]; then rm -rf -- "$tmp"; fi' EXIT

for abi in $ABIS; do
    case "$abi" in
        arm64-v8a|armeabi-v7a) ;;
        *) echo "error: unsupported ABI: $abi" >&2; exit 1 ;;
    esac
    mkdir -p "$CORE_OUTPUT_DIR/$abi"
    for core in $CORE_IDS; do
        library="${core}_libretro_android.so"
        archive="$BASE_URL/$abi/$library.zip"
        stage="$CORE_OUTPUT_DIR/$abi/libretro_${core}.so"
        tmp="$(mktemp -d)"
        rm -f "$stage" "$DEST/${core}_libretro_${abi}.so"

        if curl -fsSL -o "$tmp/core.zip" "$archive"; then
            entry="$(unzip -Z1 "$tmp/core.zip" | awk -v file="$library" '
                {
                    length_file = length(file)
                    if (length($0) >= length_file &&
                            substr($0, length($0) - length_file + 1) == file &&
                            (length($0) == length_file || substr($0, length($0) - length_file, 1) == "/")) {
                        print
                        exit
                    }
                }
            ' || true)"
            if [[ -n "$entry" ]] && unzip -p "$tmp/core.zip" "$entry" > "$tmp/core.so" &&
                    verify_elf "$tmp/core.so" "$abi"; then
                cp "$tmp/core.so" "$stage"
                cp "$tmp/core.so" "$DEST/${core}_libretro_${abi}.so"
                downloaded=$((downloaded + 1))
                echo "ok: $core ($abi)"
            else
                unavailable="$unavailable $core:$abi"
                echo "skip: $core ($abi) is unavailable or not 16 KB compatible"
            fi
        else
            unavailable="$unavailable $core:$abi"
            echo "skip: $core ($abi) is not published"
        fi

        rm -rf -- "$tmp"
        tmp=""
    done
done

echo "Fetched $downloaded compatible core libraries."
if [[ -n "$unavailable" ]]; then echo "Unavailable:$unavailable"; fi
