#!/data/data/com.termux/files/usr/bin/bash
# Builds libpspboy_cores.so (arm64) inside Termux.
# Needs: pkg install clang openjdk-17
set -euo pipefail
cd "$(dirname "$0")/.."
JH="${JAVA_HOME:-${PREFIX:-/data/data/com.termux/files/usr}/lib/jvm/java-17-openjdk}"
[ -f "$JH/include/jni.h" ] || { echo "jni.h not found under $JH (pkg install openjdk-17)"; exit 1; }
mkdir -p build/lib/arm64-v8a
clang -O2 -fPIC -shared -std=gnu11 -Wall -Wextra -Wno-unused-parameter \
  -I"$JH/include" -I"$JH/include/linux" \
  -Wl,-z,max-page-size=16384 -Wl,-soname,libpspboy_cores.so \
  native/pspboy_cores.c -o build/lib/arm64-v8a/libpspboy_cores.so -ldl -lm
command -v llvm-strip >/dev/null 2>&1 && llvm-strip --strip-unneeded build/lib/arm64-v8a/libpspboy_cores.so || true
echo "OK: build/lib/arm64-v8a/libpspboy_cores.so"
