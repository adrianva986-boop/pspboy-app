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
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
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
    static final int W_MID = 0xFFD1D1D6;
    static final int W_DIM = 0xFF8E8E93;
    static final int B_BG = 0xFF000000;
    static final int B_CARD = 0xFF1C1C1E;

    static final String[] DISPN = {"Smooth", "Crisp", "LCD", "HD"};
    static final String[] TABS = {"Games", "Library", "Media", "Settings"};
    static final String[] CATS = {"All", "Action", "Racing", "Arcade", "Puzzle", "Retro"};
    static final String[] PLATFORMS = {"PS1", "GBA", "GBC", "NES", "GB"};
    static final int[] PLAT_COLS = {0xFFFFFFFF, 0xFFD8DCE3, 0xFFBABFC9, 0xFF9EA5B0, 0xFF7E8591};
    static final int[] AVATAR_COLS = {0xFF22262F, 0xFF2C313C, 0xFF1A1D24, 0xFF353A47, 0xFF14171E};

    static final String[][] GM = {
            {"Neon Drift", "PS1", "Racing", "312", "4.7", "Night circuit racer with slipstream boost and left-stick drift steering."},
            {"Pixel Quest", "GBA", "Action", "48", "4.5", "Fast action stage with tight movement and right-stick free view."},
            {"Block Runner", "NES", "Arcade", "2", "4.2", "Classic arcade reflex stage built for clean timing and score runs."},
            {"Orbit Pong", "GB", "Arcade", "1", "4.0", "Orbital arena stage with dual-stick movement and camera pan."},
            {"Prism Dash", "GBC", "Arcade", "3", "4.4", "Color-shifted arcade stage with dynamic speed waves."},
            {"Skyline Racer", "PS1", "Racing", "428", "4.8", "High-speed highway stage with smooth cornering and camera look."},
            {"Crystal Caves", "GBA", "Puzzle", "36", "4.3", "Underground crystal stage combining movement and free-view scanning."},
            {"Turbo Kart GP", "GBC", "Racing", "6", "4.1", "Compact circuit stage with boost pads and crisp control."},
            {"Void Hunter", "PS1", "Action", "390", "4.6", "Orbital survival stage with full left-stick drift and right-stick view."},
            {"Tetra Tiles", "GB", "Puzzle", "1", "4.5", "Clean puzzle-reflex stage with relaxed pacing."},
            {"Retro Ninja", "NES", "Retro", "3", "4.4", "Classic gauntlet stage tuned for responsive D-pad and stick play."},
            {"Starlight Odyssey", "GBA", "Retro", "52", "4.7", "Starfield journey stage with smooth transitions and ambient depth."}};

    static final String[] SET_CAT = {
            "Display & Video",
            "Appearance",
            "Controllers & Sound",
            "Users & Login",
            "Console Storage",
            "Consoles & Systems",
            "About PSP BOY OS"
    };
    static final String[] SET_SUB = {
            "Frame rate, sharpness, brightness and the FPS counter",
            "Shell color, wallpaper, accent color, motion and Dynamic Island",
            "Haptics, sticks, menu sounds and background music",
            "Profiles, profile photo, auto-resume, backups and boot animation",
            "Storage ring, downloaded games, saved progress and reset",
            "Every supported console with its ROM, core and BIOS status",
            "System information and how this console is organised"
    };

    static final String[][] KB_ROWS = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
            {"A", "S", "D", "F", "G", "H", "J", "K", "L", "DEL"},
            {"Z", "X", "C", "V", "B", "N", "M", "SPACE", "CLR", "DONE"}
    };

    static final String[] PS_PILLS = {"Resume", "Home", "Account", "Display", "Storage", "2X Speed", "Capture", "Restart"};
    static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm", Locale.US);

    static final SimpleDateFormat DATEF = new SimpleDateFormat("EEEE, MMMM d", Locale.US);

    static final int IOS_BLUE = 0xFF0A84FF, IOS_GREEN = 0xFF30D158, IOS_RED = 0xFFFF453A, IOS_ORANGE = 0xFFFF9F0A,
            IOS_PINK = 0xFFFF375F, IOS_PURPLE = 0xFFBF5AF2, IOS_TEAL = 0xFF64D2FF, IOS_YELLOW = 0xFFFFD60A, IOS_GRAY = 0xFF8E8E93;
    static final int[] ACC = {IOS_BLUE, IOS_GREEN, IOS_ORANGE, IOS_PINK, IOS_PURPLE};
    static final String[] ACCN = {"Blue", "Green", "Orange", "Pink", "Purple"};
    static final String[] WALLN = {"Aurora", "Midnight", "Sunset", "Graphite"};
    static final int[][] WALLC = {
            {0xFF0B0B1A, 0xFF050509, 0x556A5CFF, 0x4400C2B3},
            {0xFF06122E, 0xFF020611, 0x550A84FF, 0x4464D2FF},
            {0xFF2A0E26, 0xFF0C0510, 0x66FF375F, 0x55FF9F0A},
            {0xFF1C1C1E, 0xFF000000, 0x44FFFFFF, 0x22AEAEB2}};
    static final String[] ISLN = {"Live Activities", "Notifications Only", "Banner Style"};
    static final String[] DIMN = {"100%", "85%", "70%", "55%"};
    static final float[] DIM_A = {0f, 0.15f, 0.30f, 0.45f};
    static final String[] GREET = {"hello", "hola", "bonjour", "\u4F60\u597D", "\u3053\u3093\u306B\u3061\u306F", "\uC548\uB155\uD558\uC138\uC694", "ciao", "hallo"};
    static final int[][] PLAT_G = {{IOS_BLUE, 0xFF5E5CE6}, {IOS_PURPLE, 0xFF5E5CE6}, {IOS_ORANGE, IOS_RED},
            {0xFFFF453A, 0xFFFF2D55}, {IOS_GREEN, IOS_TEAL}};
    static final int SY_PLAY = 0, SY_HOME = 1, SY_USER = 2, SY_DISPLAY = 3, SY_DISK = 4, SY_FAST = 5, SY_CAMERA = 6,
            SY_RESTART = 7, SY_CHECK = 8, SY_CROSS = 9, SY_DOWN = 10, SY_BELL = 11, SY_PAINT = 12, SY_PAD = 13,
            SY_CONSOLE = 14, SY_INFO = 15, SY_BOLT = 16;
    static final int[] PS_SYM = {SY_PLAY, SY_HOME, SY_USER, SY_DISPLAY, SY_DISK, SY_FAST, SY_CAMERA, SY_RESTART};
    static final int[] SET_ICON_BG = {IOS_BLUE, IOS_PURPLE, IOS_ORANGE, IOS_GREEN, IOS_TEAL, IOS_RED, IOS_GRAY};
    static final int[] SET_SYM = {SY_DISPLAY, SY_PAINT, SY_PAD, SY_USER, SY_DISK, SY_CONSOLE, SY_INFO};
    static final int SQ_N = 97;
    static final float[] SQX = new float[SQ_N], SQY = new float[SQ_N];
    static {
        for (int i = 0; i < SQ_N; i++) {
            double t = i * Math.PI * 2.0 / (SQ_N - 1);
            double ct = Math.cos(t), st = Math.sin(t);
            SQX[i] = (float) (Math.signum(ct) * Math.pow(Math.abs(ct), 0.4));
            SQY[i] = (float) (Math.signum(st) * Math.pow(Math.abs(st), 0.4));
        }
    }

    static int platIdx(String s) {
        for (int i = 0; i < PLATFORMS.length; i++) if (PLATFORMS[i].equals(s)) return i;
        return 0;
    }

    static String sha256hex(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x & 255));
            return sb.toString();
        } catch (Throwable t) {
            return "x" + s.hashCode();
        }
    }

    void applyRefreshRate(int target) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.preferredRefreshRate = target;
                getWindow().setAttributes(lp);
            }
        } catch (Throwable ignored) { }
    }

    static float cl(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    static float cl(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
    static int clInt(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }
    static int al(int c, float a) { return (c & 0x00FFFFFF) | (((int) (cl(a) * 255f)) << 24); }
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
                view.autoBackupNow();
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
        float bootTimer = 0f, bootDuration = 9.0f, bootFade = 0f, ambientTime = 0f;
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
        float[] tabF = new float[4], tabL = new float[4], tabW = new float[4], rowF = new float[8];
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

        final Typeface TFX = Typeface.create("sans-serif", Typeface.BOLD);
        final RectF rg = new RectF(), rg2 = new RectF(), rg3 = new RectF();
        int accentIdx = 0, wallIdx = 0, islandMode = 0, dimIdx = 0;
        boolean showFps = false, menuSound = true, musicOn = true, autoResume = true, autoBackup = true;
        float storeA = 0f, preA = 0f, loginA = 0f, tabFade = 1f, liveA = 0f, isA = 0f, isV = 0f;
        float chipLeft = 0f, subScroll = 0f, sysScroll = 0f, clrT = 0f, restoreT = 0f;
        int toastKind = 0, swCatLast = -1, sysSel = 0;
        boolean sysPageOpen = false;
        float[] swAnim = new float[12];
        final Paint wpBg = new Paint(), wpG1 = new Paint(Paint.ANTI_ALIAS_FLAG), wpG2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        int wpBuilt = -1;
        float wpW = -1f, wpH = -1f;
        Paint helloP;
        Bitmap[] gameIcons = new Bitmap[GM.length];
        Bitmap storeIcon;
        boolean[] resumeAvail = new boolean[GM.length];
        long[] lastPlayedAt = new long[GM.length];
        final HashMap<String, Bitmap> avCache = new HashMap<String, Bitmap>();
        int sysTotal = 0, sysSupported = 0;
        int[] sysRoms = new int[0], sysState = new int[0];
        volatile boolean sysScanned = false, sysScanning = false;
        volatile int sysReadyCount = 0, sysRomFiles = 0, sysNeedSetup = 0;

        PspView(Context ctx) {
            super(ctx);
            setFocusable(true);
            setFocusableInTouchMode(true);
            sp = ctx.getSharedPreferences("pspboy_ps5_clean_v9", Context.MODE_PRIVATE);
            try { vb = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable ignored) { vb = null; }
            for (int i = 0; i < NB; i++) { pr[i] = new RectF(); hit[i] = new RectF(); }
            Arrays.fill(dlProg, -1f);
            bootDuration = 9.0f;
            initSystemsInfo();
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
            if (!menuSound) return;
            try {
                if (moveTickTrack != null) {
                    moveTickTrack.stop();
                    moveTickTrack.reloadStaticData();
                    moveTickTrack.play();
                }
            } catch (Throwable ignored) { }
        }

        void startAmbientMusic() {
        if (ambientRunning || !musicOn) return;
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
            String store = "";
            if (!clean.isEmpty()) {
                String salt = Long.toHexString(System.nanoTime()) + Integer.toHexString(rnd.nextInt());
                store = "h1:" + salt + ":" + sha256hex(salt + clean);
            }
            sp.edit().putString(accKey(user, "pass"), store).apply();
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
                android.content.ContentResolver cr = getContext().getContentResolver();
                BitmapFactory.Options o1 = new BitmapFactory.Options();
                o1.inJustDecodeBounds = true;
                java.io.InputStream in1 = cr.openInputStream(uri);
                BitmapFactory.decodeStream(in1, null, o1);
                if (in1 != null) in1.close();
                int sample = 1;
                if (o1.outWidth > 0 && o1.outHeight > 0) {
                    while (o1.outWidth / (sample * 2) >= 512 && o1.outHeight / (sample * 2) >= 512) sample *= 2;
                }
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = sample;
                java.io.InputStream in2 = cr.openInputStream(uri);
                Bitmap src = BitmapFactory.decodeStream(in2, null, o2);
                if (in2 != null) in2.close();
                if (src == null) { toast("Photo Failed", "Could not read that image"); return; }
                int side = Math.min(src.getWidth(), src.getHeight());
                Bitmap crop = Bitmap.createBitmap(src, (src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);
                Bitmap out = Bitmap.createScaledBitmap(crop, 256, 256, true);
                String user = pendingAvatarUser.isEmpty() ? activeUser : pendingAvatarUser;
                File f = avatarFile(user);
                f.getParentFile().mkdirs();
                FileOutputStream fo = new FileOutputStream(f);
                out.compress(Bitmap.CompressFormat.PNG, 100, fo);
                fo.close();
                avCache.remove(user);
                toast("Profile Photo Updated", user);
                if (autoBackup) backupAccount(user, false);
            } catch (Throwable t) { toast("Photo Failed", String.valueOf(t.getMessage())); }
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
            if (user == null) return null;
            if (avCache.containsKey(user)) return avCache.get(user);
            Bitmap bm = null;
            try {
                File f = avatarFile(user);
                if (f.exists()) bm = BitmapFactory.decodeFile(f.getPath());
            } catch (Throwable ignored) { }
            avCache.put(user, bm);
            return bm;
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
                lastPlayedAt[i] = sp.getLong(accKey(user, "lp_" + i), 0L);
                resumeAvail[i] = !sp.getString(accKey(user, "st_" + i), "").isEmpty();
            }
            if (!ownedCsv.trim().isEmpty()) {
                for (String tok : ownedCsv.split(",")) {
                    try {
                        int idx = Integer.parseInt(tok.trim());
                        if (idx >= 0 && idx < GM.length) owned[idx] = true;
                    } catch (Throwable ignored) { }
                }
            }
            if (!sp.contains(accKey(user, "created"))) sp.edit().putLong(accKey(user, "created"), System.currentTimeMillis()).apply();
            loadSettings(user);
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
                if (lastPlayedAt[i] > 0L) ed.putLong(accKey(activeUser, "lp_" + i), lastPlayedAt[i]);
            }
            ed.putString(accKey(activeUser, "owned"), sb.toString());
            ed.putString("active_user", activeUser);
            ed.apply();
        }

        void quickSwitchAccount(String nextUser) {
            if (nextUser == null || nextUser.trim().isEmpty()) return;
            String clean = nextUser.trim();
            if (stTarget > 0.5f) closeStage();
            save();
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
            String msg1 = "Account Ready", msg2 = uClean;
            boolean isNew = !accounts.contains(uClean);
            if (isNew) {
                File bf = backupFileFor(uClean);
                org.json.JSONObject bj = bf.isFile() ? readBackup(bf) : null;
                if (bj != null) {
                    if (!passMatches(bj.optString("pass", ""), loginPassInput)) {
                        toast("Password Mismatch", "The backup for " + uClean + " is protected");
                        return;
                    }
                    if (restoreAccountFromJson(uClean, bj)) { msg1 = "Account Restored"; msg2 = uClean + "'s library and progress loaded"; }
                }
            }
            String savedPass = getAccountPassword(uClean);
            if (!passMatches(savedPass, loginPassInput)) {
                toast("Password Mismatch", "Check password for " + uClean);
                return;
            }
            if (!loginPassInput.isEmpty() && !savedPass.startsWith("h1:")) setAccountPassword(uClean, loginPassInput);
            if (stTarget > 0.5f) closeStage();
            save();
            if (!accounts.contains(uClean)) accounts.add(uClean);
            activeUser = uClean;
            saveAccountsMeta();
            loadAccountLibrary(activeUser);
            loginPageOpen = false;
            accPageOpen = false;
            kbOpen = false;
            loginUserInput = "";
            loginPassInput = "";
            toast(msg1, msg2);
        }

        void load() {
            bootEnabled = sp.getBoolean("bootEnabled", true);
        }

        void save() {
            try {
                SharedPreferences.Editor e = sp.edit();
                String us = activeUser;
                e.putInt(accKey(us, "s_fps"), fps).putInt(accKey(us, "s_theme"), theme).putInt(accKey(us, "s_disp"), dispMode)
                        .putInt(accKey(us, "s_hap"), hap).putInt(accKey(us, "s_anim"), anim).putInt(accKey(us, "s_dz"), deadzone)
                        .putBoolean(accKey(us, "s_large"), large).putBoolean(accKey(us, "s_spd2"), spd2)
                        .putBoolean(accKey(us, "s_sheen"), glassSheen).putBoolean(accKey(us, "s_invy"), invertFreeViewY)
                        .putInt(accKey(us, "s_accent"), accentIdx).putInt(accKey(us, "s_wall"), wallIdx)
                        .putInt(accKey(us, "s_island"), islandMode).putInt(accKey(us, "s_dim"), dimIdx)
                        .putBoolean(accKey(us, "s_showfps"), showFps).putBoolean(accKey(us, "s_menusnd"), menuSound)
                        .putBoolean(accKey(us, "s_music"), musicOn).putBoolean(accKey(us, "s_autoresume"), autoResume)
                        .putBoolean(accKey(us, "s_autobackup"), autoBackup);
                e.putBoolean("bootEnabled", bootEnabled);
                e.apply();
                saveAccountLibrary();
                if (stTarget > 0.5f && !stOver) saveStageState();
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
                postOnAnimation(tick);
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
                if (bootTimer >= bootDuration) endBoot();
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
            updateOs(d);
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

        void toast(String a, String b) {
            toastS1 = a == null ? "" : a;
            toastS2 = b == null ? "" : b;
            toastT = 2.4f;
            String s = toastS1.toLowerCase(Locale.US);
            toastKind = 0;
            if (s.contains("added") || s.contains("ready") || s.contains("saved") || s.contains("updated") || s.contains("resumed")
                    || s.contains("switched") || s.contains("complete") || s.contains("restored") || s.contains("backup")) toastKind = 1;
            else if (s.contains("removed") || s.contains("deleted") || s.contains("mismatch") || s.contains("failed")
                    || s.contains("cancel") || s.contains("confirm") || s.contains("required") || s.contains("no backup") || s.contains("not found")) toastKind = 2;
            else if (s.contains("download") || s.contains("paused")) toastKind = 3;
            else if (s.contains("speed") || s.contains("display")) toastKind = 4;
        }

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
                        endBoot();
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
                            endBoot();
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
                goHome();
            } else if (psSel == 2) {
                psMenuOpen = false;
                accSel = Math.max(0, accounts.indexOf(activeUser));
                accPageOpen = true;
            } else if (psSel == 3) {
                dispMode = (dispMode + 1) % 4;
                save();
                toast("Display Mode", DISPN[dispMode]);
            } else if (psSel == 4) {
                psMenuOpen = false;
                if (stTarget > 0.5f) closeStage();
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
                if (stTarget > 0.5f) restartStage();
                else { bootTimer = 0f; bootFade = 0f; bootActive = true; }
            }
        }

        void act(int b) {
            if (b == UP || b == DN || b == LT || b == RT || b == L1 || b == R1) playMoveSound();
            if (b == CAP) { capture(); return; }
            if (b == PSBTN) { psMenuOpen = !psMenuOpen; return; }
            if (b == FF) { spd2 = !spd2; save(); toast("2X Speed", spd2 ? "Enabled" : "Disabled"); return; }

            if (psMenuOpen) {
                if (b == LT || b == L1) psSel = (psSel + PS_PILLS.length - 1) % PS_PILLS.length;
                else if (b == RT || b == R1) psSel = (psSel + 1) % PS_PILLS.length;
                else if (b == UP) psSel = (psSel + PS_PILLS.length - 4) % PS_PILLS.length;
                else if (b == DN) psSel = (psSel + 4) % PS_PILLS.length;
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
                        trySwitchAccount(accounts.get(accSel));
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
            if (sysPageOpen) {
                int n = Math.max(1, Systems.all().size());
                if (b == UP) sysSel = Math.max(0, sysSel - 1);
                else if (b == DN) sysSel = Math.min(n - 1, sysSel + 1);
                else if (b == LT) sysSel = Math.max(0, sysSel - 5);
                else if (b == RT) sysSel = Math.min(n - 1, sysSel + 5);
                else if (b == TRI) { startSysScan(true); toast("Scanning", "Looking for ROMs, cores and BIOS"); }
                else if (b == CRO) showSysToast();
                else if (b == CIR) sysPageOpen = false;
                return;
            }
            if (!inSetSub) {
                if (b == UP) { if (setCat > 0) setCat--; else zone = 0; }
                else if (b == DN) setCat = Math.min(SET_CAT.length - 1, setCat + 1);
                else if (b == CRO || b == RT) {
                    int fr = nextRow(getSubRows(setCat), -1, 1);
                    if (fr >= 0) {
                        inSetSub = true;
                        setSubIdx = fr;
                        subScroll = 0f;
                        if (setCat == 4) refreshSys();
                    }
                } else if (b == CIR) zone = 0;
                if (setCat == 5) startSysScan(false);
            } else {
                String[][] rows = getSubRows(setCat);
                if (b == UP) {
                    int nr = nextRow(rows, setSubIdx, -1);
                    if (nr != setSubIdx) setSubIdx = nr; else inSetSub = false;
                } else if (b == DN) {
                    setSubIdx = nextRow(rows, setSubIdx, 1);
                } else if (b == LT) {
                    if (setSubIdx < rows.length && !"a".equals(rows[setSubIdx][3])) applySubOption(setCat, setSubIdx, -1);
                } else if (b == RT || b == CRO) applySubOption(setCat, setSubIdx, 1);
                else if (b == CIR) inSetSub = false;
            }
        }

        void applySubOption(int cat, int row, int dir) {
            if (cat == 0) {
                if (row == 0) { fps = (fps == 60) ? 120 : 60; applyRefreshRate(fps); }
                else if (row == 1) dispMode = (dispMode + dir + 4) % 4;
                else if (row == 2) glassSheen = !glassSheen;
                else if (row == 3) dimIdx = (dimIdx + dir + 4) % 4;
                else if (row == 4) showFps = !showFps;
            } else if (cat == 1) {
                if (row == 0) { theme = (theme + dir + 5) % 5; buildShell(); }
                else if (row == 1) wallIdx = (wallIdx + dir + WALLN.length) % WALLN.length;
                else if (row == 2) accentIdx = (accentIdx + dir + ACC.length) % ACC.length;
                else if (row == 3) anim = (anim + dir + 3) % 3;
                else if (row == 4) large = !large;
                else if (row == 5) islandMode = (islandMode + dir + 3) % 3;
            } else if (cat == 2) {
                if (row == 0) { hap = (hap + dir + 3) % 3; vib(); }
                else if (row == 1) deadzone = (deadzone + dir + 3) % 3;
                else if (row == 2) invertFreeViewY = !invertFreeViewY;
                else if (row == 3) { menuSound = !menuSound; playMoveSound(); }
                else if (row == 4) {
                    musicOn = !musicOn;
                    if (musicOn) startAmbientMusic(); else stopAmbientMusic();
                }
            } else if (cat == 3) {
                if (row == 0) { accSel = Math.max(0, accounts.indexOf(activeUser)); accPageOpen = true; }
                else if (row == 1) cycleAccountAvatar(activeUser);
                else if (row == 2) autoResume = !autoResume;
                else if (row == 3) autoBackup = !autoBackup;
                else if (row == 4) backupAccount(activeUser, true);
                else if (row == 5) {
                    if (restoreT > 0f) { restoreT = 0f; doRestoreActive(); }
                    else { restoreT = 3f; toast("Confirm Restore", "Press again to replace current data"); }
                }
                else if (row == 6) bootEnabled = !bootEnabled;
                else if (row == 7) { bootTimer = 0f; bootFade = 0f; bootActive = true; }
            } else if (cat == 4) {
                if (row == 0) refreshSys();
                else if (row == 1) {
                    if (clrT > 0f) { clrT = 0f; doClearProgress(); }
                    else { clrT = 3f; toast("Confirm Clear", "Press Cross again within 3s"); }
                } else {
                    if (resetT > 0f) { doReset(); resetT = 0f; }
                    else { resetT = 3f; toast("Confirm Reset", "Press Cross again within 3s"); }
                }
            } else if (cat == 5) {
                if (row == 0) { sysPageOpen = true; startSysScan(false); }
                else if (row == 1) { startSysScan(true); toast("Scanning", "Looking for ROMs, cores and BIOS"); }
            }
            save();
        }

        void chTab(int nt) {
            if (nt < 0 || nt >= TABS.length || nt == tab) return;
            slide = (nt > tab ? 1f : -1f) * sw * 0.05f;
            tabFade = 0f;
            tab = nt;
            zone = 0;
            inSetSub = false;
            sysPageOpen = false;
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
            SharedPreferences.Editor ed = sp.edit();
            for (int i = 0; i < GM.length; i++) {
                owned[i] = false; played[i] = 0f; best[i] = 0; dlProg[i] = -1f; dlPaused[i] = false;
                lastPlayedAt[i] = 0L; resumeAvail[i] = false;
                ed.remove(accKey(activeUser, "st_" + i));
                ed.remove(accKey(activeUser, "lp_" + i));
            }
            ed.apply();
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
            lastPlayedAt[gi] = System.currentTimeMillis();
            sp.edit().putLong(accKey(activeUser, "lp_" + gi), lastPlayedAt[gi]).apply();
            try {
                Systems.Entry se = Systems.byId(GM[gi][1].toLowerCase(Locale.US));
                if (se != null && se.supported()) {
                    java.util.List<File> rl = Systems.scan(se);
                    if (!rl.isEmpty()) {
                        android.content.Intent in = new android.content.Intent(MainActivity.this, EmuActivity.class);
                        in.putExtra("sys", se.id);
                        in.putExtra("rom", rl.get(0).getAbsolutePath());
                        in.putExtra("user", activeUser);
                        in.putExtra("resume", autoResume);
                        MainActivity.this.startActivity(in);
                        return;
                    }
                }
            } catch (Throwable t) { }
            resetStage();
            boolean resumed = false;
            if (autoResume && restoreStageState(gi)) { resumed = true; stPaused = true; }
            stTarget = 1f;
            try { stopAmbientMusic(); } catch (Throwable ignored) { }
            if (resumed) toast("Resumed", GM[gi][0] + ": press START to continue");
            else if (!activeRomPath.isEmpty()) toast(activeCoreLabel, "ROM: " + activeRomPath);
        }

        void closeStage() {
            if (stOver) clearStageState(stGame);
            else if (stTarget > 0.5f) { saveStageState(); toast("Progress Saved", GM[stGame][0]); }
            stTarget = 0f;
            try { startAmbientMusic(); } catch (Throwable ignored) { }
            freeViewX = 0f; freeViewY = 0f;
            best[stGame] = Math.max(best[stGame], stScore);
            save();
            rebuildGames();
        }

        void stagePress(int b) {
            if (b == CIR) closeStage();
            else if (b == STA) { if (stOver) restartStage(); else stPaused = !stPaused; }
            else if (b == CRO) {
                if (stOver) restartStage();
                else if (stPaused) stPaused = false;
                else if (boostCD <= 0f) { boost = 0.35f; inv = Math.max(inv, 0.35f); boostCD = 1.1f; }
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
            float over = Math.max(Math.max(storeA, preA), Math.max(accA, loginA));

            if (over < 0.995f) {
                c.save();
                if (over > 0.002f) {
                    float bs = 1f - 0.05f * over;
                    c.scale(bs, bs, sw * 0.5f, sh * 0.5f);
                }
                c.save();
                c.translate(slide, 0f);
                boolean fading = tabFade < 0.985f;
                int lay = 0;
                if (fading) lay = c.saveLayerAlpha(-sw * 0.1f, 0f, sw * 1.1f, sh, (int) ((0.30f + 0.70f * cl(tabFade)) * 255f));
                if (tab == 0) drawGamesHome(c);
                else if (tab == 1) drawLibraryGrid(c);
                else if (tab == 2) drawMedia(c);
                else drawSettings(c);
                if (fading) c.restoreToCount(lay);
                c.restore();
                drawTabs(c, 1f - over);
                if (tab != 0) {
                    drawProfileChip(c, (1f - over) * (tab == 1 ? (1f - searchExpandA) : 1f));
                    if (tab == 1) {
                        float rx0 = chipLeft - 2.6f * u;
                        drawRoundSearchGlass(c, rx0 + (sw - 7f * u - rx0) * searchExpandA, 11.4f * u);
                    }
                }
                c.restore();
                if (over > 0.002f) c.drawRect(0f, 0f, sw, sh, F(al(0xFF000000, 0.45f * over)));
            }

            if (storeA > 0.003f) { int s0 = layerBegin(c, storeA, 0.95f, 0f); drawPspStoreApp(c); c.restoreToCount(s0); }
            if (preA > 0.003f) { int s0 = layerBegin(c, preA, 0.96f, 5f * u); drawPreDownloadPage(c); c.restoreToCount(s0); }
            if (accA > 0.003f) { int s0 = layerBegin(c, accA, 1.04f, 0f); drawAccountSwitchPage(c); c.restoreToCount(s0); }
            if (loginA > 0.003f) { int s0 = layerBegin(c, loginA, 0.96f, 4f * u); drawLoginPage(c); c.restoreToCount(s0); }

            if (viewA > 0.01f) drawViewer(c);

            if (stA > 0.01f) {
                int s2 = layerBegin(c, stA, 0.93f, 0f);
                drawStage(c);
                c.restoreToCount(s2);
            }
            drawStatusBar(c, 1f - cl(stA * 1.4f));

            if (psA > 0.01f) drawPsRoundPills(c);
            if (kbAnim > 0.01f) drawMiniKeyboard(c);
            if (bootActive || bootFade > 0.01f) drawTwentySecondBootSequence(c);

            if (!capturing) {
                drawIsland(c);
                if (stA < 0.5f) {
                    rg.set(sw * 0.5f - 13f * u, sh - 2.4f * u, sw * 0.5f + 13f * u, sh - 1.4f * u);
                    c.drawRoundRect(rg, 0.5f * u, 0.5f * u, F(0x70FFFFFF));
                }
                if (dimIdx > 0) c.drawRect(0f, 0f, sw, sh, F(al(0xFF000000, DIM_A[dimIdx])));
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
            float a = bootActive ? 1f : cl(bootFade);
            if (a <= 0.01f) return;
            float t = bootTimer;
            float cx = sw * 0.5f, cy = sh * 0.5f;
            c.drawRect(0f, 0f, sw, sh, F(al(0xFF000000, a)));

            float wa = cl((t - 4.0f) / 1.2f);
            if (!bootActive) wa = 1f;
            if (wa > 0.01f) {
                ensureWall();
                wpBg.setAlpha((int) (255f * wa * a));
                c.drawRect(0f, 0f, sw, sh, wpBg);
                wpBg.setAlpha(255);
            }

            float la = cl((t - 0.5f) / 1.1f) * (1f - cl((t - 4.0f) / 0.6f));
            if (bootActive && la > 0.01f) {
                float sc = 0.9f + 0.1f * cl((t - 0.5f) / 1.6f) + 0.25f * cl((t - 4.0f) / 0.6f);
                drawBootLogo(c, cx, cy - 3f * u, 9.5f * u * sc, la * a);
                if (Build.VERSION.SDK_INT >= 21) tp.setLetterSpacing(0.32f);
                txt2(c, "PSP BOY", cx, cy + 17f * u, 3.2f * u, al(W_HI, 0.85f * la * a), 1, 1);
                if (Build.VERSION.SDK_INT >= 21) tp.setLetterSpacing(0f);
                float pw = 30f * u, ph0 = 0.9f * u, pxx = cx - pw * 0.5f, pyy = cy + 24f * u;
                float pg = cl((t - 1.6f) / 2.4f);
                rg.set(pxx, pyy, pxx + pw, pyy + ph0);
                c.drawRoundRect(rg, ph0 * 0.5f, ph0 * 0.5f, F(al(W_HI, 0.18f * la * a)));
                rg2.set(pxx, pyy, pxx + pw * pg, pyy + ph0);
                c.drawRoundRect(rg2, ph0 * 0.5f, ph0 * 0.5f, F(al(W_HI, 0.95f * la * a)));
            }

            if (bootActive && t > 4.3f) {
                ensureHello();
                float ht = t - 4.3f;
                int idx = (int) ht;
                float f = ht - idx;
                float ha = cl(f / 0.22f) * cl((1f - f) / 0.22f);
                if (idx >= GREET.length) idx = GREET.length - 1;
                helloP.setAlpha((int) (255f * ha * a));
                c.drawText(GREET[idx], cx, cy + sh * 0.08f, helloP);
            }
            if (bootActive) txt2(c, "Press Cross to skip", cx, sh * 0.93f, 2.2f * u, al(W_DIM, 0.55f * a), 0, 1);
        }

        void drawAccountSwitchPage(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(0x66000000));
            txt2(c, DATEF.format(new Date()), sw * 0.5f, 21.6f * u, 3.6f * u, W_MID, 1, 1);
            txt2(c, clockS, sw * 0.5f, 39.6f * u, 17f * u, W_HI, 2, 1);

            int totalA = accounts.size() + 1;
            float orbR = Math.min(7.2f * u, ((sw - 24f * u) / totalA) / 2.8f);
            float gap = orbR * 0.9f;
            float rowW = totalA * (orbR * 2f) + (totalA - 1) * gap;
            float startX = sw * 0.5f - rowW * 0.5f + orbR;
            float cy = 62f * u;

            for (int i = 0; i < totalA; i++) {
                float cx = startX + i * (orbR * 2f + gap);
                boolean foc = (i == accSel);
                float r = orbR * (foc ? 1.12f : 0.96f);
                if (i < accounts.size()) {
                    String uName = accounts.get(i);
                    drawAvatar(c, uName, cx, cy, r, 1f);
                    c.drawCircle(cx, cy, r + 0.7f * u, S(foc ? al(accent(), 1f) : 0x33FFFFFF, (foc ? 0.7f : 0.3f) * u));
                    txt2(c, fit(uName, 2.7f * u, foc, orbR * 2.8f), cx, cy + r + 5.2f * u, 2.7f * u, foc ? W_HI : W_MID, foc ? 1 : 0, 1);
                    if (uName.equals(activeUser)) txt2(c, "Active", cx, cy + r + 8.8f * u, 2.0f * u, IOS_GREEN, 1, 1);
                    else if (!getAccountPassword(uName).isEmpty()) txt2(c, "Password", cx, cy + r + 8.8f * u, 2.0f * u, W_DIM, 0, 1);
                } else {
                    c.drawCircle(cx, cy, r, F(0xFF2C2C2E));
                    c.drawCircle(cx, cy, r + 0.7f * u, S(foc ? al(accent(), 1f) : 0x33FFFFFF, (foc ? 0.7f : 0.3f) * u));
                    txt2(c, "+", cx, cy + 2.4f * u, 7f * u, W_HI, 0, 1);
                    txt2(c, "Add / Sign In", cx, cy + r + 5.2f * u, 2.7f * u, foc ? W_HI : W_MID, foc ? 1 : 0, 1);
                }
            }
            if (accSel < accounts.size()) {
                String nm = accounts.get(accSel);
                int og = sp.getString(accKey(nm, "owned"), "").trim().isEmpty() ? 0 : sp.getString(accKey(nm, "owned"), "").split(",").length;
                txt2(c, og + (og == 1 ? " game in library" : " games in library"), sw * 0.5f, 82.4f * u, 2.6f * u, W_DIM, 0, 1);
            }
            float cueX = 8f * u;
            cueX = cue(c, CRO, "Sign In", cueX, 94.5f * u);
            cueX = cue(c, TRI, "Profile Photo", cueX, 94.5f * u);
            cue(c, CIR, "Back", cueX, 94.5f * u);
        }

        void drawLoginPage(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(0xB0000000));
            txt2(c, "Sign In", sw * 0.5f, 18.5f * u, 5.4f * u, W_HI, 2, 1);
            txt2(c, "Use your username and password. A saved backup restores your library.", sw * 0.5f, 23.6f * u, 2.5f * u, W_MID, 0, 1);

            String[] labels = {"Username", "Password", "Sign In"};
            String maskPass = loginPassInput.isEmpty() ? "Optional" : new String(new char[loginPassInput.length()]).replace('\0', '\u2022');
            String[] vals = {loginUserInput.isEmpty() ? "Required" : loginUserInput, maskPass, ""};
            float fw = Math.min(100f * u, sw - 28f * u), fx = (sw - fw) * 0.5f;
            for (int i = 0; i < 3; i++) {
                float y = 27.6f * u + i * 11.6f * u;
                boolean foc = (i == loginField);
                if (i < 2) {
                    glass(c, fx, y, fx + fw, y + 9.6f * u, 3.0f * u, 1f);
                    if (foc) c.drawRoundRect(rg, 3.0f * u, 3.0f * u, S(accent(), 0.55f * u));
                    txt2(c, labels[i], fx + 4f * u, y + 6.0f * u, 3.0f * u, W_HI, foc ? 1 : 0, 0);
                    txt2(c, fit(vals[i], 3.0f * u, false, fw * 0.55f), fx + fw - 4f * u, y + 6.0f * u, 3.0f * u,
                            (i == 0 && loginUserInput.isEmpty()) || (i == 1 && loginPassInput.isEmpty()) ? W_DIM : W_HI, 0, 2);
                } else {
                    rg.set(fx, y, fx + fw, y + 9.6f * u);
                    c.drawRoundRect(rg, 3.0f * u, 3.0f * u, F(foc ? accent() : al(accent(), 0.55f)));
                    txt2(c, labels[i], sw * 0.5f, y + 6.1f * u, 3.2f * u, W_HI, 2, 1);
                }
            }
            float cueX = 8f * u;
            cueX = cue(c, CRO, "Edit / Submit", cueX, 94.5f * u);
            cue(c, CIR, "Back", cueX, 94.5f * u);
        }

        void drawBackdrop(Canvas c) {
            ensureWall();
            c.drawRect(0f, 0f, sw, sh, wpBg);
            float t = capturing ? 0f : ambientTime;
            c.save();
            c.translate(sw * (0.30f + 0.06f * (float) Math.sin(t * 0.21f)), sh * (0.08f + 0.05f * (float) Math.cos(t * 0.17f)));
            c.drawCircle(0f, 0f, sw * 0.42f, wpG1);
            c.restore();
            c.save();
            c.translate(sw * (0.80f + 0.05f * (float) Math.cos(t * 0.19f)), sh * (0.98f + 0.04f * (float) Math.sin(t * 0.23f)));
            c.drawCircle(0f, 0f, sw * 0.38f, wpG2);
            c.restore();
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
            float r = 1.9f * u;
            c.drawCircle(x + r, y - 0.95f * u, r, F(0x33FFFFFF));
            glyph(c, b, x + r, y - 0.95f * u, r * 0.62f, W_HI);
            txt2(c, label, x + r * 2f + 1.2f * u, y, 2.7f * u, W_MID, 0, 0);
            return x + r * 2f + 1.2f * u + tw2(label, 2.7f * u, 0) + 3.4f * u;
        }

        void drawRoundSearchGlass(Canvas c, float rightX, float cy) {
            float r = 3.0f * u;
            float expW = 26f * u * searchExpandA;
            float left = rightX - (r * 2f + expW);
            rg.set(left, cy - r, rightX, cy + r);
            c.drawRoundRect(rg, r, r, F(al(0xFF3A3A3C, searchExpanded ? 0.9f : 0.55f)));
            if (searchExpanded) c.drawRoundRect(rg, r, r, S(al(accent(), 0.9f), 0.35f * u));
            float ix = rightX - r;
            c.drawCircle(ix - 0.25f * u, cy - 0.25f * u, 1.15f * u, S(W_HI, 0.38f * u));
            c.drawLine(ix + 0.6f * u, cy + 0.6f * u, ix + 1.6f * u, cy + 1.6f * u, S(W_HI, 0.4f * u));
            if (searchExpandA > 0.25f) {
                String q = searchQuery.isEmpty() ? "Search" : searchQuery;
                txt2(c, fit(q, 2.5f * u, false, expW - 1.0f * u), left + 2.4f * u, cy + 0.9f * u, 2.5f * u,
                        searchQuery.isEmpty() ? W_DIM : W_HI, 0, 0);
            }
        }

        void drawGamesHome(Canvas c) {
            int n = gl.size() + 1;
            selHome = clInt(selHome, 0, n - 1);

            float hx = 7f * u, hy = 25.2f * u, ar = 5.4f * u;
            drawAvatar(c, activeUser, hx + ar, hy, ar, 1f);
            c.drawCircle(hx + ar, hy, ar + 0.55f * u, S(al(accent(), 0.95f), 0.45f * u));
            float tx0 = hx + ar * 2f + 3.2f * u;
            txt2(c, greeting(), tx0, hy - 1.3f * u, 2.7f * u, W_DIM, 0, 0);
            txt2(c, fit(activeUser, 5.4f * u, true, 80f * u), tx0, hy + 5.0f * u, 5.4f * u, W_HI, 2, 0);
            float tot = 0f;
            for (int i = 0; i < GM.length; i++) if (owned[i]) tot += played[i];
            txt2(c, gl.size() + (gl.size() == 1 ? " game" : " games") + "  \u00B7  " + fmtPlayed(tot).replace(" played", ""),
                    sw - 7f * u, hy + 4.2f * u, 2.7f * u, W_DIM, 0, 2);

            float iconS = 25f * u, gap = 6.0f * u, pad = 8f * u, topY = 37.0f * u;
            float tgt = Math.max(0f, selHome * (iconS + gap) - sw * 0.30f);
            scrHome = sm(scrHome, tgt, 14f);
            float x = pad - scrHome;
            c.save();
            c.clipRect(0f, 33f * u, sw, 72f * u);
            for (int i = 0; i < n; i++) {
                boolean focused = (zone == 1 && i == selHome);
                boolean cur = (i == selHome);
                float f = focused ? 1f : (cur ? 0.35f : 0f);
                float s2 = iconS * (1f + 0.12f * f);
                float cx0 = x + iconS * 0.5f, cy0 = topY + iconS * 0.5f - 1.2f * u * f;
                if (cx0 > -iconS && cx0 < sw + iconS) {
                    drawAppIcon(c, i == 0 ? -1 : gl.get(i - 1), cx0, cy0, s2, focused);
                    String lab = (i == 0) ? "PSP Store" : GM[gl.get(i - 1)][0];
                    txt2(c, fit(lab, 2.7f * u, focused, iconS + gap * 0.8f), cx0, topY + iconS + 5.6f * u, 2.7f * u,
                            focused ? W_HI : W_MID, focused ? 1 : 0, 1);
                }
                x += iconS + gap;
            }
            c.restore();

            float cardY = 72.6f * u, cardH = 17.4f * u;
            glass(c, 7f * u, cardY, sw - 7f * u, cardY + cardH, 3.8f * u, 1f);
            String title, s1, s2b, pl;
            if (selHome == 0) {
                title = "PSP Store";
                s1 = GM.length + " free titles for " + PLATFORMS.length + " consoles  \u00B7  new games every update";
                s2b = gl.isEmpty() ? "Your library is empty. Open the store to download your first game."
                        : gl.size() + " downloaded in " + activeUser + "'s library";
                pl = "Open";
            } else {
                int gi = gl.get(selHome - 1);
                title = GM[gi][0];
                s1 = GM[gi][1] + "  \u00B7  " + GM[gi][2] + "  \u00B7  Best " + best[gi];
                s2b = (resumeAvail[gi] ? "Saved progress ready  \u00B7  " : "") + fmtPlayed(played[gi]) + "  \u00B7  " + fmtAgo(lastPlayedAt[gi]);
                pl = resumeAvail[gi] ? "Resume" : "Play";
            }
            float pw = tw2(pl, 3.0f * u, 2) + 10f * u, ph0 = 7.4f * u;
            float px1 = sw - 7f * u - 3.4f * u - pw, py1 = cardY + (cardH - ph0) * 0.5f;
            float textW = px1 - 11f * u - 3f * u;
            txt2(c, fit(title, 4.4f * u, true, textW), 11f * u, cardY + 6.6f * u, 4.4f * u, W_HI, 2, 0);
            txt2(c, fit(s1, 2.65f * u, false, textW), 11f * u, cardY + 11.2f * u, 2.65f * u, W_MID, 0, 0);
            txt2(c, fit(s2b, 2.35f * u, false, textW), 11f * u, cardY + 14.9f * u, 2.35f * u, W_DIM, 0, 0);
            rg.set(px1, py1, px1 + pw, py1 + ph0);
            c.drawRoundRect(rg, ph0 * 0.5f, ph0 * 0.5f, F(zone == 1 ? accent() : al(accent(), 0.55f)));
            txt2(c, pl, px1 + pw * 0.5f, py1 + ph0 * 0.5f + 1.1f * u, 3.0f * u, W_HI, 2, 1);

            float cx = 7f * u;
            cx = cue(c, CRO, selHome == 0 ? "Open Store" : (resumeAvail[Math.max(0, selHome == 0 ? 0 : gl.get(selHome - 1))] ? "Resume" : "Play"), cx, 94.5f * u);
            cue(c, TRI, "Switch Account", cx, 94.5f * u);
        }

        void drawLibraryGrid(Canvas c) {
            if (gl.isEmpty()) {
                drawAppIcon(c, -1, sw * 0.5f, 40f * u, 17f * u, false);
                txt2(c, activeUser + "'s Library is Empty", sw * 0.5f, 62f * u, 4.8f * u, W_HI, 2, 1);
                txt2(c, "Download games from the PSP Store and they will appear here", sw * 0.5f, 68.5f * u, 2.7f * u, W_DIM, 0, 1);
                cue(c, CRO, "Open PSP Store", sw * 0.5f - 14f * u, 82f * u);
                return;
            }
            selLib = clInt(selLib, 0, gl.size() - 1);
            int cols = 3;
            int selRow = selLib / cols;
            float padX = 7f * u, gapX = 3.4f * u, gapY = 3.2f * u;
            float cardW = Math.max(30f * u, (sw - padX * 2f - gapX * 2f) / 3f);
            float cardH = 20f * u;
            scrLibY = sm(scrLibY, Math.max(0f, selRow * (cardH + gapY) - cardH * 0.4f), 14f);
            float clipT = 16.4f * u, clipB = sh - 8.0f * u;
            c.save();
            c.clipRect(padX - 1.2f * u, clipT, sw - padX + 1.2f * u, clipB);
            for (int i = 0; i < gl.size(); i++) {
                int r = i / cols, col = i % cols;
                float x = padX + col * (cardW + gapX);
                float y = 17.8f * u + r * (cardH + gapY) - scrLibY;
                if (y + cardH < clipT || y > clipB) continue;
                int gi = gl.get(i);
                boolean foc = (zone == 1 && i == selLib);
                c.save();
                if (foc) c.scale(1.035f, 1.035f, x + cardW * 0.5f, y + cardH * 0.5f);
                glass(c, x, y, x + cardW, y + cardH, 3.2f * u, 1f);
                if (foc) c.drawRoundRect(rg, 3.2f * u, 3.2f * u, S(W_HI, 0.55f * u));
                drawAppIcon(c, gi, x + 2.8f * u + 7f * u, y + cardH * 0.5f, 14f * u, false);
                float tx = x + 19.6f * u, tmw = cardW - 22f * u;
                txt2(c, fit(GM[gi][0], 3.0f * u, true, tmw), tx, y + 7.2f * u, 3.0f * u, W_HI, 1, 0);
                txt2(c, GM[gi][1] + "  \u00B7  " + GM[gi][2], tx, y + 11.6f * u, 2.25f * u, W_MID, 0, 0);
                txt2(c, fit("Best " + best[gi] + "  \u00B7  " + fmtPlayed(played[gi]).replace(" played", ""), 2.15f * u, false, tmw),
                        tx, y + 15.2f * u, 2.15f * u, W_DIM, 0, 0);
                if (resumeAvail[gi]) txt2(c, "Resume ready", tx, y + 18.2f * u, 2.0f * u, accent(), 1, 0);
                c.restore();
            }
            c.restore();
            float cx = 7f * u;
            cx = cue(c, CRO, "Play", cx, 94.5f * u);
            cx = cue(c, TRI, "Search", cx, 94.5f * u);
            cue(c, SQU, "Remove", cx, 94.5f * u);
        }

        void drawPspStoreApp(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(0xFF0B0B0F));
            ensureStoreCover();
            txt2(c, "\u2039 Home", 7f * u, 11.4f * u, 3.0f * u, accent(), 1, 0);
            txt2(c, "PSP Store", sw * 0.5f, 11.4f * u, 3.2f * u, W_HI, 1, 1);
            drawRoundSearchGlass(c, sw - 7f * u, 9.8f * u);
            txt2(c, "Games", 7f * u, 24.6f * u, 7.0f * u, W_HI, 2, 0);
            txt2(c, "Free downloads for every console", 7f * u, 29.6f * u, 2.7f * u, W_DIM, 0, 0);

            float px0 = 7f * u, py0 = 33.2f * u, ph2 = 5.8f * u;
            for (int i = 0; i < CATS.length; i++) {
                float cw = tw2(CATS[i], 2.7f * u, 1) + 6.0f * u;
                boolean sel = (i == storeFilt);
                boolean foc = (storeZone == 1 && sel);
                rg3.set(px0, py0, px0 + cw, py0 + ph2);
                c.drawRoundRect(rg3, ph2 * 0.5f, ph2 * 0.5f, F(sel ? accent() : 0xFF2C2C2E));
                if (foc) c.drawRoundRect(rg3, ph2 * 0.5f, ph2 * 0.5f, S(W_HI, 0.5f * u));
                txt2(c, CATS[i], px0 + cw * 0.5f, py0 + ph2 * 0.5f + 1.0f * u, 2.7f * u, sel ? W_HI : W_MID, sel ? 1 : 0, 1);
                px0 += cw + 2.2f * u;
            }

            if (sl.isEmpty()) {
                txt2(c, "No matching titles", sw * 0.5f, 62f * u, 3.8f * u, W_DIM, 0, 1);
            } else {
                storeSel = clInt(storeSel, 0, sl.size() - 1);
                float cardTop = 43.4f * u, cardH = 40f * u, gapS = 3.8f * u;
                float wF = 70f * u, wN = 38f * u;
                float xSel = 0f;
                for (int i = 0; i < storeSel; i++) xSel += (i == 0 ? wF : wN) + gapS;
                scrStore = sm(scrStore, Math.max(0f, xSel - sw * 0.16f), 14f);
                float x = 7f * u - scrStore;
                for (int i = 0; i < sl.size(); i++) {
                    int gi = sl.get(i);
                    float w = (i == 0) ? wF : wN;
                    if (x > sw + 4f * u) break;
                    if (x + w >= -4f * u) {
                        boolean foc = (storeZone == 2 && i == storeSel);
                        float cx0 = x + w * 0.5f, cy0 = cardTop + cardH * 0.5f;
                        c.save();
                        if (foc) c.scale(1.045f, 1.045f, cx0, cy0);
                        glass(c, x, cardTop, x + w, cardTop + cardH, 3.4f * u, 1f);
                        if (foc) c.drawRoundRect(rg, 3.4f * u, 3.4f * u, S(W_HI, 0.55f * u));
                        if (i == 0) {
                            c.save();
                            pt2.reset();
                            rg3.set(x, cardTop, x + w, cardTop + 24f * u);
                            pt2.addRoundRect(rg3, new float[]{3.4f * u, 3.4f * u, 3.4f * u, 3.4f * u, 0f, 0f, 0f, 0f}, Path.Direction.CW);
                            c.clipPath(pt2);
                            c.drawBitmap(storeCover, null, rg3, logoPaint);
                            c.restore();
                            txt2(c, "FEATURED  \u00B7  " + GM[gi][1], x + 3.2f * u, cardTop + 28.6f * u, 2.0f * u, accent(), 2, 0);
                            float pw = 17f * u;
                            txt2(c, fit(GM[gi][0], 3.6f * u, true, w - pw - 9f * u), x + 3.2f * u, cardTop + 34.4f * u, 3.6f * u, W_HI, 2, 0);
                            storePill(c, x + w - 3.2f * u - pw, cardTop + 29.8f * u, pw, 6.4f * u, gi);
                        } else {
                            drawAppIcon(c, gi, x + 3f * u + 8.5f * u, cardTop + 3f * u + 8.5f * u, 17f * u, false);
                            txt2(c, "\u2605 " + GM[gi][4], x + w - 3f * u, cardTop + 7.2f * u, 2.3f * u, W_MID, 1, 2);
                            txt2(c, GM[gi][3] + " MB", x + w - 3f * u, cardTop + 11.6f * u, 2.0f * u, W_DIM, 0, 2);
                            txt2(c, fit(GM[gi][0], 3.0f * u, true, w - 6f * u), x + 3f * u, cardTop + 26.2f * u, 3.0f * u, W_HI, 1, 0);
                            txt2(c, GM[gi][1] + "  \u00B7  " + GM[gi][2], x + 3f * u, cardTop + 30.2f * u, 2.2f * u, W_DIM, 0, 0);
                            storePill(c, x + 3f * u, cardTop + cardH - 3.2f * u - 6.0f * u, w - 6f * u, 6.0f * u, gi);
                        }
                        c.restore();
                    }
                    x += w + gapS;
                }
                int cur = sl.get(storeSel);
                txt2(c, fit(GM[cur][5], 2.6f * u, false, sw - 14f * u), 7f * u, 89.4f * u, 2.6f * u, W_MID, 0, 0);
            }

            float cx = 7f * u;
            cx = cue(c, CRO, "Details", cx, 94.5f * u);
            cx = cue(c, TRI, "Search", cx, 94.5f * u);
            cue(c, CIR, "Back", cx, 94.5f * u);
        }

        void drawPreDownloadPage(Canvas c) {
            int gi = clInt(preDlGame, 0, GM.length - 1);
            c.drawRect(0f, 0f, sw, sh, F(0xFF0B0B0F));
            txt2(c, "\u2039 Store", 7f * u, 11.4f * u, 3.0f * u, accent(), 1, 0);

            drawAppIcon(c, gi, 7f * u + 15f * u, 34f * u, 30f * u, false);
            float tx = 7f * u + 35f * u;
            txt2(c, fit(GM[gi][0], 6.2f * u, true, sw - tx - 8f * u), tx, 27.2f * u, 6.2f * u, W_HI, 2, 0);
            txt2(c, GM[gi][1] + "  \u00B7  " + GM[gi][2], tx, 33.4f * u, 3.0f * u, W_DIM, 0, 0);
            txt2(c, owned[gi] ? "In " + activeUser + "'s library" : "Free", tx, 39.0f * u, 2.7f * u, owned[gi] ? IOS_GREEN : W_MID, 1, 0);

            String[] sl2 = {"RATING", "SIZE", "CONSOLE", "GENRE"};
            String[] sv = {"\u2605 " + GM[gi][4], GM[gi][3] + " MB", GM[gi][1], GM[gi][2]};
            float tg = 2.4f * u, tw0 = (sw - 14f * u - tg * 3f) / 4f;
            for (int i = 0; i < 4; i++) {
                float x = 7f * u + i * (tw0 + tg);
                glass(c, x, 51.6f * u, x + tw0, 62.4f * u, 2.8f * u, 1f);
                txt2(c, sl2[i], x + tw0 * 0.5f, 55.6f * u, 1.9f * u, W_DIM, 1, 1);
                txt2(c, fit(sv[i], 3.4f * u, true, tw0 - 3f * u), x + tw0 * 0.5f, 60.4f * u, 3.4f * u, W_HI, 2, 1);
            }
            java.util.ArrayList<String> ls = wrap(GM[gi][5], 2.7f * u, false, sw - 14f * u, 2);
            for (int i = 0; i < ls.size(); i++) txt2(c, ls.get(i), 7f * u, 68.0f * u + i * 4.0f * u, 2.7f * u, W_MID, 0, 0);

            if (dlProg[gi] >= 0f) {
                float pBarW = sw - 14f * u;
                rg3.set(7f * u, 77.0f * u, 7f * u + pBarW, 78.6f * u);
                c.drawRoundRect(rg3, 0.8f * u, 0.8f * u, F(0x33FFFFFF));
                rg2.set(7f * u, 77.0f * u, 7f * u + pBarW * cl(dlProg[gi]), 78.6f * u);
                c.drawRoundRect(rg2, 0.8f * u, 0.8f * u, F(dlPaused[gi] ? W_DIM : accent()));
            }

            String act0 = owned[gi] ? (resumeAvail[gi] ? "Resume" : "Play") : (dlProg[gi] >= 0f ? (dlPaused[gi] ? "Resume Download" : "Pause") : "Get");
            String act1 = (dlProg[gi] >= 0f) ? "Cancel" : (owned[gi] ? "Remove" : "Store");
            String act2 = "Back";
            String[] btns = {act0, act1, act2};
            float bx = 7f * u, by = 81.4f * u, bh = 8.0f * u;
            for (int i = 0; i < 3; i++) {
                float bw = Math.max(22f * u, tw2(btns[i], 3.0f * u, 2) + 8f * u);
                boolean foc = (i == preDlAction);
                rg3.set(bx, by, bx + bw, by + bh);
                int fill = (i == 0) ? accent() : 0xFF2C2C2E;
                c.drawRoundRect(rg3, bh * 0.5f, bh * 0.5f, F(fill));
                if (foc) c.drawRoundRect(rg3, bh * 0.5f, bh * 0.5f, S(W_HI, 0.6f * u));
                txt2(c, btns[i], bx + bw * 0.5f, by + bh * 0.5f + 1.1f * u, 3.0f * u, i == 0 ? W_HI : (foc ? W_HI : W_MID), 2, 1);
                bx += bw + 3.2f * u;
            }
            cue(c, CIR, "Back to Store", 7f * u, 94.5f * u);
        }

        void drawMedia(Canvas c) {
            txt2(c, "Captures", 7f * u, 26f * u, 6.4f * u, W_HI, 2, 0);
            if (caps.isEmpty()) {
                txt2(c, "No Captures Yet", sw * 0.5f, 52f * u, 4.6f * u, W_HI, 2, 1);
                txt2(c, "Press CAP to save screenshots into PSP BOY FILES/Captures", sw * 0.5f, 58.5f * u, 2.7f * u, W_DIM, 0, 1);
                return;
            }
            txt2(c, caps.size() + (caps.size() == 1 ? " capture" : " captures"), 7f * u, 31.6f * u, 2.7f * u, W_DIM, 0, 0);
            selMedia = clInt(selMedia, 0, caps.size() - 1);
            float baseY = 66f * u, th = 27f * u, cw = th * 1.75f, gap = 4.0f * u;
            scrMedia = sm(scrMedia, Math.max(0f, selMedia * (cw + gap) - sw * 0.25f), 16f);
            float x = 7f * u - scrMedia;
            for (int i = 0; i < caps.size(); i++) {
                boolean foc = (zone == 1 && i == selMedia);
                if (x + cw > -2f * u && x < sw + 2f * u) {
                    float cx0 = x + cw * 0.5f, cy0 = baseY - th * 0.5f;
                    c.save();
                    if (foc) c.scale(1.06f, 1.06f, cx0, cy0);
                    rg3.set(x, baseY - th, x + cw, baseY);
                    c.save();
                    pt2.reset();
                    pt2.addRoundRect(rg3, 2.6f * u, 2.6f * u, Path.Direction.CW);
                    c.clipPath(pt2);
                    c.drawBitmap(caps.get(i), null, rg3, bp);
                    c.restore();
                    c.drawRoundRect(rg3, 2.6f * u, 2.6f * u, S(foc ? W_HI : 0x33FFFFFF, (foc ? 0.6f : 0.3f) * u));
                    c.restore();
                }
                x += cw + gap;
            }
            txt2(c, "Capture " + (caps.size() - selMedia) + " of " + caps.size(), 7f * u, 78f * u, 3.6f * u, W_HI, 1, 0);
            float cx = 7f * u;
            cx = cue(c, CRO, "View", cx, 94.5f * u);
            cx = cue(c, SQU, "Delete", cx, 94.5f * u);
            cue(c, CIR, "Tabs", cx, 94.5f * u);
        }

        void drawSettings(Canvas c) {
            if (inSetSub && setCat == 4 && setSubIdx == 0) { drawStorageBreakdownSubpage(c); return; }
            if (inSetSub && sysPageOpen) { drawSystemsPage(c); return; }

            float sbx = 7f * u, sbw = 55f * u, rowH = 10.2f * u, top = 17.6f * u;
            glass(c, sbx, top - 1.2f * u, sbx + sbw, top + SET_CAT.length * rowH + 1.2f * u, 3.6f * u, 0.9f);
            for (int i = 0; i < SET_CAT.length; i++) {
                float y = top + i * rowH;
                boolean sel = (i == setCat);
                if (sel) {
                    int fill = inSetSub ? 0x40FFFFFF : accent();
                    float fa = inSetSub ? 1f : (0.35f + 0.65f * rowF[i]);
                    rg.set(sbx + 1.2f * u, y + 0.5f * u, sbx + sbw - 1.2f * u, y + rowH - 0.5f * u);
                    c.drawRoundRect(rg, 2.6f * u, 2.6f * u, F(al(fill, fa)));
                }
                float icx = sbx + 5.6f * u, icy = y + rowH * 0.5f;
                squircle(pt, icx, icy, 3.1f * u);
                c.drawPath(pt, F(SET_ICON_BG[i]));
                drawSymbol(c, SET_SYM[i], icx, icy, 1.85f * u, 0xFFFFFFFF);
                txt2(c, fit(SET_CAT[i], 3.1f * u, sel, sbw - 14f * u), sbx + 11.4f * u, icy + 1.1f * u, 3.1f * u,
                        (sel && !inSetSub && zone == 1) ? W_HI : (sel ? W_HI : W_MID), sel ? 1 : 0, 0);
            }

            float x0 = 68f * u, w = sw - 7f * u - x0;
            txt2(c, SET_CAT[setCat], x0 + 1f * u, 22.6f * u, 4.4f * u, W_HI, 2, 0);
            txt2(c, fit(SET_SUB[setCat], 2.5f * u, false, w - 2f * u), x0 + 1f * u, 27.6f * u, 2.5f * u, W_DIM, 0, 0);

            String[][] rows = getSubRows(setCat);
            float rowH2 = 11.4f * u;
            float areaTop = 31f * u, areaBot = 91.5f * u;
            float tgt = inSetSub ? Math.max(0f, (setSubIdx + 1) * rowH2 + 0.6f * u - (areaBot - areaTop)) : 0f;
            subScroll = sm(subScroll, tgt, 14f);
            float gy = areaTop - subScroll;
            boolean snap = (swCatLast != setCat);
            swCatLast = setCat;

            c.save();
            c.clipRect(x0 - 1f * u, areaTop - 1.5f * u, x0 + w + 1f * u, areaBot + 0.3f * u);
            glass(c, x0, gy, x0 + w, gy + rows.length * rowH2, 3.4f * u, 1f);
            for (int i = 0; i < rows.length; i++) {
                float y = gy + i * rowH2;
                if (y > areaBot + 1f * u || y + rowH2 < areaTop - 1f * u) continue;
                boolean foc = inSetSub && i == setSubIdx;
                String type = rows[i][3];
                if (foc) {
                    rg.set(x0 + 0.8f * u, y + 0.6f * u, x0 + w - 0.8f * u, y + rowH2 - 0.6f * u);
                    c.drawRoundRect(rg, 2.6f * u, 2.6f * u, F(al(accent(), 0.30f)));
                    c.drawRoundRect(rg, 2.6f * u, 2.6f * u, S(accent(), 0.5f * u));
                } else if (i > 0) {
                    c.drawLine(x0 + 4f * u, y, x0 + w - 2f * u, y, S(0x22FFFFFF, 0.2f * u));
                }
                boolean info = "i".equals(type);
                txt2(c, fit(rows[i][0], 3.2f * u, foc, w * 0.62f), x0 + 4f * u, y + 5.1f * u, 3.2f * u,
                        info ? W_MID : W_HI, foc ? 1 : 0, 0);
                txt2(c, fit(rows[i][1], 2.2f * u, false, w * 0.60f), x0 + 4f * u, y + 9.0f * u, 2.2f * u, W_DIM, 0, 0);

                float rx = x0 + w - 4f * u, ry = y + rowH2 * 0.5f;
                if ("t".equals(type)) {
                    float swW = 9.6f * u, swH = 5.7f * u;
                    float sx0 = rx - swW, sy0 = ry - swH * 0.5f;
                    float tg = "On".equals(rows[i][2]) ? 1f : 0f;
                    if (i < swAnim.length) swAnim[i] = snap ? tg : sm(swAnim[i], tg, 18f);
                    float k = i < swAnim.length ? swAnim[i] : tg;
                    rg2.set(sx0, sy0, sx0 + swW, sy0 + swH);
                    c.drawRoundRect(rg2, swH * 0.5f, swH * 0.5f, F(mix(0xFF48484A, IOS_GREEN, k)));
                    c.drawCircle(sx0 + swH * 0.5f + k * (swW - swH), ry, swH * 0.5f - 0.5f * u, F(0xFFFFFFFF));
                } else if ("v".equals(type)) {
                    txt2(c, "\u2039   " + rows[i][2] + "   \u203A", rx, ry + 1.1f * u, 3.0f * u, foc ? accent() : W_MID, 1, 2);
                } else if ("a".equals(type)) {
                    txt2(c, rows[i][2] + "  \u203A", rx, ry + 1.1f * u, 3.0f * u, foc ? accent() : W_MID, 1, 2);
                } else if ("p".equals(type)) {
                    drawAvatar(c, activeUser, rx - 3.8f * u, ry, 3.8f * u, 1f);
                } else {
                    txt2(c, rows[i][2], rx, ry + 1.1f * u, 3.0f * u, W_DIM, 0, 2);
                }
            }
            c.restore();

            float cx = 7f * u;
            cx = cue(c, CRO, inSetSub ? "Change" : "Open", cx, 94.5f * u);
            cue(c, CIR, inSetSub ? "Categories" : "Tabs", cx, 94.5f * u);
        }

        void drawStorageBreakdownSubpage(Canvas c) {
            txt2(c, "\u2039 Settings", 8f * u, 20.8f * u, 2.9f * u, accent(), 1, 0);
            txt2(c, "Console Storage", 8f * u, 29.0f * u, 5.2f * u, W_HI, 2, 0);
            txt2(c, fit(stoS, 2.5f * u, false, sw - 16f * u), 8f * u, 34.4f * u, 2.5f * u, W_DIM, 0, 0);

            int[] counts = new int[PLATFORMS.length];
            int totalDl = 0;
            for (int i = 0; i < GM.length; i++) {
                if (!owned[i]) continue;
                totalDl++;
                for (int k = 0; k < PLATFORMS.length; k++) if (PLATFORMS[k].equals(GM[i][1])) counts[k]++;
            }

            glass(c, 8f * u, 38.6f * u, 62f * u, 91f * u, 3.6f * u, 1f);
            float rCx = 35f * u, rCy = 64.5f * u, ringR = 15.5f * u, strokeW = 4.0f * u;
            rf.set(rCx - ringR, rCy - ringR, rCx + ringR, rCy + ringR);
            c.drawCircle(rCx, rCy, ringR, S(0x22FFFFFF, strokeW));
            if (totalDl > 0) {
                float startAng = -90f + (float) Math.sin(ringAnim) * 4f;
                for (int k = 0; k < PLATFORMS.length; k++) {
                    if (counts[k] == 0) continue;
                    float sweep = (counts[k] / (float) totalDl) * 360f;
                    c.drawArc(rf, startAng, Math.max(4f, sweep - 3f), false, S(PLAT_G[k][0], strokeW));
                    startAng += sweep;
                }
            }
            txt2(c, String.valueOf(totalDl), rCx, rCy + 1.6f * u, 6.0f * u, W_HI, 2, 1);
            txt2(c, totalDl == 1 ? "Game" : "Games", rCx, rCy + 5.6f * u, 2.3f * u, W_DIM, 0, 1);

            float lx = 76f * u, ly = 44f * u;
            glass(c, 72f * u, 38.6f * u, sw - 8f * u, 91f * u, 3.6f * u, 1f);
            for (int k = 0; k < PLATFORMS.length; k++) {
                c.drawCircle(lx + 1.2f * u, ly - 0.9f * u, 1.2f * u, F(PLAT_G[k][0]));
                txt2(c, counts[k] + " " + PLATFORMS[k] + (counts[k] == 1 ? " game" : " games"), lx + 4.0f * u, ly, 2.9f * u,
                        counts[k] > 0 ? W_HI : W_DIM, counts[k] > 0 ? 1 : 0, 0);
                ly += 6.0f * u;
            }
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < gl.size(); i++) {
                int gi = gl.get(i);
                if (i > 0) names.append("  \u00B7  ");
                names.append(GM[gi][0]);
            }
            txt2(c, fit(gl.isEmpty() ? "No games downloaded yet" : names.toString(), 2.3f * u, false, sw - lx - 12f * u),
                    lx, 78.6f * u, 2.3f * u, W_MID, 0, 0);
            txt2(c, "Captures: " + caps.size() + " in PSP BOY FILES/Captures", lx, 84.0f * u, 2.3f * u, W_DIM, 0, 0);

            float cx = 8f * u;
            cx = cue(c, DN, "More options", cx, 94.5f * u);
            cue(c, CIR, "Back", cx, 94.5f * u);
        }

        String[][] getSubRows(int cat) {
            String[] dzN = {"Low", "Medium", "High"};
            if (cat == 0) {
                return new String[][]{
                        {"Frame Rate Target", "Measured " + measFps + " FPS. Asks the display for " + fps + " Hz", fps + " FPS", "v"},
                        {"Display Sharpness Mode", "Smooth, Crisp, LCD scanlines or HD outline", DISPN[dispMode], "v"},
                        {"Glass Reflection Sheen", "Soft highlight across the screen", glassSheen ? "On" : "Off", "t"},
                        {"Screen Brightness", "Dims the whole console interface", DIMN[dimIdx], "v"},
                        {"Show FPS Counter", "Live frame rate in the status bar", showFps ? "On" : "Off", "t"}};
            } else if (cat == 1) {
                return new String[][]{
                        {"Shell Color Theme", "Changes the console body color", THN[theme], "v"},
                        {"Wallpaper", "Animated background behind everything", WALLN[wallIdx], "v"},
                        {"Accent Color", "Buttons, highlights and focus rings", ACCN[accentIdx], "v"},
                        {"UI Motion Animations", "Full, Reduced or Off", anim == 0 ? "Full" : (anim == 1 ? "Reduced" : "Off"), "v"},
                        {"Large Interface Text", "Increase UI text size", large ? "On" : "Off", "t"},
                        {"Dynamic Island", "Notifications and live activities", ISLN[islandMode], "v"}};
            } else if (cat == 2) {
                return new String[][]{
                        {"Controller Haptics", "Vibration when you press buttons", hap == 0 ? "Off" : (hap == 1 ? "Light" : "Strong"), "v"},
                        {"Stick Deadzone", "Ignore small stick movement", dzN[deadzone], "v"},
                        {"Right Stick Free View Y", "Invert the vertical camera look", invertFreeViewY ? "Inverted" : "Normal", "v"},
                        {"Menu Sounds", "Tick sound when moving in menus", menuSound ? "On" : "Off", "t"},
                        {"Background Music", "Ambient music in the menus", musicOn ? "On" : "Off", "t"}};
            } else if (cat == 3) {
                return new String[][]{
                        {"Switch Account", "Signed in as " + activeUser, "Open", "a"},
                        {"Profile Photo", "Pick a picture from your gallery", "", "p"},
                        {"Auto-Resume Games", "Continue exactly where you stopped", autoResume ? "On" : "Off", "t"},
                        {"Auto Backup", "Keeps " + activeUser + ".pspboy in PSP BOY FILES/Backups", autoBackup ? "On" : "Off", "t"},
                        {"Back Up Account Now", "Library, progress, settings and photo", "Back Up", "a"},
                        {"Restore Account Backup", restoreT > 0f ? "Press again to replace current data" : "Load the saved backup for this profile", restoreT > 0f ? "Confirm" : "Restore", "a"},
                        {"Boot Animation", "Play the startup animation", bootEnabled ? "On" : "Off", "t"},
                        {"Replay Boot Animation", "Watch the startup now", "Play", "a"}};
            } else if (cat == 4) {
                return new String[][]{
                        {"Console Storage & Ring Breakdown", stoS, "View", "a"},
                        {"Clear Saved Game Progress", "Forget resume points for " + activeUser, clrT > 0f ? "Confirm" : "Clear", "a"},
                        {"Reset Library & Captures", "Press twice to confirm", resetT > 0f ? "Confirm" : "Reset", "a"}};
            } else if (cat == 5) {
                return new String[][]{
                        {"Console Catalog", "Browse every console and its ROM, core and BIOS status", "Open", "a"},
                        {"Rescan ROM Library", "Look for new games, cores and BIOS files", sysScanning ? "Scanning" : "Scan", "a"},
                        {"Supported Consoles", "Consoles that have an emulator core", sysSupported + " of " + sysTotal, "i"},
                        {"Ready To Play", "Core installed and BIOS found", sysScanned ? String.valueOf(sysReadyCount) : "...", "i"},
                        {"ROM Files Found", "Games detected in PSP BOY FILES/ROMs", sysScanned ? String.valueOf(sysRomFiles) : "...", "i"},
                        {"Built-in Store Games", "Titles available in PSP Store", String.valueOf(GM.length), "i"}};
            } else {
                return new String[][]{
                        {"PSP BOY OS", "Handheld console operating system", "2.0", "i"},
                        {"Hardware", sysS.isEmpty() ? "Reading device..." : sysS, (totalRamMb / 1024) + " GB", "i"},
                        {"Active Profile", "Signed in on this console", activeUser, "i"},
                        {"Profiles", "Accounts on this console", String.valueOf(accounts.size()), "i"},
                        {"Control Center", "Press the PS button anywhere", "PS", "i"},
                        {"Data Folder", "ROMs, BIOS, Cores, Captures, Backups", "PSP BOY FILES", "i"}};
            }
        }

        void drawPsRoundPills(Canvas c) {
            c.drawRect(0f, 0f, sw, sh, F(al(0xFF000000, 0.5f * psA)));
            float pw = 92f * u, ph0 = 54f * u;
            float sc = 0.9f + 0.1f * psA;
            float cx0 = sw * 0.5f, cy0 = sh * 0.52f;
            c.save();
            c.scale(sc, sc, cx0, cy0);
            float x = cx0 - pw * 0.5f, y = cy0 - ph0 * 0.5f;
            glass(c, x, y, x + pw, y + ph0, 5f * u, psA);
            txt2(c, "Control Center", cx0, y + 7.2f * u, 2.9f * u, al(W_HI, psA), 1, 1);
            int cols = 4;
            float tile = 14.5f * u, gx = (pw - cols * tile) / (cols + 1);
            for (int i = 0; i < PS_PILLS.length; i++) {
                int r = i / cols, col = i % cols;
                float tx = x + gx + col * (tile + gx) + tile * 0.5f;
                float ty = y + 19f * u + r * (tile + 10.5f * u) + tile * 0.5f;
                boolean foc = (i == psSel);
                boolean on = (i == 5 && spd2);
                squircle(pt, tx, ty, tile * 0.5f * (foc ? 1.08f : 1f));
                c.drawPath(pt, F(al((foc || on) ? accent() : 0xFF48484A, (foc ? 1f : 0.85f) * psA)));
                drawSymbol(c, PS_SYM[i], tx, ty, tile * 0.26f, al(W_HI, psA));
                txt2(c, PS_PILLS[i], tx, ty + tile * 0.5f + 3.8f * u, 2.2f * u, al(foc ? W_HI : W_MID, psA), foc ? 1 : 0, 1);
            }
            c.restore();
        }

        void drawMiniKeyboard(Canvas c) {
            float kw = sw * 0.72f, kh = 34f * u;
            float kx = (sw - kw) * 0.5f, ky = sh - kh * kbAnim - 2.5f * u;
            rg.set(kx, ky, kx + kw, ky + kh);
            c.drawRoundRect(rg, 3.0f * u, 3.0f * u, F(0xEC1C1C1E));
            c.drawRoundRect(rg, 3.0f * u, 3.0f * u, S(0x22FFFFFF, 0.3f * u));
            float pad = 1.6f * u;
            float cellW = (kw - pad * 2f) / 10f;
            float cellH = (kh - pad * 2f) / 4f;
            for (int r = 0; r < 4; r++) {
                for (int col = 0; col < 10; col++) {
                    boolean foc = (r == kbRow && col == kbCol);
                    float x0 = kx + pad + col * cellW + 0.4f * u;
                    float y0 = ky + pad + r * cellH + 0.4f * u;
                    float x1 = x0 + cellW - 0.8f * u;
                    float y1 = y0 + cellH - 0.8f * u;
                    rg2.set(x0, y0, x1, y1);
                    c.drawRoundRect(rg2, 1.3f * u, 1.3f * u, F(foc ? accent() : 0xFF48484A));
                    txt2(c, KB_ROWS[r][col], (x0 + x1) * 0.5f, (y0 + y1) * 0.5f + 0.85f * u,
                            KB_ROWS[r][col].length() > 1 ? 1.85f * u : 2.4f * u, W_HI, foc ? 1 : 0, 1);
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

        void txt2(Canvas c, String s, float x, float y, float size, int col, int weight, int align) {
            tp.setTextSize(size * (large ? 1.10f : 1f));
            tp.setColor(col);
            tp.setTypeface(weight >= 2 ? TFX : (weight == 1 ? TFB : TFR));
            tp.setTextAlign(align == 0 ? Paint.Align.LEFT : (align == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT));
            c.drawText(s, x, y, tp);
        }

        float tw2(String s, float size, int weight) {
            tp.setTextSize(size * (large ? 1.10f : 1f));
            tp.setTypeface(weight >= 2 ? TFX : (weight == 1 ? TFB : TFR));
            return tp.measureText(s);
        }

        int accent() { return ACC[clInt(accentIdx, 0, ACC.length - 1)]; }

        void glass(Canvas c, float l, float t, float r, float b, float rad, float a) {
            rg.set(l, t, r, b);
            c.drawRoundRect(rg, rad, rad, F(al(0xFF2C2C2E, 0.66f * a)));
            c.drawRoundRect(rg, rad, rad, S(al(0xFFFFFFFF, 0.10f * a), 0.25f * u));
        }

        void squircle(Path pa, float cx, float cy, float r) {
            pa.reset();
            for (int i = 0; i < SQ_N; i++) {
                float x = cx + SQX[i] * r, y = cy + SQY[i] * r;
                if (i == 0) pa.moveTo(x, y); else pa.lineTo(x, y);
            }
            pa.close();
        }

        int layerBegin(Canvas c, float a, float scaleFrom, float dy) {
            if (a >= 0.995f) return c.save();
            int s0 = c.saveLayerAlpha(0f, 0f, sw, sh, (int) (cl(a) * 255f));
            float sc = scaleFrom + (1f - scaleFrom) * cl(a);
            c.scale(sc, sc, sw * 0.5f, sh * 0.5f);
            c.translate(0f, dy * (1f - cl(a)));
            return s0;
        }

        String initials(String n) {
            if (n == null || n.trim().isEmpty()) return "?";
            String t = n.trim();
            String[] w = t.split("[ _]+");
            String a = w[0].substring(0, 1);
            String b = (w.length > 1 && !w[1].isEmpty()) ? w[1].substring(0, 1) : (t.length() > 1 ? t.substring(1, 2) : "");
            return (a + b).toUpperCase(Locale.US);
        }

        String initialsOfGame(String n) {
            String[] w = n.split(" ");
            String a = w[0].substring(0, 1);
            String b = w.length > 1 ? w[1].substring(0, 1) : (n.length() > 1 ? n.substring(1, 2) : "");
            return (a + b).toUpperCase(Locale.US);
        }

        String greeting() {
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            return h < 5 ? "Good night" : (h < 12 ? "Good morning" : (h < 18 ? "Good afternoon" : "Good evening"));
        }

        String fmtPlayed(float sec) {
            int m = (int) (sec / 60f);
            if (m < 1) return sec < 5f ? "Not played yet" : "Under 1 min played";
            if (m < 60) return m + " min played";
            return (m / 60) + "h " + (m % 60) + "m played";
        }

        String fmtAgo(long t) {
            if (t <= 0L) return "Never opened";
            long dd = (System.currentTimeMillis() - t) / 86400000L;
            if (dd <= 0L) return "Played today";
            if (dd == 1L) return "Played yesterday";
            if (dd < 30L) return "Played " + dd + " days ago";
            return "Played a while ago";
        }

        java.util.ArrayList<String> wrap(String s, float size, boolean bold, float maxW, int maxLines) {
            java.util.ArrayList<String> out = new java.util.ArrayList<String>();
            if (s == null) return out;
            String[] words = s.split(" ");
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < words.length; i++) {
                String test = line.length() == 0 ? words[i] : line.toString() + " " + words[i];
                if (line.length() == 0 || tw(test, size, bold) <= maxW) {
                    line.setLength(0);
                    line.append(test);
                } else {
                    out.add(line.toString());
                    if (out.size() >= maxLines) return out;
                    line.setLength(0);
                    line.append(words[i]);
                }
            }
            if (line.length() > 0 && out.size() < maxLines) out.add(line.toString());
            return out;
        }

        int firstDownload() {
            for (int i = 0; i < GM.length; i++) if (dlProg[i] >= 0f) return i;
            return -1;
        }

        void drawSymbol(Canvas c, int id, float cx, float cy, float r, int col) {
            float lw = Math.max(0.3f * u, r * 0.2f);
            switch (id) {
                case SY_PLAY:
                    pt2.reset();
                    pt2.moveTo(cx - r * 0.55f, cy - r * 0.8f); pt2.lineTo(cx + r * 0.85f, cy); pt2.lineTo(cx - r * 0.55f, cy + r * 0.8f); pt2.close();
                    c.drawPath(pt2, F(col));
                    break;
                case SY_HOME:
                    pt2.reset();
                    pt2.moveTo(cx - r * 0.9f, cy - r * 0.05f); pt2.lineTo(cx, cy - r * 0.85f); pt2.lineTo(cx + r * 0.9f, cy - r * 0.05f);
                    pt2.lineTo(cx + r * 0.62f, cy - r * 0.05f); pt2.lineTo(cx + r * 0.62f, cy + r * 0.8f); pt2.lineTo(cx - r * 0.62f, cy + r * 0.8f);
                    pt2.lineTo(cx - r * 0.62f, cy - r * 0.05f); pt2.close();
                    c.drawPath(pt2, F(col));
                    break;
                case SY_USER:
                    c.drawCircle(cx, cy - r * 0.38f, r * 0.4f, F(col));
                    rg3.set(cx - r * 0.8f, cy + r * 0.12f, cx + r * 0.8f, cy + r * 1.2f);
                    c.drawArc(rg3, 180f, 180f, true, F(col));
                    break;
                case SY_DISPLAY:
                    rg3.set(cx - r * 0.95f, cy - r * 0.7f, cx + r * 0.95f, cy + r * 0.5f);
                    c.drawRoundRect(rg3, r * 0.2f, r * 0.2f, S(col, lw));
                    c.drawLine(cx - r * 0.45f, cy + r * 0.85f, cx + r * 0.45f, cy + r * 0.85f, S(col, lw));
                    break;
                case SY_DISK:
                    rg3.set(cx - r * 0.75f, cy - r * 0.85f, cx + r * 0.75f, cy - r * 0.15f);
                    c.drawOval(rg3, S(col, lw));
                    c.drawLine(cx - r * 0.75f, cy - r * 0.5f, cx - r * 0.75f, cy + r * 0.5f, S(col, lw));
                    c.drawLine(cx + r * 0.75f, cy - r * 0.5f, cx + r * 0.75f, cy + r * 0.5f, S(col, lw));
                    rg3.set(cx - r * 0.75f, cy + r * 0.15f, cx + r * 0.75f, cy + r * 0.85f);
                    c.drawArc(rg3, 0f, 180f, false, S(col, lw));
                    break;
                case SY_FAST:
                    pt2.reset();
                    pt2.moveTo(cx - r * 0.85f, cy - r * 0.6f); pt2.lineTo(cx - r * 0.05f, cy); pt2.lineTo(cx - r * 0.85f, cy + r * 0.6f);
                    pt2.moveTo(cx + r * 0.05f, cy - r * 0.6f); pt2.lineTo(cx + r * 0.85f, cy); pt2.lineTo(cx + r * 0.05f, cy + r * 0.6f);
                    c.drawPath(pt2, S(col, lw));
                    break;
                case SY_CAMERA:
                    rg3.set(cx - r * 0.95f, cy - r * 0.55f, cx + r * 0.95f, cy + r * 0.7f);
                    c.drawRoundRect(rg3, r * 0.22f, r * 0.22f, S(col, lw));
                    c.drawCircle(cx, cy + r * 0.07f, r * 0.34f, S(col, lw));
                    c.drawLine(cx - r * 0.35f, cy - r * 0.78f, cx + r * 0.35f, cy - r * 0.78f, S(col, lw));
                    break;
                case SY_RESTART:
                    rg3.set(cx - r * 0.75f, cy - r * 0.75f, cx + r * 0.75f, cy + r * 0.75f);
                    c.drawArc(rg3, 40f, 280f, false, S(col, lw));
                    pt2.reset();
                    pt2.moveTo(cx + r * 0.93f, cy - r * 0.06f);
                    pt2.lineTo(cx + r * 0.88f, cy - r * 0.74f);
                    pt2.lineTo(cx + r * 0.27f, cy - r * 0.22f);
                    pt2.close();
                    c.drawPath(pt2, F(col));
                    break;
                case SY_CHECK:
                    pt2.reset();
                    pt2.moveTo(cx - r * 0.75f, cy + r * 0.05f); pt2.lineTo(cx - r * 0.25f, cy + r * 0.55f); pt2.lineTo(cx + r * 0.8f, cy - r * 0.55f);
                    c.drawPath(pt2, S(col, lw * 1.2f));
                    break;
                case SY_CROSS:
                    c.drawLine(cx - r * 0.6f, cy - r * 0.6f, cx + r * 0.6f, cy + r * 0.6f, S(col, lw * 1.2f));
                    c.drawLine(cx + r * 0.6f, cy - r * 0.6f, cx - r * 0.6f, cy + r * 0.6f, S(col, lw * 1.2f));
                    break;
                case SY_DOWN:
                    c.drawLine(cx, cy - r * 0.75f, cx, cy + r * 0.5f, S(col, lw * 1.2f));
                    pt2.reset();
                    pt2.moveTo(cx - r * 0.55f, cy); pt2.lineTo(cx, cy + r * 0.65f); pt2.lineTo(cx + r * 0.55f, cy);
                    c.drawPath(pt2, S(col, lw * 1.2f));
                    break;
                case SY_BELL:
                    rg3.set(cx - r * 0.65f, cy - r * 0.85f, cx + r * 0.65f, cy + r * 0.45f);
                    c.drawArc(rg3, 180f, 180f, true, F(col));
                    c.drawRect(cx - r * 0.65f, cy - r * 0.2f, cx + r * 0.65f, cy + r * 0.4f, F(col));
                    c.drawCircle(cx, cy + r * 0.72f, r * 0.2f, F(col));
                    break;
                case SY_PAINT:
                    c.drawCircle(cx, cy, r * 0.8f, S(col, lw));
                    rg3.set(cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f);
                    c.drawArc(rg3, 90f, 180f, true, F(col));
                    break;
                case SY_PAD:
                    rg3.set(cx - r * 0.95f, cy - r * 0.55f, cx + r * 0.95f, cy + r * 0.6f);
                    c.drawRoundRect(rg3, r * 0.5f, r * 0.5f, S(col, lw));
                    c.drawLine(cx - r * 0.55f, cy, cx - r * 0.1f, cy, S(col, lw));
                    c.drawLine(cx - r * 0.33f, cy - r * 0.22f, cx - r * 0.33f, cy + r * 0.22f, S(col, lw));
                    c.drawCircle(cx + r * 0.3f, cy, r * 0.1f, F(col));
                    c.drawCircle(cx + r * 0.6f, cy - r * 0.15f, r * 0.1f, F(col));
                    break;
                case SY_CONSOLE:
                    rg3.set(cx - r * 0.95f, cy - r * 0.6f, cx + r * 0.95f, cy + r * 0.6f);
                    c.drawRoundRect(rg3, r * 0.25f, r * 0.25f, S(col, lw));
                    rg3.set(cx - r * 0.4f, cy - r * 0.32f, cx + r * 0.4f, cy + r * 0.32f);
                    c.drawRect(rg3, S(col, lw * 0.8f));
                    break;
                case SY_INFO:
                    c.drawCircle(cx, cy, r * 0.85f, S(col, lw));
                    c.drawCircle(cx, cy - r * 0.38f, r * 0.11f, F(col));
                    c.drawLine(cx, cy - r * 0.08f, cx, cy + r * 0.5f, S(col, lw));
                    break;
                default:
                    pt2.reset();
                    pt2.moveTo(cx + r * 0.2f, cy - r * 0.9f); pt2.lineTo(cx - r * 0.55f, cy + r * 0.1f); pt2.lineTo(cx, cy + r * 0.1f);
                    pt2.lineTo(cx - r * 0.2f, cy + r * 0.9f); pt2.lineTo(cx + r * 0.55f, cy - r * 0.15f); pt2.lineTo(cx, cy - r * 0.15f);
                    pt2.close();
                    c.drawPath(pt2, F(col));
                    break;
            }
        }

        void drawAvatar(Canvas c, String user, float cx, float cy, float r, float a) {
            Bitmap av = loadAccountAvatarBitmap(user);
            if (av != null) {
                c.save();
                pt2.reset();
                pt2.addCircle(cx, cy, r, Path.Direction.CW);
                c.clipPath(pt2);
                rg3.set(cx - r, cy - r, cx + r, cy + r);
                bp.setAlpha((int) (cl(a) * 255f));
                c.drawBitmap(av, null, rg3, bp);
                bp.setAlpha(255);
                c.restore();
            } else {
                int pal = ACC[Math.abs(user.hashCode()) % ACC.length];
                c.drawCircle(cx, cy, r, F(al(shade(pal, 0.78f), a)));
                txt2(c, initials(user), cx, cy + r * 0.34f, r * 0.86f, al(W_HI, a), 2, 1);
            }
        }

        Bitmap gameIcon(int gi) {
            if (gameIcons[gi] != null) return gameIcons[gi];
            int s = 192;
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas k = new Canvas(b);
            Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
            int pi = platIdx(GM[gi][1]);
            Path sq = new Path();
            for (int i = 0; i < SQ_N; i++) {
                float x = s * 0.5f + SQX[i] * s * 0.5f, y = s * 0.5f + SQY[i] * s * 0.5f;
                if (i == 0) sq.moveTo(x, y); else sq.lineTo(x, y);
            }
            sq.close();
            q.setShader(new LinearGradient(0f, 0f, s, s, PLAT_G[pi][0], PLAT_G[pi][1], CL));
            k.drawPath(sq, q);
            q.setShader(new LinearGradient(0f, 0f, 0f, s * 0.6f, 0x4DFFFFFF, 0x00FFFFFF, CL));
            k.save();
            k.clipPath(sq);
            k.drawRect(0f, 0f, s, s * 0.6f, q);
            k.restore();
            q.setShader(null);
            q.setColor(0xFFFFFFFF);
            q.setTextAlign(Paint.Align.CENTER);
            q.setTypeface(TFX);
            q.setTextSize(s * 0.36f);
            k.drawText(initialsOfGame(GM[gi][0]), s * 0.5f, s * 0.58f, q);
            q.setTypeface(TFB);
            q.setTextSize(s * 0.105f);
            q.setColor(0xD9FFFFFF);
            k.drawText(GM[gi][1], s * 0.5f, s * 0.84f, q);
            gameIcons[gi] = b;
            return b;
        }

        Bitmap storeIconBmp() {
            if (storeIcon != null) return storeIcon;
            int s = 192;
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas k = new Canvas(b);
            Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            Path sq = new Path();
            for (int i = 0; i < SQ_N; i++) {
                float x = s * 0.5f + SQX[i] * s * 0.5f, y = s * 0.5f + SQY[i] * s * 0.5f;
                if (i == 0) sq.moveTo(x, y); else sq.lineTo(x, y);
            }
            sq.close();
            Bitmap custom = null;
            try {
                String[] cn = {"store_logo.png", "store_cover.png"};
                for (String nm : cn) {
                    File cf = new File("/storage/emulated/0/PSP BOY FILES/" + nm);
                    if (cf.exists()) { custom = BitmapFactory.decodeFile(cf.getAbsolutePath()); if (custom != null) break; }
                }
            } catch (Throwable ignored) { }
            k.save();
            k.clipPath(sq);
            if (custom != null) {
                float sc = Math.max(s / (float) custom.getWidth(), s / (float) custom.getHeight());
                float w = custom.getWidth() * sc, h = custom.getHeight() * sc;
                RectF dst = new RectF((s - w) * 0.5f, (s - h) * 0.5f, (s + w) * 0.5f, (s + h) * 0.5f);
                k.drawBitmap(custom, null, dst, q);
            } else {
                q.setShader(new LinearGradient(0f, 0f, s, s, IOS_BLUE, 0xFF5E5CE6, CL));
                k.drawRect(0f, 0f, s, s, q);
                q.setShader(null);
                q.setColor(0xFFFFFFFF);
                q.setStyle(Paint.Style.FILL);
                k.drawRoundRect(new RectF(s * 0.27f, s * 0.38f, s * 0.73f, s * 0.78f), s * 0.07f, s * 0.07f, q);
                q.setStyle(Paint.Style.STROKE);
                q.setStrokeWidth(s * 0.05f);
                q.setStrokeCap(Paint.Cap.ROUND);
                k.drawArc(new RectF(s * 0.37f, s * 0.2f, s * 0.63f, s * 0.56f), 180f, 180f, false, q);
                q.setStyle(Paint.Style.FILL);
                q.setColor(0xFF5E5CE6);
                Path tri = new Path();
                tri.moveTo(s * 0.45f, s * 0.5f); tri.lineTo(s * 0.45f, s * 0.68f); tri.lineTo(s * 0.6f, s * 0.59f); tri.close();
                k.drawPath(tri, q);
            }
            q.setShader(new LinearGradient(0f, 0f, 0f, s * 0.6f, 0x4DFFFFFF, 0x00FFFFFF, CL));
            q.setStyle(Paint.Style.FILL);
            k.drawRect(0f, 0f, s, s * 0.6f, q);
            k.restore();
            storeIcon = b;
            return b;
        }

        void ensureStoreCover() {
            if (storeCover != null) return;
            if (!coverTried) {
                coverTried = true;
                try {
                    String[] cn = {"store_cover.png", "store_logo.png"};
                    for (String q : cn) {
                        File cf = new File("/storage/emulated/0/PSP BOY FILES/" + q);
                        if (cf.exists()) { storeCover = BitmapFactory.decodeFile(cf.getAbsolutePath()); if (storeCover != null) break; }
                    }
                } catch (Throwable ig) { }
            }
            if (storeCover == null) storeCover = makeStoreCover();
        }

        void drawAppIcon(Canvas c, int gi, float cx, float cy, float size, boolean focused) {
            Bitmap b = gi < 0 ? storeIconBmp() : gameIcon(gi);
            float r = size * 0.5f;
            squircle(pt, cx, cy + size * 0.045f, r * 1.01f);
            c.drawPath(pt, F(0x40000000));
            rg3.set(cx - r, cy - r, cx + r, cy + r);
            c.drawBitmap(b, null, rg3, logoPaint);
            if (focused) {
                squircle(pt, cx, cy, r + 0.55f * u);
                c.drawPath(pt, S(al(0xFFFFFFFF, 0.95f), 0.55f * u));
            }
            if (gi >= 0 && resumeAvail[gi]) {
                float br = size * 0.12f;
                c.drawCircle(cx + r * 0.78f, cy - r * 0.78f, br + 0.35f * u, F(0xFF000000));
                c.drawCircle(cx + r * 0.78f, cy - r * 0.78f, br, F(accent()));
                drawSymbol(c, SY_PLAY, cx + r * 0.80f, cy - r * 0.78f, br * 0.5f, 0xFFFFFFFF);
            }
        }

        void drawStatusBar(Canvas c, float a) {
            if (a <= 0.01f) return;
            txt2(c, clockS, 7f * u, 4.9f * u, 3.1f * u, al(W_HI, a), 2, 0);
            float bw = 6.0f * u, bh = 2.8f * u, bx = sw - 7f * u - bw - 0.9f * u, by = 2.3f * u;
            rg.set(bx, by, bx + bw, by + bh);
            c.drawRoundRect(rg, bh * 0.3f, bh * 0.3f, S(al(W_HI, 0.45f * a), 0.28f * u));
            rg2.set(bx + 0.4f * u, by + 0.4f * u, bx + 0.4f * u + (bw - 0.8f * u) * cl(batt / 100f), by + bh - 0.4f * u);
            c.drawRoundRect(rg2, bh * 0.2f, bh * 0.2f, F(al(batt <= 20 ? IOS_RED : W_HI, a)));
            c.drawRect(bx + bw + 0.15f * u, by + bh * 0.33f, bx + bw + 0.65f * u, by + bh * 0.67f, F(al(W_HI, 0.45f * a)));
            String bs = batt + "%";
            float tx = bx - 1.4f * u;
            txt2(c, bs, tx, 4.8f * u, 2.5f * u, al(W_HI, a), 1, 2);
            if (showFps) {
                float fw = tw2(bs, 2.5f * u, 1);
                txt2(c, measFps + " FPS", tx - fw - 3.0f * u, 4.8f * u, 2.5f * u, al(W_MID, a), 0, 2);
            }
        }

        void drawTabs(Canvas c, float a) {
            if (a <= 0.01f) return;
            float y0 = 8.4f * u, h = 6.0f * u;
            float tsz = 2.9f * u, padX = 3.6f * u, gap = 0.8f * u;
            float totalW = 0f;
            for (int i = 0; i < TABS.length; i++) {
                tabW[i] = tw2(TABS[i], tsz, 1) + padX * 2f;
                totalW += tabW[i] + (i > 0 ? gap : 0f);
            }
            float x0 = (sw - totalW) * 0.5f, x = x0;
            for (int i = 0; i < TABS.length; i++) { tabL[i] = x; x += tabW[i] + gap; }
            rg.set(x0 - 0.9f * u, y0 - 0.9f * u, x0 + totalW + 0.9f * u, y0 + h + 0.9f * u);
            c.drawRoundRect(rg, rg.height() * 0.5f, rg.height() * 0.5f, F(al(0xFF3A3A3C, 0.55f * a)));
            ulX = (ulX == 0f) ? tabL[tab] : sm(ulX, tabL[tab], 22f);
            ulW = (ulW == 0f) ? tabW[tab] : sm(ulW, tabW[tab], 22f);
            boolean tf = (zone == 0 && !storeAppOpen && !preDlOpen);
            rg2.set(ulX, y0, ulX + ulW, y0 + h);
            c.drawRoundRect(rg2, h * 0.5f, h * 0.5f, F(al(tf ? 0xFFFFFFFF : 0xFF8E8E93, (tf ? 0.94f : 0.40f) * a)));
            for (int i = 0; i < TABS.length; i++) {
                int col = (i == tab && tf) ? al(B_BG, a) : al(i == tab ? W_HI : W_DIM, a);
                txt2(c, TABS[i], tabL[i] + tabW[i] * 0.5f, y0 + h * 0.5f + 1.0f * u, tsz, col, i == tab ? 1 : 0, 1);
            }
        }

        void drawProfileChip(Canvas c, float a) {
            String nm = fit(activeUser, 2.6f * u, true, 24f * u);
            float h = 6.4f * u;
            float w = tw2(nm, 2.6f * u, 1) + h + 3.6f * u;
            float x = sw - 7f * u - w, y = 8.2f * u;
            chipLeft = x;
            if (a <= 0.01f) return;
            rg.set(x, y, x + w, y + h);
            c.drawRoundRect(rg, h * 0.5f, h * 0.5f, F(al(0xFF3A3A3C, 0.55f * a)));
            drawAvatar(c, activeUser, x + h * 0.5f, y + h * 0.5f, h * 0.5f - 0.45f * u, a);
            txt2(c, nm, x + h + 0.3f * u, y + h * 0.5f + 0.95f * u, 2.6f * u, al(W_HI, a), 1, 0);
        }

        void updateOs(float d) {
            float tgt = (toastT > 0f) ? 1f : 0f;
            if (capturing || anim == 2) {
                isA = tgt; isV = 0f;
            } else {
                float acc2 = (tgt - isA) * 210f - isV * 18f;
                isV += acc2 * d;
                isA += isV * d;
                if (Math.abs(tgt - isA) < 0.002f && Math.abs(isV) < 0.02f) { isA = tgt; isV = 0f; }
            }
            boolean live = islandMode == 0 && (firstDownload() >= 0 || stTarget > 0.5f);
            liveA = sm(liveA, live ? 1f : 0f, 10f);
            storeA = sm(storeA, storeAppOpen ? 1f : 0f, 12f);
            preA = sm(preA, preDlOpen ? 1f : 0f, 13f);
            loginA = sm(loginA, loginPageOpen ? 1f : 0f, 14f);
            tabFade = sm(tabFade, 1f, 13f);
            if (clrT > 0f) clrT -= d;
            if (restoreT > 0f) restoreT -= d;
            sysScroll = sm(sysScroll, Math.max(0f, sysSel - 2f) * 7.4f * u, 14f);
        }

        void drawIsland(Canvas c) {
            if (capturing) return;
            boolean banner = islandMode == 2;
            float e = Math.max(0f, isA);
            if (banner && e < 0.004f) return;
            float cx = sw * 0.5f;
            float cw = 19.5f * u, ch = 5.0f * u;
            float live = banner ? 0f : liveA;
            cw += 11f * u * live;
            float ew = Math.min(sw * 0.74f, Math.max(tw2(toastS1, 3.0f * u, 1), tw2(toastS2, 2.5f * u, 0)) + 24f * u);
            ew = Math.max(ew, 46f * u);
            float eh = 11.5f * u;
            float w, h, y;
            if (banner) {
                w = ew; h = eh;
                y = -h + (h + 2.0f * u) * Math.min(e, 1.06f);
            } else {
                w = cw + (ew - cw) * e;
                h = ch + (eh - ch) * e;
                y = 1.3f * u;
            }
            float rad = banner ? 3.6f * u : h * 0.5f;
            float x = cx - w * 0.5f;
            rg.set(x, y, x + w, y + h);
            c.drawRoundRect(rg, rad, rad, F(banner ? 0xF21C1C1E : 0xFF000000));
            if (banner) c.drawRoundRect(rg, rad, rad, S(0x26FFFFFF, 0.25f * u));
            float ca = cl((e - 0.55f) / 0.45f);
            if (ca > 0.02f) {
                float ir = 3.4f * u;
                float icx = x + 5.4f * u, icy = y + h * 0.5f;
                int kc = toastKind == 1 ? IOS_GREEN : (toastKind == 2 ? IOS_RED : (toastKind == 3 ? IOS_BLUE : (toastKind == 4 ? IOS_ORANGE : accent())));
                c.drawCircle(icx, icy, ir, F(al(kc, ca)));
                int ks = toastKind == 1 ? SY_CHECK : (toastKind == 2 ? SY_CROSS : (toastKind == 3 ? SY_DOWN : (toastKind == 4 ? SY_BOLT : SY_BELL)));
                drawSymbol(c, ks, icx, icy, ir * 0.55f, al(0xFFFFFFFF, ca));
                txt2(c, fit(toastS1, 3.0f * u, true, w - 15.5f * u), x + 10.8f * u, y + h * 0.5f - 0.3f * u, 3.0f * u, al(W_HI, ca), 1, 0);
                txt2(c, fit(toastS2, 2.5f * u, false, w - 15.5f * u), x + 10.8f * u, y + h * 0.5f + 3.6f * u, 2.5f * u, al(W_DIM, ca), 0, 0);
            }
            if (!banner && live > 0.02f && e < 0.5f) {
                float la = live * (1f - e * 2f);
                float rcy = y + h * 0.5f;
                int di = firstDownload();
                if (di >= 0) {
                    float rcx = x + w - 3.4f * u, rr = 1.75f * u;
                    c.drawCircle(rcx, rcy, rr, S(al(0xFFFFFFFF, 0.25f * la), 0.5f * u));
                    rg2.set(rcx - rr, rcy - rr, rcx + rr, rcy + rr);
                    c.drawArc(rg2, -90f, 360f * cl(dlProg[di]), false, S(al(accent(), la), 0.5f * u));
                    drawSymbol(c, SY_DOWN, x + 3.6f * u, rcy, 1.5f * u, al(0xFFFFFFFF, la));
                } else if (stTarget > 0.5f) {
                    drawSymbol(c, SY_PLAY, x + 3.6f * u, rcy, 1.3f * u, al(IOS_GREEN, la));
                    for (int k2 = 0; k2 < 3; k2++) {
                        float bh2 = (0.7f + 1.5f * (0.5f + 0.5f * (float) Math.sin(ambientTime * 7f + k2 * 1.7f))) * u;
                        float bx2 = x + w - 5.6f * u + k2 * 1.4f * u;
                        rg2.set(bx2, rcy - bh2, bx2 + 0.7f * u, rcy + bh2);
                        c.drawRoundRect(rg2, 0.35f * u, 0.35f * u, F(al(IOS_GREEN, la)));
                    }
                }
            }
        }

        void ensureWall() {
            if (wpBuilt == wallIdx && wpW == sw && wpH == sh) return;
            wpBuilt = wallIdx; wpW = sw; wpH = sh;
            int[] w = WALLC[clInt(wallIdx, 0, WALLC.length - 1)];
            wpBg.setShader(new LinearGradient(0f, 0f, 0f, sh, w[0], w[1], CL));
            float gr = sw * 0.42f;
            wpG1.setShader(new RadialGradient(0f, 0f, gr, w[2], w[2] & 0x00FFFFFF, CL));
            wpG2.setShader(new RadialGradient(0f, 0f, gr * 0.9f, w[3], w[3] & 0x00FFFFFF, CL));
        }

        void endBoot() {
            bootActive = false;
            bootFade = 1f;
            accSel = Math.max(0, accounts.indexOf(activeUser));
            accPageOpen = true;
        }

        void ensureHello() {
            if (helloP != null) return;
            helloP = new Paint(Paint.ANTI_ALIAS_FLAG);
            try { helloP.setTypeface(Typeface.create("cursive", Typeface.NORMAL)); } catch (Throwable ignored) { }
            helloP.setTextAlign(Paint.Align.CENTER);
            helloP.setTextSize(sh * 0.26f);
            helloP.setShader(new LinearGradient(sw * 0.22f, 0f, sw * 0.78f, 0f,
                    new int[]{IOS_BLUE, IOS_PURPLE, IOS_PINK, IOS_ORANGE}, null, CL));
        }

        void drawBootLogo(Canvas c, float cx, float cy, float s, float a) {
            c.drawCircle(cx, cy, s * 1.9f, F(al(0xFFFFFFFF, 0.025f * a)));
            c.drawCircle(cx, cy, s * 1.45f, F(al(0xFFFFFFFF, 0.035f * a)));
            c.drawCircle(cx, cy, s, S(al(0xFFFFFFFF, 0.92f * a), 0.5f * u));
            float d = s * 0.50f, r = s * 0.20f;
            c.drawCircle(cx, cy - d, r, F(al(0xFFFFFFFF, a)));
            c.drawCircle(cx + d, cy, r, F(al(0xFFFFFFFF, a)));
            c.drawCircle(cx, cy + d, r, F(al(0xFFFFFFFF, a)));
            c.drawCircle(cx - d, cy, r, F(al(0xFFFFFFFF, a)));
            c.drawCircle(cx, cy, r * 0.55f, F(al(accent(), a)));
        }

        void drawSystemsPage(Canvas c) {
            java.util.List<Systems.Entry> all = Systems.all();
            int n = all.size();
            txt2(c, "\u2039 Settings", 8f * u, 20.8f * u, 2.9f * u, accent(), 1, 0);
            txt2(c, "Consoles & Systems", 8f * u, 29.0f * u, 5.2f * u, W_HI, 2, 0);

            String[] lab = {"Consoles", "Ready to play", "ROM files", "Need setup"};
            String[] val = {String.valueOf(n),
                    sysScanned ? String.valueOf(sysReadyCount) : "...",
                    sysScanned ? String.valueOf(sysRomFiles) : "...",
                    sysScanned ? String.valueOf(sysNeedSetup) : "..."};
            float tg = 2.4f * u, tw0 = (sw - 16f * u - tg * 3f) / 4f;
            for (int i = 0; i < 4; i++) {
                float x = 8f * u + i * (tw0 + tg);
                glass(c, x, 32.2f * u, x + tw0, 43.6f * u, 3.0f * u, 1f);
                txt2(c, val[i], x + tw0 * 0.5f, 39.0f * u, 5.0f * u, i == 1 ? IOS_GREEN : W_HI, 2, 1);
                txt2(c, lab[i], x + tw0 * 0.5f, 42.0f * u, 2.0f * u, W_DIM, 0, 1);
            }
            txt2(c, fit("Every console has its own folder in PSP BOY FILES/ROMs. Put cores in /Cores and BIOS files in /BIOS.", 2.3f * u, false, sw - 16f * u),
                    8f * u, 48.2f * u, 2.3f * u, W_MID, 0, 0);

            float rowH = 7.4f * u, top = 50.6f * u, bot = 91.6f * u;
            c.save();
            c.clipRect(7f * u, top - 0.4f * u, sw - 7f * u, bot);
            glass(c, 8f * u, top - sysScroll, sw - 8f * u, top - sysScroll + n * rowH, 3.0f * u, 0.95f);
            int first = Math.max(0, (int) (sysScroll / rowH) - 1);
            for (int i = first; i < n; i++) {
                float y = top - sysScroll + i * rowH;
                if (y > bot) break;
                Systems.Entry e = all.get(i);
                boolean foc = (i == sysSel);
                if (foc) {
                    rg.set(9f * u, y + 0.4f * u, sw - 9f * u, y + rowH - 0.4f * u);
                    c.drawRoundRect(rg, 2.2f * u, 2.2f * u, F(al(accent(), 0.30f)));
                    c.drawRoundRect(rg, 2.2f * u, 2.2f * u, S(accent(), 0.45f * u));
                }
                txt2(c, fit(e.name, 3.0f * u, foc, 62f * u), 12f * u, y + 4.9f * u, 3.0f * u, W_HI, foc ? 1 : 0, 0);
                txt2(c, fit(e.core, 2.1f * u, false, 36f * u), 78f * u, y + 4.8f * u, 2.1f * u, W_DIM, 0, 0);
                int st = (sysState != null && i < sysState.length) ? sysState[i] : -1;
                int rn = (sysRoms != null && i < sysRoms.length) ? sysRoms[i] : 0;
                txt2(c, st < 0 ? "..." : rn + (rn == 1 ? " ROM" : " ROMs"), sw - 40f * u, y + 4.8f * u, 2.5f * u,
                        rn > 0 ? W_HI : W_DIM, rn > 0 ? 1 : 0, 2);
                String sl2 = st < 0 ? "Scanning" : (st == 3 ? "Ready" : (st == 2 ? "Needs BIOS" : (st == 1 ? "No core file" : "Unsupported")));
                int scol = st == 3 ? IOS_GREEN : (st == 2 ? IOS_ORANGE : (st == 1 ? IOS_YELLOW : W_DIM));
                float cw2 = 21f * u, chx = sw - 11f * u - cw2;
                rg2.set(chx, y + 1.4f * u, chx + cw2, y + rowH - 1.4f * u);
                c.drawRoundRect(rg2, (rowH - 2.8f * u) * 0.5f, (rowH - 2.8f * u) * 0.5f, F(al(scol, 0.22f)));
                txt2(c, sl2, chx + cw2 * 0.5f, y + 4.8f * u, 2.1f * u, scol, 1, 1);
            }
            c.restore();

            float cx = 8f * u;
            cx = cue(c, CRO, "Details", cx, 94.5f * u);
            cx = cue(c, TRI, "Rescan", cx, 94.5f * u);
            cue(c, CIR, "Back", cx, 94.5f * u);
        }

        void storePill(Canvas c, float x, float y, float w, float h, int gi) {
            boolean dl = dlProg[gi] >= 0f;
            String label;
            int bg, fg;
            if (owned[gi]) { label = "OPEN"; bg = 0xFF3A3A3C; fg = accent(); }
            else if (dl) { label = dlPaused[gi] ? "PAUSED" : ((int) (cl(dlProg[gi]) * 100f) + "%"); bg = 0xFF3A3A3C; fg = W_HI; }
            else { label = "GET"; bg = accent(); fg = W_HI; }
            rg2.set(x, y, x + w, y + h);
            c.drawRoundRect(rg2, h * 0.5f, h * 0.5f, F(bg));
            if (dl && !owned[gi]) {
                c.save();
                pt2.reset();
                pt2.addRoundRect(rg2, h * 0.5f, h * 0.5f, Path.Direction.CW);
                c.clipPath(pt2);
                c.drawRect(x, y, x + w * cl(dlProg[gi]), y + h, F(al(accent(), 0.85f)));
                c.restore();
            }
            txt2(c, label, x + w * 0.5f, y + h * 0.5f + 1.0f * u, 2.7f * u, fg, 2, 1);
        }

        boolean passMatches(String stored, String input) {
            if (stored == null || stored.isEmpty()) return true;
            String in = (input == null) ? "" : input;
            if (stored.startsWith("h1:")) {
                String[] parts = stored.split(":");
                if (parts.length < 3) return false;
                return sha256hex(parts[1] + in).equals(parts[2]);
            }
            return stored.equals(in);
        }

        java.io.File avatarFile(String user) {
            String safe = user.replaceAll("[^a-zA-Z0-9_]", "_");
            return new File(new File(capturesFolder(), "Avatars"), safe + "_avatar.png");
        }

        void loadSettings(String user) {
            int oldTheme = theme;
            fps = sp.getInt(accKey(user, "s_fps"), sp.getInt("fps", 60));
            theme = sp.getInt(accKey(user, "s_theme"), sp.getInt("theme", 0));
            dispMode = sp.getInt(accKey(user, "s_disp"), sp.getInt("dispMode", 0));
            hap = sp.getInt(accKey(user, "s_hap"), sp.getInt("hap", 1));
            anim = sp.getInt(accKey(user, "s_anim"), sp.getInt("anim", 0));
            deadzone = sp.getInt(accKey(user, "s_dz"), sp.getInt("deadzone", 0));
            large = sp.getBoolean(accKey(user, "s_large"), sp.getBoolean("large", false));
            spd2 = sp.getBoolean(accKey(user, "s_spd2"), sp.getBoolean("spd2", false));
            glassSheen = sp.getBoolean(accKey(user, "s_sheen"), sp.getBoolean("glassSheen", false));
            invertFreeViewY = sp.getBoolean(accKey(user, "s_invy"), sp.getBoolean("invertFreeViewY", false));
            accentIdx = clInt(sp.getInt(accKey(user, "s_accent"), 0), 0, ACC.length - 1);
            wallIdx = clInt(sp.getInt(accKey(user, "s_wall"), 0), 0, WALLC.length - 1);
            islandMode = clInt(sp.getInt(accKey(user, "s_island"), 0), 0, 2);
            dimIdx = clInt(sp.getInt(accKey(user, "s_dim"), 0), 0, 3);
            showFps = sp.getBoolean(accKey(user, "s_showfps"), false);
            menuSound = sp.getBoolean(accKey(user, "s_menusnd"), true);
            musicOn = sp.getBoolean(accKey(user, "s_music"), true);
            autoResume = sp.getBoolean(accKey(user, "s_autoresume"), true);
            autoBackup = sp.getBoolean(accKey(user, "s_autobackup"), true);
            if (theme != oldTheme && W > 0) { try { buildShell(); } catch (Throwable ignored) { } }
            applyRefreshRate(fps);
        }

        void trySwitchAccount(String name) {
            String pw = getAccountPassword(name);
            if (name.equals(activeUser) || pw.isEmpty()) { quickSwitchAccount(name); return; }
            loginUserInput = name;
            loginPassInput = "";
            loginField = 1;
            loginPageOpen = true;
            kbOpen = true;
            kbRow = 1;
            kbCol = 0;
            toast("Password Required", "Enter the password for " + name);
        }

        File backupFolder() {
            File d = new File("/storage/emulated/0/PSP BOY FILES/Backups");
            if (!d.exists()) d.mkdirs();
            if (d.exists() && d.canWrite()) return d;
            File fb = new File(getContext().getFilesDir(), "backups");
            fb.mkdirs();
            return fb;
        }

        File backupFileFor(String user) {
            return new File(backupFolder(), user.replaceAll("[^a-zA-Z0-9_]", "_") + ".pspboy");
        }

        boolean validAccSuffix(String s) {
            return s.matches("pass|owned|av_idx|created|s_[a-zA-Z0-9]+|st_[0-9]+|t_[0-9]+|b_[0-9]+|lp_[0-9]+");
        }

        boolean backupAccount(String user, boolean notify) {
            try {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("app", "pspboy");
                o.put("v", 1);
                o.put("user", user);
                o.put("pass", sp.getString(accKey(user, "pass"), ""));
                o.put("saved", System.currentTimeMillis());
                org.json.JSONObject data = new org.json.JSONObject();
                String pre = accKey(user, "");
                for (Map.Entry<String, ?> en : sp.getAll().entrySet()) {
                    String k = en.getKey();
                    if (!k.startsWith(pre)) continue;
                    String suf = k.substring(pre.length());
                    if (!validAccSuffix(suf)) continue;
                    Object v = en.getValue();
                    String enc;
                    if (v instanceof Integer) enc = "i:" + v;
                    else if (v instanceof Long) enc = "l:" + v;
                    else if (v instanceof Float) enc = "f:" + v;
                    else if (v instanceof Boolean) enc = "b:" + v;
                    else enc = "s:" + v;
                    data.put(suf, enc);
                }
                o.put("data", data);
                File af = avatarFile(user);
                if (af.isFile()) {
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    java.io.FileInputStream fi = new java.io.FileInputStream(af);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = fi.read(buf)) > 0) bo.write(buf, 0, n);
                    fi.close();
                    o.put("avatar", android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP));
                }
                File bf = backupFileFor(user);
                FileOutputStream fo = new FileOutputStream(bf);
                fo.write(o.toString().getBytes("UTF-8"));
                fo.close();
                if (notify) toast("Backup Saved", "Backups/" + bf.getName());
                return true;
            } catch (Throwable t) {
                if (notify) toast("Backup Failed", String.valueOf(t.getMessage()));
                return false;
            }
        }

        void autoBackupNow() {
            if (autoBackup) backupAccount(activeUser, false);
        }

        org.json.JSONObject readBackup(File f) {
            try {
                java.io.FileInputStream fi = new java.io.FileInputStream(f);
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = fi.read(buf)) > 0) bo.write(buf, 0, n);
                fi.close();
                org.json.JSONObject o = new org.json.JSONObject(new String(bo.toByteArray(), "UTF-8"));
                if (!"pspboy".equals(o.optString("app"))) return null;
                return o;
            } catch (Throwable t) { return null; }
        }

        boolean restoreAccountFromJson(String user, org.json.JSONObject o) {
            try {
                org.json.JSONObject data = o.optJSONObject("data");
                if (data == null) return false;
                String pre = accKey(user, "");
                SharedPreferences.Editor ed = sp.edit();
                java.util.Iterator<String> it = data.keys();
                while (it.hasNext()) {
                    String suf = it.next();
                    if (!validAccSuffix(suf)) continue;
                    String enc = data.getString(suf);
                    if (enc.length() < 2) continue;
                    char t = enc.charAt(0);
                    String val = enc.substring(2);
                    String k = pre + suf;
                    try {
                        if (t == 'i') ed.putInt(k, Integer.parseInt(val));
                        else if (t == 'l') ed.putLong(k, Long.parseLong(val));
                        else if (t == 'f') ed.putFloat(k, Float.parseFloat(val));
                        else if (t == 'b') ed.putBoolean(k, Boolean.parseBoolean(val));
                        else ed.putString(k, val);
                    } catch (Throwable ig) { }
                }
                ed.apply();
                String av = o.optString("avatar", "");
                if (!av.isEmpty()) {
                    byte[] bytes = android.util.Base64.decode(av, android.util.Base64.DEFAULT);
                    File f = avatarFile(user);
                    f.getParentFile().mkdirs();
                    FileOutputStream fo = new FileOutputStream(f);
                    fo.write(bytes);
                    fo.close();
                }
                avCache.remove(user);
                if (!accounts.contains(user)) accounts.add(user);
                saveAccountsMeta();
                return true;
            } catch (Throwable t) { return false; }
        }

        void doRestoreActive() {
            File f = backupFileFor(activeUser);
            org.json.JSONObject o = f.isFile() ? readBackup(f) : null;
            if (o == null) { toast("No Backup Found", "Backups/" + f.getName()); return; }
            if (restoreAccountFromJson(activeUser, o)) {
                loadAccountLibrary(activeUser);
                toast("Backup Restored", activeUser);
            } else {
                toast("Restore Failed", "The backup file could not be read");
            }
        }

        String stageKey(int gi) { return accKey(activeUser, "st_" + gi); }

        void saveStageState() {
            try {
                if (stTarget < 0.5f || stOver) return;
                StringBuilder sb = new StringBuilder();
                sb.append(px).append(',').append(py).append(',').append(vx).append(',').append(vy).append(',')
                        .append(spawnT).append(',').append(stTime).append(',').append(boost).append(',').append(boostCD).append(',')
                        .append(inv).append(',').append(hurt).append(',').append(stLives).append(',').append(stScore);
                for (int i = 0; i < 14; i++) {
                    sb.append(';').append(ea[i] ? 1 : 0).append(',').append(ex[i]).append(',').append(ey[i]).append(',')
                            .append(ev[i]).append(',').append(eh[i] ? 1 : 0);
                }
                sp.edit().putString(stageKey(stGame), sb.toString()).apply();
                resumeAvail[stGame] = true;
            } catch (Throwable ignored) { }
        }

        boolean restoreStageState(int gi) {
            try {
                String s = sp.getString(accKey(activeUser, "st_" + gi), "");
                if (s.isEmpty()) return false;
                String[] parts = s.split(";");
                if (parts.length < 15) return false;
                String[] h = parts[0].split(",");
                if (h.length < 12) return false;
                float npx = Float.parseFloat(h[0]), npy = Float.parseFloat(h[1]);
                float nvx = Float.parseFloat(h[2]), nvy = Float.parseFloat(h[3]);
                float nsp = Float.parseFloat(h[4]), nst = Float.parseFloat(h[5]);
                float nbo = Float.parseFloat(h[6]), nbc = Float.parseFloat(h[7]);
                float nin = Float.parseFloat(h[8]), nhu = Float.parseFloat(h[9]);
                int nli = Integer.parseInt(h[10]), nsc = Integer.parseInt(h[11]);
                boolean[] nea = new boolean[14], neh = new boolean[14];
                float[] nex = new float[14], ney = new float[14], nev = new float[14];
                for (int i = 0; i < 14; i++) {
                    String[] e2 = parts[i + 1].split(",");
                    nea[i] = e2[0].equals("1");
                    nex[i] = Float.parseFloat(e2[1]);
                    ney[i] = Float.parseFloat(e2[2]);
                    nev[i] = Float.parseFloat(e2[3]);
                    neh[i] = e2[4].equals("1");
                }
                px = npx; py = npy; vx = nvx; vy = nvy; spawnT = nsp; stTime = nst; boost = nbo; boostCD = nbc;
                inv = nin; hurt = nhu; stLives = nli; stScore = nsc;
                for (int i = 0; i < 14; i++) { ea[i] = nea[i]; ex[i] = nex[i]; ey[i] = ney[i]; ev[i] = nev[i]; eh[i] = neh[i]; }
                return true;
            } catch (Throwable t) { return false; }
        }

        void clearStageState(int gi) {
            sp.edit().remove(accKey(activeUser, "st_" + gi)).apply();
            resumeAvail[gi] = false;
        }

        void doClearProgress() {
            SharedPreferences.Editor ed = sp.edit();
            for (int i = 0; i < GM.length; i++) { ed.remove(accKey(activeUser, "st_" + i)); resumeAvail[i] = false; }
            ed.apply();
            toast("Progress Cleared", "Resume points removed for " + activeUser);
        }

        void resetStage() {
            px = sw * 0.2f; py = sh * 0.5f; vx = 0f; vy = 0f;
            freeViewX = 0f; freeViewY = 0f;
            Arrays.fill(ea, false);
            stLives = 3; stScore = 0; stOver = false; stPaused = false;
            spawnT = 0.6f; stTime = 0f; boost = 0f; boostCD = 0f; inv = 0f; hurt = 0f;
        }

        void restartStage() {
            clearStageState(stGame);
            resetStage();
        }

        void goHome() {
            psMenuOpen = false;
            if (stTarget > 0.5f) closeStage();
            loginPageOpen = false; accPageOpen = false; preDlOpen = false; storeAppOpen = false;
            kbOpen = false; viewT = false; inSetSub = false; sysPageOpen = false;
            searchExpanded = false; searchQuery = "";
            if (tab != 0) chTab(0);
            zone = 1;
            rebuildGames();
            rebuildStore();
        }

        void initSystemsInfo() {
            java.util.List<Systems.Entry> all = Systems.all();
            sysTotal = all.size();
            int sup = 0;
            for (Systems.Entry e : all) if (e.supported()) sup++;
            sysSupported = sup;
            sysRoms = new int[sysTotal];
            sysState = new int[sysTotal];
            Arrays.fill(sysState, -1);
        }

        boolean coreInstalled(Systems.Entry e) {
            try {
                if (new File(Systems.CORES, e.core + "_libretro_android.so").isFile()) return true;
                if (new File(Systems.CORES, e.core + "_libretro.so").isFile()) return true;
                return new File(getContext().getApplicationInfo().nativeLibraryDir, "libretro_" + e.core + ".so").isFile();
            } catch (Throwable t) { return false; }
        }

        boolean biosMissing(Systems.Entry e) {
            if (e.bios == null || e.bios.isEmpty()) return false;
            for (String group : e.bios.split(";")) {
                if (group.startsWith("?")) continue;
                boolean found = false;
                for (String alt : group.split(",")) {
                    if (Systems.findBios(alt.trim()) != null) { found = true; break; }
                }
                if (!found) return true;
            }
            return false;
        }

        void startSysScan(final boolean force) {
            if (sysScanning || (sysScanned && !force)) return;
            sysScanning = true;
            new Thread(new Runnable() {
                public void run() {
                    try {
                        java.util.List<Systems.Entry> all = Systems.all();
                        int rd = 0, files = 0, need = 0;
                        for (int i = 0; i < all.size() && i < sysState.length; i++) {
                            Systems.Entry e = all.get(i);
                            int n = 0;
                            try { n = Systems.scan(e).size(); } catch (Throwable ig) { }
                            int st;
                            if (!e.supported()) st = 0;
                            else if (!coreInstalled(e)) st = 1;
                            else if (biosMissing(e)) st = 2;
                            else st = 3;
                            sysRoms[i] = n;
                            sysState[i] = st;
                            files += n;
                            if (st == 3) rd++;
                            else if (st == 1 || st == 2) need++;
                        }
                        sysReadyCount = rd; sysRomFiles = files; sysNeedSetup = need;
                        sysScanned = true;
                    } catch (Throwable ig) { }
                    sysScanning = false;
                }
            }).start();
        }

        void showSysToast() {
            java.util.List<Systems.Entry> all = Systems.all();
            if (sysSel < 0 || sysSel >= all.size()) return;
            Systems.Entry e = all.get(sysSel);
            int st = (sysState != null && sysSel < sysState.length) ? sysState[sysSel] : -1;
            String msg = st == 3 ? "Ready" : (st == 2 ? "Add BIOS to /BIOS" : (st == 1 ? "Add " + e.core + " core to /Cores" : (st == 0 ? "No Android core yet" : "Scanning")));
            toast(e.name, msg + "  \u00B7  ROMs/" + e.id.toUpperCase(Locale.US));
        }

        int nextRow(String[][] rows, int from, int dir) {
            int i = from + dir;
            while (i >= 0 && i < rows.length) {
                if (!"i".equals(rows[i][3])) return i;
                i += dir;
            }
            return from < 0 ? -1 : from;
        }
    }
}
