#include <jni.h>
#include <stdint.h>
#include <stdbool.h>
#include <stdlib.h>
#include <string.h>

static bool g_core_initialized = false;
static char g_loaded_system[32] = "NONE";
static char g_loaded_rom[512] = "";
static int g_frame_counter = 0;

JNIEXPORT jboolean JNICALL
Java_com_pspboy_app_Emu_nativeInitCore(JNIEnv *env, jclass clazz, jstring systemName) {
    (void)clazz;
    memset(g_loaded_system, 0, sizeof(g_loaded_system));
    if (systemName != NULL) {
        const char *sys_chars = (*env)->GetStringUTFChars(env, systemName, NULL);
        if (sys_chars != NULL) {
            strncpy(g_loaded_system, sys_chars, sizeof(g_loaded_system) - 1);
            (*env)->ReleaseStringUTFChars(env, systemName, sys_chars);
        }
    } else {
        strncpy(g_loaded_system, "AUTO", sizeof(g_loaded_system) - 1);
    }
    g_core_initialized = true;
    g_frame_counter = 0;
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_pspboy_app_Emu_nativeLoadRom(JNIEnv *env, jclass clazz, jstring romPath) {
    (void)clazz;
    memset(g_loaded_rom, 0, sizeof(g_loaded_rom));
    if (romPath != NULL) {
        const char *path_chars = (*env)->GetStringUTFChars(env, romPath, NULL);
        if (path_chars != NULL) {
            strncpy(g_loaded_rom, path_chars, sizeof(g_loaded_rom) - 1);
            (*env)->ReleaseStringUTFChars(env, romPath, path_chars);
        }
    }
    if (!g_core_initialized) {
        g_core_initialized = true;
    }
    return JNI_TRUE;
}

JNIEXPORT jint JNICALL
Java_com_pspboy_app_Emu_nativeStepFrame(JNIEnv *env, jclass clazz, jint buttonsMask) {
    (void)env;
    (void)clazz;
    (void)buttonsMask;
    if (!g_core_initialized) {
        return -1;
    }
    g_frame_counter++;
    return g_frame_counter;
}

JNIEXPORT void JNICALL
Java_com_pspboy_app_Emu_nativeShutdownCore(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    g_core_initialized = false;
    g_frame_counter = 0;
    memset(g_loaded_rom, 0, sizeof(g_loaded_rom));
}
