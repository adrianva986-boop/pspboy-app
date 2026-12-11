package com.pspboy;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Runs one libretro core on a background thread. All UI callbacks come from that thread. */
public final class Emu {
    private Emu() {}

    private static volatile String nativeLoadFailure;
    private static volatile boolean nativeReady;

    static {
        try {
            System.loadLibrary("pspboy_cores");
            nativeReady = true;
        } catch (UnsatisfiedLinkError | SecurityException e) {
            nativeLoadFailure = e.toString();
            nativeReady = false;
        }
    }

    public interface Listener {
        void onStarted(int width, int height, float aspect);
        void onFrame(Bitmap frame);
        void onStopped(String errorOrNull);
    }

    static native String nativeLoadCore(String corePath, String systemDir, String saveDir);
    static native String[] nativeCoreInfo();
    static native String nativeLoadGame(String romPath, String saveBase);
    static native double[] nativeAvInfo();
    static native void nativeRun();
    static native int nativeFrameInfo();
    static native ByteBuffer nativeFrameBuffer();
    static native int nativeAudioRead(short[] out, int max);
    static native void nativeSetInput(int mask, int lx, int ly, int rx, int ry);
    static native void nativeSetOption(String key, String value);
    static native void nativeSetPortDevice(int port, int device);
    static native void nativeReset();
    static native boolean nativeSaveState(String path);
    static native boolean nativeLoadState(String path);
    static native boolean nativeShutdownRequested();
    static native void nativeUnload();

    private static volatile Thread thread;
    private static volatile boolean running;
    private static volatile boolean paused;
    private static volatile Bitmap lastFrame;
    private static volatile String statePrefix = "";
    private static volatile String systemId = "";
    private static final ConcurrentLinkedQueue<Runnable> QUEUE = new ConcurrentLinkedQueue<Runnable>();

    public static boolean isRunning() { return running; }

    /** Starts a game asynchronously. Errors arrive through Listener.onStopped. */
    public static synchronized void start(Context ctx, final Systems.Entry sys, final File rom, final Listener l) {
        if (ctx == null || sys == null || rom == null || l == null) {
            throw new IllegalArgumentException("Context, system, ROM, and listener are required");
        }
        stop();
        final Context app = ctx.getApplicationContext();
        running = true;
        paused = false;
        QUEUE.clear();
        Thread t = new Thread(new Runnable() {
            @Override public void run() { session(app, sys, rom, l); }
        }, "PspBoyEmu");
        thread = t;
        t.start();
    }

    public static synchronized void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null && t != Thread.currentThread()) {
            try { t.join(4000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
    }

    public static void pause(boolean p) { paused = p; }
    public static void setInput(int mask, int lx, int ly, int rx, int ry) {
        if (nativeReady) nativeSetInput(mask, lx, ly, rx, ry);
    }

    public static void setOption(String key, String value) {
        if (nativeReady) nativeSetOption(key, value);
    }

    public static void reset() {
        QUEUE.add(new Runnable() { @Override public void run() { nativeReset(); } });
    }

    public static void saveState(final int slot) {
        QUEUE.add(new Runnable() {
            @Override public void run() { nativeSaveState(statePrefix + ".state" + slot); }
        });
    }

    public static void loadState(final int slot) {
        QUEUE.add(new Runnable() {
            @Override public void run() { nativeLoadState(statePrefix + ".state" + slot); }
        });
    }

    /** Saves the last frame to Captures/. Call from a background thread. */
    public static File screenshot() {
        Bitmap b = lastFrame;
        if (b == null) return null;
        Systems.CAPTURES.mkdirs();
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File f = new File(Systems.CAPTURES, systemId + "_" + stamp + ".png");
        try {
            synchronized (b) {
                OutputStream o = new FileOutputStream(f);
                try { b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
            }
            return f;
        } catch (IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ session

    private static void session(Context ctx, Systems.Entry sys, File rom, Listener l) {
        String error = null;
        boolean coreLoaded = false;
        AudioTrack track = null;
        Thread audio = null;
        try {
            if (!nativeReady) {
                String abi = Process.is64Bit() ? "arm64-v8a" : "armeabi-v7a";
                String installedDir = ctx.getApplicationInfo().nativeLibraryDir;
                String detail = nativeLoadFailure != null ? nativeLoadFailure : "unknown loader error";
                throw new IllegalStateException(
                        "Unable to load emulator bridge libpspboy_cores.so. Expected APK entry "
                                + "lib/" + abi + "/libpspboy_cores.so (installed under "
                                + installedDir + "). Rebuild and reinstall an APK for " + abi
                                + ". Details: " + detail);
            }
            Systems.ensureDirs();
            Systems.Status st = Systems.status(ctx, sys);
            if (!st.ok) throw new IllegalStateException(st.message);
            Systems.stageBios(sys);

            File saveDir = new File(Systems.SAVES, sys.id);
            saveDir.mkdirs();
            String err = nativeLoadCore(st.core.getAbsolutePath(), Systems.BIOS.getAbsolutePath(), saveDir.getAbsolutePath());
            if (err != null) throw new IllegalStateException(err);
            coreLoaded = true;

            File game = prepareRom(ctx, rom, nativeCoreInfo());
            String stem = stripExt(rom.getName());
            statePrefix = new File(saveDir, stem).getAbsolutePath();
            systemId = sys.id;
            err = nativeLoadGame(game.getAbsolutePath(), statePrefix);
            if (err != null) throw new IllegalStateException(err);
            if (sys.id.equals("ps1")) nativeSetPortDevice(0, 5); // DualShock-style analog pad

            double[] av = nativeAvInfo();
            if (av == null || av.length < 5) throw new IllegalStateException("Invalid core audio/video information");
            double fps = av[0] > 1 && av[0] <= 240 ? av[0] : 60.0;
            long reportedRate = Math.round(av[1]);
            int rate = reportedRate >= 8000 && reportedRate <= 192000 ? (int) reportedRate : 44100;
            l.onStarted((int) av[2], (int) av[3], (float) av[4]);

            int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) throw new IllegalStateException("Unsupported audio sample rate: " + rate);
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(rate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                    .setBufferSizeInBytes(Math.max(min, rate / 5 * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                track.release();
                track = null;
                throw new IllegalStateException("Unable to initialize audio");
            }
            final AudioTrack at = track;
            audio = new Thread(new Runnable() {
                @Override public void run() {
                    short[] buf = new short[2048];
                    at.play();
                    while (running) {
                        int n = nativeAudioRead(buf, buf.length);
                        if (n > 0) at.write(buf, 0, n);
                        else LockSupport.parkNanos(3000000L);
                    }
                }
            }, "PspBoyAudio");
            audio.start();

            long frameNs = (long) (1e9 / fps);
            long next = System.nanoTime();
            Bitmap bmp = null;
            while (running) {
                Runnable job;
                while ((job = QUEUE.poll()) != null) job.run();
                if (paused) {
                    LockSupport.parkNanos(20000000L);
                    next = System.nanoTime();
                    continue;
                }
                nativeRun();
                int f = nativeFrameInfo();
                if (f != 0) {
                    int w = f >>> 16, h = f & 0xffff;
                    ByteBuffer bb = nativeFrameBuffer();
                    if (bb != null && w > 0 && h > 0) {
                        if (bmp == null || bmp.getWidth() != w || bmp.getHeight() != h)
                            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        synchronized (bmp) { bmp.copyPixelsFromBuffer(bb); }
                        lastFrame = bmp;
                        l.onFrame(bmp);
                    }
                }
                if (nativeShutdownRequested()) break;
                next += frameNs;
                long wait = next - System.nanoTime();
                if (wait > 0) LockSupport.parkNanos(wait);
                else if (wait < -5 * frameNs) next = System.nanoTime();
            }
        } catch (Throwable t) {
            String m = t.getMessage();
            error = m != null ? m : t.toString();
        } finally {
            running = false;
            if (audio != null) try { audio.join(500); } catch (InterruptedException ignored) {}
            if (track != null) try { track.stop(); track.release(); } catch (Throwable ignored) {}
            if (coreLoaded) nativeUnload();
            lastFrame = null;
            l.onStopped(error);
        }
    }

    /** Extracts zip content when the core cannot read zips itself (RetroArch-style). */
    private static File prepareRom(Context ctx, File rom, String[] info) throws IOException {
        if (rom == null || info == null) throw new IOException("ROM or core information is missing");
        String exts = info.length > 2 ? info[2].toLowerCase(Locale.US) : "";
        boolean block = info.length > 4 && "1".equals(info[4]);
        Set<String> valid = new HashSet<String>();
        for (String e : exts.split("\\|")) if (!e.isEmpty()) valid.add(e);
        if (!Systems.ext(rom.getName()).equals("zip") || block || valid.contains("zip") || valid.isEmpty()) return rom;

        File dir = new File(ctx.getCacheDir(), "rom");
        File[] old = dir.listFiles();
        if (old != null) for (File f : old) f.delete();
        dir.mkdirs();
        File pick = null;
        ZipFile zf = new ZipFile(rom);
        try {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                if (ze.isDirectory()) continue;
                String base = new File(ze.getName()).getName();
                File out = new File(dir, base);
                InputStream in = zf.getInputStream(ze);
                try {
                    OutputStream os = new FileOutputStream(out);
                    try {
                        byte[] buf = new byte[1 << 16];
                        int n;
                        while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                    } finally {
                        os.close();
                    }
                } finally {
                    in.close();
                }
                if (pick == null && valid.contains(Systems.ext(base))) pick = out;
            }
        } finally {
            zf.close();
        }
        return pick != null ? pick : rom;
    }

    private static String stripExt(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }
}