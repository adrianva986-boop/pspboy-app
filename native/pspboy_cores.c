/*
 * libpspboy_cores.so - minimal libretro frontend for PSP Boy.
 * Loads one libretro core at a time via dlopen, software-renders frames into
 * an RGBA buffer, queues audio, and feeds RetroPad + analog input.
 * Java side: com.pspboy.Emu
 */
#define _GNU_SOURCE
#include <jni.h>
#include <dlfcn.h>
#include <pthread.h>
#include <stdarg.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define TAG "PSPBoyCores"
#define RING_SAMPLES (1u << 18)
#define MAX_OPTS 96

/* ---- libretro ABI subset ---- */
typedef bool (*env_cb_t)(unsigned, void *);
typedef void (*video_cb_t)(const void *, unsigned, unsigned, size_t);
typedef void (*audio_cb_t)(int16_t, int16_t);
typedef size_t (*audio_batch_cb_t)(const int16_t *, size_t);
typedef void (*poll_cb_t)(void);
typedef int16_t (*input_cb_t)(unsigned, unsigned, unsigned, unsigned);

struct game_info { const char *path; const void *data; size_t size; const char *meta; };
struct sys_info { const char *name; const char *version; const char *exts; bool need_fullpath; bool block_extract; };
struct geometry { unsigned base_w, base_h, max_w, max_h; float aspect; };
struct timing { double fps, sample_rate; };
struct av_info { struct geometry geo; struct timing timing; };
struct variable { const char *key; const char *value; };
struct message { const char *msg; unsigned frames; };
struct log_cb { void (*log)(int level, const char *fmt, ...); };

static struct {
    void (*set_environment)(env_cb_t);
    void (*set_video_refresh)(video_cb_t);
    void (*set_audio_sample)(audio_cb_t);
    void (*set_audio_sample_batch)(audio_batch_cb_t);
    void (*set_input_poll)(poll_cb_t);
    void (*set_input_state)(input_cb_t);
    void (*init)(void);
    void (*deinit)(void);
    unsigned (*api_version)(void);
    void (*get_system_info)(struct sys_info *);
    void (*get_system_av_info)(struct av_info *);
    void (*set_controller_port_device)(unsigned, unsigned);
    void (*reset)(void);
    void (*run)(void);
    size_t (*serialize_size)(void);
    bool (*serialize)(void *, size_t);
    bool (*unserialize)(const void *, size_t);
    bool (*load_game)(const struct game_info *);
    void (*unload_game)(void);
    void *(*get_memory_data)(unsigned);
    size_t (*get_memory_size)(unsigned);
} R;

static const struct { const char *name; void **slot; int required; } SYMS[] = {
    {"retro_set_environment", (void **)&R.set_environment, 1},
    {"retro_set_video_refresh", (void **)&R.set_video_refresh, 1},
    {"retro_set_audio_sample", (void **)&R.set_audio_sample, 1},
    {"retro_set_audio_sample_batch", (void **)&R.set_audio_sample_batch, 1},
    {"retro_set_input_poll", (void **)&R.set_input_poll, 1},
    {"retro_set_input_state", (void **)&R.set_input_state, 1},
    {"retro_init", (void **)&R.init, 1},
    {"retro_deinit", (void **)&R.deinit, 1},
    {"retro_api_version", (void **)&R.api_version, 1},
    {"retro_get_system_info", (void **)&R.get_system_info, 1},
    {"retro_get_system_av_info", (void **)&R.get_system_av_info, 1},
    {"retro_set_controller_port_device", (void **)&R.set_controller_port_device, 0},
    {"retro_reset", (void **)&R.reset, 1},
    {"retro_run", (void **)&R.run, 1},
    {"retro_serialize_size", (void **)&R.serialize_size, 0},
    {"retro_serialize", (void **)&R.serialize, 0},
    {"retro_unserialize", (void **)&R.unserialize, 0},
    {"retro_load_game", (void **)&R.load_game, 1},
    {"retro_unload_game", (void **)&R.unload_game, 1},
    {"retro_get_memory_data", (void **)&R.get_memory_data, 0},
    {"retro_get_memory_size", (void **)&R.get_memory_size, 0},
};

/* ---- state ---- */
static void *g_h;
static char g_err[512];
static char g_sys_dir[1024], g_save_dir[1024], g_save_path[1400];
static unsigned char *g_rom;
static int g_loaded_core, g_loaded_game, g_shutdown, g_rotation;
static unsigned g_pixfmt; /* 0 = 0RGB1555, 1 = XRGB8888, 2 = RGB565 */
static struct av_info g_av;

static uint8_t *fb;
static size_t fb_cap;
static unsigned fb_w, fb_h;
static volatile int fb_new;

static int16_t ring[RING_SAMPLES];
static size_t ring_head, ring_tail; /* monotonically increasing counters */
static pthread_mutex_t ring_mx = PTHREAD_MUTEX_INITIALIZER;

static volatile int in_mask, in_lx, in_ly, in_rx, in_ry;

static char opt_k[MAX_OPTS][96], opt_v[MAX_OPTS][96];
static int opt_n, opt_dirty;

static int (*alog)(int, const char *, const char *, ...);

/* ---- logging ---- */
static void logmsg(int prio, const char *fmt, ...) {
    char b[600];
    va_list ap;
    va_start(ap, fmt);
    vsnprintf(b, sizeof b, fmt, ap);
    va_end(ap);
    if (alog) alog(prio, TAG, "%s", b);
    else fprintf(stderr, "%s: %s\n", TAG, b);
}

static void core_log(int level, const char *fmt, ...) {
    char b[600];
    va_list ap;
    va_start(ap, fmt);
    vsnprintf(b, sizeof b, fmt, ap);
    va_end(ap);
    logmsg(level + 3, "[core] %s", b);
}

/* ---- callbacks ---- */
static bool env_cb(unsigned cmd, void *data) {
    cmd &= 0xffff; /* strip RETRO_ENVIRONMENT_EXPERIMENTAL */
    switch (cmd) {
    case 1: g_rotation = data ? *(const unsigned *)data : 0; return true;
    case 3: *(bool *)data = true; return true;
    case 6: if (data) logmsg(4, "msg: %s", ((struct message *)data)->msg); return true;
    case 7: g_shutdown = 1; return true;
    case 8: return true;
    case 9: *(const char **)data = g_sys_dir; return true;
    case 10: {
        unsigned f = *(const unsigned *)data;
        if (f > 2) return false;
        g_pixfmt = f;
        return true;
    }
    case 11: return true;
    case 15: {
        struct variable *v = (struct variable *)data;
        for (int i = 0; i < opt_n; i++)
            if (strcmp(opt_k[i], v->key) == 0) { v->value = opt_v[i]; return true; }
        v->value = NULL;
        return false;
    }
    case 16: case 53: case 54: case 67: case 68: return true;
    case 17: *(bool *)data = opt_dirty ? true : false; opt_dirty = 0; return true;
    case 18: return true;
    case 24: *(uint64_t *)data = (1u << 1) | (1u << 5); return true;
    case 27: ((struct log_cb *)data)->log = core_log; return true;
    case 30: *(const char **)data = g_sys_dir; return true;
    case 31: *(const char **)data = g_save_dir; return true;
    case 32: g_av = *(const struct av_info *)data; return true;
    case 35: case 36: case 44: return true;
    case 37: g_av.geo = *(const struct geometry *)data; return true;
    case 38: *(const char **)data = "PSPBoy"; return true;
    case 39: *(unsigned *)data = 0; return true;
    case 47: *(int *)data = 3; return true;
    case 49: *(bool *)data = false; return true;
    case 51: return true;
    case 52: *(unsigned *)data = 0; return true;
    case 59: *(unsigned *)data = 0; return true;
    case 61: *(unsigned *)data = 1; return true;
    default: return false; /* includes SET_HW_RENDER: software rendering only */
    }
}

static void video_cb(const void *data, unsigned w, unsigned h, size_t pitch) {
    if (!data || data == (const void *)-1 || !w || !h) return;
    size_t need = (size_t)w * h * 4;
    if (need > fb_cap) {
        uint8_t *n = (uint8_t *)realloc(fb, need);
        if (!n) return;
        fb = n;
        fb_cap = need;
    }
    for (unsigned y = 0; y < h; y++) {
        const uint8_t *row = (const uint8_t *)data + (size_t)y * pitch;
        uint8_t *d = fb + (size_t)y * w * 4;
        if (g_pixfmt == 1) {
            const uint32_t *s = (const uint32_t *)row;
            for (unsigned x = 0; x < w; x++, d += 4) {
                uint32_t p = s[x];
                d[0] = (uint8_t)(p >> 16); d[1] = (uint8_t)(p >> 8); d[2] = (uint8_t)p; d[3] = 255;
            }
        } else if (g_pixfmt == 2) {
            const uint16_t *s = (const uint16_t *)row;
            for (unsigned x = 0; x < w; x++, d += 4) {
                unsigned p = s[x], r = (p >> 11) & 31, g = (p >> 5) & 63, b = p & 31;
                d[0] = (uint8_t)((r << 3) | (r >> 2)); d[1] = (uint8_t)((g << 2) | (g >> 4));
                d[2] = (uint8_t)((b << 3) | (b >> 2)); d[3] = 255;
            }
        } else {
            const uint16_t *s = (const uint16_t *)row;
            for (unsigned x = 0; x < w; x++, d += 4) {
                unsigned p = s[x], r = (p >> 10) & 31, g = (p >> 5) & 31, b = p & 31;
                d[0] = (uint8_t)((r << 3) | (r >> 2)); d[1] = (uint8_t)((g << 3) | (g >> 2));
                d[2] = (uint8_t)((b << 3) | (b >> 2)); d[3] = 255;
            }
        }
    }
    fb_w = w;
    fb_h = h;
    fb_new = 1;
}

static void ring_push(const int16_t *s, size_t n) {
    pthread_mutex_lock(&ring_mx);
    if (RING_SAMPLES - (ring_head - ring_tail) >= n) {
        for (size_t i = 0; i < n; i++) ring[(ring_head + i) & (RING_SAMPLES - 1)] = s[i];
        ring_head += n;
    }
    pthread_mutex_unlock(&ring_mx);
}

static void audio_cb(int16_t l, int16_t r) {
    int16_t s[2];
    s[0] = l; s[1] = r;
    ring_push(s, 2);
}

static size_t audio_batch_cb(const int16_t *d, size_t frames) {
    ring_push(d, frames * 2);
    return frames;
}

static void poll_cb(void) {}

static int16_t input_cb(unsigned port, unsigned dev, unsigned idx, unsigned id) {
    if (port != 0) return 0;
    int mask = in_mask;
    switch (dev & 0xff) {
    case 1: /* JOYPAD */
        if (id == 256) return (int16_t)mask;
        return id < 16 ? (int16_t)((mask >> id) & 1) : 0;
    case 5: /* ANALOG */
        if (idx == 0) return (int16_t)(id == 0 ? in_lx : id == 1 ? in_ly : 0);
        if (idx == 1) return (int16_t)(id == 0 ? in_rx : id == 1 ? in_ry : 0);
        if (idx == 2 && id < 16) return ((mask >> id) & 1) ? 0x7fff : 0;
        return 0;
    default: return 0;
    }
}

/* ---- helpers ---- */
static unsigned char *slurp(const char *path, size_t *n) {
    FILE *f = fopen(path, "rb");
    if (!f) return NULL;
    fseek(f, 0, SEEK_END);
    long len = ftell(f);
    fseek(f, 0, SEEK_SET);
    if (len <= 0) { fclose(f); return NULL; }
    unsigned char *b = (unsigned char *)malloc((size_t)len);
    if (b && fread(b, 1, (size_t)len, f) != (size_t)len) { free(b); b = NULL; }
    fclose(f);
    if (b) *n = (size_t)len;
    return b;
}

static void sram_io(int save) {
    if (!g_save_path[0] || !R.get_memory_size || !R.get_memory_data) return;
    size_t sz = R.get_memory_size(0);
    void *p = sz ? R.get_memory_data(0) : NULL;
    if (!p || !sz) return;
    if (save) {
        FILE *f = fopen(g_save_path, "wb");
        if (f) { fwrite(p, 1, sz, f); fclose(f); }
    } else {
        size_t n = 0;
        unsigned char *b = slurp(g_save_path, &n);
        if (b) { memcpy(p, b, n < sz ? n : sz); free(b); }
    }
}

static char *jdup(JNIEnv *env, jstring s) {
    if (!s) return strdup("");
    const char *c = (*env)->GetStringUTFChars(env, s, NULL);
    char *r = strdup(c ? c : "");
    if (c) (*env)->ReleaseStringUTFChars(env, s, c);
    return r;
}

static void copy_str(char *dst, size_t cap, const char *src) {
    snprintf(dst, cap, "%s", src);
}

static void close_all(void) {
    if (g_loaded_game) {
        sram_io(1);
        R.unload_game();
        g_loaded_game = 0;
    }
    if (g_loaded_core) {
        R.deinit();
        g_loaded_core = 0;
    }
    if (g_h) { dlclose(g_h); g_h = NULL; }
    free(g_rom);
    g_rom = NULL;
    memset(&R, 0, sizeof R);
}

/* ---- JNI ---- */
JNIEXPORT jstring JNICALL Java_com_pspboy_Emu_nativeLoadCore(JNIEnv *env, jclass c, jstring jcore, jstring jsys, jstring jsave) {
    (void)c;
    if (!alog) {
        void *l = dlopen("liblog.so", RTLD_NOW);
        if (l) *(void **)&alog = dlsym(l, "__android_log_print");
    }
    close_all();
    char *core = jdup(env, jcore), *sys = jdup(env, jsys), *save = jdup(env, jsave);
    copy_str(g_sys_dir, sizeof g_sys_dir, sys);
    copy_str(g_save_dir, sizeof g_save_dir, save);
    free(sys);
    free(save);
    g_pixfmt = 0; g_shutdown = 0; g_rotation = 0;
    fb_new = 0; fb_w = fb_h = 0;
    ring_head = ring_tail = 0;
    in_mask = in_lx = in_ly = in_rx = in_ry = 0;
    opt_dirty = 0;
    memset(&g_av, 0, sizeof g_av);

    g_h = dlopen(core, RTLD_LAZY | RTLD_LOCAL);
    if (!g_h) {
        snprintf(g_err, sizeof g_err, "dlopen failed: %s", dlerror());
        free(core);
        return (*env)->NewStringUTF(env, g_err);
    }
    free(core);
    for (size_t i = 0; i < sizeof SYMS / sizeof SYMS[0]; i++) {
        *SYMS[i].slot = dlsym(g_h, SYMS[i].name);
        if (!*SYMS[i].slot && SYMS[i].required) {
            snprintf(g_err, sizeof g_err, "not a libretro core (missing %s)", SYMS[i].name);
            dlclose(g_h);
            g_h = NULL;
            memset(&R, 0, sizeof R);
            return (*env)->NewStringUTF(env, g_err);
        }
    }
    if (R.api_version() != 1) {
        snprintf(g_err, sizeof g_err, "unsupported libretro API version %u", R.api_version());
        close_all();
        return (*env)->NewStringUTF(env, g_err);
    }
    R.set_environment(env_cb);
    R.init();
    g_loaded_core = 1;
    R.set_video_refresh(video_cb);
    R.set_audio_sample(audio_cb);
    R.set_audio_sample_batch(audio_batch_cb);
    R.set_input_poll(poll_cb);
    R.set_input_state(input_cb);
    return NULL;
}

JNIEXPORT jobjectArray JNICALL Java_com_pspboy_Emu_nativeCoreInfo(JNIEnv *env, jclass c) {
    (void)c;
    jclass sc = (*env)->FindClass(env, "java/lang/String");
    jobjectArray arr = (*env)->NewObjectArray(env, 5, sc, NULL);
    struct sys_info si;
    memset(&si, 0, sizeof si);
    if (g_loaded_core) R.get_system_info(&si);
    const char *v[5] = {si.name ? si.name : "", si.version ? si.version : "", si.exts ? si.exts : "",
                        si.need_fullpath ? "1" : "0", si.block_extract ? "1" : "0"};
    for (int i = 0; i < 5; i++) {
        jstring s = (*env)->NewStringUTF(env, v[i]);
        (*env)->SetObjectArrayElement(env, arr, i, s);
        (*env)->DeleteLocalRef(env, s);
    }
    return arr;
}

JNIEXPORT jstring JNICALL Java_com_pspboy_Emu_nativeLoadGame(JNIEnv *env, jclass c, jstring jrom, jstring jbase) {
    (void)c;
    if (!g_loaded_core) return (*env)->NewStringUTF(env, "no core loaded");
    char *rom = jdup(env, jrom), *base = jdup(env, jbase);
    snprintf(g_save_path, sizeof g_save_path, "%s.srm", base);
    free(base);
    struct sys_info si;
    memset(&si, 0, sizeof si);
    R.get_system_info(&si);
    struct game_info gi;
    memset(&gi, 0, sizeof gi);
    gi.path = rom;
    size_t n = 0;
    if (!si.need_fullpath) {
        g_rom = slurp(rom, &n);
        if (!g_rom) {
            snprintf(g_err, sizeof g_err, "cannot read ROM: %s", rom);
            free(rom);
            return (*env)->NewStringUTF(env, g_err);
        }
        gi.data = g_rom;
        gi.size = n;
    }
    bool ok = R.load_game(&gi);
    free(rom);
    if (!ok) return (*env)->NewStringUTF(env, "core rejected the content (wrong core, bad dump or missing BIOS)");
    g_loaded_game = 1;
    R.get_system_av_info(&g_av);
    sram_io(0);
    return NULL;
}

JNIEXPORT jdoubleArray JNICALL Java_com_pspboy_Emu_nativeAvInfo(JNIEnv *env, jclass c) {
    (void)c;
    double w = g_av.geo.base_w, h = g_av.geo.base_h;
    double a = g_av.geo.aspect > 0 ? g_av.geo.aspect : (h > 0 ? w / h : 1.333);
    double v[5] = {g_av.timing.fps, g_av.timing.sample_rate, w, h, a};
    jdoubleArray arr = (*env)->NewDoubleArray(env, 5);
    (*env)->SetDoubleArrayRegion(env, arr, 0, 5, v);
    return arr;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeRun(JNIEnv *env, jclass c) {
    (void)env; (void)c;
    if (g_loaded_game) R.run();
}

JNIEXPORT jint JNICALL Java_com_pspboy_Emu_nativeFrameInfo(JNIEnv *env, jclass c) {
    (void)env; (void)c;
    if (!fb_new) return 0;
    fb_new = 0;
    return (jint)((fb_w << 16) | (fb_h & 0xffff));
}

JNIEXPORT jobject JNICALL Java_com_pspboy_Emu_nativeFrameBuffer(JNIEnv *env, jclass c) {
    (void)c;
    if (!fb || !fb_w || !fb_h) return NULL;
    return (*env)->NewDirectByteBuffer(env, fb, (jlong)((size_t)fb_w * fb_h * 4));
}

JNIEXPORT jint JNICALL Java_com_pspboy_Emu_nativeAudioRead(JNIEnv *env, jclass c, jshortArray out, jint max) {
    (void)c;
    jint n = 0;
    pthread_mutex_lock(&ring_mx);
    size_t avail = ring_head - ring_tail;
    n = (jint)(avail < (size_t)max ? avail : (size_t)max);
    if (n > 0) {
        jshort tmp[2048];
        if (n > 2048) n = 2048;
        for (jint i = 0; i < n; i++) tmp[i] = ring[(ring_tail + (size_t)i) & (RING_SAMPLES - 1)];
        ring_tail += (size_t)n;
        pthread_mutex_unlock(&ring_mx);
        (*env)->SetShortArrayRegion(env, out, 0, n, tmp);
        return n;
    }
    pthread_mutex_unlock(&ring_mx);
    return 0;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetInput(JNIEnv *env, jclass c, jint mask, jint lx, jint ly, jint rx, jint ry) {
    (void)env; (void)c;
    in_mask = mask; in_lx = lx; in_ly = ly; in_rx = rx; in_ry = ry;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetOption(JNIEnv *env, jclass c, jstring jk, jstring jv) {
    (void)c;
    char *k = jdup(env, jk), *v = jdup(env, jv);
    int i;
    for (i = 0; i < opt_n; i++) if (strcmp(opt_k[i], k) == 0) break;
    if (i == opt_n && opt_n < MAX_OPTS) { opt_n++; copy_str(opt_k[i], sizeof opt_k[i], k); }
    if (i < opt_n) { copy_str(opt_v[i], sizeof opt_v[i], v); opt_dirty = 1; }
    free(k);
    free(v);
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetPortDevice(JNIEnv *env, jclass c, jint port, jint dev) {
    (void)env; (void)c;
    if (g_loaded_core && R.set_controller_port_device) R.set_controller_port_device((unsigned)port, (unsigned)dev);
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeReset(JNIEnv *env, jclass c) {
    (void)env; (void)c;
    if (g_loaded_game) R.reset();
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeSaveState(JNIEnv *env, jclass c, jstring jpath) {
    (void)c;
    if (!g_loaded_game || !R.serialize_size || !R.serialize) return JNI_FALSE;
    size_t sz = R.serialize_size();
    if (!sz) return JNI_FALSE;
    void *buf = malloc(sz);
    if (!buf) return JNI_FALSE;
    jboolean ok = JNI_FALSE;
    if (R.serialize(buf, sz)) {
        char *p = jdup(env, jpath);
        FILE *f = fopen(p, "wb");
        if (f) { ok = fwrite(buf, 1, sz, f) == sz ? JNI_TRUE : JNI_FALSE; fclose(f); }
        free(p);
    }
    free(buf);
    return ok;
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeLoadState(JNIEnv *env, jclass c, jstring jpath) {
    (void)c;
    if (!g_loaded_game || !R.unserialize) return JNI_FALSE;
    char *p = jdup(env, jpath);
    size_t n = 0;
    unsigned char *b = slurp(p, &n);
    free(p);
    if (!b) return JNI_FALSE;
    jboolean ok = R.unserialize(b, n) ? JNI_TRUE : JNI_FALSE;
    free(b);
    return ok;
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeShutdownRequested(JNIEnv *env, jclass c) {
    (void)env; (void)c;
    return g_shutdown ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeUnload(JNIEnv *env, jclass c) {
    (void)env; (void)c;
    close_all();
}
