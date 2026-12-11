#include <jni.h>
#include <dlfcn.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdatomic.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
#include <limits.h>
#include <stdio.h>

typedef void (*retro_init_t)(void);
typedef void (*retro_deinit_t)(void);
typedef bool (*retro_load_game_t)(const void *);
typedef void (*retro_unload_game_t)(void);
typedef bool (*retro_serialize_t)(void *, size_t);
typedef bool (*retro_unserialize_t)(const void *, size_t);
typedef size_t (*retro_serialize_size_t)(void);
typedef void (*retro_run_t)(void);
typedef void (*retro_reset_t)(void);
typedef void (*retro_set_environment_t)(bool (*)(unsigned, void *));
typedef void (*retro_set_video_refresh_t)(void (*)(const void *, unsigned, unsigned, size_t));
typedef void (*retro_set_audio_sample_t)(void (*)(int16_t, int16_t));
typedef size_t (*retro_set_audio_sample_batch_t)(size_t (*)(const int16_t *, size_t));
typedef void (*retro_set_input_poll_t)(void (*)(void));
typedef void (*retro_set_input_state_t)(int16_t (*)(unsigned, unsigned, unsigned, unsigned));
typedef void (*retro_get_system_info_t)(void *);
typedef void (*retro_get_system_av_info_t)(void *);
typedef void (*retro_set_controller_port_device_t)(unsigned, unsigned);

struct retro_game_geometry {
    unsigned base_width;
    unsigned base_height;
    unsigned max_width;
    unsigned max_height;
    float aspect_ratio;
};
struct retro_system_av_info {
    struct retro_game_geometry geometry;
    double fps;
    double sample_rate;
};
struct retro_game_info {
    const char *path;
    const void *data;
    size_t size;
    const char *meta;
};
struct retro_system_info {
    const char *library_name;
    const char *library_version;
    const char *valid_extensions;
    bool need_fullpath;
    bool block_extract;
};
struct retro_variable {
    const char *key;
    const char *value;
};
struct retro_message {
    const char *msg;
    unsigned frames;
};
static void *g_handle;
static bool g_initialized;
static bool g_game_loaded;
static retro_init_t g_init;
static retro_deinit_t g_deinit;
static retro_load_game_t g_load_game;
static retro_unload_game_t g_unload_game;
static retro_serialize_t g_serialize;
static retro_unserialize_t g_unserialize;
static retro_serialize_size_t g_serialize_size;
static retro_run_t g_run;
static retro_reset_t g_reset;
static retro_set_controller_port_device_t g_set_port;
static retro_set_environment_t g_set_environment;
static retro_set_video_refresh_t g_set_video;
static retro_set_audio_sample_t g_set_audio;
static retro_set_audio_sample_batch_t g_set_audio_batch;
static retro_set_input_poll_t g_set_input_poll;
static retro_set_input_state_t g_set_input_state;
static retro_get_system_info_t g_get_system_info;
static retro_get_system_av_info_t g_get_av_info;

static char g_core_name[256];
static char g_core_version[64];
static char g_valid_exts[256];
static bool g_need_fullpath;
static bool g_block_extract;
static char g_sys_dir[4096];
static char g_save_dir[4096];
static struct retro_system_av_info g_av;
static unsigned g_pixfmt;
static atomic_int g_shutdown;

static uint32_t *g_frame;
static size_t g_frame_capacity;
static unsigned g_frame_w;
static unsigned g_frame_h;
static atomic_int g_frame_changed;
static void *g_game_data;
static size_t g_game_data_size;

static int16_t *g_audio_ring;
static size_t g_audio_capacity;
static size_t g_audio_read;
static size_t g_audio_write;
static pthread_mutex_t g_audio_mutex = PTHREAD_MUTEX_INITIALIZER;

static atomic_int g_input_mask;
static atomic_int g_input_lx, g_input_ly, g_input_rx, g_input_ry;
static char g_opt_keys[32][128];
static char g_opt_vals[32][128];
static unsigned g_opt_count;
static int g_opt_dirty;
static pthread_mutex_t g_option_mutex = PTHREAD_MUTEX_INITIALIZER;

static void ring_reset(void) {
    pthread_mutex_lock(&g_audio_mutex);
    g_audio_read = g_audio_write = 0;
    pthread_mutex_unlock(&g_audio_mutex);
}

static void ring_push(const int16_t *samples, size_t values) {
    if (!g_audio_ring || values == 0) return;
    pthread_mutex_lock(&g_audio_mutex);
    for (size_t i = 0; i < values; i++) {
        g_audio_ring[g_audio_write] = samples[i];
        g_audio_write = (g_audio_write + 1) % g_audio_capacity;
        if (g_audio_write == g_audio_read)
            g_audio_read = (g_audio_read + 1) % g_audio_capacity;
    }
    pthread_mutex_unlock(&g_audio_mutex);
}

static size_t audio_batch_cb(const int16_t *data, size_t frames) {
    if (!data) return 0;
    if (frames > SIZE_MAX / 2u) return 0;
    ring_push(data, frames * 2u);
    return frames;
}

static void audio_sample_cb(int16_t left, int16_t right) {
    int16_t pair[2] = {left, right};
    ring_push(pair, 2);
}

static void video_refresh_cb(const void *data, unsigned width, unsigned height, size_t pitch) {
    if (!data || width == 0 || height == 0 || width > 8192u || height > 8192u || pitch == 0) return;
    size_t pixels = (size_t)width * (size_t)height;
    if ((size_t)height > SIZE_MAX / pitch) return;
    size_t bytes = (size_t)height * pitch;
    size_t pixel_size = g_pixfmt == 1u ? 4u : 2u;
    if (pixels > SIZE_MAX / sizeof(*g_frame) || (size_t)width > SIZE_MAX / pixel_size ||
            pitch < (size_t)width * pixel_size || bytes < pitch) return;
    if (pixels > g_frame_capacity) {
        uint32_t *next = (uint32_t *)realloc(g_frame, pixels * sizeof(*g_frame));
        if (!next) return;
        g_frame = next;
        g_frame_capacity = pixels;
    }
    if (g_pixfmt == 0u) {
        for (unsigned y = 0; y < height; y++) {
            const uint16_t *src = (const uint16_t *)((const uint8_t *)data + y * pitch);
            uint32_t *dst = g_frame + (size_t)y * width;
            for (unsigned x = 0; x < width; x++) {
                uint16_t p = src[x];
                unsigned r5 = (p >> 10) & 31u;
                unsigned g5 = (p >> 5) & 31u;
                unsigned b5 = p & 31u;
                unsigned r = (r5 << 3) | (r5 >> 2);
                unsigned g = (g5 << 3) | (g5 >> 2);
                unsigned b = (b5 << 3) | (b5 >> 2);
                dst[x] = 0xff000000u | (r << 16) | (g << 8) | b;
            }
        }
    } else if (g_pixfmt == 2u) {
        for (unsigned y = 0; y < height; y++) {
            const uint16_t *src = (const uint16_t *)((const uint8_t *)data + y * pitch);
            uint32_t *dst = g_frame + (size_t)y * width;
            for (unsigned x = 0; x < width; x++) {
                uint16_t p = src[x];
                unsigned r5 = (p >> 11) & 31u;
                unsigned g6 = (p >> 5) & 63u;
                unsigned b5 = p & 31u;
                unsigned r = (r5 << 3) | (r5 >> 2);
                unsigned g = (g6 << 2) | (g6 >> 4);
                unsigned b = (b5 << 3) | (b5 >> 2);
                dst[x] = 0xff000000u | (r << 16) | (g << 8) | b;
            }
        }
    } else {
        for (unsigned y = 0; y < height; y++) {
            const uint32_t *src = (const uint32_t *)((const uint8_t *)data + y * pitch);
            for (unsigned x = 0; x < width; x++) g_frame[(size_t)y * width + x] = src[x] | 0xff000000u;
        }
    }
    g_frame_w = width;
    g_frame_h = height;
    atomic_store_explicit(&g_frame_changed, 1, memory_order_release);
}

static void poll_cb(void) {}

static int16_t input_state_cb(unsigned port, unsigned device, unsigned index, unsigned id) {
    if (port != 0) return 0;
    if (device == 1u && index == 0u && id < 16u) {
        return (atomic_load_explicit(&g_input_mask, memory_order_relaxed) & (1 << (int)id)) ? 32767 : 0;
    }
    if (device == 1u && index == 0u && id == 256u)
        return (int16_t)atomic_load_explicit(&g_input_mask, memory_order_relaxed);
    if (device == 5u && id < 2u) {
        if (index == 0u)
            return (int16_t)atomic_load_explicit(id == 0u ? &g_input_lx : &g_input_ly, memory_order_relaxed);
        if (index == 1u)
            return (int16_t)atomic_load_explicit(id == 0u ? &g_input_rx : &g_input_ry, memory_order_relaxed);
    }
    return 0;
}

static void set_option_default(const char *key, const char *description) {
    if (!key || !description || g_opt_count >= 32u) return;
    const char *sep = strchr(description, ';');
    if (!sep) return;
    sep++;
    while (*sep == ' ' || *sep == '\t') sep++;
    const char *end = strchr(sep, '|');
    size_t length = end ? (size_t)(end - sep) : strlen(sep);
    while (length > 0 && (sep[length - 1] == ' ' || sep[length - 1] == '\t')) length--;
    snprintf(g_opt_keys[g_opt_count], sizeof(g_opt_keys[g_opt_count]), "%s", key);
    size_t copy_length = length < sizeof(g_opt_vals[g_opt_count]) - 1u ?
            length : sizeof(g_opt_vals[g_opt_count]) - 1u;
    memcpy(g_opt_vals[g_opt_count], sep, copy_length);
    g_opt_vals[g_opt_count][copy_length] = '\0';
    g_opt_count++;
}

static void reset_core_functions(void) {
    g_init = NULL;
    g_deinit = NULL;
    g_load_game = NULL;
    g_unload_game = NULL;
    g_serialize = NULL;
    g_unserialize = NULL;
    g_serialize_size = NULL;
    g_run = NULL;
    g_reset = NULL;
    g_set_port = NULL;
    g_set_environment = NULL;
    g_set_video = NULL;
    g_set_audio = NULL;
    g_set_audio_batch = NULL;
    g_set_input_poll = NULL;
    g_set_input_state = NULL;
    g_get_system_info = NULL;
    g_get_av_info = NULL;
}

static void release_core(void) {
    if (g_game_loaded && g_unload_game) g_unload_game();
    g_game_loaded = false;
    if (g_initialized && g_deinit) g_deinit();
    g_initialized = false;
    if (g_handle) dlclose(g_handle);
    g_handle = NULL;
    reset_core_functions();
    free(g_game_data);
    g_game_data = NULL;
    g_game_data_size = 0;
}

static bool env_cb(unsigned cmd, void *data) {
    cmd &= 0xffffu;
    switch (cmd) {
    case 1: return false;
    case 3: if (!data) return false; *(bool *)data = true; return true;
    case 6: return true;
    case 7: atomic_store_explicit(&g_shutdown, 1, memory_order_relaxed); return true;
    case 8: return true;
    case 9: if (!data) return false; *(const char **)data = g_sys_dir; return true;
    case 10: {
        if (!data) return false;
        unsigned format = *(const unsigned *)data;
        if (format > 2u) return false;
        g_pixfmt = format;
        return true;
    }
    case 11: return true;
    case 15: {
        struct retro_variable *v = (struct retro_variable *)data;
        if (!v || !v->key) return false;
        pthread_mutex_lock(&g_option_mutex);
        for (unsigned i = 0; i < g_opt_count; i++) {
            if (strcmp(g_opt_keys[i], v->key) == 0) {
                v->value = g_opt_vals[i];
                pthread_mutex_unlock(&g_option_mutex);
                return true;
            }
        }
        v->value = NULL;
        pthread_mutex_unlock(&g_option_mutex);
        return true;
    }
    case 16: {
        if (!data) return false;
        const struct retro_variable *vars = (const struct retro_variable *)data;
        pthread_mutex_lock(&g_option_mutex);
        g_opt_count = 0;
        for (size_t i = 0; vars[i].key; i++) set_option_default(vars[i].key, vars[i].value);
        g_opt_dirty = 0;
        pthread_mutex_unlock(&g_option_mutex);
        return true;
    }
    case 35: case 36: case 44: case 53: case 54: case 67: case 68: return false;
    case 17:
        if (!data) return false;
        pthread_mutex_lock(&g_option_mutex);
        *(bool *)data = g_opt_dirty != 0;
        g_opt_dirty = 0;
        pthread_mutex_unlock(&g_option_mutex);
        return true;
    case 18: return false;
    case 24: if (!data) return false; *(uint64_t *)data = (1u << 1) | (1u << 5); return true;
    case 27: return false;
    case 30: if (!data) return false; *(const char **)data = g_sys_dir; return true;
    case 31: if (!data) return false; *(const char **)data = g_save_dir; return true;
    case 32: if (!data) return false; g_av = *(const struct retro_system_av_info *)data; return true;
    case 37: if (!data) return false; g_av.geometry = *(const struct retro_game_geometry *)data; return true;
    case 38: if (!data) return false; *(const char **)data = "PSPBoy"; return true;
    case 39: if (!data) return false; *(unsigned *)data = 0u; return true;
    case 47: if (!data) return false; *(int *)data = 3; return true;
    case 49: if (!data) return false; *(bool *)data = false; return true;
    case 51: return true;
    case 52: if (!data) return false; *(unsigned *)data = 0u; return true;
    case 59: if (!data) return false; *(unsigned *)data = 0u; return true;
    case 61: if (!data) return false; *(unsigned *)data = 1u; return true;
    default: return false;
    }
}

static void *core_sym(const char *name) {
    dlerror();
    void *sym = dlsym(g_handle, name);
    if (dlerror()) return NULL;
    return sym;
}

static jstring jnew_string(JNIEnv *env, const char *text) {
    return (*env)->NewStringUTF(env, text ? text : "");
}

JNIEXPORT jstring JNICALL Java_com_pspboy_Emu_nativeLoadCore(JNIEnv *env, jclass cls,
        jstring corePath, jstring systemDir, jstring saveDir) {
    (void)cls;
    if (g_handle) return jnew_string(env, "A core is already loaded");
    const char *cp = corePath ? (*env)->GetStringUTFChars(env, corePath, NULL) : NULL;
    if (!cp) return jnew_string(env, "Core path is missing");
    const char *sp = systemDir ? (*env)->GetStringUTFChars(env, systemDir, NULL) : NULL;
    if (systemDir && !sp) {
        (*env)->ReleaseStringUTFChars(env, corePath, cp);
        return jnew_string(env, "Unable to read system directory");
    }
    const char *sd = saveDir ? (*env)->GetStringUTFChars(env, saveDir, NULL) : NULL;
    if (saveDir && !sd) {
        if (systemDir) (*env)->ReleaseStringUTFChars(env, systemDir, sp);
        (*env)->ReleaseStringUTFChars(env, corePath, cp);
        return jnew_string(env, "Unable to read save directory");
    }
    snprintf(g_sys_dir, sizeof(g_sys_dir), "%s", sp ? sp : "");
    snprintf(g_save_dir, sizeof(g_save_dir), "%s", sd ? sd : "");

    g_handle = dlopen(cp, RTLD_NOW | RTLD_LOCAL);
    if (!g_handle) {
        char err[512];
        const char *detail = dlerror();
        snprintf(err, sizeof(err), "Unable to load emulator core at %.220s: %.240s",
                cp, detail ? detail : "unknown dynamic linker error");
        (*env)->ReleaseStringUTFChars(env, corePath, cp);
        if (systemDir) (*env)->ReleaseStringUTFChars(env, systemDir, sp);
        if (saveDir) (*env)->ReleaseStringUTFChars(env, saveDir, sd);
        return jnew_string(env, err);
    }

    g_set_environment = (retro_set_environment_t)core_sym("retro_set_environment");
    g_set_video = (retro_set_video_refresh_t)core_sym("retro_set_video_refresh");
    g_set_audio = (retro_set_audio_sample_t)core_sym("retro_set_audio_sample");
    g_set_audio_batch = (retro_set_audio_sample_batch_t)core_sym("retro_set_audio_sample_batch");
    g_set_input_poll = (retro_set_input_poll_t)core_sym("retro_set_input_poll");
    g_set_input_state = (retro_set_input_state_t)core_sym("retro_set_input_state");
    g_init = (retro_init_t)core_sym("retro_init");
    g_deinit = (retro_deinit_t)core_sym("retro_deinit");
    g_load_game = (retro_load_game_t)core_sym("retro_load_game");
    g_unload_game = (retro_unload_game_t)core_sym("retro_unload_game");
    g_run = (retro_run_t)core_sym("retro_run");
    g_reset = (retro_reset_t)core_sym("retro_reset");
    g_serialize = (retro_serialize_t)core_sym("retro_serialize");
    g_unserialize = (retro_unserialize_t)core_sym("retro_unserialize");
    g_serialize_size = (retro_serialize_size_t)core_sym("retro_serialize_size");
    g_set_port = (retro_set_controller_port_device_t)core_sym("retro_set_controller_port_device");
    g_get_system_info = (retro_get_system_info_t)core_sym("retro_get_system_info");
    g_get_av_info = (retro_get_system_av_info_t)core_sym("retro_get_system_av_info");

    if (!g_set_environment || !g_set_video || !g_set_input_poll || !g_set_input_state ||
            !g_init || !g_deinit || !g_load_game || !g_unload_game || !g_run ||
            !g_reset || !g_get_system_info || !g_get_av_info ||
            (!g_set_audio && !g_set_audio_batch)) {
        char err[384];
        snprintf(err, sizeof(err), "Core at %.320s is missing required libretro entry points", cp);
        release_core();
        if (systemDir) (*env)->ReleaseStringUTFChars(env, systemDir, sp);
        if (saveDir) (*env)->ReleaseStringUTFChars(env, saveDir, sd);
        (*env)->ReleaseStringUTFChars(env, corePath, cp);
        return jnew_string(env, err);
    }

    if (!g_audio_ring) {
        g_audio_capacity = 32768u;
        g_audio_ring = (int16_t *)calloc(g_audio_capacity, sizeof(*g_audio_ring));
        if (!g_audio_ring) {
            release_core();
            if (systemDir) (*env)->ReleaseStringUTFChars(env, systemDir, sp);
            if (saveDir) (*env)->ReleaseStringUTFChars(env, saveDir, sd);
            (*env)->ReleaseStringUTFChars(env, corePath, cp);
            return jnew_string(env, "Out of memory allocating audio buffer");
        }
    }

    g_set_environment(env_cb);
    g_set_video(video_refresh_cb);
    if (g_set_audio) g_set_audio(audio_sample_cb);
    if (g_set_audio_batch) g_set_audio_batch(audio_batch_cb);
    g_set_input_poll(poll_cb);
    g_set_input_state(input_state_cb);

    struct retro_system_info info;
    memset(&info, 0, sizeof(info));
    g_get_system_info(&info);
    snprintf(g_core_name, sizeof(g_core_name), "%s", info.library_name ? info.library_name : "Unknown");
    snprintf(g_core_version, sizeof(g_core_version), "%s", info.library_version ? info.library_version : "");
    snprintf(g_valid_exts, sizeof(g_valid_exts), "%s", info.valid_extensions ? info.valid_extensions : "");
    g_need_fullpath = info.need_fullpath;
    g_block_extract = info.block_extract;
    g_pixfmt = 0u;
    memset(&g_av, 0, sizeof(g_av));
    g_frame_w = 0;
    g_frame_h = 0;
    pthread_mutex_lock(&g_option_mutex);
    g_opt_count = 0;
    g_opt_dirty = 0;
    pthread_mutex_unlock(&g_option_mutex);
    ring_reset();
    atomic_store_explicit(&g_shutdown, 0, memory_order_relaxed);
    atomic_store_explicit(&g_frame_changed, 0, memory_order_relaxed);
    g_init();
    g_initialized = true;
    if (g_set_port) g_set_port(0u, 1u);

    (*env)->ReleaseStringUTFChars(env, corePath, cp);
    if (systemDir) (*env)->ReleaseStringUTFChars(env, systemDir, sp);
    if (saveDir) (*env)->ReleaseStringUTFChars(env, saveDir, sd);
    return NULL;
}

JNIEXPORT jobjectArray JNICALL Java_com_pspboy_Emu_nativeCoreInfo(JNIEnv *env, jclass cls) {
    (void)cls;
    jclass scls = (*env)->FindClass(env, "java/lang/String");
    jobjectArray arr = (*env)->NewObjectArray(env, 5, scls, NULL);
    (*env)->SetObjectArrayElement(env, arr, 0, jnew_string(env, g_core_name));
    (*env)->SetObjectArrayElement(env, arr, 1, jnew_string(env, g_core_version));
    (*env)->SetObjectArrayElement(env, arr, 2, jnew_string(env, g_valid_exts));
    (*env)->SetObjectArrayElement(env, arr, 3, jnew_string(env, g_need_fullpath ? "1" : "0"));
    (*env)->SetObjectArrayElement(env, arr, 4, jnew_string(env, g_block_extract ? "1" : "0"));
    return arr;
}

JNIEXPORT jstring JNICALL Java_com_pspboy_Emu_nativeLoadGame(JNIEnv *env, jclass cls,
        jstring romPath, jstring saveBase) {
    (void)cls;
    (void)saveBase;
    if (!g_handle || !g_load_game) return jnew_string(env, "No core loaded");
    const char *rp = romPath ? (*env)->GetStringUTFChars(env, romPath, NULL) : NULL;
    if (!rp) return jnew_string(env, "ROM path is missing");
    struct retro_game_info gi;
    memset(&gi, 0, sizeof(gi));
    gi.path = rp;
    if (!g_need_fullpath) {
        FILE *file = fopen(rp, "rb");
        if (!file || fseek(file, 0, SEEK_END) != 0) {
            if (file) fclose(file);
            (*env)->ReleaseStringUTFChars(env, romPath, rp);
            return jnew_string(env, "Unable to open ROM for the core");
        }
        long length = ftell(file);
        if (length <= 0 || fseek(file, 0, SEEK_SET) != 0) {
            fclose(file);
            (*env)->ReleaseStringUTFChars(env, romPath, rp);
            return jnew_string(env, "ROM is empty or too large to read");
        }
        g_game_data_size = (size_t)length;
        g_game_data = malloc(g_game_data_size);
        if (!g_game_data) {
            g_game_data_size = 0;
            fclose(file);
            (*env)->ReleaseStringUTFChars(env, romPath, rp);
            return jnew_string(env, "Out of memory loading ROM");
        }
        if (fread(g_game_data, 1, g_game_data_size, file) != g_game_data_size) {
            free(g_game_data);
            g_game_data = NULL;
            g_game_data_size = 0;
            fclose(file);
            (*env)->ReleaseStringUTFChars(env, romPath, rp);
            return jnew_string(env, "Unable to read complete ROM");
        }
        fclose(file);
        gi.data = g_game_data;
        gi.size = g_game_data_size;
    }
    bool ok = g_load_game(&gi);
    (*env)->ReleaseStringUTFChars(env, romPath, rp);
    if (!ok) {
        free(g_game_data);
        g_game_data = NULL;
        g_game_data_size = 0;
        return jnew_string(env, "The core rejected the game");
    }
    g_game_loaded = true;
    if (g_get_av_info) g_get_av_info(&g_av);
    ring_reset();
    return NULL;
}

JNIEXPORT jdoubleArray JNICALL Java_com_pspboy_Emu_nativeAvInfo(JNIEnv *env, jclass cls) {
    (void)cls;
    jdoubleArray arr = (*env)->NewDoubleArray(env, 5);
    jdouble values[5] = {
        g_av.fps > 0.0 ? g_av.fps : 60.0,
        g_av.sample_rate > 0.0 ? g_av.sample_rate : 44100.0,
        (jdouble)(g_av.geometry.base_width ? g_av.geometry.base_width : 320),
        (jdouble)(g_av.geometry.base_height ? g_av.geometry.base_height : 240),
        g_av.geometry.aspect_ratio > 0.0f ? g_av.geometry.aspect_ratio :
            ((g_av.geometry.base_height && g_av.geometry.base_width) ?
             (double)g_av.geometry.base_width / g_av.geometry.base_height : 4.0 / 3.0)
    };
    (*env)->SetDoubleArrayRegion(env, arr, 0, 5, values);
    return arr;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeRun(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    if (g_run) g_run();
}

JNIEXPORT jint JNICALL Java_com_pspboy_Emu_nativeFrameInfo(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    if (!atomic_exchange_explicit(&g_frame_changed, 0, memory_order_acq_rel)) return 0;
    if (g_frame_w == 0 || g_frame_h == 0) return 0;
    if (g_frame_w > 65535u || g_frame_h > 65535u) return 0;
    return (jint)((g_frame_w << 16) | g_frame_h);
}

JNIEXPORT jobject JNICALL Java_com_pspboy_Emu_nativeFrameBuffer(JNIEnv *env, jclass cls) {
    (void)cls;
    if (!g_frame || g_frame_w == 0 || g_frame_h == 0) return NULL;
    size_t bytes = (size_t)g_frame_w * (size_t)g_frame_h * sizeof(*g_frame);
    return (*env)->NewDirectByteBuffer(env, g_frame, (jlong)bytes);
}

JNIEXPORT jint JNICALL Java_com_pspboy_Emu_nativeAudioRead(JNIEnv *env, jclass cls,
        jshortArray out, jint max) {
    (void)cls;
    if (!out || max <= 0) return 0;
    jsize out_length = (*env)->GetArrayLength(env, out);
    if (out_length <= 0) return 0;
    if (max > out_length) max = out_length;
    int16_t tmp[2048];
    if (max > 2048) max = 2048;
    pthread_mutex_lock(&g_audio_mutex);
    jint count = 0;
    while (g_audio_ring && g_audio_capacity > 0 && count < max && g_audio_read != g_audio_write) {
        tmp[count++] = g_audio_ring[g_audio_read];
        g_audio_read = (g_audio_read + 1) % g_audio_capacity;
    }
    pthread_mutex_unlock(&g_audio_mutex);
    if (count > 0) (*env)->SetShortArrayRegion(env, out, 0, count, tmp);
    return count;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetInput(JNIEnv *env, jclass cls,
        jint mask, jint lx, jint ly, jint rx, jint ry) {
    (void)env; (void)cls;
    atomic_store_explicit(&g_input_mask, mask, memory_order_relaxed);
    atomic_store_explicit(&g_input_lx, (int16_t)lx, memory_order_relaxed);
    atomic_store_explicit(&g_input_ly, (int16_t)ly, memory_order_relaxed);
    atomic_store_explicit(&g_input_rx, (int16_t)rx, memory_order_relaxed);
    atomic_store_explicit(&g_input_ry, (int16_t)ry, memory_order_relaxed);
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetOption(JNIEnv *env, jclass cls,
        jstring key, jstring value) {
    (void)cls;
    if (!key) return;
    const char *k = (*env)->GetStringUTFChars(env, key, NULL);
    if (!k) return;
    const char *v = value ? (*env)->GetStringUTFChars(env, value, NULL) : "";
    if (value && !v) {
        (*env)->ReleaseStringUTFChars(env, key, k);
        return;
    }
    pthread_mutex_lock(&g_option_mutex);
    for (unsigned i = 0; i < g_opt_count; i++) {
        if (strcmp(g_opt_keys[i], k) == 0) {
            snprintf(g_opt_vals[i], sizeof(g_opt_vals[i]), "%s", v);
            g_opt_dirty = 1;
            pthread_mutex_unlock(&g_option_mutex);
            (*env)->ReleaseStringUTFChars(env, key, k);
            if (value) (*env)->ReleaseStringUTFChars(env, value, v);
            return;
        }
    }
    if (g_opt_count < 32u) {
        snprintf(g_opt_keys[g_opt_count], sizeof(g_opt_keys[g_opt_count]), "%s", k);
        snprintf(g_opt_vals[g_opt_count], sizeof(g_opt_vals[g_opt_count]), "%s", v);
        g_opt_count++;
        g_opt_dirty = 1;
    }
    pthread_mutex_unlock(&g_option_mutex);
    (*env)->ReleaseStringUTFChars(env, key, k);
    if (value) (*env)->ReleaseStringUTFChars(env, value, v);
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeSetPortDevice(JNIEnv *env, jclass cls,
        jint port, jint device) {
    (void)env; (void)cls;
    if (g_set_port) g_set_port((unsigned)port, (unsigned)device);
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeReset(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    if (g_reset) g_reset();
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeSaveState(JNIEnv *env, jclass cls,
        jstring path) {
    (void)cls;
    if (!g_serialize || !g_serialize_size || !path) return JNI_FALSE;
    size_t size = g_serialize_size();
    if (size == 0) return JNI_FALSE;
    void *buf = malloc(size);
    if (!buf) return JNI_FALSE;
    bool ok = g_serialize(buf, size);
    if (ok) {
        const char *cp = (*env)->GetStringUTFChars(env, path, NULL);
        if (!cp) ok = false;
        else {
            FILE *fp = fopen(cp, "wb");
            if (fp) {
                ok = fwrite(buf, 1, size, fp) == size;
                if (fclose(fp) != 0) ok = false;
            } else ok = false;
            (*env)->ReleaseStringUTFChars(env, path, cp);
        }
    }
    free(buf);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeLoadState(JNIEnv *env, jclass cls,
        jstring path) {
    (void)cls;
    if (!g_unserialize || !path) return JNI_FALSE;
    const char *cp = (*env)->GetStringUTFChars(env, path, NULL);
    if (!cp) return JNI_FALSE;
    FILE *fp = fopen(cp, "rb");
    (*env)->ReleaseStringUTFChars(env, path, cp);
    if (!fp) return JNI_FALSE;
    fseek(fp, 0, SEEK_END);
    long size = ftell(fp);
    if (size <= 0 || fseek(fp, 0, SEEK_SET) != 0) { fclose(fp); return JNI_FALSE; }
    void *buf = malloc((size_t)size);
    if (!buf) { fclose(fp); return JNI_FALSE; }
    bool ok = fread(buf, 1, (size_t)size, fp) == (size_t)size;
    fclose(fp);
    if (ok) ok = g_unserialize(buf, (size_t)size);
    free(buf);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_com_pspboy_Emu_nativeShutdownRequested(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    return atomic_load_explicit(&g_shutdown, memory_order_acquire) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_com_pspboy_Emu_nativeUnload(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    release_core();
    free(g_frame); g_frame = NULL; g_frame_capacity = 0;
    free(g_audio_ring); g_audio_ring = NULL; g_audio_capacity = 0;
    g_frame_w = 0; g_frame_h = 0;
    atomic_store_explicit(&g_frame_changed, 0, memory_order_relaxed);
    atomic_store_explicit(&g_input_mask, 0, memory_order_relaxed);
    atomic_store_explicit(&g_input_lx, 0, memory_order_relaxed);
    atomic_store_explicit(&g_input_ly, 0, memory_order_relaxed);
    atomic_store_explicit(&g_input_rx, 0, memory_order_relaxed);
    atomic_store_explicit(&g_input_ry, 0, memory_order_relaxed);
    pthread_mutex_lock(&g_option_mutex);
    g_opt_count = 0;
    g_opt_dirty = 0;
    pthread_mutex_unlock(&g_option_mutex);
}
