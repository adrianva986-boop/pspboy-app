package com.pspboy;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.Process;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** System catalog + ROM scanner + core/BIOS resolver for PSP Boy. */
public final class Systems {
    private Systems() {}

    /** Folder name used when the root lives on shared (public) storage. */
    private static final String ROOT_NAME = "PSP BOY FILES";

    /*
     * Every system/ROM/save path hangs off ONE writable root chosen by resolveRoot():
     *   1. shared storage:  <external storage>/PSP BOY FILES   (needs storage permission)
     *   2. app external:    context.getExternalFilesDir(null)
     *   3. app internal:    context.getFilesDir()/PSP BOY FILES
     * These are volatile (not final) so init()/refresh() can move them after a permission grant.
     * Callers must read them at use time and never cache them in their own static fields.
     */
    public static volatile String ROOT;
    public static volatile File BIOS;
    public static volatile File ROMS;
    public static volatile File CORES;
    public static volatile File CAPTURES;
    public static volatile File SAVES;
    private static volatile Context appContext;

    static {
        // Context-free default so early callers never see null; init(Context) replaces it.
        applyRoot(new File(publicStorageDir(), ROOT_NAME));
    }

    /** Resolves the writable root. Call from Activity.onCreate; safe to call repeatedly. */
    public static synchronized void init(Context c) {
        if (c == null) return;
        Context app = c.getApplicationContext();
        appContext = app != null ? app : c;
        applyRoot(resolveRoot(appContext));
    }

    /** Re-resolves the root, e.g. after the user grants storage permission. */
    public static void refresh(Context c) { init(c); }

    /** Human-readable root, for UI/toasts. */
    public static String rootPath() { return ROOT; }

    private static void ensureInit(Context c) {
        if (appContext == null && c != null) init(c);
    }

    private static synchronized void applyRoot(File root) {
        ROOT = root.getAbsolutePath();
        BIOS = new File(root, "BIOS");
        ROMS = new File(root, "ROMs");
        CORES = new File(root, "Cores");
        CAPTURES = new File(root, "Captures");
        SAVES = new File(root, "Saves");
    }

    private static File publicStorageDir() {
        try {
            File d = Environment.getExternalStorageDirectory();
            if (d != null) return d;
        } catch (Throwable ignored) {}
        return new File("/storage/emulated/0");
    }

    private static File resolveRoot(Context c) {
        List<File> candidates = new ArrayList<File>();
        candidates.add(new File(publicStorageDir(), ROOT_NAME));
        try {
            File ext = c.getExternalFilesDir(null);
            if (ext != null) candidates.add(ext);
        } catch (Throwable ignored) {}
        File internal = new File(c.getFilesDir(), ROOT_NAME);
        candidates.add(internal);
        for (File f : candidates) if (isWritableDir(f)) return f;
        return internal; // last resort: private storage is always ours
    }

    /** True if the directory exists (or can be created) and a file can really be written in it. */
    private static boolean isWritableDir(File d) {
        if (d == null) return false;
        try {
            if (!d.isDirectory() && !d.mkdirs() && !d.isDirectory()) return false;
            File probe = new File(d, ".pspboy_probe_" + Process.myPid());
            OutputStream o = new FileOutputStream(probe);
            try { o.write(0); } finally { o.close(); }
            return probe.delete() || !probe.exists();
        } catch (Throwable t) {
            return false;
        }
    }

    /*
     * Row: id | display name | rom extensions (comma) | libretro core | BIOS
     * BIOS syntax: ';' separates required files, ',' lists alternatives (any one),
     * '/' is a sub-path inside BIOS/, a leading '?' marks an optional file.
     * core "none" = no libretro core exists. core "mame" rows are long-tail machines
     * that need the current MAME core plus its own romset/softlist naming.
     */
    private static final String[] TABLE = {
        "nds|Nintendo DS|nds,zip|melonds|?bios7.bin;?bios9.bin;?firmware.bin",
        "psp|PlayStation Portable|iso,cso,pbp,elf,prx|ppsspp|",
        "gba|Game Boy Advance|gba,zip|mgba|?gba_bios.bin",
        "ps2|PlayStation 2|iso,chd,bin,cue|none|",
        "snes|Super Nintendo|sfc,smc,fig,swc,zip|snes9x|",
        "gc|GameCube|iso,gcm,rvz,ciso,gcz,wbfs|dolphin|",
        "wii|Nintendo Wii|iso,wbfs,rvz,wad|dolphin|",
        "ps1|PlayStation|cue,bin,chd,pbp,iso,img,m3u,ecm|pcsx_rearmed|scph5501.bin,scph5500.bin,scph5502.bin,scph1001.bin,scph7001.bin,scph7502.bin,scph101.bin",
        "n64|Nintendo 64|n64,z64,v64,zip|mupen64plus_next|",
        "nes|Nintendo NES|nes,unf,unif,zip|fceumm|",
        "genesis|SEGA Genesis|md,gen,smd,bin,zip|genesis_plus_gx|",
        "gbc|Game Boy Color|gbc,zip|gambatte|",
        "gb|Game Boy|gb,zip|gambatte|",
        "dc|Dreamcast|cdi,gdi,chd,cue|flycast|dc/dc_boot.bin;?dc/dc_flash.bin",
        "mame|MAME 0.37b11|zip|mame2003_plus|",
        "saturn|SEGA Saturn|cue,chd,iso,ccd,mds|yabasanshiro|saturn_bios.bin,sega_101.bin,mpr-17933.bin",
        "a2600|Atari 2600|a26,bin,zip|stella2014|",
        "neogeo|SNK Neo Geo|zip,7z|fbneo|?neogeo.zip",
        "zxspectrum|ZX Spectrum|tap,tzx,z80,sna,szx,zip|fuse|",
        "amiga|Amiga 500|adf,adz,dms,ipf,lha,hdf,zip|puae|?kick34005.A500",
        "sms|Sega Master System|sms,zip|genesis_plus_gx|",
        "gg|Game Gear|gg,zip|genesis_plus_gx|",
        "cpc|Amstrad CPC|dsk,sna,cdt,cpr,zip|cap32|",
        "c64|Commodore 64|d64,t64,prg,crt,tap,x64,zip|vice_x64|",
        "tg16|TurboGrafx-16|pce,cue,chd|mednafen_pce_fast|?syscard3.pce",
        "cps1|Capcom Play System (CPS1)|zip|fbneo|",
        "a800|Atari 800|atr,xex,xfd,cas,bin,rom,zip|atari800|?ATARIXL.ROM;?ATARIBAS.ROM",
        "cps2|Capcom Play System 2 (CPS2)|zip|fbneo|",
        "apple2|Apple II|dsk,do,po,nib,woz|applewin|",
        "s32x|Sega 32X|32x,bin,md,zip|picodrive|",
        "coleco|ColecoVision|col,rom,bin,zip|gearcoleco|colecovision.rom",
        "a7800|Atari 7800 ProSystem|a78,bin,zip|prosystem|?7800 BIOS (U).rom",
        "msx|MSX Computer|rom,mx1,dsk,cas,zip|bluemsx|",
        "ws|WonderSwan|ws,wsc,zip|mednafen_wswan|",
        "vb|Nintendo Virtual Boy|vb,vboy,zip|mednafen_vb|",
        "fds|Famicom Disk System|fds,qd,zip|fceumm|disksys.rom",
        "ngage|Nokia N-Gage|n-gage|none|",
        "ngpc|Neo Geo Pocket Color|ngc,ngp,zip|mednafen_ngp|",
        "lynx|Atari Lynx|lnx,zip|handy|?lynxboot.img",
        "intv|Intellivision|int,bin,rom,zip|freeintv|exec.bin;grom.bin",
        "bbc|BBC Micro|ssd,dsd,zip|mame|",
        "a5200|Atari 5200 SuperSystem|a52,bin,xex,atr,car,rom,zip|atari800|5200.rom",
        "jaguar|Atari Jaguar|j64,jag,rom,abs,zip|virtualjaguar|",
        "atarist|Atari ST|st,stx,msa,dim,zip|hatari|?tos.img",
        "electron|Acorn Electron|ssd,uef,zip|mame|",
        "pokemini|Nintendo Pokemon Mini|min,zip|pokemini|",
        "pico|Sega Pico|bin,md,zip|picodrive|",
        "cps3|Capcom Play System 3 (CPS3)|zip|fbneo|",
        "msx2|MSX-2|rom,dsk,cas,zip|bluemsx|",
        "vic20|Commodore VIC-20|prg,crt,tap,d64,zip|vice_xvic|",
        "acorn8|Acorn 8 bit|ssd,dsd,uef,zip|mame|",
        "x68k|Sharp X68000|dim,xdf,hdf,m3u,zip|px68k|keropi/iplrom.dat;keropi/cgrom.dat",
        "sg1000|Sega SG-1000|sg,zip|genesis_plus_gx|",
        "apple2gs|Apple II GS|2mg,po,zip|mame|",
        "odyssey2|Magnavox Odyssey 2|bin,zip|o2em|o2rom.bin",
        "oric|Tangerine Oric|tap,dsk,zip|mame|",
        "dragon|Dragon Data Dragon|cas,vdk,dsk,rom,zip|xroar|",
        "z1013|Robotron Z1013|z80,zip|mame|",
        "vectrex|GCE Vectrex|vec,bin,zip|vecx|",
        "n3ds|Nintendo 3DS|3ds,cia,cci,cxi|citra|",
        "adam|ColecoVision ADAM|rom,dsk,ddp,zip|mame|",
        "archimedes|Acorn Archimedes|adf,zip|mame|",
        "vsmile|VTech V.Smile|bin,zip|mame|",
        "zx81|Sinclair ZX81|p,tzx,zip|eightyone|",
        "mo5|Thomson MO5|k7,fd,sap,m5,zip|theodore|",
        "ngp|Neo Geo Pocket|ngp,zip|mednafen_ngp|",
        "sam|Miles Gordon Sam Coupe|dsk,mgt,zip|mame|",
        "gamecom|Tiger Game.com|tgc,bin,zip|mame|",
        "gx4000|Amstrad GX4000|cpr,zip|cap32|",
        "supervision|Watara Supervision|sv,bin,zip|potator|",
        "coco|Tandy Color Computer|cas,wav,dsk,rom,zip|xroar|",
        "vmu|Sega Visual Memory System|bin,zip|mame|",
        "channelf|Fairchild Channel F|bin,chf,zip|freechaf|",
        "sufami|SuFami Turbo|sfc,smc,zip|snes9x|",
        "zmachine|Z-Machine Infocom|z3,z4,z5,z8,dat,zblorb|mojozork|",
        "supergrafx|Super Grafx|pce,sgx,cue,chd|mednafen_supergrafx|?syscard3.pce",
        "camlynx|Computers Lynx|tap,zip|mame|",
        "mtx|Memotech MTX512|mtx,run,bin,zip|mame|",
        "arcadia|Emerson Arcadia 2001|bin,zip|mame|",
        "mz700|Sharp MZ 700|mzf,mzt,zip|mame|",
        "videopac|Philips Videopac|bin,zip|o2em|o2rom.bin",
        "astrocade|Bally Pro Arcade Astrocade|bin,zip|mame|",
        "orao|Pel Varazdin Orao|tap,zip|mame|",
        "scv|Epoch Super Cassette Vision|bin,zip|mame|",
        "plus4|Commodore Plus4 C16|prg,crt,tap,d64,zip|vice_xplus4|",
        "gp32|GamePark GP32|smc,zip|none|",
        "bk|Elektronika BK|bin,zip|bk|",
        "creativision|VTech CreatiVision|bin,zip|mame|",
        "pet|Commodore Pet|prg,tap,d64,zip|vice_xpet|",
        "aquarius|Mattel Aquarius|bin,caq,zip|mame|",
        "galaksija|Galaksija|gtp,zip|mame|",
        "superacan|Funtech Super Acan|bin,zip|mame|",
        "interact|Interact Family Computer|cin,k7,zip|mame|",
        "advision|Entex Adventure Vision|bin,zip|mame|",
        "gamemaster|Hartung Game Master|bin,zip|potator|",
        "apple1|Apple 1|zip|mame|",
        "loopy|Casio Loopy|bin,zip|mame|",
        "scs|Sega Super Control Station|bin,zip|mame|",
        "pv1000|Casio PV1000|bin,zip|mame|",
        "abc800|Luxor ABC 800|dsk,zip|mame|",
        "studio2|RCA Studio II|bin,zip|mame|",
        "maxmachine|Commodore Max Machine|prg,crt,zip|mame|",
        "wangvs|Wang VS|zip|mame|",
        "kaypro|Kaypro II|dsk,zip|mame|",
    };

    public static final class Entry {
        public final String id, name, core, bios;
        public final Set<String> exts;

        Entry(String[] f) {
            id = f[0];
            name = f[1];
            exts = new LinkedHashSet<String>(Arrays.asList(f[2].split(",")));
            core = f[3];
            bios = f[4];
        }

        public boolean supported() { return !"none".equals(core); }
        public File romDir() { return new File(ROMS, id.toUpperCase(Locale.US)); }
        @Override public String toString() { return name; }
    }

    public static final class Status {
        public File core;
        public final List<String> missing = new ArrayList<String>();
        public final List<String> optional = new ArrayList<String>();
        public String message = "";
        public boolean ok;
    }

    private static List<Entry> cache;

    public static synchronized List<Entry> all() {
        if (cache == null) {
            List<Entry> l = new ArrayList<Entry>();
            for (String row : TABLE) {
                String[] f = row.split("\\|", -1);
                if (f.length == 5) l.add(new Entry(f));
            }
            cache = Collections.unmodifiableList(l);
        }
        return cache;
    }

    public static Entry byId(String id) {
        if (id == null) return null;
        for (Entry e : all()) if (e.id.equals(id)) return e;
        return null;
    }

    /** Creates the root's BIOS/ROMs/Cores/Captures/Saves folders and one ROM folder per system. */
    public static void ensureDirs() {
        File[] base = {BIOS, ROMS, CORES, CAPTURES, SAVES};
        for (File d : base) if (!d.isDirectory()) d.mkdirs();
        for (Entry e : all()) {
            File d = e.romDir();
            if (!d.isDirectory()) d.mkdirs();
        }
    }

    // ---------------------------------------------------------------- ROM scan

    public static List<File> scan(Entry e) {
        List<File> out = new ArrayList<File>();
        walk(e.romDir(), e, out, 0);
        Set<String> shadowed = cueReferences(out);
        List<File> res = new ArrayList<File>();
        for (File f : out) if (!shadowed.contains(f.getAbsolutePath())) res.add(f);
        Collections.sort(res, new Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); }
        });
        return res;
    }

    private static void walk(File dir, Entry e, List<File> out, int depth) {
        File[] kids = dir.listFiles();
        if (kids == null || depth > 3) return;
        for (File f : kids) {
            if (f.getName().startsWith(".")) continue;
            if (f.isDirectory()) walk(f, e, out, depth + 1);
            else if (e.exts.contains(ext(f.getName()))) out.add(f);
        }
    }

    /** Track files (.bin etc.) referenced by a .cue sheet are hidden so only the .cue is listed. */
    private static Set<String> cueReferences(List<File> files) {
        Set<String> refs = new HashSet<String>();
        for (File f : files) {
            if (!ext(f.getName()).equals("cue")) continue;
            BufferedReader r = null;
            try {
                r = new BufferedReader(new FileReader(f));
                String line;
                while ((line = r.readLine()) != null) {
                    String t = line.trim();
                    if (!t.toUpperCase(Locale.US).startsWith("FILE")) continue;
                    int a = t.indexOf('"'), b = t.lastIndexOf('"');
                    if (a >= 0 && b > a) refs.add(new File(f.getParentFile(), t.substring(a + 1, b)).getAbsolutePath());
                }
            } catch (IOException ignored) {
            } finally {
                if (r != null) try { r.close(); } catch (IOException ignored) {}
            }
        }
        return refs;
    }

    public static String ext(String name) {
        name = name == null ? "" : name.trim();
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.US);
    }

    // ----------------------------------------------------------- core + BIOS

    /**
     * Returns a dlopen-able core file, copying it from Cores/ into app-private storage when needed.
     * The cache deliberately stays under getFilesDir(): shared storage is mounted noexec, so cores
     * cannot be dlopen()ed from the resolved root.
     */
    public static File resolveCore(Context c, Entry e) {
        if (c == null || e == null || !e.supported()) return null;
        ensureInit(c);
        String abi = currentAbi();
        if (abi == null) return null;
        File src = new File(CORES, e.core + "_libretro_" + abi + ".so");
        if (!src.isFile() && "arm64-v8a".equals(abi))
            src = new File(CORES, e.core + "_libretro_android.so");
        if (!src.isFile() && "arm64-v8a".equals(abi))
            src = new File(CORES, e.core + "_libretro.so");
        if (src.isFile()) {
            File dst = new File(c.getFilesDir(), "cores/" + abi + "/" + e.core + "_libretro_android.so");
            try {
                if (!dst.isFile() || dst.length() != src.length() || dst.lastModified() != src.lastModified()) {
                    File dir = dst.getParentFile();
                    if (!dir.isDirectory()) dir.mkdirs();
                    if (dst.exists()) {
                        dst.setWritable(true);
                        if (!dst.delete()) throw new IOException("Unable to replace cached core: " + dst);
                    }
                    copy(src, dst);
                    dst.setLastModified(src.lastModified());
                    dst.setReadOnly();
                }
                if (!dst.setExecutable(true, false) && !dst.canExecute())
                    throw new IOException("Core is not executable: " + dst);
                return dst;
            } catch (IOException ex) {
                // fall through to the packaged core
            }
        }
        File packaged = new File(c.getApplicationInfo().nativeLibraryDir, "libretro_" + e.core + ".so");
        return packaged.isFile() ? packaged : null;
    }

    private static String currentAbi() {
        String expected = Process.is64Bit() ? "arm64-v8a" : "armeabi-v7a";
        for (String abi : Build.SUPPORTED_ABIS) if (expected.equals(abi)) return abi;
        return null;
    }

    public static Status status(Context c, Entry e) {
        Status s = new Status();
        ensureInit(c);
        if (!e.supported()) {
            s.message = e.name + ": no libretro core exists for Android yet.";
            return s;
        }
        s.core = resolveCore(c, e);
        if (!e.bios.isEmpty()) {
            for (String group : e.bios.split(";")) {
                boolean opt = group.startsWith("?");
                if (opt) group = group.substring(1);
                boolean found = false;
                for (String alt : group.split(",")) {
                    if (findBios(alt.trim()) != null) { found = true; break; }
                }
                if (!found) (opt ? s.optional : s.missing).add(group.replace(",", " or "));
            }
        }
        if (s.core == null) {
            s.message = "No compatible " + (Process.is64Bit() ? "arm64-v8a" : "armeabi-v7a")
                    + " core found. Install " + e.core + "_libretro_<abi>.so in " + CORES.getAbsolutePath()
                    + " or include libretro_" + e.core + ".so in the APK.";
        } else if (!s.missing.isEmpty()) {
            s.message = "Missing BIOS in " + BIOS.getPath() + ": " + join(s.missing, ", ");
        } else {
            s.ok = true;
            s.message = "Ready";
        }
        return s;
    }

    /** Copies BIOS files found under another case or sub-folder to the exact path the core expects. */
    public static void stageBios(Entry e) {
        if (e.bios.isEmpty()) return;
        for (String group : e.bios.split(";")) {
            if (group.startsWith("?")) group = group.substring(1);
            for (String alt : group.split(",")) {
                alt = alt.trim();
                File found = findBios(alt);
                if (found == null) continue;
                File want = new File(BIOS, alt);
                if (!want.exists()) {
                    try {
                        File dir = want.getParentFile();
                        if (!dir.isDirectory()) dir.mkdirs();
                        copy(found, want);
                    } catch (IOException ignored) {}
                }
                break;
            }
        }
    }

    static File findBios(String rel) {
        File cur = BIOS;
        for (String part : rel.split("/")) {
            File[] kids = cur.listFiles();
            File hit = null;
            if (kids != null) for (File k : kids) if (k.getName().equalsIgnoreCase(part)) { hit = k; break; }
            if (hit == null) { cur = null; break; }
            cur = hit;
        }
        if (cur != null && cur.isFile()) return cur;
        String base = rel.substring(rel.lastIndexOf('/') + 1);
        File[] top = BIOS.listFiles();
        if (top == null) return null;
        for (File f : top) if (f.isFile() && f.getName().equalsIgnoreCase(base)) return f;
        for (File d : top) {
            if (!d.isDirectory()) continue;
            File[] kids = d.listFiles();
            if (kids != null) for (File f : kids) if (f.isFile() && f.getName().equalsIgnoreCase(base)) return f;
        }
        return null;
    }

    static void copy(File src, File dst) throws IOException {
        InputStream in = new FileInputStream(src);
        try {
            OutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[1 << 16];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }

    String join(List<String> l, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(l.get(i));
        }
        return sb.toString();
    }
}
