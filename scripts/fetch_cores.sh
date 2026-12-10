#!/data/data/com.termux/files/usr/bin/bash
# Downloads prebuilt Android arm64 libretro cores into PSP BOY FILES/Cores.
# Needs: pkg install curl unzip   and   termux-setup-storage (once)
set -u
DEST="/storage/emulated/0/PSP BOY FILES/Cores"
BASE="https://buildbot.libretro.com/nightly/android/latest/arm64-v8a"
mkdir -p "$DEST"
CORES="${*:-melonds ppsspp mgba snes9x pcsx_rearmed mupen64plus_next fceumm genesis_plus_gx gambatte flycast mame2003_plus yabasanshiro stella2014 fbneo fuse puae cap32 vice_x64 mednafen_pce_fast atari800 applewin picodrive gearcoleco prosystem bluemsx mednafen_wswan mednafen_vb mednafen_ngp handy freeintv virtualjaguar hatari pokemini vice_xvic px68k o2em xroar vecx eightyone theodore potator freechaf mojozork mednafen_supergrafx vice_xplus4 bk vice_xpet citra dolphin mame}"
ok=0; bad=""
for c in $CORES; do
  f="${c}_libretro_android.so"
  tmp="$(mktemp -d)"
  if curl -fsSL -o "$tmp/c.zip" "$BASE/$f.zip" && unzip -oq "$tmp/c.zip" -d "$tmp" && [ -f "$tmp/$f" ]; then
    cp -f "$tmp/$f" "$DEST/$f"; ok=$((ok+1)); echo "ok    $c"
  else
    bad="$bad $c"; echo "SKIP  $c (not published for Android arm64)"
  fi
  rm -rf "$tmp"
done
echo "Installed $ok cores into: $DEST"
[ -n "$bad" ] && echo "Unavailable:$bad"
exit 0
