package com.pspboy;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {

    static final int UP = 0, DN = 1, LT = 2, RT = 3, TRI = 4, CIR = 5, CRO = 6, SQU = 7,
            L1 = 8, L2 = 9, R1 = 10, R2 = 11, SEL = 12, CAP = 13, PSBTN = 14, FF = 15, STA = 16, NB = 17;
    static final int[] PILLS = {L1, L2, R1, R2, SEL, CAP, PSBTN, FF, STA};
    static final String[] PILLN = {"L1", "L2", "R1", "R2", "SELECT", "CAP", "PS", "2X", "START"};

    static final String[] THN = {"Obsidian", "Midnight Blue", "Crimson", "Emerald", "Violet"};
    static final int[][] THC = {
            {0xFF565A66, 0xFF30333C, 0xFF1D1F26, 0xFF13141A, 0xFF0A0B0F},
            {0xFF5B84D6, 0xFF2F52A4, 0xFF1D3677, 0xFF132558, 0xFF0A1639},
            {0xFFE65A66, 0xFFB92739, 0xFF8A1625, 0xFF600F1A, 0xFF3A0911},
            {0xFF55DBA6, 0xFF22A877, 0xFF137855, 0xFF0C523B, 0xFF063425},
            {0xFFA382F5, 0xFF7450CE, 0xFF4F319C, 0xFF35216F, 0xFF1E1248}};

    static final int CTRL_HI = 0xFF383C46;
    static final int CTRL_LO = 0xFF14171E;

    static final int W_HI = 0xFFFFFFFF;
    static final int W_MID = 0xFFD8DCE3;
    static final int W_DIM = 0xFF9EA5B0;
    static final int B_BG = 0xFF000000;
    static final int B_CARD = 0xFF121418;

    static final String[] DISPN = {"Smooth", "Crisp", "LCD", "HD"};
    static final String[] TABS = {"Games", "Library", "Media", "Settings"};
    static final String[] CATS = {"All", "Action", "Racing", "Arcade", "Puzzle", "Retro"};
    static final String[] PLATFORMS = {"PS1", "GBA", "GBC", "NES", "GB"};
    static final int[] PLAT_COLS = {0xFFFFFFFF, 0xFFD8DCE3, 0xFFBABFC9, 0xFF9EA5B0, 0xFF7E8591};
    static final int[] AVATAR_COLS = {0xFF22262F, 0xFF2C313C, 0xFF1A1D24, 0xFF353A47, 0xFF14171E};

    static final java.util.Map<String, android.graphics.Bitmap> COVER_CACHE = new java.util.HashMap<>();
    static final java.util.Map<String, String> ROM_PATH_CACHE = new java.util.HashMap<>();
    static volatile boolean romCatalogLoaded = false;
    static String[][] GM = initRealGames();

    void showUiMsg(final String msg) {
        try {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    android.widget.Toast.makeText(MainActivity.this, msg, android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Throwable ignored) {}
    }

    static synchronized void ensureRomIndexLoaded() {
        if (romCatalogLoaded) return;
        java.io.File jf = new java.io.File("/storage/emulated/0/PSP BOY FILES/games.json");
        if (jf.exists() && jf.isFile()) {
            try {
                byte[] buf = new byte[(int) jf.length()];
                try (java.io.FileInputStream fis = new java.io.FileInputStream(jf)) {
                    int off = 0, n;
                    while (off < buf.length && (n = fis.read(buf, off, buf.length - off)) != -1) {
                        off += n;
                    }
                }
                org.json.JSONArray arr = new org.json.JSONArray(new String(buf, 0, Math.max(0, buf.length), java.nio.charset.StandardCharsets.UTF_8));
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) continue;
                    String t = obj.optString("title", "").trim().toLowerCase(java.util.Locale.US);
                    String romPath = obj.optString("rom", "").trim();
                    if (!t.isEmpty() && !romPath.isEmpty()) {
                        ROM_PATH_CACHE.put(t, romPath);
                    }
                }
            } catch (Throwable ignored) {}
        }
        romCatalogLoaded = true;
    }

    static android.graphics.Bitmap decodeScaledCover(String path, int reqW, int reqH) {
        if (path == null || path.isEmpty()) return null;
        if (COVER_CACHE.containsKey(path)) return COVER_CACHE.get(path);
        java.io.File f = new java.io.File(path);
        if (!f.exists() || !f.isFile()) return null;
        android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null;
        int sample = 1;
        while ((opts.outHeight / sample) > reqH * 2 || (opts.outWidth / sample) > reqW * 2) {
            sample *= 2;
        }
        android.graphics.BitmapFactory.Options decOpts = new android.graphics.BitmapFactory.Options();
        decOpts.inSampleSize = sample;
        decOpts.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
        android.graphics.Bitmap raw = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), decOpts);
        if (raw == null) return null;
        android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(raw, reqW, reqH, true);
        if (scaled != raw) raw.recycle();
        COVER_CACHE.put(path, scaled);
        return scaled;
    }

    static String[][] initRealGames() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        java.io.File jf = new java.io.File("/storage/emulated/0/PSP BOY FILES/games.json");
        if (jf.exists() && jf.isFile()) {
            try {
                byte[] buf = new byte[(int) jf.length()];
                try (java.io.FileInputStream fis = new java.io.FileInputStream(jf)) {
                    int off = 0, n;
                    while (off < buf.length && (n = fis.read(buf, off, buf.length - off)) != -1) {
                        off += n;
                    }
                }
                String jsonStr = new String(buf, 0, Math.max(0, buf.length), java.nio.charset.StandardCharsets.UTF_8);
                org.json.JSONArray arr = new org.json.JSONArray(jsonStr);
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) continue;
                    String title = obj.optString("title", "").trim();
                    String sys = obj.optString("system", "").trim();
                    if (title.isEmpty() || sys.isEmpty()) continue;
                    String sizeMb = String.valueOf(Math.max(1, obj.optInt("sizeMb", 1)));
                    String desc = obj.optString("description", "Public homebrew release").trim();
                    String romPath = obj.optString("rom", "").trim();
                    if (!romPath.isEmpty()) ROM_PATH_CACHE.put(title.toLowerCase(java.util.Locale.US), romPath);
                    rows.add(new String[]{title, sys, "Indie", sizeMb, "4.5", desc});
                }
                romCatalogLoaded = true;
            } catch (Throwable ignored) {}
        }
        return rows.toArray(new String[0][]);
    }

    static final String[] SET_CAT = {
            "Display & Video",
            "Shell & Appearance",
            "Controllers & Sticks",
            "Users & Login",
            "Console Storage & Library"
    };
    static final String[] SET_SUB = {
            "Frame rate target (60/120 FPS), Smooth/Crisp/LCD/HD & sheen",
            "Satin shell theme, UI motion & text scale",
            "Haptics, left move stick, right free-view stick & deadzone",
            "Switch profile, profile photo, username & password, replay boot",
            "Live storage breakdown ring, downloaded games & captures"
    };

    static final String[][] KB_ROWS = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
            {"A", "S", "D", "F", "G", "H", "J", "K", "L", "DEL"},
            {"Z", "X", "C", "V", "B", "N", "M", "SPACE", "CLR", "DONE"}
    };

    static final String[] PS_PILLS = {"Resume", "Back", "Account", "Display", "Storage", "2X Speed", "Capture", "Restart"};
    static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm", Locale.US);

    static float cl(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    static float cl(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
    static int clInt(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }
    static int al(int c, float a) { return (c & 0x00000000) | (((int) (cl(a) * 255f)) << 24); }
    static int mix(int a, int b, float t) {
        t = cl(t);
        int A = (int) ((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
        int R = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int G = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int B = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (A << 24) | (R << 16) | (G << 8) | B;
    }
    static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    PspView view;
    volatile boolean crashShown = false;

    void showCrashOnScreen(final Throwable t) {
        if (t == null) return;
        try {
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            File out = new File(getFilesDir(), "crash_last.txt");
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(sw.toString().getBytes("UTF-8"));
            fos.close();
        } catch (Throwable ignored) { }

        Runnable ui = new Runnable() {
            public void run() {
                if (crashShown) return;
                crashShown = true;
                try {
                    StringWriter sw = new StringWriter();
                    t.printStackTrace(new PrintWriter(sw));
                    String txtOut = sw.toString();
                    if (txtOut.length() > 2200) txtOut = txtOut.substring(0, 2200);

                    android.widget.LinearLayout box = new android.widget.LinearLayout(MainActivity.this);
                    box.setOrientation(android.widget.LinearLayout.VERTICAL);
                    box.setBackgroundColor(B_BG);
                    box.setPadding(24, 24, 24, 24);

                    android.widget.Button reload = new android.widget.Button(MainActivity.this);
                    reload.setText("Reload PSP Boy");
                    reload.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            crashShown = false;
                            try {
                                recreate();
                            } catch (Throwable ignored) {
                                try {
                                    Intent it = getIntent();
                                    finish();
                                    startActivity(it);
                                } catch (Throwable ignored2) { }
                            }
                        }
                    });
                    box.addView(reload);

                    android.widget.ScrollView sv = new android.widget.ScrollView(MainActivity.this);
                    android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
                    tv.setText(txtOut);
                    tv.setTextColor(W_HI);
                    tv.setTextSize(11f);
                    tv.setPadding(0, 16, 0, 0);
                    sv.addView(tv);
                    box.addView(sv);

                    setContentView(box);
                } catch (Throwable ignored) { }
            }
        };

        try {
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) ui.run();
            else runOnUiThread(ui);
        } catch (Throwable ignored) { }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b); if (Build.VERSION.SDK_INT >= 23) requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE","android.permission.WRITE_EXTERNAL_STORAGE"}, 1);
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread th, Throwable ex) {
                showCrashOnScreen(ex);
            }
        });
        try {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            if (Build.VERSION.SDK_INT >= 28) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30 ? 3 : 1;
                getWindow().setAttributes(lp);
            }
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); getWindow().addFlags(0x00000100 | 0x00000200);
            hideBars();
            view = new PspView(this);
            setContentView(view);
        } catch (Throwable t) {
            showCrashOnScreen(t);
        }
    }

    void hideBars() {
        try {
            if (getWindow() == null) return;
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController wc = null;
                try { wc = getWindow().getInsetsController(); } catch (Throwable ignored) { wc = null; }
                if (wc != null) {
                    wc.hide(WindowInsets.Type.systemBars());
                    wc.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else if (getWindow().getDecorView() != null) {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
            }
        } catch (Throwable ignored) { }
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) hideBars();
    }

    @Override
    protected void onActivityResult(int rc, int res, android.content.Intent data) {
        super.onActivityResult(rc, res, data);
        if (rc == 77 && res == RESULT_OK && data != null && data.getData() != null && view != null) {
            try { view.saveAvatarFromUri(data.getData()); } catch (Throwable ignored) { }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (view != null) {
            try {
                view.save();
                view.stopAmbientMusic();
            } catch (Throwable ignored) { }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (view != null) {
            try { view.startAmbientMusic(); } catch (Throwable ignored) { }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (view != null) {
            try { view.releaseAudio(); } catch (Throwable ignored) { }
        }
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        try {
            if (view != null && view.key(code, true)) return true;
        } catch (Throwable ignored) { }
        return super.onKeyDown(code, e);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent e) {
        try {
            if (view != null && view.key(code, false)) return true;
        } catch (Throwable ignored) { }
        return super.onKeyUp(code, e);
    }

    class PspView extends View {
 android.graphics.Bitmap storeCover; boolean coverTried; String pendingAvatarUser = "";
 android.graphics.Bitmap storeLogo; boolean logoTried; android.graphics.Paint logoPaint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.ANTI_ALIAS_FLAG);
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG);
        final Path pt = new Path(), pt2 = new Path();
        final RectF rf = new RectF(), rf2 = new RectF(), rf3 = new RectF();
        final Typeface TFR = Typeface.create("sans-serif", Typeface.NORMAL);
        final Typeface TFB = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        final Random rnd = new Random();
        final Shader.TileMode CL = Shader.TileMode.CLAMP;

        SharedPreferences sp;
        Vibrator vb;

        AudioTrack moveTickTrack;
        AudioTrack ambientTrack;
        volatile boolean ambientRunning = false;

        int fps = 60, theme = 0, dispMode = 0, hap = 1, anim = 0, deadzone = 0;
        boolean large = false, spd2 = false, glassSheen = false, bootEnabled = true, invertFreeViewY = false;

        int silentAiTier = 1;
        float silentAiScale = 1.0f;

        String activeUser = "Player1";
        final ArrayList<String> accounts = new ArrayList<String>();
        boolean accPageOpen = false;
        int accSel = 0;

        boolean loginPageOpen = false;
        int loginField = 0;
        String loginUserInput = "";
        String loginPassInput = "";

        boolean bootActive = true;
        float bootTimer = 0f, bootDuration = 20.0f, bootFade = 0f, ambientTime = 0f;
        final float[] bPx = new float[56], bPy = new float[56], bPs = new float[56], bPr = new float[56];
        boolean bootSeeded = false;

        boolean[] owned = new boolean[GM.length];
        float[] dlProg = new float[GM.length];
        boolean[] dlPaused = new boolean[GM.length];
        float[] played = new float[GM.length];
        int[] best = new int[GM.length];
        ArrayList<Integer> gl = new ArrayList<Integer>(), sl = new ArrayList<Integer>();
        ArrayList<Bitmap> caps = new ArrayList<Bitmap>();
        ArrayList<String> capN = new ArrayList<String>();

        String activeCoreLabel = "CORE: FALLBACK";
        String activeRomPath = "";

        int W, H;
        float sx, sy, sw, sh, u;
        float dcx, dcy, dR, fcx, fcy, fd, fr, ph;
        float lsx, lsy, rsx, rsy, stickR;
        float lax, lay, rax, ray, lvx, lvy, rvx, rvy;
        float freeViewX = 0f, freeViewY = 0f;
        int lpId = -1, rpId = -1;
        RectF[] pr = new RectF[NB];
        RectF[] hit = new RectF[NB];

        LinearGradient cachedBodyGrad, cachedSheenGrad, cachedBevelGrad, cachedBezelGrad;
        int cachedTheme = -1;

        int tab = 0, zone = 0, setCat = 0, setSubIdx = 0, psSel = 0, viewI = 0, stGame = 0;
        boolean inSetSub = false;
        int selHome = 0, selLib = 0, selMedia = 0;
        boolean storeAppOpen = false;
        int storeZone = 2, storeFilt = 0, storeSel = 0;
        boolean preDlOpen = false;
        int preDlGame = 0, preDlAction = 0;
        boolean psMenuOpen = false, viewT = false;
        float stTarget = 0f;

        String searchQuery = "";
        boolean searchExpanded = false;
        float searchExpandA = 0f;
        boolean kbOpen = false;
        int kbRow = 1, kbCol = 0;
        float kbAnim = 0f;

        float dt = 0.016f, slide = 0f, psA = 0f, accA = 0f, stA = 0f, viewA = 0f, flash = 0f;
        float ulX = 0f, ulW = 0f, shellFade = 1f, toastT = 0f, toastA = 0f, resetT = 0f;
        float scrHome = 0f, scrLibY = 0f, scrStore = 0f, scrMedia = 0f, setScroll = 0f, ringAnim = 0f;
        float[] tabF = new float[4], tabL = new float[4], tabW = new float[4], rowF = new float[5];
        float[] pressA = new float[NB], holdT = new float[NB];
        String toastS1 = "", toastS2 = "";
        boolean capturing = false;

        boolean[] down = new boolean[NB];
        int[] pM = new int[10];
        int kMask = 0, dM = 0;

        String clockS = "--:--", sysS = "", stoS = "";
        long freeStorageBytes = 0L, totalStorageBytes = 1L;
        int batt = 100, frames = 0, measFps = 60, totalRamMb = 4096;
        long clkT = 0, batT = 0, sysT = 0, fpsT = 0, last = 0;

        Bitmap shell, shellOld, stageBuf;
        Canvas stageCanvas;

        float px, py, vx, vy, spawnT, stTime, boost, boostCD, inv, hurt;
        int stLives, stScore;
        boolean stPaused, stOver;
        float[] ex = new float[14], ey = new float[14], ev = new float[14];
        boolean[] ea = new boolean[14], eh = new boolean[14];
        float[] starX = new float[56], starY = new float[56], starS = new float[56];

        final Runnable tick = new Runnable() {
            public void run() { invalidate(); }
        };

        PspView(Context ctx) {
            super(ctx);
            setFocusable(true);
            setFocusableInTouchMode(true);
            sp = ctx.getSharedPreferences("pspboy_ps5_clean_v9", Context.MODE_PRIVATE);
            try { vb = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable ignored) { vb = null; }
            for (int i = 0; i < NB; i++) { pr[i] = new RectF(); hit[i] = new RectF(); }
            Arrays.fill(dlProg, -1f);
            bootDuration = 20.0f;
            load();
            initAccounts();
            loadCaps();
            silentBackgroundAiTune();
            initMenuTickSound();
            startAmbientMusic();
            if (!bootEnabled) {
                bootActive = false;
                bootFade = 0f;
                accPageOpen = true;
            }
            rebuildGames();
            rebuildStore();
            refreshSys();
        }

        // Resolve console core and ROM file for PS1 / GBA / GBC / NES / GB
        String resolveCoreAndRom(int gi) {
            String sys = GM[gi][1];
            activeCoreLabel = "CORE:" + sys;
            activeRomPath = "";
            try {
                File romDir = new File("/storage/emulated/0/PSP BOY FILES/ROMs/" + sys);
                if (!romDir.exists()) romDir.mkdirs();
                File[] files = romDir.listFiles();
                if (files != null) {
                    Arrays.sort(files);
                    for (File f : files) {
                        if (!f.isFile()) continue;
                        String n = f.getName().toLowerCase(Locale.US);
                        if (n.endsWith(".gb") || n.endsWith(".gbc") || n.endsWith(".gba")
                                || n.endsWith(".nes") || n.endsWith(".bin") || n.endsWith(".iso") || n.endsWith(".zip")) {
                            activeRomPath = f.getName();
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) { }
            return sys;
        }

        void initMenuTickSound() {
            try {
                int sr = 22050;
                int nSamples = (int) (sr * 0.022f);
                short[] pcm = new short[nSamples];
                for (int i = 0; i < nSamples; i++) {
                    float t = i / (float) sr;
                    float env = (float) Math.exp(-i / (float) (nSamples * 0.28f));
                    double s1 = Math.sin(2.0 * Math.PI * 660.0 * t);
                    double s2 = Math.sin(2.0 * Math.PI * 990.0 * t) * 0.35;
                    pcm[i] = (short) ((s1 + s2) * env * 5200.0);
                }
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                AudioFormat fmt = new AudioFormat.Builder()
                        .setSampleRate(sr)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build();
                moveTickTrack = new AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(fmt)
                        .setBufferSizeInBytes(pcm.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                moveTickTrack.write(pcm, 0, pcm.length);
            } catch (Throwable ignored) {
                moveTickTrack = null;
            }
        }

        void playMoveSound() {
            try {
                if (moveTickTrack != null) {
                    moveTickTrack.stop();
                    moveTickTrack.reloadStaticData();
                    moveTickTrack.play();
                }
            } catch (Throwable ignored) { }
        }

        void startAmbientMusic() {
        if (ambientRunning) return;
        ambientRunning = true;
        new Thread(new Runnable() { public void run() {
            AudioTrack tr = null;
            try {
                final int sr = 22050;
                final double secPer = 6.0, dur = 9.0;
                double[][] ch = {
                    {146.83, 220.00, 277.18, 329.63, 369.99},
                    {123.47, 185.00, 220.00, 277.18, 293.66},
                    {98.00, 146.83, 185.00, 246.94, 293.66},
                    {110.00, 164.81, 185.00, 246.94, 277.18}};
                int total = (int) (sr * secPer * ch.length);
                double[] mix = new double[total];
                for (int c = 0; c < ch.length; c++) {
                    int st = (int) (c * secPer * sr), len = (int) (dur * sr);
                    for (int i = 0; i < len; i++) {
                        double t = i / (double) sr;
                        double w = Math.sin(Math.PI * i / len); w *= w;
                        double v = 0;
                        for (int n = 0; n < ch[c].length; n++) {
                            double f = ch[c][n] * 0.75;
                            double lfo = 0.75 + 0.25 * Math.sin(2 * Math.PI * (0.11 + 0.03 * n) * t + n);
                            v += lfo * (Math.sin(2 * Math.PI * f * t) + Math.sin(2 * Math.PI * f * 1.003 * t) + 0.25 * Math.sin(2 * Math.PI * f * 2 * t));
                        }
                        mix[(st + i) % total] += w * v * 0.03;
                    }
                }
                double[] tw = {1174.66, 1318.51, 1479.98, 1760.00, 1567.98, 1318.51, 987.77, 1174.66};
                for (int n = 0; n < tw.length; n++) {
                    int st = (int) ((n * 3.0 + 1.2) * sr), len = (int) (2.5 * sr);
                    for (int i = 0; i < len; i++) {
                        double t = i / (double) sr;
                        double e = Math.exp(-t * 2.2) * Math.min(1.0, t * 80);
                        mix[(st + i) % total] += 0.0 * e * Math.sin(2 * Math.PI * tw[n] * t);
                    }
                }
                double pk = 0;
                for (int i = 0; i < total; i++) pk = Math.max(pk, Math.abs(mix[i]));
                double g = pk > 0 ? 0.35 * 32767 / pk : 0;
                short[] buf = new short[total];
                for (int i = 0; i < total; i++) buf[i] = (short) (mix[i] * g);
                int mb = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                tr = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(Math.max(mb, 16384))
                    .setTransferMode(AudioTrack.MODE_STREAM).build();
                tr.play();
                int off = 0;
                while (ambientRunning) {
                    int m = Math.min(4096, total - off);
                    tr.write(buf, off, m);
                    off += m;
                    if (off >= total) off = 0;
                }
            } catch (Throwable ignored) {
            } finally {
                try { if (tr != null) { tr.stop(); tr.release(); } } catch (Throwable ignored) { }
                ambientRunning = false;
            }
        } }).start();
    }

    void startAmbientMusicOld2() {
        if (ambientRunning) return;
        ambientRunning = true;
        new Thread(new Runnable() { public void run() {
            AudioTrack tr = null;
            try {
                final int sr = 22050;
                double[] mel = {523.25,659.25,783.99,659.25, 587.33,698.46,880.00,698.46, 523.25,659.25,783.99,1046.5, 987.77,783.99,659.25,587.33};
                double[] bas = {130.81,174.61,130.81,196.00};
                double beat = 0.5;
                int total = (int) (sr * beat * mel.length);
                short[] buf = new short[total];
                for (int n = 0; n < mel.length; n++) {
                    int st = (int) (n * beat * sr), len = (int) (beat * sr);
                    for (int i = 0; i < len; i++) {
                        double t = i / (double) sr;
                        double env = Math.exp(-t * 3.5) * Math.min(1.0, t * 200);
                        double v = 0.30 * env * (Math.sin(2 * Math.PI * mel[n] * t) + 0.3 * Math.sin(4 * Math.PI * mel[n] * t));
                        buf[st + i] += (short) (v * 9000);
                    }
                }
                for (int b = 0; b < 4; b++) {
                    int st = (int) (b * 4 * beat * sr), len = (int) (4 * beat * sr);
                    for (int i = 0; i < len; i++) {
                        double t = i / (double) sr;
                        double env = Math.min(1.0, t * 20) * Math.min(1.0, (len - i) / (sr * 0.05));
                        buf[st + i] += (short) (0.25 * env * Math.sin(2 * Math.PI * bas[b] * t) * 9000);
                    }
                }
                int mb = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                tr = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(Math.max(mb, 16384))
                    .setTransferMode(AudioTrack.MODE_STREAM).build();
                tr.play();
                int off = 0;
                while (ambientRunning) {
                    int n = Math.min(4096, total - off);
                    tr.write(buf, off, n);
                    off += n;
                    if (off >= total) off = 0;
                }
            } catch (Throwable ignored) {
            } finally {
                try { if (tr != null) { tr.stop(); tr.release(); } } catch (Throwable ignored) { }
                ambientRunning = false;
            }
        } }).start();
    }

    void startAmbientMusicOld() {
            if (ambientRunning) return;
            ambientRunning = true;
            new Thread(new Runnable() {
                public void run() {
                    AudioTrack track = null;
                    try {
                        int sr = 22050;
                        int loopSec = 8;
                        int totalSamples = sr * loopSec;
                        short[] buf = new short[totalSamples];
                        double[] freqs = {146.83, 220.00, 369.99, 440.00};
                        for (int i = 0; i < totalSamples; i++) {
                            double t = i / (double) sr;
                            double norm = i / (double) totalSamples;
                            double swell = 0.55 + 0.45 * Math.sin(2.0 * Math.PI * norm);
                            double sample = 0.0;
                            for (int fIdx = 0; fIdx < freqs.length; fIdx++) {
                                double detune = 1.0 + (fIdx - 1.5) * 0.0008;
                                sample += Math.sin(2.0 * Math.PI * freqs[fIdx] * detune * t) * (0.28 / freqs.length);
                            }
                            buf[i] = (short) (sample * swell * 2100.0);
                        }
                        AudioAttributes attrs = new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build();
                        AudioFormat fmt = new AudioFormat.Builder()
                                .setSampleRate(sr)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build();
                        track = new AudioTrack.Builder()
                                .setAudioAttributes(attrs)
                                .setAudioFormat(fmt)
                                .setBufferSizeInBytes(buf.length * 2)
                                .setTransferMode(AudioTrack.MODE_STATIC)
                                .build();
                        ambientTrack = track;
                        track.write(buf, 0, buf.length);
                        track.setLoopPoints(0, buf.length, -1);
                        track.play();
                    } catch (Throwable ignored) {
                        ambientRunning = false;
                    }
                }
            }).start();
        }

        void stopAmbientMusic() {
            ambientRunning = false;
            try {
                if (ambientTrack != null) ambientTrack.pause();
            } catch (Throwable ignored) { }
        }

        void releaseAudio() {
            ambientRunning = false;
            try {
                if (ambientTrack != null) {
                    ambientTrack.stop();
                    ambientTrack.release();
                    ambientTrack = null;
                }
            } catch (Throwable ignored) { }
            try {
                if (moveTickTrack != null) {
                    moveTickTrack.stop();
                    moveTickTrack.release();
                    moveTickTrack = null;
                }
            } catch (Throwable ignored) { }
        }

        void silentBackgroundAiTune() {
            try {
                ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) am.getMemoryInfo(mi);
                totalRamMb = (int) (mi.totalMem / (1024L * 1024L));
                long availMb = mi.availMem / (1024L * 1024L);
                if (totalRamMb <= 3500 || availMb < 850) {
                    silentAiTier = 0;
                    silentAiScale = 0.78f;
                } else if (totalRamMb <= 6500) {
                    silentAiTier = 1;
                    silentAiScale = 0.90f;
                } else {
                    silentAiTier = 2;
                    silentAiScale = 1.0f;
                }
                rebuildStageBuffer();
            } catch (Throwable ignored) { }
        }

        String accKey(String user, String suffix) {
            String safe = (user == null || user.trim().isEmpty()) ? "Player1"
                    : user.trim().replaceAll("[^a-zA-Z0-9_]", "_");
            return "acc_" + safe + "_" + suffix;
        }

        String getAccountPassword(String user) {
            return sp.getString(accKey(user, "pass"), "");
        }

        void setAccountPassword(String user, String pass) {
            String clean = (pass == null) ? "" : pass;
            sp.edit().putString(accKey(user, "pass"), clean).apply();
        }

        int getAccountAvatarIdx(String user) {
            return sp.getInt(accKey(user, "av_idx"), 0);
        }

        void cycleAccountAvatar(final String user) {
        try {
            pendingAvatarUser = user;
            android.content.Intent gi = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            gi.setType("image/*");
            ((Activity) getContext()).startActivityForResult(android.content.Intent.createChooser(gi, "Choose profile picture"), 77);
        } catch (Throwable t) { cycleAccountAvatarOld(user); }
    }

    void saveAvatarFromUri(android.net.Uri uri) {
        try {
            java.io.InputStream in = getContext().getContentResolver().openInputStream(uri);
            Bitmap src = BitmapFactory.decodeStream(in);
            in.close();
            if (src == null) return;
            Bitmap out = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            pp.setColor(0xFF1B1F2A);
            oc.drawCircle(128f, 128f, 128f, pp);
            float diag = (float) Math.sqrt((double) src.getWidth() * src.getWidth() + (double) src.getHeight() * src.getHeight());
            float k = Math.min(1f, 244f / diag);
            int dw = Math.max(1, (int) (src.getWidth() * k)), dh = Math.max(1, (int) (src.getHeight() * k));
            Bitmap sm = Bitmap.createScaledBitmap(src, dw, dh, true);
            oc.drawBitmap(sm, 128f - dw / 2f, 128f - dh / 2f, pp);
            File avDir = new File(capturesFolder(), "Avatars");
            if (!avDir.exists()) avDir.mkdirs();
            String safe = pendingAvatarUser.replaceAll("[^a-zA-Z0-9_]", "_");
            FileOutputStream fo = new FileOutputStream(new File(avDir, safe + "_avatar.png"));
            out.compress(Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            toast("Profile Picture Updated", pendingAvatarUser);
        } catch (Throwable t) { toast("Avatar failed", String.valueOf(t.getMessage())); }
    }

    Bitmap makeStoreCover() {
        int w = 540, h = 300;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0, 0, w, h, 0xFF0A1633, 0xFF3A1C71, android.graphics.Shader.TileMode.CLAMP));
        k.drawRect(0, 0, w, h, p);
        p.setShader(new android.graphics.RadialGradient(w * 0.5f, h * 0.5f, h * 0.9f, 0x6630D5C8, 0x0030D5C8, android.graphics.Shader.TileMode.CLAMP));
        k.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(12f); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(0xFFFFC857);
        k.drawArc(new RectF(222f, 40f, 318f, 160f), 180f, 180f, false, p);
        p.setStyle(Paint.Style.FILL);
        android.graphics.Path bag = new android.graphics.Path();
        bag.moveTo(175f, 100f); bag.lineTo(365f, 100f); bag.lineTo(388f, 240f); bag.lineTo(152f, 240f); bag.close();
        p.setShader(new android.graphics.LinearGradient(152f, 100f, 388f, 240f, 0xFF35E0C9, 0xFF7B4DFF, android.graphics.Shader.TileMode.CLAMP));
        k.drawPath(bag, p);
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7f);
        k.drawCircle(270f, 170f, 36f, p);
        p.setStyle(Paint.Style.FILL);
        android.graphics.Path tri = new android.graphics.Path();
        tri.moveTo(260f, 152f); tri.lineTo(260f, 188f); tri.lineTo(290f, 170f); tri.close();
        k.drawPath(tri, p);
        p.setTextAlign(Paint.Align.CENTER); p.setTextSize(30f); p.setFakeBoldText(true); p.setLetterSpacing(0.25f);
        k.drawText("PSP STORE", 270f, 281f, p);
        return b;
    }

    void cycleAccountAvatarOld(String user) {
            int next = (getAccountAvatarIdx(user) + 1) % AVATAR_COLS.length;
            sp.edit().putInt(accKey(user, "av_idx"), next).apply();
            try {
                File avDir = new File(capturesFolder(), "Avatars");
                if (!avDir.exists()) avDir.mkdirs();
                Bitmap avBm = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                Canvas ac = new Canvas(avBm);
                ac.drawColor(AVATAR_COLS[next]);
                Paint ap = new Paint(Paint.ANTI_ALIAS_FLAG);
                ap.setColor(0x33FFFFFF);
                ac.drawCircle(48f, 36f, 18f, ap);
                ac.drawRoundRect(new RectF(20f, 58f, 76f, 92f), 14f, 14f, ap);
                String safe = user.replaceAll("[^a-zA-Z0-9_]", "_");
                FileOutputStream fo = new FileOutputStream(new File(avDir, safe + "_avatar.png"));
                avBm.compress(Bitmap.CompressFormat.PNG, 100, fo);
                fo.close();
            } catch (Throwable ignored) { }
            toast("Profile Picture Updated", user + " avatar style #" + (next + 1));
        }

        Bitmap loadAccountAvatarBitmap(String user) {
            try {
                String safe = user.replaceAll("[^a-zA-Z0-9_]", "_");
                File f = new File(new File(capturesFolder(), "Avatars"), safe + "_avatar.png");
                if (f.exists()) return BitmapFactory.decodeFile(f.getPath());
            } catch (Throwable ignored) { }
            return null;
        }

        void initAccounts() {
            accounts.clear();
            String raw = sp.getString("acc_list", "Player1,Guest");
            for (String tok : raw.split(",")) {
                String uName = tok.trim();
                if (!uName.isEmpty() && !accounts.contains(uName)) accounts.add(uName);
            }
            if (accounts.isEmpty()) accounts.add("Player1");
            activeUser = sp.getString("active_user", accounts.get(0));
            if (!accounts.contains(activeUser)) accounts.add(activeUser);
            loadAccountLibrary(activeUser);
        }

        void saveAccountsMeta() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < accounts.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(accounts.get(i));
            }
            sp.edit().putString("acc_list", sb.toString()).putString("active_user", activeUser).apply();
        }

        void loadAccountLibrary(String user) {
            activeUser = user;
            String ownedCsv = sp.getString(accKey(user, "owned"), "");
            for (int i = 0; i < GM.length; i++) {
                owned[i] = false;
                played[i] = sp.getFloat(accKey(user, "t_" + i), 0f);
                best[i] = sp.getInt(accKey(user, "b_" + i), 0);
            }
            if (!ownedCsv.trim().isEmpty()) {
                for (String tok : ownedCsv.split(",")) {
                    try {
                        int idx = Integer.parseInt(tok.trim());
                        if (idx >= 0 && idx < GM.length) owned[idx] = true;
                    } catch (Throwable ignored) { }
                }
            }
            saveAccountLibrary();
            rebuildGames();
            rebuildStore();
        }

        void saveAccountLibrary() {
            StringBuilder sb = new StringBuilder();
            SharedPreferences.Editor ed = sp.edit();
            for (int i = 0; i < GM.length; i++) {
                if (owned[i]) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(i);
                }
                ed.putFloat(accKey(activeUser, "t_" + i), played[i]);
                ed.putInt(accKey(activeUser, "b_" + i), best[i]);
            }
            ed.putString(accKey(activeUser, "owned"), sb.toString());
            ed.putString("active_user", activeUser);
            ed.apply();
        }

        void quickSwitchAccount(String nextUser) {
            if (nextUser == null || nextUser.trim().isEmpty()) return;
            String clean = nextUser.trim();
            if (!accounts.contains(clean)) accounts.add(clean);
            activeUser = clean;
            saveAccountsMeta();
            loadAccountLibrary(activeUser);
            accPageOpen = false;
            toast("Switched Account", activeUser);
        }

        void submitUsernamePasswordLogin() {
            String uClean = loginUserInput.trim();
            if (uClean.isEmpty()) {
                toast("Username Required", "Enter a username first");
                return;
            }
            String savedPass = getAccountPassword(uClean);
            if (!savedPass.isEmpty() && !savedPass.equals(loginPassInput)) {
                toast("Password Mismatch", "Check password for " + uClean);
                return;
            }
            if (!loginPassInput.isEmpty()) {
                setAccountPassword(uClean, loginPassInput);
            }
            if (!accounts.contains(uClean)) accounts.add(uClean);
            activeUser = uClean;
            saveAccountsMeta();
            loadAccountLibrary(activeUser);
            loginPageOpen = false;
            accPageOpen = false;
            kbOpen = false;
            loginUserInput = "";
            loginPassInput = "";
            toast("Account Ready", activeUser);
        }

        void load() {
            fps = sp.getInt("fps", 60);
            theme = sp.getInt("theme", 0);
            dispMode = sp.getInt("dispMode", 0);
            hap = sp.getInt("hap", 1);
            anim = sp.getInt("anim", 0);
            deadzone = sp.getInt("deadzone", 0);
            large = sp.getBoolean("large", false);
            spd2 = sp.getBoolean("spd2", false);
            glassSheen = sp.getBoolean("glassSheen", false);
            bootEnabled = sp.getBoolean("bootEnabled", true);
            invertFreeViewY = sp.getBoolean("invertFreeViewY", false);
        }

        void save() {
            try {
                SharedPreferences.Editor e = sp.edit();
                e.putInt("fps", fps).putInt("theme", theme).putInt("dispMode", dispMode)
                        .putInt("hap", hap).putInt("anim", anim).putInt("deadzone", deadzone)
                        .putBoolean("large", large).putBoolean("spd2", spd2)
                        .putBoolean("glassSheen", glassSheen).putBoolean("bootEnabled", bootEnabled)
                        .putBoolean("invertFreeViewY", invertFreeViewY);
                e.apply();
                saveAccountLibrary();
            } catch (Throwable ignored) { }
        }

        File capturesFolder() {
            File ext = new File("/storage/emulated/0/PSP BOY FILES/Captures");
            if (!ext.exists()) ext.mkdirs();
            if (ext.exists() && ext.canWrite()) return ext;
            File fallback = new File(getContext().getFilesDir(), "captures");
            fallback.mkdirs();
            return fallback;
        }

        void loadCaps() {
            caps.clear();
            capN.clear();
            try {
                File d = capturesFolder();
                String[] ns = d.list();
                if (ns == null) return;
                Arrays.sort(ns);
                for (int i = ns.length - 1; i >= 0 && caps.size() < 36; i--) {
                    if (!ns[i].endsWith(".png")) continue;
                    Bitmap b = BitmapFactory.decodeFile(new File(d, ns[i]).getPath());
                    if (b != null) { caps.add(b); capN.add(ns[i]); }
                }
            } catch (Throwable ignored) { }
        }

        void rebuildGames() {
            gl.clear();
            String q = (tab == 1 && searchExpanded) ? searchQuery.trim().toLowerCase(Locale.US) : "";
            for (int i = 0; i < GM.length; i++) {
                if (!owned[i]) continue;
                if (q.isEmpty() || GM[i][0].toLowerCase(Locale.US).contains(q)
                        || GM[i][1].toLowerCase(Locale.US).contains(q)
                        || GM[i][2].toLowerCase(Locale.US).contains(q)) {
                    gl.add(i);
                }
            }
            if (selHome > gl.size()) selHome = 0;
            if (selLib >= gl.size()) selLib = Math.max(0, gl.size() - 1);
        }

        void rebuildStore() {
            sl.clear();
            String q = (storeAppOpen && searchExpanded) ? searchQuery.trim().toLowerCase(Locale.US) : "";
            for (int i = 0; i < GM.length; i++) {
                if (storeFilt != 0 && !GM[i][2].equals(CATS[storeFilt])) continue;
                if (q.isEmpty() || GM[i][0].toLowerCase(Locale.US).contains(q)
                        || GM[i][1].toLowerCase(Locale.US).contains(q)
                        || GM[i][2].toLowerCase(Locale.US).contains(q)) {
                    sl.add(i);
                }
            }
            if (storeSel >= sl.size()) storeSel = Math.max(0, sl.size() - 1);
        }

        void refreshSys() {
            try {
                ActivityManager am = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) am.getMemoryInfo(mi);
                DisplayMetrics dm = getResources().getDisplayMetrics();
                sysS = String.format(Locale.US, "%.1f/%.1f GB RAM \u00B7 %dx%d",
                        mi.availMem / 1e9, mi.totalMem / 1e9, Math.max(dm.widthPixels, dm.heightPixels),
                        Math.min(dm.widthPixels, dm.heightPixels));
                StatFs sf = new StatFs("/storage/emulated/0");
                freeStorageBytes = sf.getAvailableBytes();
                totalStorageBytes = Math.max(1L, sf.getTotalBytes());
                stoS = String.format(Locale.US, "%.1f GB free of %.1f GB \u00B7 %d games \u00B7 %d captures",
                        freeStorageBytes / 1e9, totalStorageBytes / 1e9, gl.size(), caps.size());
            } catch (Throwable ignored) { }
        }

        boolean aaEnabled() { return dispMode != 1; }
        Paint F(int col) { p.reset(); p.setAntiAlias(aaEnabled()); p.setColor(col); return p; }
        Paint S(int col, float w) {
            p.reset(); p.setAntiAlias(aaEnabled()); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w);
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(col); return p;
        }
        Paint SH(Shader s) { p.reset(); p.setAntiAlias(aaEnabled()); p.setShader(s); return p; }
        LinearGradient lg(float x0, float y0, float x1, float y1, int a, int b) {
            return new LinearGradient(x0, y0, x1, y1, a, b, CL);
        }
        LinearGradient lg(float x0, float y0, float x1, float y1, int[] c, float[] s) {
            return new LinearGradient(x0, y0, x1, y1, c, s, CL);
        }

        void txt(Canvas c, String s, float x, float y, float size, int col, boolean bold, int align) {
            tp.setTextSize(size * (large ? 1.10f : 1f));
            tp.setColor(col);
            tp.setTypeface(bold ? TFB : TFR);
            tp.setTextAlign(align == 0 ? Paint.Align.LEFT : align == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT);
            c.drawText(s, x, y, tp);
        }
        float tw(String s, float size, boolean bold) {
            tp.setTextSize(size * (large ? 1.10f : 1f));
            tp.setTypeface(bold ? TFB : TFR);
            return tp.measureText(s);
        }
        String fit(String s, float size, boolean bold, float maxW) {
            if (tw(s, size, bold) <= maxW) return s;
            while (s.length() > 1 && tw(s + "...", size, bold) > maxW) s = s.substring(0, s.length() - 1);
            return s + "...";
        }

        float sm(float c, float t, float k) {
            if (capturing || anim == 2) return t;
            if (anim == 1) k *= 1.8f;
            float d = t - c;
            if (Math.abs(d) < 0.0008f) return t;
            return c + d * (1f - (float) Math.exp(-k * dt));
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = Math.max(1, w);
            H = Math.max(1, h);
            layout();
            if (shellOld != null && shellOld != shell) { shellOld.recycle(); shellOld = null; }
            if (shell != null) { shell.recycle(); shell = null; }
            cachedTheme = -1;
            buildShell();
            rebuildStageBuffer();
        }

        void rebuildStageBuffer() {
            if (sw <= 4f || sh <= 4f) return;
            int bw = Math.max(160, (int) (sw * silentAiScale));
            int bh = Math.max(90, (int) (sh * silentAiScale));
            if (stageBuf != null && stageBuf.getWidth() == bw && stageBuf.getHeight() == bh) return;
            if (stageBuf != null) stageBuf.recycle();
            try {
                stageBuf = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                stageCanvas = new Canvas(stageBuf);
            } catch (Throwable ignored) {
                stageBuf = null;
                stageCanvas = null;
            }
        }

        void layout() {
            sh = Math.max(60f, Math.min(H * 0.76f, W * 0.62f * 9f / 16f));
            sw = Math.max(106f, sh * 16f / 9f);
            sx = (W - sw) * 0.5f;
            sy = H * 0.5f - sh * 0.5f - H * 0.01f;
            u = sh / 100f;

            float lcx = sx * 0.5f, rcx = W - sx * 0.5f;
            dcx = lcx; dcy = H * 0.35f;
            dR = Math.min(sx * 0.27f, H * 0.13f);
            fcx = rcx; fcy = H * 0.35f; fd = dR * 0.72f; fr = dR * 0.32f;

            stickR = Math.min(sx * 0.34f, H * 0.165f);
            lsx = lcx; lsy = H * 0.74f;
            rsx = rcx; rsy = H * 0.74f;

            ph = H * 0.064f;
            float pw = Math.min(sx * 0.31f, H * 0.18f), ty = H * 0.044f;
            setPill(L2, lcx - pw * 0.60f, ty + ph * 0.5f, pw, ph);
            setPill(L1, lcx + pw * 0.60f, ty + ph * 0.5f, pw, ph);
            setPill(R1, rcx - pw * 0.60f, ty + ph * 0.5f, pw, ph);
            setPill(R2, rcx + pw * 0.60f, ty + ph * 0.5f, pw, ph);

            float by = (sy + sh + H) * 0.5f, g = sw * 0.025f;
            float[] ws = {sw * 0.13f, sw * 0.10f, sw * 0.10f, sw * 0.10f, sw * 0.13f};
            int[] ids = {SEL, CAP, PSBTN, FF, STA};
            float tot = g * 4f;
            for (int i = 0; i < 5; i++) tot += ws[i];
            float x = W * 0.5f - tot * 0.5f;
            for (int i = 0; i < 5; i++) {
                setPill(ids[i], x + ws[i] * 0.5f, by, ws[i], ph);
                x += ws[i] + g;
            }
            for (int i = 0; i < 56; i++) {
                starX[i] = rnd.nextFloat() * sw;
                starY[i] = rnd.nextFloat() * sh;
                starS[i] = 0.3f + rnd.nextFloat();
            }
        }

        void setPill(int b, float cx, float cy, float w, float h) {
            pr[b].set(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f);
            hit[b].set(pr[b]);
            hit[b].inset(-h * 0.25f, -h * 0.25f);
        }

        void ensureThemeCache() {
            if (cachedTheme == theme && cachedBodyGrad != null) return;
            cachedTheme = theme;
            int[] t = THC[theme];
            cachedBodyGrad = lg(0f, 0f, 0f, H, new int[]{0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000}, new float[]{0f, 0.2f, 0.52f, 0.84f, 1f});
            cachedSheenGrad = lg(W * 0.14f, 0f, W * 0.48f, H * 0.95f,
                    new int[]{0x00000000, 0x00000000, 0x00000000}, new float[]{0f, 0.5f, 1f});
            cachedBevelGrad = lg(0f, 0f, W, H, 0xFF000000, 0xFF000000);
            float bz = H * 0.022f;
            cachedBezelGrad = lg(0f, sy - bz, 0f, sy + sh + bz, 0xFF000000, 0xFF000000);
        }

        void well(Canvas c, Path pa, int[] t) {
            pa.computeBounds(rf2, true);
            float d = Math.max(1.5f, H * 0.0018f), top = rf2.top, hgt = rf2.height();
            c.save(); c.translate(0f, d); c.drawPath(pa, F(0x34FFFFFF)); c.restore();
            c.drawPath(pa, SH(lg(0f, top, 0f, top + hgt, shade(t[4], 0.35f), shade(t[3], 0.75f))));
            c.drawPath(pa, SH(lg(0f, top, 0f, top + hgt * 0.4f, 0xAA000000, 0x00000000)));
            p.setShader(null);
        }
        void wellRR(Canvas c, RectF r, float rad, int[] t) {
            pt2.reset(); pt2.addRoundRect(r, rad, rad, Path.Direction.CW); well(c, pt2, t);
        }
        void wellC(Canvas c, float cx, float cy, float r, int[] t) {
            pt2.reset(); pt2.addCircle(cx, cy, r, Path.Direction.CW); well(c, pt2, t);
        }

        void buildShell() {
            if (W <= 0 || H <= 0) return;
            ensureThemeCache();
            if (shellOld != null && shellOld != shell) { shellOld.recycle(); shellOld = null; }
            shellOld = shell;
            shellFade = (shellOld == null) ? 1f : 0f;
            try {
                Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bm);
                int[] t = THC[theme];

                rf.set(0f, 0f, W, H);
                c.drawRect(rf, SH(cachedBodyGrad));
                c.drawRect(rf, SH(new RadialGradient(W * 0.24f, 0f, W * 0.65f,
                        new int[]{0x38FFFFFF, 0x00000000}, new float[]{0f, 1f}, CL)));
                c.drawRect(rf, SH(cachedSheenGrad));
                c.drawRect(rf, SH(lg(0f, H * 0.82f, 0f, H, 0x00000000, 0x55000000)));

                p.reset(); p.setAntiAlias(true); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(H * 0.008f);
                p.setShader(cachedBevelGrad);
                c.drawRect(rf, p);
                p.setShader(null);

                float bz = H * 0.022f;
                RectF bez = new RectF(sx - bz, sy - bz, sx + sw + bz, sy + sh + bz);
                float br = H * 0.046f;
                c.drawRoundRect(bez, br, br, SH(cachedBezelGrad));
                p.reset(); p.setAntiAlias(true); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(H * 0.007f);
                p.setShader(lg(bez.left, bez.top, bez.right, bez.bottom, 0xCC000000, 0x70FFFFFF));
                c.drawRoundRect(bez, br, br, p);
                p.setShader(null);
                rf.set(sx, sy, sx + sw, sy + sh);
                c.drawRoundRect(rf, H * 0.024f, H * 0.024f, F(B_BG));

                tp.setTypeface(TFB); tp.setTextSize(H * 0.036f); tp.setTextAlign(Paint.Align.CENTER);
                if (Build.VERSION.SDK_INT >= 21) tp.setLetterSpacing(0.24f);
                tp.setColor(0x38FFFFFF); c.drawText("PSP BOY", W * 0.5f, H * 0.072f + 1.5f, tp);
                tp.setColor(0x99000000); c.drawText("PSP BOY", W * 0.5f, H * 0.072f, tp);
                if (Build.VERSION.SDK_INT >= 21) tp.setLetterSpacing(0f);

                wellC(c, dcx, dcy, dR * 1.20f, t);
                wellC(c, fcx, fcy, dR * 1.20f, t);
                pt.reset(); plusPath(pt, dcx, dcy, dR * 1.02f, dR * 0.70f);
                well(c, pt, t);
                float[] ox = {0f, fd, 0f, -fd}, oy = {-fd, 0f, fd, 0f};
                for (int k = 0; k < 4; k++) wellC(c, fcx + ox[k], fcy + oy[k], fr * 1.18f, t);

                wellC(c, lsx, lsy, stickR * 1.16f, t);
                wellC(c, rsx, rsy, stickR * 1.16f, t);

                for (int i = 0; i < PILLS.length; i++) {
                    int b = PILLS[i];
                    rf.set(pr[b]); rf.inset(-ph * 0.12f, -ph * 0.12f);
                    wellRR(c, rf, rf.height() * 0.5f, t);
                }
                shell = bm;
            } catch (Throwable ignored) { }
        }

        void plusPath(Path pa, float cx, float cy, float arm, float th) {
            float r = th * 0.28f;
            rf3.set(cx - arm, cy - th * 0.5f, cx + arm, cy + th * 0.5f);
            pa.addRoundRect(rf3, r, r, Path.Direction.CW);
            rf3.set(cx - th * 0.5f, cy - arm, cx + th * 0.5f, cy + arm);
            pa.addRoundRect(rf3, r, r, Path.Direction.CW);
        }

        @Override
        protected void onDraw(Canvas c) {
            try {
                long now = SystemClock.uptimeMillis();
                float d = (now - last) / 1000f;
                last = now;
                if (d > 0.05f) d = 0.05f;
                if (d <= 0f) d = 0.001f;
                update(d);

                if (W > 0 && shell != null && sw > 1f && sh > 1f) {
                    drawShell(c);
                    rf.set(sx, sy, sx + sw, sy + sh);
                    float cr = H * 0.024f;
                    pt.reset(); pt.addRoundRect(rf, cr, cr, Path.Direction.CW);
                    c.save(); c.clipPath(pt); c.translate(sx, sy);
                    drawScreen(c);
                    drawDisplayModeFilter(c);
                    c.restore();

                    if (glassSheen) {
                        c.save(); c.clipPath(pt);
                        pt2.reset(); pt2.moveTo(sx, sy); pt2.lineTo(sx + sw * 0.52f, sy);
                        pt2.lineTo(sx + sw * 0.22f, sy + sh); pt2.lineTo(sx, sy + sh); pt2.close();
                        c.drawPath(pt2, SH(lg(sx, sy, sx + sw * 0.5f, sy + sh * 0.5f, 0x15FFFFFF, 0x00000000)));
                        c.restore();
                    }
                    drawControls(c);
                }

                frames++;
                if (now - fpsT >= 1000L) {
                    measFps = frames; frames = 0; fpsT = now;
                    if (stTarget > 0.5f && measFps < fps - 10 && silentAiScale > 0.68f) {
                        silentAiScale = Math.max(0.68f, silentAiScale - 0.06f);
                        rebuildStageBuffer();
                    }
                }
                ringAnim += d * 1.4f;
                postDelayed(tick, fps >= 120 ? 7L : 15L);
            } catch (Throwable t) {
                showCrashOnScreen(t);
            }
        }

        void drawDisplayModeFilter(Canvas c) {
            if (dispMode == 0) return;
            if (dispMode == 1) {
                c.drawRect(0f, 0f, sw, sh, S(0x48FFFFFF, 0.55f * u));
            } else if (dispMode == 2) {
                c.drawRect(0f, 0f, sw, sh, F(0x14FFFFFF));
                S(0x22000000, 0.35f * u);
                for (float y = 2f * u; y < sh; y += 2.2f * u) c.drawLine(0f, y, sw, y, p);
            } else if (dispMode == 3) {
                c.drawRect(0f, 0f, sw, sh, S(0x55FFFFFF, 0.72f * u));
            }
        }

        void drawShell(Canvas c) {
            if (shellFade < 1f && shellOld != null) {
                c.drawBitmap(shellOld, 0f, 0f, null);
                bp.setAlpha((int) (cl(shellFade) * 255f));
                c.drawBitmap(shell, 0f, 0f, bp);
                bp.setAlpha(255);
            } else {
                c.drawBitmap(shell, 0f, 0f, null);
            }
        }

        void update(float d) {
            dt = d;
            ambientTime += d;
            long now = SystemClock.uptimeMillis();
            if (now - clkT > 1000L) {
                clkT = now;
                clockS = HM.format(new Date());
                if (now - batT > 20000L || batT == 0L) { batT = now; readBatt(); }
                if (tab == 3 && now - sysT > 2500L) { sysT = now; refreshSys(); }
            }

            if (bootActive) {
                bootTimer += d * (anim == 2 ? 4.5f : 1f);
                if (bootTimer >= bootDuration) {
                    bootActive = false;
                    bootFade = 0f;
                    accSel = 0;
                    accPageOpen = true;
                }
            } else if (bootFade > 0.001f) {
                bootFade = sm(bootFade, 0f, 9f);
            }

            int dirMask = kMask;
            float dz = deadzone == 0 ? 0.16f : (deadzone == 1 ? 0.32f : 0.50f);
            if (lax < -dz) dirMask |= (1 << LT);
            else if (lax > dz) dirMask |= (1 << RT);
            if (lay < -dz) dirMask |= (1 << UP);
            else if (lay > dz) dirMask |= (1 << DN);

            for (int b = UP; b <= RT; b++) {
                boolean active = down[b] || (((dirMask >> b) & 1) != 0);
                if (active) {
                    if (holdT[b] == 0f && !down[b]) act(b);
                    holdT[b] += d;
                    if (holdT[b] > 0.38f && stTarget < 0.5f) { holdT[b] -= 0.13f; act(b); }
                } else {
                    holdT[b] = 0f;
                }
            }

            for (int b = 0; b < NB; b++) pressA[b] = sm(pressA[b], down[b] ? 1f : 0f, 30f);
            lvx = sm(lvx, cl(lax, -1f, 1f), lpId >= 0 ? 42f : 9f);
            lvy = sm(lvy, cl(lay, -1f, 1f), lpId >= 0 ? 42f : 9f);
            rvx = sm(rvx, cl(rax, -1f, 1f), rpId >= 0 ? 42f : 9f);
            rvy = sm(rvy, cl(ray, -1f, 1f), rpId >= 0 ? 42f : 9f);

            float ySign = invertFreeViewY ? -1f : 1f;
            float tgtFvX = (Math.abs(rvx) > dz ? rvx : 0f) * 14f * u;
            float tgtFvY = (Math.abs(rvy) > dz ? rvy * ySign : 0f) * 9f * u;
            freeViewX = sm(freeViewX, tgtFvX, 12f);
            freeViewY = sm(freeViewY, tgtFvY, 12f);

            shellFade = sm(shellFade, 1f, 6f);
            if (shellFade >= 0.999f) {
                shellFade = 1f;
                if (shellOld != null && shellOld != shell) { shellOld.recycle(); shellOld = null; }
            }
            slide = sm(slide, 0f, 18f);
            psA = sm(psA, psMenuOpen ? 1f : 0f, 18f);
            accA = sm(accA, accPageOpen ? 1f : 0f, 16f);
            searchExpandA = sm(searchExpandA, searchExpanded ? 1f : 0f, 16f);
            kbAnim = sm(kbAnim, kbOpen ? 1f : 0f, 18f);
            viewA = sm(viewA, viewT ? 1f : 0f, 15f);
            stA = sm(stA, stTarget, 11f);
            flash = sm(flash, 0f, 10f);
            setScroll = sm(setScroll, Math.max(0f, setCat - 2.2f), 14f);

            for (int i = 0; i < 4; i++) tabF[i] = sm(tabF[i], i == tab ? 1f : 0f, 20f);
            for (int i = 0; i < rowF.length; i++) rowF[i] = sm(rowF[i], (zone == 1 && tab == 3 && i == setCat) ? 1f : 0f, 18f);

            if (toastT > 0f) toastT -= d;
            toastA = sm(toastA, toastT > 0f ? 1f : 0f, 15f);
            if (resetT > 0f) resetT -= d;

            for (int i = 0; i < GM.length; i++) {
                if (dlProg[i] >= 0f && !dlPaused[i]) {
                    dlProg[i] += d * 0.34f;
                    if (dlProg[i] >= 1f) {
                        dlProg[i] = -1f;
                        dlPaused[i] = false;
                        owned[i] = true;
                        save();
                        rebuildGames();
                        refreshSys();
                        toast("Added to Library", GM[i][0]);
                    }
                }
            }
            updateStage(d);
        }

        void readBatt() {
            try {
                Intent i = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (i != null) {
                    int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    if (l >= 0 && s > 0) batt = l * 100 / s;
                }
            } catch (Throwable ignored) { }
        }

        void toast(String a, String b) { toastS1 = a; toastS2 = b; toastT = 2.2f; }

        void vib() {
            if (hap == 0 || vb == null) return;
            try {
                if (Build.VERSION.SDK_INT >= 26)
                    vb.vibrate(VibrationEffect.createOneShot(hap == 1 ? 9L : 20L, hap == 1 ? 65 : 165));
                else
                    vb.vibrate(hap == 1 ? 9L : 20L);
            } catch (Throwable ignored) { }
        }

        boolean key(int code, boolean dn) {
            int b = -1;
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_UP: b = UP; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: b = DN; break;
                case KeyEvent.KEYCODE_DPAD_LEFT: b = LT; break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: b = RT; break;
                case KeyEvent.KEYCODE_BUTTON_A:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER: b = CRO; break;
                case KeyEvent.KEYCODE_BUTTON_B: b = CIR; break;
                case KeyEvent.KEYCODE_BUTTON_X: b = SQU; break;
                case KeyEvent.KEYCODE_BUTTON_Y: b = TRI; break;
                case KeyEvent.KEYCODE_BUTTON_L1: b = L1; break;
                case KeyEvent.KEYCODE_BUTTON_R1: b = R1; break;
                case KeyEvent.KEYCODE_BUTTON_L2: b = L2; break;
                case KeyEvent.KEYCODE_BUTTON_R2: b = R2; break;
                case KeyEvent.KEYCODE_BUTTON_START: b = STA; break;
                case KeyEvent.KEYCODE_BUTTON_SELECT: b = SEL; break;
                case KeyEvent.KEYCODE_BUTTON_MODE: b = PSBTN; break;
                case KeyEvent.KEYCODE_BACK:
                    if (bootActive) {
                        bootActive = false;
                        bootFade = 0f;
                        accPageOpen = true;
                        return true;
                    }
                    if (loginPageOpen || accPageOpen || kbOpen || psMenuOpen || preDlOpen || storeAppOpen || stTarget > 0.5f || viewT || inSetSub || zone != 0) {
                        b = CIR;
                        break;
                    }
                    return false;
            }
            if (b < 0) return false;
            if (dn) kMask |= (1 << b);
            else kMask &= ~(1 << b);
            applyMask();
            return true;
        }

        int hitMask(float x, float y) {
            if (x >= sx && x <= sx + sw && y >= sy && y <= sy + sh) return 0;

            int m = 0;
            float dx = x - dcx, dy = y - dcy;
            if (dx * dx + dy * dy < dR * 1.45f * dR * 1.45f) {
                float ax = Math.abs(dx), ay = Math.abs(dy), dead = dR * 0.20f;
                if (ax > dead && ax >= ay * 0.55f) m |= 1 << (dx < 0 ? LT : RT);
                if (ay > dead && ay >= ax * 0.55f) m |= 1 << (dy < 0 ? UP : DN);
            }
            float[] ox = {0f, fd, 0f, -fd}, oy = {-fd, 0f, fd, 0f};
            int bi = -1;
            float bd = fr * 1.6f;
            for (int k = 0; k < 4; k++) {
                float ddx = x - (fcx + ox[k]), ddy = y - (fcy + oy[k]);
                float dd = (float) Math.hypot(ddx, ddy);
                if (dd < bd) { bd = dd; bi = TRI + k; }
            }
            if (bi >= 0) m |= 1 << bi;
            for (int i = 0; i < PILLS.length; i++) {
                if (hit[PILLS[i]].contains(x, y)) m |= 1 << PILLS[i];
            }
            return m;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            int idx = e.getActionIndex();
            int skip = (a == MotionEvent.ACTION_POINTER_UP) ? idx : -1;
            boolean end = (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL);

            boolean lf = false, rg = false;
            float nLax = 0f, nLay = 0f, nRax = 0f, nRay = 0f;
            Arrays.fill(pM, 0);

            if (!end) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    if (i == skip) continue;
                    int id = e.getPointerId(i);
                    float x = e.getX(i), y = e.getY(i);
                    if (x >= sx && x <= sx + sw && y >= sy && y <= sy + sh) continue;

                    float lHoldR = (id == lpId) ? stickR * 2.15f : stickR * 1.45f;
                    float rHoldR = (id == rpId) ? stickR * 2.15f : stickR * 1.45f;

                    if (id == lpId || (lpId < 0 && Math.hypot(x - lsx, y - lsy) <= lHoldR)) {
                        lpId = id; lf = true;
                        float dx = (x - lsx) / Math.max(1f, stickR * 0.85f);
                        float dy = (y - lsy) / Math.max(1f, stickR * 0.85f);
                        float mag = (float) Math.hypot(dx, dy);
                        if (mag > 1f) { dx /= mag; dy /= mag; }
                        nLax = cl(dx, -1f, 1f);
                        nLay = cl(dy, -1f, 1f);
                    } else if (id == rpId || (rpId < 0 && Math.hypot(x - rsx, y - rsy) <= rHoldR)) {
                        rpId = id; rg = true;
                        float dx = (x - rsx) / Math.max(1f, stickR * 0.85f);
                        float dy = (y - rsy) / Math.max(1f, stickR * 0.85f);
                        float mag = (float) Math.hypot(dx, dy);
                        if (mag > 1f) { dx /= mag; dy /= mag; }
                        nRax = cl(dx, -1f, 1f);
                        nRay = cl(dy, -1f, 1f);
                    } else if (id < 10) {
                        pM[id] = hitMask(x, y);
                    }
                }
            }
            if (!lf) { lpId = -1; lax = lay = 0f; } else { lax = nLax; lay = nLay; }
            if (!rg) { rpId = -1; rax = ray = 0f; } else { rax = nRax; ray = nRay; }

            applyMask();
            return true;
        }

        void applyMask() {
            int m = kMask;
            for (int i = 0; i < 10; i++) m |= pM[i];
            int ch = m ^ dM;
            dM = m;
            for (int b = 0; b < NB; b++) {
                if (((ch >> b) & 1) != 0) {
                    boolean d = ((m >> b) & 1) != 0;
                    down[b] = d;
                    if (d) {
                        holdT[b] = 0f;
                        vib();
                        if (bootActive && b == CRO) {
                            bootActive = false;
                            bootFade = 0f;
                            accSel = 0;
                            accPageOpen = true;
                        } else {
                            act(b);
                        }
                    }
                }
            }
        }

        void toggleExpandingSearch() {
            if (!searchExpanded) {
                searchExpanded = true;
                kbOpen = true;
                kbRow = 1;
                kbCol = 0;
            } else {
                kbOpen = !kbOpen;
                if (!kbOpen && searchQuery.isEmpty()) searchExpanded = false;
            }
        }

        void pressKbKey() {
            String k = KB_ROWS[kbRow][kbCol];
            if (loginPageOpen) {
                if ("DEL".equals(k)) {
                    if (loginField == 0 && !loginUserInput.isEmpty())
                        loginUserInput = loginUserInput.substring(0, loginUserInput.length() - 1);
                    else if (loginField == 1 && !loginPassInput.isEmpty())
                        loginPassInput = loginPassInput.substring(0, loginPassInput.length() - 1);
                } else if ("CLR".equals(k)) {
                    if (loginField == 0) loginUserInput = "";
                    else if (loginField == 1) loginPassInput = "";
                } else if ("SPACE".equals(k)) {
                    if (loginField == 0 && loginUserInput.length() < 16) loginUserInput += " ";
                } else if ("DONE".equals(k)) {
                    kbOpen = false;
                } else {
                    if (loginField == 0 && loginUserInput.length() < 16) loginUserInput += k;
                    else if (loginField == 1 && loginPassInput.length() < 16) loginPassInput += k;
                }
                return;
            }

            if ("DEL".equals(k)) {
                if (!searchQuery.isEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            } else if ("SPACE".equals(k)) {
                if (searchQuery.length() < 18) searchQuery += " ";
            } else if ("CLR".equals(k)) {
                searchQuery = "";
            } else if ("DONE".equals(k)) {
                kbOpen = false;
                if (searchQuery.isEmpty()) searchExpanded = false;
            } else {
                if (searchQuery.length() < 18) searchQuery += k;
            }
            rebuildGames();
            rebuildStore();
        }

        void runPsPillAction() {
            if (psSel == 0) {
                psMenuOpen = false;
                if (stTarget > 0.5f) stPaused = false;
                else if (preDlOpen) preDlPrimaryAction();
                else if (!storeAppOpen && tab == 0 && selHome == 0) { storeAppOpen = true; storeZone = 2; }
                else if (!storeAppOpen && tab == 0 && selHome > 0 && selHome - 1 < gl.size()) launch(gl.get(selHome - 1));
                else if (tab == 1 && !gl.isEmpty()) launch(gl.get(selLib));
            } else if (psSel == 1) {
                psMenuOpen = false;
                if (stTarget > 0.5f) closeStage();
                else if (loginPageOpen) loginPageOpen = false;
                else if (accPageOpen) accPageOpen = false;
                else if (preDlOpen) preDlOpen = false;
                else if (storeAppOpen) storeAppOpen = false;
                else if (inSetSub) inSetSub = false;
                else zone = 0;
            } else if (psSel == 2) {
                psMenuOpen = false;
                accSel = 0;
                accPageOpen = true;
            } else if (psSel == 3) {
                dispMode = (dispMode + 1) % 4;
                save();
                toast("Display Mode", DISPN[dispMode]);
            } else if (psSel == 4) {
                psMenuOpen = false;
                if (stTarget > 0.5f) { stTarget = 0f; freeViewX = 0f; freeViewY = 0f; }
                chTab(3);
                zone = 1;
                setCat = 4;
                inSetSub = true;
                setSubIdx = 0;
                refreshSys();
            } else if (psSel == 5) {
                spd2 = !spd2;
                save();
                toast("2X Speed", spd2 ? "Enabled" : "Disabled");
            } else if (psSel == 6) {
                psMenuOpen = false;
                capture();
            } else {
                psMenuOpen = false;
                if (stTarget > 0.5f) launch(stGame);
                else { bootTimer = 0f; bootActive = true; }
            }
        }

        void act(int b) {
            if (b == UP || b == DN || b == LT || b == RT || b == L1 || b == R1) playMoveSound();
            if (b == CAP) { capture(); return; }
            if (b == PSBTN) { psMenuOpen = !psMenuOpen; return; }
            if (b == FF) { spd2 = !spd2; save(); toast("2X Speed", spd2 ? "Enabled" : "Disabled"); return; }

            if (psMenuOpen) {
                if (b == LT || b == UP || b == L1) psSel = (psSel + PS_PILLS.length - 1) % PS_PILLS.length;
                else if (b == RT || b == DN || b == R1) psSel = (psSel + 1) % PS_PILLS.length;
                else if (b == CRO) runPsPillAction();
                else if (b == CIR || b == STA) psMenuOpen = false;
                return;
            }

            if (kbOpen) {
                if (b == UP) kbRow = (kbRow + 3) % 4;
                else if (b == DN) kbRow = (kbRow + 1) % 4;
                else if (b == LT) kbCol = (kbCol + 9) % 10;
                else if (b == RT) kbCol = (kbCol + 1) % 10;
                else if (b == CRO) pressKbKey();
                else if (b == SQU) {
                    if (loginPageOpen) {
                        if (loginField == 0 && !loginUserInput.isEmpty())
                            loginUserInput = loginUserInput.substring(0, loginUserInput.length() - 1);
                        else if (loginField == 1 && !loginPassInput.isEmpty())
                            loginPassInput = loginPassInput.substring(0, loginPassInput.length() - 1);
                    } else if (!searchQuery.isEmpty()) {
                        searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                        rebuildGames(); rebuildStore();
                    }
                } else if (b == CIR || b == STA) kbOpen = false;
                return;
            }

            if (loginPageOpen) {
                if (b == UP) loginField = (loginField + 2) % 3;
                else if (b == DN) loginField = (loginField + 1) % 3;
                else if (b == CRO) {
                    if (loginField == 0 || loginField == 1) {
                        kbRow = 1;
                        kbCol = 0;
                        kbOpen = true;
                    } else {
                        submitUsernamePasswordLogin();
                    }
                } else if (b == CIR) loginPageOpen = false;
                return;
            }

            if (accPageOpen) {
                int totalA = accounts.size() + 1;
                if (b == LT || b == UP) accSel = (accSel + totalA - 1) % totalA;
                else if (b == RT || b == DN) accSel = (accSel + 1) % totalA;
                else if (b == TRI && accSel < accounts.size()) {
                    cycleAccountAvatar(accounts.get(accSel));
                } else if (b == CRO) {
                    if (accSel < accounts.size()) {
                        quickSwitchAccount(accounts.get(accSel));
                    } else {
                        loginUserInput = "";
                        loginPassInput = "";
                        loginField = 0;
                        loginPageOpen = true;
                    }
                } else if (b == CIR || b == STA) accPageOpen = false;
                return;
            }

            if (stTarget > 0.5f) { stagePress(b); return; }
            if (viewT) { viewNav(b); return; }
            if (preDlOpen) { preDlNav(b); return; }
            if (storeAppOpen) { storeActNav(b); return; }

            if (b == L1) { chTab(tab - 1); return; }
            if (b == R1) { chTab(tab + 1); return; }
            if (b == SEL) { accSel = 0; accPageOpen = true; return; }
            if (b == STA) { chTab(3); return; }

            if (zone == 0) {
                if (b == LT) chTab(tab - 1);
                else if (b == RT) chTab(tab + 1);
                else if (b == TRI && tab == 0) { accSel = 0; accPageOpen = true; }
                else if (b == TRI && tab == 1) { toggleExpandingSearch(); }
                else if (b == DN || b == CRO) {
                    if (tab == 2 && caps.isEmpty()) return;
                    zone = 1;
                }
                return;
            }

            switch (tab) {
                case 0:
                    int nHome = gl.size() + 1;
                    if (b == TRI) { accSel = 0; accPageOpen = true; }
                    else if (b == LT) { if (selHome > 0) selHome--; }
                    else if (b == RT) { if (selHome < nHome - 1) selHome++; }
                    else if (b == CRO) {
                        if (selHome == 0) {
                            storeAppOpen = true;
                            storeZone = 2;
                            searchExpanded = false;
                            searchQuery = "";
                            rebuildStore();
                        } else {
                            launch(gl.get(selHome - 1));
                        }
                    } else if (b == UP || b == CIR) zone = 0;
                    break;
                case 1:
                    if (b == TRI) { toggleExpandingSearch(); return; }
                    if (gl.isEmpty()) {
                        if (b == CRO) { storeAppOpen = true; storeZone = 2; }
                        else if (b == UP || b == CIR) zone = 0;
                        return;
                    }
                    int cols = 3;
                    if (b == LT && selLib > 0) selLib--;
                    else if (b == RT && selLib < gl.size() - 1) selLib++;
                    else if (b == UP) {
                        if (selLib >= cols) selLib -= cols;
                        else zone = 0;
                    } else if (b == DN && selLib + cols < gl.size()) selLib += cols;
                    else if (b == CRO) launch(gl.get(selLib));
                    else if (b == SQU) {
                        int gi = gl.get(selLib);
                        owned[gi] = false;
                        save();
                        rebuildGames();
                        refreshSys();
                        toast("Removed from Library", GM[gi][0]);
                    } else if (b == CIR) zone = 0;
                    break;
                case 2:
                    if (b == LT && selMedia > 0) selMedia--;
                    else if (b == RT && selMedia < caps.size() - 1) selMedia++;
                    else if (b == CRO && !caps.isEmpty()) { viewI = selMedia; viewT = true; }
                    else if (b == SQU && !caps.isEmpty()) delCap(selMedia);
                    else if (b == UP || b == CIR) zone = 0;
                    break;
                default:
                    settingsNav(b);
            }
        }

        void storeActNav(int b) {
            if (b == TRI) { toggleExpandingSearch(); return; }
            if (storeZone == 0) {
                if (b == CRO) toggleExpandingSearch();
                else if (b == DN) storeZone = 1;
                else if (b == UP || b == CIR) { storeAppOpen = false; searchExpanded = false; searchQuery = ""; rebuildGames(); }
            } else if (storeZone == 1) {
                if (b == LT && storeFilt > 0) { storeFilt--; storeSel = 0; rebuildStore(); }
                else if (b == RT && storeFilt < CATS.length - 1) { storeFilt++; storeSel = 0; rebuildStore(); }
                else if (b == UP) storeZone = 0;
                else if (b == DN && !sl.isEmpty()) storeZone = 2;
                else if (b == CIR) { storeAppOpen = false; searchExpanded = false; searchQuery = ""; rebuildGames(); }
            } else {
                if (b == LT && storeSel > 0) storeSel--;
                else if (b == RT && storeSel < sl.size() - 1) storeSel++;
                else if (b == UP) storeZone = 1;
                else if (b == CRO && !sl.isEmpty()) {
                    preDlGame = sl.get(storeSel);
                    preDlAction = 0;
                    preDlOpen = true;
                } else if (b == CIR) { storeAppOpen = false; searchExpanded = false; searchQuery = ""; rebuildGames(); }
            }
        }

        void preDlNav(int b) {
            if (b == LT || b == UP) preDlAction = (preDlAction + 2) % 3;
            else if (b == RT || b == DN) preDlAction = (preDlAction + 1) % 3;
            else if (b == CRO) {
                if (preDlAction == 0) preDlPrimaryAction();
                else if (preDlAction == 1) preDlSecondaryAction();
                else preDlOpen = false;
            } else if (b == CIR) preDlOpen = false;
        }

        void preDlPrimaryAction() {
            int gi = preDlGame;
            if (owned[gi]) {
                preDlOpen = false;
                storeAppOpen = false;
                launch(gi);
            } else if (dlProg[gi] >= 0f) {
                dlPaused[gi] = !dlPaused[gi];
                toast(dlPaused[gi] ? "Paused" : "Resumed", GM[gi][0]);
            } else {
                dlProg[gi] = 0.02f;
                dlPaused[gi] = false;
                toast("Downloading", GM[gi][0]);
            }
        }

        void preDlSecondaryAction() {
            int gi = preDlGame;
            if (dlProg[gi] >= 0f) {
                dlProg[gi] = -1f;
                dlPaused[gi] = false;
                toast("Cancelled", GM[gi][0]);
            } else if (owned[gi]) {
                owned[gi] = false;
                save();
                rebuildGames();
                refreshSys();
                toast("Removed from Library", GM[gi][0]);
            } else {
                preDlOpen = false;
            }
        }

        void settingsNav(int b) {
            if (!inSetSub) {
                if (b == UP) { if (setCat > 0) setCat--; else zone = 0; }
                else if (b == DN) setCat = Math.min(SET_CAT.length - 1, setCat + 1);
                else if (b == CRO || b == RT) {
                    inSetSub = true;
                    setSubIdx = 0;
                    if (setCat == 4) refreshSys();
                } else if (b == CIR) zone = 0;
            } else {
                int maxRows = (setCat == 4) ? 2 : 3;
                if (b == UP) { if (setSubIdx > 0) setSubIdx--; else inSetSub = false; }
                else if (b == DN) setSubIdx = Math.min(maxRows - 1, setSubIdx + 1);
                else if (b == LT) applySubOption(setCat, setSubIdx, -1);
                else if (b == RT || b == CRO) applySubOption(setCat, setSubIdx, 1);
                else if (b == CIR) inSetSub = false;
            }
        }

        void applySubOption(int cat, int row, int dir) {
            if (cat == 0) {
                if (row == 0) fps = (fps == 60) ? 120 : 60;
                else if (row == 1) dispMode = (dispMode + dir + 4) % 4;
                else glassSheen = !glassSheen;
            } else if (cat == 1) {
                if (row == 0) { theme = (theme + dir + 5) % 5; buildShell(); }
                else if (row == 1) anim = (anim + dir + 3) % 3;
                else large = !large;
            } else if (cat == 2) {
                if (row == 0) { hap = (hap + dir + 3) % 3; vib(); }
                else if (row == 1) deadzone = (deadzone + dir + 3) % 3;
                else invertFreeViewY = !invertFreeViewY;
            } else if (cat == 3) {
                if (row == 0) { accSel = 0; accPageOpen = true; }
                else if (row == 1) cycleAccountAvatar(activeUser);
                else {
                    bootTimer = 0f;
                    bootFade = 0f;
                    bootActive = true;
                }
            } else {
                if (row == 0) refreshSys();
                else {
                    if (resetT > 0f) { doReset(); resetT = 0f; }
                    else { resetT = 3f; toast("Confirm Reset", "Press Cross again in 3s"); }
                }
            }
            save();
        }

        void chTab(int nt) {
            if (nt < 0 || nt >= TABS.length || nt == tab) return;
            slide = (nt > tab ? 1f : -1f) * sw * 0.04f;
            tab = nt;
            zone = 0;
            inSetSub = false;
            searchExpanded = false;
            kbOpen = false;
            searchQuery = "";
            rebuildGames();
            if (tab == 3) refreshSys();
        }

        void viewNav(int b) {
            if (b == CIR) viewT = false;
            else if (b == LT) viewI = Math.max(0, viewI - 1);
            else if (b == RT) viewI = Math.min(caps.size() - 1, viewI + 1);
            else if (b == SQU || b == TRI) {
                delCap(viewI);
                if (caps.isEmpty()) viewT = false;
                else viewI = Math.min(viewI, caps.size() - 1);
            }
            selMedia = Math.max(0, Math.min(caps.size() - 1, viewI));
        }

        void delCap(int i) {
            if (i < 0 || i >= caps.size()) return;
            caps.remove(i);
            String fn = capN.remove(i);
            try { new File(capturesFolder(), fn).delete(); } catch (Throwable ignored) { }
            selMedia = Math.max(0, Math.min(caps.size() - 1, selMedia));
            if (caps.isEmpty()) zone = 0;
            refreshSys();
            toast("Deleted", "Capture removed from storage");
        }

        void doReset() {
            for (int i = 0; i < GM.length; i++) {
                owned[i] = false; played[i] = 0f; best[i] = 0; dlProg[i] = -1f; dlPaused[i] = false;
            }
            for (int i = caps.size() - 1; i >= 0; i--) {
                try { new File(capturesFolder(), capN.get(i)).delete(); } catch (Throwable ignored) { }
            }
            caps.clear(); capN.clear();
            selHome = 0; selLib = 0; selMedia = 0; searchQuery = ""; preDlOpen = false;
            rebuildGames(); rebuildStore(); save(); refreshSys();
            toast("Reset Complete", "Library & captures cleared");
        }

        void capture() {
            try {
                Bitmap bm = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888);
                Canvas cc = new Canvas(bm);
                cc.scale(640f / sw, 360f / sh);
                capturing = true;
                drawScreen(cc);
                capturing = false;
                final String fn = "PSPBOY_" + System.currentTimeMillis() + ".png";
                caps.add(0, bm);
                capN.add(0, fn);
                selMedia = 0;
                final Bitmap fb = bm;
                final File dir = capturesFolder();
                new Thread(new Runnable() {
                    public void run() {
                        try {
                            dir.mkdirs();
                            FileOutputStream fo = new FileOutputStream(new File(dir, fn));
                            fb.compress(Bitmap.CompressFormat.PNG, 100, fo);
                            fo.close();
                        } catch (Throwable ignored) { }
                    }
                }).start();
                refreshSys();
                flash = 1f;
                toast("Saved to Storage", "PSP BOY FILES/Captures/" + fn);
            } catch (Throwable ignored) {
                capturing = false;
            }
        }

        void launch(int gi) {
            if (stTarget > 0.5f) return;
            stGame = gi;
            resolveCoreAndRom(gi);
            try { Systems.Entry se = Systems.byId(GM[gi][1].toLowerCase(Locale.US)); if (se != null && se.supported()) { java.util.List<File> rl = Systems.scan(se); if (!rl.isEmpty()) { android.content.Intent in = new android.content.Intent(MainActivity.this, EmuActivity.class); in.putExtra("sys", se.id); in.putExtra("rom", rl.get(0).getAbsolutePath()); MainActivity.this.startActivity(in); return; } } } catch (Throwable t) { }
            px = sw * 0.2f; py = sh * 0.5f; vx = 0f; vy = 0f;
            freeViewX = 0f; freeViewY = 0f;
            Arrays.fill(ea, false);
            stLives = 3; stScore = 0; stOver = false; stPaused = false;
            spawnT = 0.6f; stTime = 0f; boost = 0f; boostCD = 0f; inv = 0f; hurt = 0f;
            stTarget = 1f; try { stopAmbientMusic(); } catch (Throwable ignored) { }
            if (!activeRomPath.isEmpty()) {
                toast(activeCoreLabel, "ROM: " + activeRomPath);
            }
        }

        void closeStage() {
            stTarget = 0f; try { startAmbientMusic(); } catch (Throwable ignored) { }
            freeViewX = 0f; freeViewY = 0f;
            best[stGame] = Math.max(best[stGame], stScore);
            save();
            rebuildGames();
        }

        void stagePress(int b) {
            if (b == CIR) closeStage();
            else if (b == STA) { if (stOver) launch(stGame); else stPaused = !stPaused; }
            else if (b == CRO) {
                if (stOver) launch(stGame);
                else if (boostCD <= 0f && !stPaused) { boost = 0.35f; inv = Math.max(inv, 0.35f); boostCD = 1.1f; }
            }
        }

        void updateStage(float d0) {
            if (stA < 0.6f || stPaused || stOver || psA > 0.3f) return;
            float spd = spd2 ? 2f : 1f, d = d0 * spd;
            played[stGame] += d0;
            stTime += d;
            float ax = (down[RT] ? 1f : 0f) - (down[LT] ? 1f : 0f) + (Math.abs(lax) > 0.10f ? lax : 0f);
            float ay = (down[DN] ? 1f : 0f) - (down[UP] ? 1f : 0f) + (Math.abs(lay) > 0.10f ? lay : 0f);
            float k = (boost > 0f) ? 1.85f : 1f;
            vx += (ax * sw * 0.44f * k - vx) * Math.min(1f, 11f * d);
            vy += (ay * sh * 0.78f * k - vy) * Math.min(1f, 11f * d);
            px = cl(px + vx * d, 6f * u, sw * 0.72f);
            py = cl(py + vy * d, 16f * u, sh - 12f * u);
            if (boost > 0f) boost -= d;
            if (boostCD > 0f) boostCD -= d;
            if (inv > 0f) inv -= d;
            if (hurt > 0f) hurt -= d;
            int stars = silentAiTier == 0 ? 20 : (silentAiTier == 1 ? 36 : 56);
            for (int i = 0; i < stars; i++) {
                starX[i] -= sw * 0.06f * starS[i] * d * (boost > 0f ? 3.2f : 1f);
                if (starX[i] < 0f) { starX[i] += sw; starY[i] = rnd.nextFloat() * sh; }
            }
            spawnT -= d;
            if (spawnT <= 0f) {
                spawnT = Math.max(0.24f, 0.72f - stTime * 0.006f) * (0.6f + rnd.nextFloat() * 0.8f);
                for (int i = 0; i < 14; i++) {
                    if (!ea[i]) {
                        ea[i] = true; ex[i] = sw + 4f * u;
                        ey[i] = 17f * u + rnd.nextFloat() * (sh - 30f * u);
                        ev[i] = sw * (0.22f + rnd.nextFloat() * 0.18f + stTime * 0.0025f);
                        eh[i] = rnd.nextFloat() < 0.42f;
                        break;
                    }
                }
            }
            for (int i = 0; i < 14; i++) {
                if (!ea[i]) continue;
                ex[i] -= ev[i] * d;
                if (ex[i] < -6f * u) { ea[i] = false; continue; }
                float dx = ex[i] - px, dy = ey[i] - py, rr = (eh[i] ? 2.6f : 2.3f) * u + 2.1f * u;
                if (dx * dx + dy * dy < rr * rr) {
                    ea[i] = false;
                    if (!eh[i]) { stScore++; best[stGame] = Math.max(best[stGame], stScore); }
                    else if (inv <= 0f) {
                        stLives--; inv = 1.2f; hurt = 0.4f;
                        if (stLives <= 0) { stOver = true; best[stGame] = Math.max(best[stGame], stScore); save(); }
                    }
                }
            }
        }

        void drawScreen(Canvas c) {
            drawBackdrop(c);
            c.save();
            c.translate(slide, 0f);
            if (loginPageOpen) drawLoginPage(c);
            else if (accPageOpen) drawAccountSwitchPage(c);
            else if (preDlOpen) drawPreDownloadPage(c);
            else if (storeAppOpen) drawPspStoreApp(c);
            else if (tab == 0) drawGamesHome(c);
            else if (tab == 1) drawLibraryGrid(c);
            else if (tab == 2) drawMedia(c);
            else drawSettings(c);
            c.restore();

            if (!accPageOpen && !loginPageOpen) drawTopBar(c);
            if (viewA > 0.01f) drawViewer(c);

            if (stA > 0.01f) {
                int s2 = c.save();
                float sc = 0.90f + 0.10f * stA;
                c.scale(sc, sc, sw * 0.5f, sh * 0.5f);
                drawStage(c);
                c.restoreToCount(s2);
            }

            if (psA > 0.01f) drawPsRoundPills(c);
            if (kbAnim > 0.01f) drawMiniKeyboard(c);
            if (bootActive || bootFade > 0.01f) drawTwentySecondBootSequence(c);

            if (!capturing) {
                if (toastA > 0.01f) drawToast(c);
                if (flash > 0.01f) c.drawRect(0f, 0f, sw, sh, F(al(W_HI, flash * 0.55f)));
            }
        }

        void seedBootParticles() {
            if (bootSeeded || sw <= 1f || sh <= 1f) return;
            bootSeeded = true;
            for (int i = 0; i < 56; i++) {
                bPx[i] = rnd.nextFloat() * sw;
                bPy[i] = rnd.nextFloat() * sh;
                bPs[i] = 0.30f + rnd.nextFloat() * 0.95f;
                bPr[i] = (0.35f + rnd.nextFloat() * 1.5f) * u;
            }
        }

        void drawSharedParticleBackdrop(Canvas c, float alpha, float phaseT) {
            seedBootParticles();
            c.drawRect(0f, 0f, sw, sh, F(al(B_BG, alpha)));
            c.drawRect(0f, 0f, sw, sh, SH(new RadialGradient(sw * 0.16f, sh * 0.08f, sw * 0.65f,
                    new int[]{al(0xFF282D37, 0.55f * alpha), 0x00000000}, new float[]{0f, 1f}, CL)));

            S(al(W_HI, 0.18f * alpha), 0.36f * u);
            for (int wv = 0; wv < 3; wv++) {
                pt.reset();
                float baseWy = sh * (0.46f + wv * 0.08f);
                for (int seg = 0; seg <= 24; seg++) {
                    float fx = (seg / 24f) * sw;
                    float fy = baseWy + (float) Math.sin(fx * 0.015f + phaseT * 2.1f + wv * 0.9f) * (5.2f * u)
                            - (fx / sw) * 6f * u;
                    if (seg == 0) pt.moveTo(fx, fy); else pt.lineTo(fx, fy);
                }
                c.drawPath(pt, p);
            }

            for (int i = 0; i < 56; i++) {
                float px0 = (bPx[i] + phaseT * 9.5f * u * bPs[i]) % sw;
                float py0 = bPy[i] + (float) Math.sin(phaseT * 1.5f + i) * 2.2f * u;
                c.drawCircle(px0, py0, bPr[i], F(al(i % 2 == 0 ? W_HI : W_MID, (0.20f + 0.40f * bPs[i]) * alpha)));
            }
        }

        void drawTwentySecondBootSequence(Canvas c) {
            float prog = cl(bootTimer / Math.max(1f, bootDuration));
            float a = bootActive ? 1f : cl(bootFade);
            if (a <= 0.01f) return;

            if (prog < 0.25f) {
                float p1 = cl(prog / 0.25f);
                float emA = cl(p1 < 0.25f ? p1 / 0.25f : (p1 > 0.8f ? (1f - p1) / 0.2f : 1f)) * a;
                c.drawRect(0f, 0f, sw, sh, F(al(B_BG, a)));
                float cy0 = sh * 0.5f;
                c.drawCircle(sw * 0.5f, cy0, (10.0f + p1 * 1.5f) * u, S(al(W_HI, 0.78f * emA), 0.45f * u));
                txt(c, "PSP BOY", sw * 0.5f, cy0 + 2.2f * u, 6.2f * u, al(W_HI, emA), true, 1);
            } else if (prog < 0.55f) {
                float pMid = cl((prog - 0.25f) / 0.30f);
                c.drawRect(0f, 0f, sw, sh, F(al(B_BG, a)));
                float cx0 = sw * 0.5f, cy0 = sh * 0.5f;
                c.drawRect(0f, 0f, sw, sh, SH(new RadialGradient(cx0, cy0, sw * (0.20f + 0.38f * pMid),
                        new int[]{al(W_HI, 0.26f * a), 0x00000000}, new float[]{0f, 1f}, CL)));
                for (int i = 0; i < 28; i++) {
                    double ang = pMid * 6.283 + i * (Math.PI * 2.0 / 28.0);
                    float rad = (3.5f + i * 0.82f) * u * (0.55f + 0.55f * pMid);
                    float bx = cx0 + (float) Math.cos(ang) * rad;
                    float by = cy0 + (float) Math.sin(ang) * rad * 0.72f;
                    c.drawCircle(bx, by, (0.6f + (i % 3) * 0.45f) * u, F(al(W_HI, 0.78f * a)));
                }
            } else {
                float p2 = cl((prog - 0.55f) / 0.45f);
                drawSharedParticleBackdrop(c, a, bootTimer);
                float bw = sw * 0.44f, bh = 1.25f * u;
                float bx = (sw - bw) * 0.5f, by = sh * 0.52f;
                rf3.set(bx, by, bx + bw, by + bh);
                c.drawRoundRect(rf3, bh * 0.5f, bh * 0.5f, F(al(0x33FFFFFF, a)));
                rf2.set(bx, by, bx + bw * p2, by + bh);
                c.drawRoundRect(rf2, bh * 0.5f, bh * 0.5f, F(al(W_HI, a)));
            }
            txt(c, "Press Cross to skip", sw * 0.5f, sh * 0.88f, 2.2f * u, al(W_DIM, a), false, 1);
        }

        void drawAccountSwitchPage(Canvas c) {
            drawSharedParticleBackdrop(c, 1f, ambientTime);

            txt(c, "Switch Account", sw * 0.5f, 20f * u, 5.4f * u, W_HI, true, 1);
            txt(c, "Choose an account to sign in  \u00B7  Triangle changes profile picture",
                    sw * 0.5f, 25.5f * u, 2.55f * u, W_MID, false, 1);

            int totalA = accounts.size() + 1;
            float orbR = 7.4f * u, gap = 5.6f * u;
            float rowW = totalA * (orbR * 2f) + (totalA - 1) * gap;
            float startX = sw * 0.5f - rowW * 0.5f + orbR;
            float cy = 48f * u;

            for (int i = 0; i < totalA; i++) {
                float cx = startX + i * (orbR * 2f + gap);
                boolean foc = (i == accSel);
                float r = orbR * (foc ? 1.12f : 0.96f);

                if (foc) c.drawCircle(cx, cy, r + 1.4f * u, S(W_HI, 0.5f * u));

                if (i < accounts.size()) {
                    String uName = accounts.get(i);
                    int avIdx = getAccountAvatarIdx(uName) % AVATAR_COLS.length;
                    int avCol = AVATAR_COLS[avIdx];
                    Bitmap avBm = loadAccountAvatarBitmap(uName);
                    c.drawCircle(cx, cy, r, F(avCol));
                    if (avBm != null) {
                        c.save();
                        pt2.reset();
                        pt2.addCircle(cx, cy, r * 0.95f, Path.Direction.CW);
                        c.clipPath(pt2);
                        rf2.set(cx - r, cy - r, cx + r, cy + r);
                        c.drawBitmap(avBm, null, rf2, bp);
                        c.restore();
                    } else {
                        String init = uName.substring(0, Math.min(2, uName.length())).toUpperCase(Locale.US);
                        txt(c, init, cx, cy + 1.5f * u, 4.0f * u, W_HI, true, 1);
                    }
                    c.drawCircle(cx, cy, r, S(W_HI, 0.35f * u));
                    String sub = uName + (uName.equals(activeUser) ? " [Active]" : "");
                    txt(c, fit(sub, 2.3f * u, foc, orbR * 2.5f), cx, cy + r + 5.0f * u,
                            2.3f * u, foc ? W_HI : W_MID, foc, 1);
                } else {
                    c.drawCircle(cx, cy, r, F(B_CARD));
                    c.drawCircle(cx, cy, r, S(W_HI, 0.45f * u));
                    txt(c, "+", cx, cy + 2.2f * u, 5.6f * u, W_HI, false, 1);
                    txt(c, "Add / Login", cx, cy + r + 5.0f * u, 2.3f * u, foc ? W_HI : W_MID, foc, 1);
                }
            }

            float cueX = 8f * u;
            cueX = cue(c, CRO, "Select Account", cueX, 94.5f * u);
            cueX = cue(c, TRI, "Profile Picture", cueX, 94.5f * u);
            cue(c, CIR, "Back", cueX, 94.5f * u);
        }

        void drawLoginPage(Canvas c) {
            drawSharedParticleBackdrop(c, 1f, ambientTime);

            txt(c, "Account Sign In", sw * 0.5f, 19f * u, 5.0f * u, W_HI, true, 1);
            txt(c, "Enter username and password to add or sign into your account",
                    sw * 0.5f, 24.5f * u, 2.5f * u, W_MID, false, 1);

            String[] labels = {"Username", "Password", "Sign In & Save Account"};
            String maskPass = loginPassInput.isEmpty() ? "(Optional)" : new String(new char[loginPassInput.length()]).replace('\0', '*');
            String[] vals = {loginUserInput.isEmpty() ? "Enter username" : loginUserInput, maskPass, "Confirm"};

            for (int i = 0; i < 3; i++) {
                float y = 31f * u + i * 14.5f * u;
                boolean foc = (i == loginField);
                rf3.set(14f * u, y, sw - 14f * u, y + 11.5f * u);
                c.drawRoundRect(rf3, 2.2f * u, 2.2f * u, F(foc ? 0x33FFFFFF : 0x16FFFFFF));
                c.drawRoundRect(rf3, 2.2f * u, 2.2f * u, S(foc ? W_HI : 0x44FFFFFF, (foc ? 0.6f : 0.35f) * u));
                txt(c, labels[i], 18f * u, y + 4.8f * u, 2.8f * u, foc ? W_HI : W_MID, foc, 0);
                txt(c, vals[i], sw - 18f * u, y + 7.2f * u, 3.0f * u, W_HI, true, 2);
            }

            float cueX = 8f * u;
            cueX = cue(c, CRO, "Edit / Submit", cueX, 94.5f * u);
            cue(c, CIR, "Back", cueX, 94.5f * u);
        }

        void drawBackdrop(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, SH(lg(0f, 0f, sw, sh, 0xFF14171D, B_BG)));
        }

        void glyph(Canvas c, int b, float cx, float cy, float r, int col) {
            S(col, r * 0.26f);
            switch (b) {
                case CIR: c.drawCircle(cx, cy, r * 0.78f, p); break;
                case CRO:
                    c.drawLine(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f, p);
                    c.drawLine(cx + r * 0.7f, cy - r * 0.7f, cx - r * 0.7f, cy + r * 0.7f, p);
                    break;
                case SQU: c.drawRoundRect(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f, r * 0.12f, r * 0.12f, p); break;
                default:
                    pt2.reset();
                    pt2.moveTo(cx, cy - r * 0.85f); pt2.lineTo(cx + r * 0.8f, cy + r * 0.62f);
                    pt2.lineTo(cx - r * 0.8f, cy + r * 0.62f); pt2.close();
                    c.drawPath(pt2, p);
            }
        }

        float cue(Canvas c, int b, String label, float x, float y) {
            float r = 1.8f * u;
            c.drawCircle(x + r, y - 0.95f * u, r, F(0x24FFFFFF));
            glyph(c, b, x + r, y - 0.95f * u, r * 0.62f, W_HI);
            txt(c, label, x + r * 2f + 1.1f * u, y, 2.75f * u, W_MID, false, 0);
            return x + r * 2f + 1.1f * u + tw(label, 2.75f * u, false) + 3.2f * u;
        }

        void drawTopBar(Canvas c) {
            float x = 7f * u, y = 8.6f * u;
            for (int i = 0; i < TABS.length; i++) {
                boolean activeTab = (i == tab && !storeAppOpen && !preDlOpen);
                tabF[i] = activeTab ? 1f : 0f;
                float size = (3.3f + 0.3f * tabF[i]) * u;
                txt(c, TABS[i], x, y, size, activeTab ? W_HI : W_DIM, activeTab, 0);
                tabL[i] = x;
                tabW[i] = tw(TABS[i], size, activeTab);
                x += tabW[i] + 4.8f * u;
            }
            ulX = sm(ulX == 0f ? tabL[tab] : ulX, tabL[tab], 24f);
            ulW = sm(ulW == 0f ? tabW[tab] : ulW, tabW[tab], 24f);
            rf3.set(ulX, y + 1.8f * u, ulX + ulW, y + 2.3f * u);
            c.drawRoundRect(rf3, 0.25f * u, 0.25f * u, F(al(W_HI, (zone == 0 && !storeAppOpen && !preDlOpen) ? 1f : 0.40f)));

            if ((tab == 1 || storeAppOpen) && !preDlOpen) {
                drawRoundSearchGlass(c, sw * 0.54f, 7.1f * u);
            }

            String accChip = activeUser + " [Tri]";
            float chipW = tw(accChip, 2.5f * u, true) + 4.4f * u;
            float chipX = sw - 7f * u - chipW;
            rf3.set(chipX, 4.4f * u, chipX + chipW, 9.8f * u);
            c.drawRoundRect(rf3, 2.7f * u, 2.7f * u, F(0x26FFFFFF));
            c.drawRoundRect(rf3, 2.7f * u, 2.7f * u, S(W_HI, 0.35f * u));
            txt(c, accChip, chipX + chipW * 0.5f, 8.0f * u, 2.5f * u, W_HI, true, 1);

            txt(c, measFps + " FPS \u00B7 " + clockS + " \u00B7 " + batt + "%",
                    chipX - 2.6f * u, y, 2.55f * u, W_MID, false, 2);
        }

        void drawRoundSearchGlass(Canvas c, float cx, float cy) {
            float r = 2.8f * u;
            float expW = 24f * u * searchExpandA;
            rf3.set(cx - r, cy - r, cx + r + expW, cy + r);
            c.drawRoundRect(rf3, r, r, F(searchExpanded ? 0x38FFFFFF : 0x00000000));
            c.drawRoundRect(rf3, r, r, S(W_HI, 0.38f * u));

            c.drawCircle(cx - 0.3f * u, cy - 0.3f * u, 1.05f * u, S(W_HI, 0.35f * u));
            c.drawLine(cx + 0.45f * u, cy + 0.45f * u, cx + 1.35f * u, cy + 1.35f * u, S(W_HI, 0.38f * u));

            if (searchExpandA > 0.25f) {
                String q = searchQuery.isEmpty() ? "Search..." : searchQuery;
                txt(c, fit(q, 2.25f * u, false, expW - 2.6f * u), cx + r + 0.6f * u, cy + 0.8f * u,
                        2.25f * u, searchQuery.isEmpty() ? W_DIM : W_HI, false, 0);
            }
        }

        void drawGamesHome(Canvas c) {
            int n = gl.size() + 1;
            selHome = clInt(selHome, 0, n - 1);
            float baseY = 56f * u, th = 27f * u, gap = 3.8f * u, pad = 7f * u;
            float tgt = Math.max(0f, selHome * (th + gap) - sw * 0.25f);
            scrHome = sm(scrHome, tgt, 16f);
            float x = pad - scrHome;

            for (int i = 0; i < n; i++) {
                boolean focused = (zone == 1 && i == selHome);
                float f = focused ? 1f : (i == selHome ? 0.45f : 0f);
                float w = th * (1f + 0.13f * f), h = th * (1f + 0.13f * f);
                float top = baseY - h - 0.9f * u * f;
                rf.set(x, top, x + w, top + h);

                if (i == 0) {
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, SH(lg(rf.left, rf.top, rf.right, rf.bottom, 0xFF2B303C, 0xFF0E1015)));
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, S(focused ? W_HI : 0x66FFFFFF, (focused ? 0.7f : 0.38f) * u));
                    rf2.set(rf.left + 1.6f * u, rf.top + 1.6f * u, rf.right - 1.6f * u, rf.top + h * 0.56f);
                    c.drawRoundRect(rf2, 1.8f * u, 1.8f * u, F(0x24FFFFFF));
                    if (storeCover == null && !coverTried) { coverTried = true; try { String[] cn = {"store_cover.png", "store_logo.png"}; for (String q : cn) { File cf = new File("/storage/emulated/0/PSP BOY FILES/" + q); if (cf.exists()) { storeCover = android.graphics.BitmapFactory.decodeFile(cf.getAbsolutePath()); if (storeCover != null) break; } } } catch (Throwable ig) { } }
if (storeCover != null) { c.drawBitmap(storeCover, null, rf2, logoPaint); } else { storeCover = makeStoreCover(); c.drawBitmap(storeCover, null, rf2, logoPaint); }
                    
                    txt(c, "PSP Store", rf.left + 2.0f * u, rf.bottom - 2.6f * u, 3.2f * u, W_HI, true, 0);
                } else {
                    int gi = gl.get(i - 1);
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, SH(lg(rf.left, rf.top, rf.right, rf.bottom, 0xFF282C36, 0xFF101216)));
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, S(focused ? W_HI : 0x44FFFFFF, (focused ? 0.65f : 0.35f) * u));
                    txt(c, GM[gi][1], rf.left + 2.0f * u, rf.top + 4.4f * u, 2.1f * u, W_MID, true, 0);
                    txt(c, fit(GM[gi][0], 3.0f * u, true, w - 3.6f * u), rf.left + 2.0f * u, rf.bottom - 2.6f * u, 3.0f * u, W_HI, true, 0);
                }
                x += w + gap;
            }

            if (selHome == 0) {
                txt(c, "PSP Store", 7f * u, 68.0f * u, 6.0f * u, W_HI, true, 0);
                txt(c, gl.isEmpty() ? "Library is empty — open PSP Store to download games"
                        : gl.size() + " downloaded games in " + activeUser + "'s Library", 7f * u, 74.2f * u, 2.85f * u, W_MID, false, 0);
            } else {
                int gi = gl.get(selHome - 1);
                txt(c, GM[gi][0], 7f * u, 68.0f * u, 6.0f * u, W_HI, true, 0);
                txt(c, GM[gi][1] + "  \u00B7  " + GM[gi][2] + "  \u00B7  Best " + best[gi] + "  \u00B7  " + activeUser,
                        7f * u, 74.2f * u, 2.85f * u, W_MID, false, 0);
            }
            float cx = 7f * u;
            cx = cue(c, CRO, selHome == 0 ? "Open PSP Store" : "Play", cx, 94.5f * u);
            cue(c, TRI, "Switch Account", cx, 94.5f * u);
        }

        void drawLibraryGrid(Canvas c) {
            if (gl.isEmpty()) {
                txt(c, activeUser + "'s Library is Empty", sw * 0.5f, 44f * u, 4.8f * u, W_HI, true, 1);
                txt(c, "Download games from PSP Store to populate your 3-column library",
                        sw * 0.5f, 51f * u, 2.7f * u, W_DIM, false, 1);
                cue(c, CRO, "Open PSP Store", sw * 0.5f - 14f * u, 62f * u);
                return;
            }

            selLib = clInt(selLib, 0, gl.size() - 1);
            int cols = 3;
            int selRow = selLib / cols;
            float padX = 7f * u, gapX = 3.6f * u, gapY = 3.4f * u;
            float availW = Math.max(60f * u, sw - padX * 2f - gapX * 2f);
            float cardW = availW / 3f;
            float cardH = 26.5f * u;

            scrLibY = sm(scrLibY, Math.max(0f, selRow * (cardH + gapY) - cardH * 0.5f), 14f);

            float clipL = padX - 1f * u;
            float clipT = 14.5f * u;
            float clipR = Math.max(clipL + 10f, sw - padX + 1f * u);
            float clipB = Math.max(clipT + 10f, sh - 10.5f * u);

            c.save();
            c.clipRect(clipL, clipT, clipR, clipB);
            for (int i = 0; i < gl.size(); i++) {
                int r = i / cols;
                int col = i % cols;
                float x = padX + col * (cardW + gapX);
                float y = 16.5f * u + r * (cardH + gapY) - scrLibY;
                if (y + cardH < clipT || y > clipB) continue;

                int gi = gl.get(i);
                boolean foc = (zone == 1 && i == selLib);
                rf.set(x, y, x + cardW, y + cardH);
                if (foc) rf.inset(-0.5f * u, -0.5f * u);

                c.drawRoundRect(rf, 2.4f * u, 2.4f * u, SH(lg(rf.left, rf.top, rf.right, rf.bottom, 0xFF282C36, 0xFF101216)));
                c.drawRoundRect(rf, 2.4f * u, 2.4f * u, S(foc ? W_HI : 0x44FFFFFF, (foc ? 0.65f : 0.35f) * u));

                txt(c, GM[gi][1] + "  \u00B7  " + GM[gi][2], rf.left + 2.0f * u, rf.top + 4.4f * u, 2.1f * u, W_MID, true, 0);
                txt(c, fit(GM[gi][0], 3.1f * u, true, cardW - 4.0f * u), rf.left + 2.0f * u, rf.bottom - 5.4f * u, 3.1f * u, W_HI, true, 0);
                txt(c, "In Library  \u00B7  Best " + best[gi], rf.left + 2.0f * u, rf.bottom - 2.2f * u, 2.15f * u, W_DIM, false, 0);
            }
            c.restore();

            float cx = 7f * u;
            cx = cue(c, CRO, "Play", cx, 94.5f * u);
            cx = cue(c, TRI, "Search", cx, 94.5f * u);
            cue(c, SQU, "Delete", cx, 94.5f * u);
        }

        void drawPspStoreApp(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(B_BG));
            if (storeLogo == null && !logoTried) { logoTried = true; try { File lf = new File("/storage/emulated/0/PSP BOY FILES/store_logo.png"); if (lf.exists()) storeLogo = android.graphics.BitmapFactory.decodeFile(lf.getAbsolutePath()); } catch (Throwable ig) { } }
if (storeLogo != null) { float lh = 4.6f * u; float lw = lh * storeLogo.getWidth() / storeLogo.getHeight(); c.drawBitmap(storeLogo, null, new android.graphics.RectF(7f * u, 16.5f * u - lh * 0.8f, 7f * u + lw, 16.5f * u + lh * 0.2f), logoPaint); } else { txt(c, "PSP STORE", 7f * u, 16.5f * u, 3.6f * u, W_HI, true, 0); }

            float px0 = 7f * u, py0 = 20.5f * u, ph2 = 5.0f * u;
            for (int i = 0; i < CATS.length; i++) {
                float w = tw(CATS[i], 2.7f * u, false) + 5.0f * u;
                boolean sel = (i == storeFilt);
                boolean foc = (storeZone == 1 && sel);
                rf3.set(px0, py0, px0 + w, py0 + ph2);
                c.drawRoundRect(rf3, ph2 * 0.5f, ph2 * 0.5f, F(sel ? W_HI : 0x00000000));
                if (foc) c.drawRoundRect(rf3, ph2 * 0.5f, ph2 * 0.5f, S(W_HI, 0.55f * u));
                txt(c, CATS[i], px0 + w * 0.5f, py0 + 3.4f * u, 2.7f * u, sel ? B_BG : W_MID, sel, 1);
                px0 += w + 2.2f * u;
            }

            if (sl.isEmpty()) {
                txt(c, "No matching titles in PSP Store", sw * 0.5f, 52f * u, 3.8f * u, W_DIM, false, 1);
            } else {
                storeSel = clInt(storeSel, 0, sl.size() - 1);
                float baseY = 63f * u, th = 31f * u, gap = 3.6f * u;
                scrStore = sm(scrStore, Math.max(0f, storeSel * (th * 1.15f + gap) - sw * 0.22f), 16f);
                float x = 7f * u - scrStore;
                for (int i = 0; i < sl.size(); i++) {
                    int gi = sl.get(i);
                    boolean foc = (storeZone == 2 && i == storeSel);
                    float w = (i == 0 ? th * 1.55f : th * 1.12f) * (foc ? 1.08f : 1f);
                    float h = th * (foc ? 1.08f : 1f);
                    float top = baseY - h;
                    rf.set(x, top, x + w, top + h);
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, SH(lg(rf.left, rf.top, rf.right, rf.bottom, 0xFF282C36, 0xFF101216)));
                    c.drawRoundRect(rf, 2.6f * u, 2.6f * u, S(foc ? W_HI : 0x44FFFFFF, (foc ? 0.65f : 0.35f) * u));
                    txt(c, (i == 0 ? "FEATURED \u00B7 " : "") + GM[gi][1], rf.left + 2.0f * u, rf.top + 4.4f * u, 2.15f * u, W_MID, true, 0);
                    txt(c, GM[gi][0], rf.left + 2.0f * u, rf.bottom - 5.4f * u, 3.1f * u, W_HI, true, 0);
                    String st = owned[gi] ? "IN LIBRARY" : (dlProg[gi] >= 0f ? (int) (dlProg[gi] * 100f) + "%" : "FREE \u00B7 " + GM[gi][3] + " MB");
                    txt(c, st, rf.left + 2.0f * u, rf.bottom - 2.1f * u, 2.25f * u, owned[gi] ? W_HI : W_MID, true, 0);
                    if (dlProg[gi] >= 0f) {
                        c.drawRect(rf.left, rf.bottom - 1.0f * u, rf.left + rf.width() * dlProg[gi], rf.bottom, F(W_HI));
                    }
                    x += w + gap;
                }
                int cur = sl.get(storeSel);
                txt(c, GM[cur][0] + "  (" + GM[cur][1] + " \u00B7 Rating " + GM[cur][4] + "/5)", 7f * u, 72.8f * u, 4.2f * u, W_HI, true, 0);
            }

            float cx = 7f * u;
            cx = cue(c, CRO, "Details / Download", cx, 94.5f * u);
            cx = cue(c, TRI, "Search", cx, 94.5f * u);
            cue(c, CIR, "Exit Store", cx, 94.5f * u);
        }

        void drawPreDownloadPage(Canvas c) {
            int gi = clInt(preDlGame, 0, GM.length - 1);
            c.drawRect(0f, 0f, sw, sh, SH(lg(0f, 0f, sw, sh, 0xFF1A1D24, B_BG)));

            rf.set(7f * u, 16f * u, 35f * u, 52f * u);
            c.drawRoundRect(rf, 2.6f * u, 2.6f * u, SH(lg(rf.left, rf.top, rf.right, rf.bottom, 0xFF282C36, 0xFF101216)));
            c.drawRoundRect(rf, 2.6f * u, 2.6f * u, S(0x66FFFFFF, 0.35f * u));
            txt(c, GM[gi][1], rf.left + 2.0f * u, rf.top + 4.8f * u, 2.5f * u, W_MID, true, 0);
            txt(c, GM[gi][3] + " MB", rf.left + 2.0f * u, rf.bottom - 2.4f * u, 2.5f * u, W_HI, true, 0);

            float tx = 39f * u;
            txt(c, GM[gi][0], tx, 22f * u, 5.4f * u, W_HI, true, 0);
            txt(c, "System: " + GM[gi][1] + "  \u00B7  Genre: " + GM[gi][2] + "  \u00B7  Rating: " + GM[gi][4] + "/5",
                    tx, 27.6f * u, 2.7f * u, W_MID, true, 0);
            txt(c, fit(GM[gi][5], 2.6f * u, false, sw - tx - 7f * u), tx, 34.6f * u, 2.6f * u, W_HI, false, 0);
            txt(c, "Status: " + (owned[gi] ? "In Library (" + activeUser + ")" : "Available to download"),
                    tx, 41.6f * u, 2.45f * u, W_DIM, false, 0);

            if (dlProg[gi] >= 0f) {
                float pBarW = sw - 14f * u;
                rf3.set(7f * u, 56f * u, 7f * u + pBarW, 60.5f * u);
                c.drawRoundRect(rf3, 2f * u, 2f * u, F(0x28FFFFFF));
                rf2.set(7f * u, 56f * u, 7f * u + pBarW * cl(dlProg[gi]), 60.5f * u);
                c.drawRoundRect(rf2, 2f * u, 2f * u, F(dlPaused[gi] ? W_DIM : W_HI));
                String pTxt = (dlPaused[gi] ? "Paused at " : "Downloading ") + (int) (cl(dlProg[gi]) * 100f) + "%";
                txt(c, pTxt, 7f * u, 65.5f * u, 2.8f * u, W_HI, true, 0);
            }

            String act0 = owned[gi] ? "Play Now" : (dlProg[gi] >= 0f ? (dlPaused[gi] ? "Resume" : "Pause") : "Download");
            String act1 = (dlProg[gi] >= 0f) ? "Cancel" : (owned[gi] ? "Remove" : "Store");
            String act2 = "Back";
            String[] btns = {act0, act1, act2};
            float bx = 7f * u, by = 71f * u, bh = 8.2f * u;
            for (int i = 0; i < 3; i++) {
                float bw = Math.max(22f * u, tw(btns[i], 3.0f * u, true) + 7f * u);
                boolean foc = (i == preDlAction);
                rf3.set(bx, by, bx + bw, by + bh);
                c.drawRoundRect(rf3, bh * 0.5f, bh * 0.5f, F(foc ? W_HI : 0x00000000));
                c.drawRoundRect(rf3, bh * 0.5f, bh * 0.5f, S(foc ? W_HI : 0x44FFFFFF, 0.45f * u));
                txt(c, btns[i], bx + bw * 0.5f, by + 5.1f * u, 3.0f * u, foc ? B_BG : W_HI, foc, 1);
                bx += bw + 3.4f * u;
            }

            cue(c, CIR, "Back to PSP Store", 7f * u, 94.5f * u);
        }

        void drawMedia(Canvas c) {
            if (caps.isEmpty()) {
                txt(c, "No Captures Yet", sw * 0.5f, 46f * u, 4.8f * u, W_HI, true, 1);
                txt(c, "Press CAP to save PNG captures directly to PSP BOY FILES/Captures", sw * 0.5f, 53f * u, 2.7f * u, W_DIM, false, 1);
                return;
            }
            selMedia = clInt(selMedia, 0, caps.size() - 1);
            float baseY = 58f * u, th = 26f * u, cw = th * 1.75f, gap = 3.6f * u;
            scrMedia = sm(scrMedia, Math.max(0f, selMedia * (cw + gap) - sw * 0.25f), 16f);
            float x = 7f * u - scrMedia;
            for (int i = 0; i < caps.size(); i++) {
                boolean foc = (zone == 1 && i == selMedia);
                rf.set(x, baseY - th, x + cw, baseY);
                c.drawBitmap(caps.get(i), null, rf, bp);
                c.drawRoundRect(rf, 2.2f * u, 2.2f * u, S(foc ? W_HI : 0x44FFFFFF, (foc ? 0.65f : 0.35f) * u));
                x += cw + gap;
            }
            txt(c, "Capture #" + (caps.size() - selMedia) + " of " + caps.size() + "  \u00B7  Saved in Storage", 7f * u, 69f * u, 4.0f * u, W_HI, true, 0);
            float cx = 7f * u;
            cx = cue(c, CRO, "View", cx, 94.5f * u);
            cx = cue(c, SQU, "Delete", cx, 94.5f * u);
            cue(c, CIR, "Tabs", cx, 94.5f * u);
        }

        void drawSettings(Canvas c) {
            if (inSetSub && setCat == 4 && setSubIdx == 0) {
                drawStorageBreakdownSubpage(c);
                return;
            }

            c.save();
            c.clipRect(7f * u, 15.5f * u, Math.max(20f * u, sw - 7f * u), Math.max(24f * u, sh - 10.5f * u));
            float rh = 14.8f * u;
            if (!inSetSub) {
                for (int i = 0; i < SET_CAT.length; i++) {
                    float y = 16.5f * u + (i - setScroll) * rh;
                    if (y < 10f * u || y > sh - 6f * u) continue;
                    float f = rowF[i];
                    rf3.set(9f * u, y, sw - 9f * u, y + rh - 2.8f * u);
                    c.drawRoundRect(rf3, 2.8f * u, 2.8f * u, F(mix(0x12FFFFFF, 0x26FFFFFF, f)));
                    if (f > 0.02f) c.drawRoundRect(rf3, 2.8f * u, 2.8f * u, S(al(W_HI, f), 0.45f * u));
                    txt(c, SET_CAT[i], 13f * u, y + 4.9f * u, 3.4f * u, W_HI, f > 0.5f, 0);
                    txt(c, SET_SUB[i], 13f * u, y + 9.0f * u, 2.35f * u, W_DIM, false, 0);
                    txt(c, ">", sw - 13f * u, y + 6.8f * u, 3.5f * u, f > 0.5f ? W_HI : W_DIM, true, 2);
                }
            } else {
                txt(c, SET_CAT[setCat], 9f * u, 19.5f * u, 3.8f * u, W_HI, true, 0);
                String[][] rows = getSubRows(setCat);
                for (int i = 0; i < rows.length; i++) {
                    float y = 23.5f * u + i * 15.6f * u;
                    boolean foc = (i == setSubIdx);
                    rf3.set(9f * u, y, sw - 9f * u, y + 13.0f * u);
                    c.drawRoundRect(rf3, 2.8f * u, 2.8f * u, F(foc ? 0x28FFFFFF : 0x12FFFFFF));
                    if (foc) c.drawRoundRect(rf3, 2.8f * u, 2.8f * u, S(W_HI, 0.5f * u));
                    txt(c, rows[i][0], 13f * u, y + 5.0f * u, 3.3f * u, W_HI, foc, 0);
                    txt(c, rows[i][1], 13f * u, y + 9.2f * u, 2.3f * u, W_DIM, false, 0);
                    txt(c, rows[i][2], sw - 13f * u, y + 7.0f * u, 3.0f * u, foc ? W_HI : W_MID, true, 2);
                }
            }
            c.restore();
            float cx = 9f * u;
            cx = cue(c, CRO, inSetSub ? "Select / Toggle" : "Open Subpage", cx, 94.5f * u);
            cue(c, CIR, inSetSub ? "Categories" : "Tabs", cx, 94.5f * u);
        }

        void drawStorageBreakdownSubpage(Canvas c) {
            txt(c, "CONSOLE STORAGE & DOWNLOADED GAMES", 8f * u, 18.5f * u, 3.5f * u, W_HI, true, 0);
            txt(c, stoS, 8f * u, 22.8f * u, 2.4f * u, W_MID, false, 0);

            int[] counts = new int[PLATFORMS.length];
            int totalDl = 0;
            for (int i = 0; i < GM.length; i++) {
                if (!owned[i]) continue;
                totalDl++;
                for (int k = 0; k < PLATFORMS.length; k++) {
                    if (PLATFORMS[k].equals(GM[i][1])) counts[k]++;
                }
            }

            float rCx = 27f * u, rCy = 54f * u, ringR = 16.5f * u, strokeW = 4.2f * u;
            rf.set(rCx - ringR, rCy - ringR, rCx + ringR, rCy + ringR);
            c.drawCircle(rCx, rCy, ringR, S(0x00000000, strokeW));

            if (totalDl > 0) {
                float startAng = -90f + (float) Math.sin(ringAnim) * 6f;
                for (int k = 0; k < PLATFORMS.length; k++) {
                    if (counts[k] == 0) continue;
                    float sweep = (counts[k] / (float) totalDl) * 360f;
                    S(PLAT_COLS[k], strokeW);
                    c.drawArc(rf, startAng, Math.max(4f, sweep - 3f), false, p);
                    startAng += sweep;
                }
            }

            float pulseR = ringR - 4.4f * u + (float) Math.sin(ringAnim * 2f) * 0.4f * u;
            c.drawCircle(rCx, rCy, pulseR, S(0x55FFFFFF, 0.35f * u));
            txt(c, String.valueOf(totalDl), rCx, rCy + 1.4f * u, 5.4f * u, W_HI, true, 1);
            txt(c, totalDl == 1 ? "Game" : "Games", rCx, rCy + 5.2f * u, 2.2f * u, W_DIM, false, 1);

            float lx = 50f * u, ly = 31f * u;
            for (int k = 0; k < PLATFORMS.length; k++) {
                c.drawCircle(lx + 1.2f * u, ly - 0.9f * u, 1.1f * u, F(PLAT_COLS[k]));
                String line = counts[k] + " " + PLATFORMS[k] + (counts[k] == 1 ? " game" : " games");
                txt(c, line, lx + 3.6f * u, ly, 2.75f * u, counts[k] > 0 ? W_HI : W_DIM, counts[k] > 0, 0);
                ly += 5.4f * u;
            }

            StringBuilder names = new StringBuilder();
            for (int i = 0; i < gl.size(); i++) {
                int gi = gl.get(i);
                if (i > 0) names.append("  \u00B7  ");
                names.append(GM[gi][0]).append(" (").append(GM[gi][1]).append(")");
            }
            String listStr = gl.isEmpty() ? "No games downloaded yet" : names.toString();
            txt(c, "Downloaded: " + fit(listStr, 2.35f * u, false, sw - lx - 8f * u),
                    lx, 63.5f * u, 2.35f * u, W_HI, false, 0);
            txt(c, "Captures: " + caps.size() + " saved in PSP BOY FILES/Captures",
                    lx, 69.0f * u, 2.35f * u, W_MID, false, 0);

            float cx = 8f * u;
            cx = cue(c, DN, "Reset Option", cx, 94.5f * u);
            cue(c, CIR, "Back to Settings", cx, 94.5f * u);
        }

        String[][] getSubRows(int cat) {
            if (cat == 0) {
                return new String[][]{
                        {"Frame Rate Target", "Measured " + measFps + " FPS", fps + " FPS"},
                        {"Display Sharpness Mode", "Smooth, Crisp, LCD scanlines, or HD", DISPN[dispMode]},
                        {"Glass Reflection Sheen", "Satin display highlight overlay", glassSheen ? "On" : "Off"}
                };
            } else if (cat == 1) {
                return new String[][]{
                        {"Shell Color Theme", "Changes shell color only", THN[theme]},
                        {"UI Motion Animations", "Full, Reduced, or Instant", anim == 0 ? "Full" : (anim == 1 ? "Reduced" : "Off")},
                        {"Large Interface Text", "Increase UI text scale", large ? "On" : "Off"}
                };
            } else if (cat == 2) {
                String[] dzN = {"Low", "Medium", "High"};
                return new String[][]{
                        {"Controller Haptics", "Vibration on press", hap == 0 ? "Off" : (hap == 1 ? "Light" : "Strong")},
                        {"Left Stick Deadzone", "Left stick = omni movement", dzN[deadzone]},
                        {"Right Stick Free View Y", "Right stick = free camera view", invertFreeViewY ? "Inverted" : "Normal"}
                };
            } else if (cat == 3) {
                return new String[][]{
                        {"Switch Account", "Active profile: " + activeUser, "Open"},
                        {"Profile Picture", "Cycle & save avatar for " + activeUser, "Change"},
                        {"Boot Animation", "20s startup animation", bootEnabled ? "On" : "Off"}
                };
            } else {
                return new String[][]{
                        {"Console Storage & Ring Breakdown", stoS, "View Ring"},
                        {"Reset Library & Captures", "Press Cross twice to confirm", resetT > 0f ? "Confirm" : "Reset"}
                };
            }
        }

        void drawPsRoundPills(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(al(B_BG, 0.55f * psA)));
            float cx0 = sw * 0.5f, cy0 = sh * 0.52f;
            float rad = 22.0f * u * psA;
            float orbR = 5.6f * u * psA;

            c.drawCircle(cx0, cy0, rad, S(al(W_HI, 0.35f * psA), 0.35f * u));
            txt(c, "PS", cx0, cy0 + 1.0f * u, 2.7f * u, al(W_HI, psA), true, 1);

            for (int i = 0; i < PS_PILLS.length; i++) {
                double ang = -Math.PI * 0.5 + i * (2.0 * Math.PI / PS_PILLS.length);
                float ox = cx0 + (float) Math.cos(ang) * rad;
                float oy = cy0 + (float) Math.sin(ang) * rad;
                boolean foc = (i == psSel);
                float r = orbR * (foc ? 1.15f : 1f);
                c.drawCircle(ox, oy, r, F(al(foc ? W_HI : B_CARD, 0.95f * psA)));
                c.drawCircle(ox, oy, r, S(al(W_HI, psA), (foc ? 0.55f : 0.3f) * u));
                txt(c, PS_PILLS[i], ox, oy + 0.8f * u, 1.75f * u, al(foc ? B_BG : W_HI, psA), foc, 1);
            }
        }

        void drawMiniKeyboard(Canvas c) {
            float kw = sw * 0.72f, kh = 34f * u;
            float kx = (sw - kw) * 0.5f, ky = sh - kh * kbAnim - 2.5f * u;
            rf3.set(kx, ky, kx + kw, ky + kh);
            c.drawRoundRect(rf3, 2.6f * u, 2.6f * u, F(0xD80A0C10));
            c.drawRoundRect(rf3, 2.6f * u, 2.6f * u, S(0x77FFFFFF, 0.4f * u));

            float pad = 1.6f * u;
            float cellW = (kw - pad * 2f) / 10f;
            float cellH = (kh - pad * 2f) / 4f;
            for (int r = 0; r < 4; r++) {
                for (int col = 0; col < 10; col++) {
                    boolean foc = (r == kbRow && col == kbCol);
                    float x0 = kx + pad + col * cellW + 0.35f * u;
                    float y0 = ky + pad + r * cellH + 0.35f * u;
                    float x1 = x0 + cellW - 0.7f * u;
                    float y1 = y0 + cellH - 0.7f * u;
                    rf2.set(x0, y0, x1, y1);
                    c.drawRoundRect(rf2, 1.2f * u, 1.2f * u, F(foc ? W_HI : 0x26FFFFFF));
                    txt(c, KB_ROWS[r][col], (x0 + x1) * 0.5f, (y0 + y1) * 0.5f + 0.85f * u,
                            KB_ROWS[r][col].length() > 1 ? 1.85f * u : 2.3f * u,
                            foc ? B_BG : W_HI, foc, 1);
                }
            }
        }

        void drawViewer(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(al(B_BG, 0.88f * viewA)));
            if (viewI < 0 || viewI >= caps.size()) return;
            float h = 70f * u, w = h * 16f / 9f;
            rf3.set(sw * 0.5f - w * 0.5f, 50f * u - h * 0.5f, sw * 0.5f + w * 0.5f, 50f * u + h * 0.5f);
            c.drawBitmap(caps.get(viewI), null, rf3, bp);
            c.drawRoundRect(rf3, 2f * u, 2f * u, S(0x66FFFFFF, 0.35f * u));
            float cx = sw * 0.5f - 24f * u;
            cx = cue(c, SQU, "Delete", cx, sh - 4f * u);
            cue(c, CIR, "Close", cx, sh - 4f * u);
        }

        void drawToast(Canvas c) {
            float w = Math.max(tw(toastS1, 2.9f * u, true), tw(toastS2, 2.5f * u, false)) + 12f * u, h = 8.0f * u;
            float x = sw * 0.5f - w * 0.5f, y = -h + (h + 3f * u) * toastA;
            rf3.set(x, y, x + w, y + h);
            c.drawRoundRect(rf3, h * 0.5f, h * 0.5f, F(al(B_CARD, 0.94f * toastA)));
            c.drawRoundRect(rf3, h * 0.5f, h * 0.5f, S(al(W_HI, 0.55f * toastA), 0.3f * u));
            txt(c, toastS1, x + 4.5f * u, y + 3.4f * u, 2.9f * u, al(W_HI, toastA), true, 0);
            txt(c, toastS2, x + 4.5f * u, y + 6.4f * u, 2.5f * u, al(W_DIM, toastA), false, 0);
        }

        void drawStage(Canvas c) {
            Canvas target = (stageBuf != null && stageCanvas != null) ? stageCanvas : c;
            float scale = (target == stageCanvas) ? (stageBuf.getWidth() / sw) : 1f;
            if (target == stageCanvas) {
                stageCanvas.save();
                stageCanvas.scale(scale, scale);
            }

            target.save();
            target.translate(-freeViewX, -freeViewY);

            int gi = stGame;
            target.drawRect(-20f * u, -20f * u, sw + 20f * u, sh + 20f * u,
                    SH(lg(0f, 0f, sw, sh, 0xFF1C2029, B_BG)));
            int stars = silentAiTier == 0 ? 20 : (silentAiTier == 1 ? 36 : 56);
            for (int i = 0; i < stars; i++) {
                float r = (0.25f + starS[i] * 0.45f) * u;
                target.drawCircle(starX[i], starY[i], r, F(al(W_HI, 0.3f + 0.4f * starS[i])));
            }
            for (int i = 0; i < 14; i++) {
                if (!ea[i]) continue;
                if (eh[i]) {
                    pt.reset();
                    float r = 2.9f * u;
                    pt.moveTo(ex[i], ey[i] - r); pt.lineTo(ex[i] + r, ey[i]);
                    pt.lineTo(ex[i], ey[i] + r); pt.lineTo(ex[i] - r, ey[i]); pt.close();
                    target.drawPath(pt, F(W_MID));
                } else {
                    target.drawCircle(ex[i], ey[i], 2.3f * u, F(W_HI));
                }
            }
            boolean vis = inv <= 0f || (((int) (stTime * 14f)) % 2 == 0);
            if (vis) {
                pt.reset();
                pt.moveTo(px + 3.4f * u, py); pt.lineTo(px - 2.6f * u, py - 2.4f * u);
                pt.lineTo(px - 1.2f * u, py); pt.lineTo(px - 2.6f * u, py + 2.4f * u); pt.close();
                target.drawPath(pt, F(W_HI));
            }
            target.restore();

            if (hurt > 0f) target.drawRect(0f, 0f, sw, sh, F(al(W_HI, hurt * 0.25f)));

            if (target == stageCanvas) {
                stageCanvas.restore();
                rf.set(0f, 0f, sw, sh);
                bp.setFilterBitmap(dispMode != 1);
                c.drawBitmap(stageBuf, null, rf, bp);
            }

            String hudTop = GM[gi][0] + " \u00B7 " + activeCoreLabel + " \u00B7 " + measFps + " FPS";
            txt(c, hudTop, 6f * u, 8.2f * u, 2.85f * u, W_HI, true, 0);
            txt(c, "Score " + stScore, sw - 6f * u - stLives * 4.2f * u - 3f * u, 8.2f * u, 3.4f * u, W_HI, true, 2);
            for (int i = 0; i < 3; i++) {
                c.drawCircle(sw - 6f * u - i * 4.2f * u - 1.4f * u, 6.9f * u, 1.45f * u, F(i < stLives ? W_HI : 0x33FFFFFF));
            }
            float cx = 6f * u;
            cx = cue(c, CIR, "Exit", cx, sh - 4f * u);
            cue(c, CRO, stOver ? "Retry" : "Boost", cx, sh - 4f * u);
            if (stPaused || stOver) {
                c.drawRect(0f, 0f, sw, sh, F(0xB0000000));
                txt(c, stOver ? "Stage Over" : "Paused", sw * 0.5f, 46f * u, 8f * u, W_HI, true, 1);
                txt(c, stOver ? "Score " + stScore + "   Best " + best[gi] : "Press START or PS to resume", sw * 0.5f, 55f * u, 3.6f * u, W_MID, false, 1);
            }
        }

        void drawControls(Canvas c) {
            float tx = (pressA[RT] - pressA[LT]) * dR * 0.03f, ty = (pressA[DN] - pressA[UP]) * dR * 0.03f;
            float arm = dR, th = dR * 0.66f;
            c.save(); c.translate(tx, ty);
            pt.reset(); plusPath(pt, dcx, dcy, arm, th);
            c.drawPath(pt, SH(lg(dcx - arm, dcy - arm, dcx + arm, dcy + arm, CTRL_HI, CTRL_LO)));
            c.drawPath(pt, S(0x38FFFFFF, H * 0.003f));
            float[] ax = {0f, 0f, -1f, 1f}, ay = {-1f, 1f, 0f, 0f};
            for (int b = 0; b < 4; b++) {
                float cx = dcx + ax[b] * arm * 0.68f, cy = dcy + ay[b] * arm * 0.68f, s = th * 0.2f;
                pt2.reset();
                pt2.moveTo(cx + ax[b] * s, cy + ay[b] * s);
                pt2.lineTo(cx - ay[b] * s - ax[b] * s * 0.8f, cy + ax[b] * s - ay[b] * s * 0.8f);
                pt2.lineTo(cx + ay[b] * s - ax[b] * s * 0.8f, cy - ax[b] * s - ay[b] * s * 0.8f);
                pt2.close();
                c.drawPath(pt2, F(al(W_HI, 0.32f + 0.5f * pressA[b])));
            }
            c.restore();

            float[] ox = {0f, fd, 0f, -fd}, oy = {-fd, 0f, fd, 0f};
            for (int k = 0; k < 4; k++) {
                float pa = pressA[TRI + k], cx = fcx + ox[k], cy = fcy + oy[k] + fr * 0.07f * pa, r = fr * (1f - 0.05f * pa);
                c.drawCircle(cx, cy, r, SH(new RadialGradient(cx - r * 0.3f, cy - r * 0.35f, r * 1.5f,
                        new int[]{CTRL_HI, CTRL_LO}, new float[]{0f, 1f}, CL)));
                c.drawCircle(cx, cy, r, S(0x44FFFFFF, H * 0.003f));
                glyph(c, TRI + k, cx, cy, r * 0.5f, W_HI);
            }

            drawAnalogStick(c, lsx, lsy, lvx, lvy, lpId >= 0);
            drawAnalogStick(c, rsx, rsy, rvx, rvy, rpId >= 0);

            for (int i = 0; i < PILLS.length; i++) {
                int b = PILLS[i];
                float pa = pressA[b], off = ph * 0.07f * pa;
                rf3.set(pr[b]); rf3.offset(0f, off);
                float rd = rf3.height() * 0.5f;
                c.drawRoundRect(rf3, rd, rd, SH(lg(0f, rf3.top, 0f, rf3.bottom, CTRL_HI, CTRL_LO)));
                boolean activePill = (b == FF && spd2) || (b == PSBTN && psMenuOpen);
                c.drawRoundRect(rf3, rd, rd, S(activePill ? W_HI : 0x38FFFFFF, H * 0.003f));
                txt(c, PILLN[i], rf3.centerX(), rf3.centerY() + ph * 0.14f, ph * 0.36f,
                        activePill ? W_HI : W_MID, true, 1);
            }
        }

        void drawAnalogStick(Canvas c, float bx, float by, float vx0, float vy0, boolean active) {
            c.drawCircle(bx, by, stickR * 0.96f, F(B_BG));
            float kx = bx + vx0 * stickR * 0.44f;
            float ky = by + vy0 * stickR * 0.44f;
            float kr = stickR * 0.64f;
            c.drawCircle(kx, ky + kr * 0.12f, kr, F(0x66000000));
            c.drawCircle(kx, ky, kr, SH(new RadialGradient(kx - kr * 0.25f, ky - kr * 0.3f, kr * 1.4f,
                    new int[]{CTRL_HI, CTRL_LO}, new float[]{0f, 1f}, CL)));
            c.drawCircle(kx, ky, kr * 0.62f, F(B_CARD));
            c.drawCircle(kx, ky, kr, S(active ? W_HI : 0x44FFFFFF, H * 0.0032f));
        }
    }

    java.io.File findRomAsyncSafe(final String title, final String system) {
        ensureRomIndexLoaded();
        String key = title == null ? "" : title.trim().toLowerCase(java.util.Locale.US);
        String cached = ROM_PATH_CACHE.get(key);
        if (cached != null && !cached.isEmpty()) {
            java.io.File cf = new java.io.File(cached);
            if (cf.exists() && cf.isFile()) return cf;
        }
        String sysDir = (system == null || system.trim().isEmpty()) ? "" : system.trim().toUpperCase(java.util.Locale.US);
        java.io.File searchRoot = sysDir.isEmpty()
                ? new java.io.File("/storage/emulated/0/PSP BOY FILES/ROMs")
                : new java.io.File("/storage/emulated/0/PSP BOY FILES/ROMs/" + sysDir);
        if (searchRoot.exists() && searchRoot.isDirectory()) {
            String slug = key.replaceAll("[^a-z0-9]+", "-");
            java.io.File[] files = searchRoot.listFiles();
            if (files != null) {
                for (java.io.File f : files) {
                    if (f != null && f.isFile()) {
                        String fn = f.getName().toLowerCase(java.util.Locale.US);
                        if (!slug.isEmpty() && fn.contains(slug)) return f;
                    }
                }
            }
        }
        return null;
    }

    void triggerGameLaunchNonBlocking(final String title, final String system) {
        final String safeTitle = (title == null || title.trim().isEmpty()) ? "Game" : title.trim();
        showUiMsg("Loading " + safeTitle + "...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final java.io.File rom = findRomAsyncSafe(safeTitle, system);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (rom == null || !rom.exists()) {
                            showUiMsg("ROM file missing for: " + safeTitle);
                            return;
                        }
                        showUiMsg("ROM ready: " + rom.getName() + " (" + rom.length() + " bytes)");
                    }
                });
            }
        }, "pspboy-rom-lookup").start();
    }
}
