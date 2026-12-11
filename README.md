# PSP Boy - Android Hybrid Handheld Console

Canonical build script: **`build.sh`**

## Termux Build Instructions (Android)

1. Open **Termux** and install required build dependencies:
   ```bash
   pkg update && pkg install clang openjdk-17 aapt2 d8 apksigner zip unzip coreutils findutils grep gawk make
   ```
2. Ensure line endings are in Unix LF format (especially if cloned/edited on Windows):
   ```bash
   sed -i 's/\r$//' build.sh
   sed -i 's/\r$//' scripts/*.sh
   ```
3. Run the canonical build script:
   ```bash
   ./build.sh
   ```
4. Install the generated APK (`/storage/emulated/0/Download/PSPBoy.apk`):
   ```bash
   termux-open /storage/emulated/0/Download/PSPBoy.apk
   ```
